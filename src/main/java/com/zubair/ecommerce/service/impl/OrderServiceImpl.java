package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;
import com.zubair.ecommerce.entity.*;
import com.zubair.ecommerce.enums.OrderStatusType;
import com.zubair.ecommerce.enums.PaymentMethod;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.*;
import com.zubair.ecommerce.service.MessageService;
import com.zubair.ecommerce.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.RoundingMode;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final CustomerRepository customerRepository;
    private final AddressRepository addressRepository;
    private final CartRepository cartRepository;
    private final ProductVariationsRepository variationsRepository;

    private final OrdersRepository ordersRepository;
    private final OrderProductRepository orderProductRepository;
    private final OrderStatusRepository orderStatusRepository;
    private final SellerRepository sellerRepository;

    private final MessageService messageService;

    private record CheckoutItem(
            UUID variationId,
            Long quantity
    ) {
    }

    @Override
    @Transactional
    public PlaceOrderResponseDTO placeOrder(
            UUID userId,
            PlaceOrderRequestDTO request
    ) {
        return placeCartOrder(userId, request, null);
    }

    @Override
    @Transactional
    public PlaceOrderResponseDTO placePartialCartOrder(
            UUID userId,
            PartialCartOrderRequestDTO request
    ) {
        return placeCartOrder(
                userId,
                request,
                request.getProductVariationIds()
        );
    }

    private PlaceOrderResponseDTO placeCartOrder(
            UUID userId,
            PlaceOrderRequestDTO request,
            List<UUID> selectedVariationIds
    ) {
        Customer customer = customerRepository
                .findByUserIdForUpdate(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        Address address = addressRepository
                .findByIdAndUser_IdAndIsDeletedFalse(
                        request.getAddressId(),
                        userId
                )
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.address-not-found"),
                                404
                        ));

        List<Cart> cartItems = cartRepository
                .findItemsForCheckout(userId);

        if (cartItems.isEmpty()) {
            throw new ApiException(
                    messageService.get("order.cart-empty"),
                    400
            );
        }

        if (selectedVariationIds != null) {
            Set<UUID> selectedIds =
                    new HashSet<>(selectedVariationIds);

            if (selectedIds.isEmpty()
                    || selectedIds.contains(null)
                    || selectedIds.size()
                    != selectedVariationIds.size()) {
                throw new ApiException(
                        messageService.get("order.invalid-selection"),
                        400
                );
            }

            cartItems = cartItems.stream()
                    .filter(cart ->
                            selectedIds.contains(
                                    cart.getId()
                                            .getProductVariationId()
                            ))
                    .toList();

            if (cartItems.size() != selectedIds.size()) {
                throw new ApiException(
                        messageService.get("order.selection-not-in-cart"),
                        404
                );
            }
        }

        List<CheckoutItem> checkoutItems = cartItems.stream()
                .map(cart ->
                        new CheckoutItem(
                                cart.getId().getProductVariationId(),
                                cart.getQuantity()
                        ))
                .toList();

        PlaceOrderResponseDTO response = createOrder(
                customer,
                address,
                request.getPaymentMethod(),
                checkoutItems
        );

        cartRepository.deleteAll(cartItems);

        ordersRepository.flush();

        log.debug(
                "Cart checkout prepared: orderId={}, userId={}, itemCount={}",
                response.getOrderId(),
                userId,
                cartItems.size()
        );

        return response;
    }

    private PlaceOrderResponseDTO createOrder(
            Customer customer,
            Address address,
            PaymentMethod paymentMethod,
            List<CheckoutItem> checkoutItems
    ) {
        if (paymentMethod != PaymentMethod.COD) {
            throw new ApiException(
                    "Unsupported payment method",
                    400
            );
        }

        Orders order = new Orders();

        order.setCustomerUser(customer.getUser());
        order.setPaymentMethod(paymentMethod);
        order.setAmountPaid(new BigDecimal("0.00"));

        order.setCustomerAddressCity(address.getCity());
        order.setCustomerAddressState(address.getState());
        order.setCustomerAddressCountry(address.getCountry());
        order.setCustomerAddressLine(address.getAddressLine());
        order.setCustomerAddressZipCode(address.getZipCode());
        order.setCustomerAddressLabel(address.getLabel());

        ordersRepository.save(order);

        BigDecimal totalAmount = new BigDecimal("0.00");

        for (CheckoutItem checkoutItem : checkoutItems) {
            UUID variationId = checkoutItem.variationId();

            ProductVariations variation = variationsRepository
                    .findByIdForUpdate(variationId)
                    .orElseThrow(() ->
                            new ApiException(
                                    messageService.get("variation.not-found"),
                                    404
                            ));

            Product product = variation.getProduct();

            if (!Boolean.TRUE.equals(variation.getIsActive())
                    || !Boolean.TRUE.equals(product.getIsActive())
                    || Boolean.TRUE.equals(product.getIsDeleted())) {
                throw new ApiException(
                        messageService.get("cart.item-unavailable"),
                        400
                );
            }

            Long quantity = checkoutItem.quantity();
            BigDecimal unitPrice = variation.getPrice();

            if (quantity == null || quantity < 1
                    || unitPrice == null
                    || unitPrice.signum() < 0) {
                throw new ApiException(
                        messageService.get("order.invalid-item"),
                        400
                );
            }

            Long stock = variation.getQuantityAvailable();

            if (stock == null || stock < quantity) {
                throw new ApiException(
                        messageService.get("cart.insufficient-stock"),
                        400
                );
            }

            OrderProduct item = new OrderProduct();

            item.setOrder(order);
            item.setProductVariation(variation);
            item.setQuantity(quantity);
            item.setPrice(unitPrice);
            item.setCurrentStatus(OrderStatusType.ORDER_PLACED);

            orderProductRepository.save(item);
            order.getOrderProducts().add(item);

            OrderStatus initialStatus = new OrderStatus();

            initialStatus.setOrderProduct(item);
            initialStatus.setFromStatus(null);
            initialStatus.setToStatus(
                    OrderStatusType.ORDER_PLACED
            );
            initialStatus.setTransitionNotesComments(
                    "Order placed"
            );
            initialStatus.setTransitionDate(
                    LocalDateTime.now()
            );

            orderStatusRepository.save(initialStatus);
            item.getStatusHistory().add(initialStatus);

            variation.setQuantityAvailable(stock - quantity);

            BigDecimal lineTotal = unitPrice.multiply(
                    BigDecimal.valueOf(quantity)
            );

            totalAmount = totalAmount.add(lineTotal);

            log.debug(
                    "Order item prepared: orderId={}, variationId={}, quantity={}",
                    order.getId(),
                    variationId,
                    quantity
            );
        }

        log.debug(
                "Order prepared for commit: orderId={}, userId={}, itemCount={}",
                order.getId(),
                customer.getUser().getId(),
                checkoutItems.size()
        );

        return new PlaceOrderResponseDTO(
                order.getId(),
                totalAmount,
                order.getAmountPaid(),
                order.getPaymentMethod(),
                messageService.get("order.placed")
        );
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponseDTO getOrder(
            UUID userId,
            UUID orderId
    ) {
        customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        Orders order = ordersRepository
                .findByIdAndCustomerUser_Id(orderId, userId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.not-found"),
                                404
                        ));

        log.debug(
                "Customer order loaded: userId={}, orderId={}",
                userId,
                orderId
        );

        return toOrderResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OrderResponseDTO> getOrders(
            UUID userId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    ) {
        customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        PageRequest pageable = buildOrderPageRequest(
                pageNumber,
                pageSize,
                sort,
                order
        );

        Page<Orders> orders = ordersRepository
                .findByCustomerUser_Id(userId, pageable);

        log.debug(
                "Customer order history loaded: userId={}, returned={}, total={}",
                userId,
                orders.getNumberOfElements(),
                orders.getTotalElements()
        );

        return orders.map(this::toOrderResponse);
    }

    private OrderResponseDTO toOrderResponse(Orders order) {
        List<OrderItemResponseDTO> items =
                order.getOrderProducts()
                        .stream()
                        .map(this::toOrderItemResponse)
                        .toList();

        BigDecimal totalAmount = items.stream()
                .map(OrderItemResponseDTO::getLineTotal)
                .reduce(
                        new BigDecimal("0.00"),
                        BigDecimal::add
                );

        AddressResponseDTO deliveryAddress =
                new AddressResponseDTO(
                        null,
                        order.getCustomerAddressLine(),
                        order.getCustomerAddressCity(),
                        order.getCustomerAddressState(),
                        order.getCustomerAddressCountry(),
                        order.getCustomerAddressZipCode(),
                        order.getCustomerAddressLabel()
                );

        BigDecimal netAmountPaid = order.getAmountPaid()
                .subtract(order.getAmountRefunded());

        return new OrderResponseDTO(
                order.getId(),
                order.getCreatedDate(),
                order.getPaymentMethod(),
                totalAmount,
                order.getAmountPaid(),
                deliveryAddress,
                items,
                order.getAmountRefunded(),
                netAmountPaid
        );
    }

    private OrderItemResponseDTO toOrderItemResponse(
            OrderProduct item
    ) {
        ProductVariations variation =
                item.getProductVariation();

        Product product = variation.getProduct();

        List<OrderStatusResponseDTO> history =
                item.getStatusHistory()
                        .stream()
                        .map(status ->
                                new OrderStatusResponseDTO(
                                        status.getId(),
                                        status.getFromStatus(),
                                        status.getToStatus(),
                                        status.getTransitionNotesComments(),
                                        status.getTransitionDate()
                                ))
                        .toList();

        BigDecimal lineTotal = item.getPrice()
                .multiply(
                        BigDecimal.valueOf(item.getQuantity())
                );

        return new OrderItemResponseDTO(
                item.getId(),
                product.getId(),
                variation.getId(),
                product.getName(),
                item.getQuantity(),
                item.getPrice(),
                lineTotal,
                history,
                item.getCurrentStatus(),
                item.getAmountCollected(),
                item.getAmountRefunded(),
                item.getRefundReference(),
                item.getRefundedAt()
        );
    }

    private PageRequest buildOrderPageRequest(
            int pageNumber,
            int pageSize,
            String sort,
            String order
    ) {
        if (pageNumber < 0) {
            throw new ApiException(
                    "Page number must not be negative",
                    400
            );
        }

        if (pageSize < 1 || pageSize > 100) {
            throw new ApiException(
                    "Page size must be between 1 and 100",
                    400
            );
        }

        if (!Set.of("id", "createdDate").contains(sort)) {
            throw new ApiException(
                    "Sort must be id or createdDate",
                    400
            );
        }

        Sort.Direction direction;

        try {
            direction = Sort.Direction.fromString(order);
        } catch (IllegalArgumentException exception) {
            throw new ApiException(
                    "Order must be ASC or DESC",
                    400
            );
        }

        Sort sorting = Sort.by(direction, sort);

        if (!"id".equals(sort)) {
            sorting = sorting.and(Sort.by("id"));
        }

        return PageRequest.of(
                pageNumber,
                pageSize,
                sorting
        );
    }

    @Override
    @Transactional
    public PlaceOrderResponseDTO placeDirectOrder(
            UUID userId,
            DirectOrderRequestDTO request
    ) {
        Customer customer = customerRepository
                .findByUserIdForUpdate(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        Address address = addressRepository
                .findByIdAndUser_IdAndIsDeletedFalse(
                        request.getAddressId(),
                        userId
                )
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.address-not-found"),
                                404
                        ));

        CheckoutItem checkoutItem = new CheckoutItem(
                request.getProductVariationId(),
                request.getQuantity()
        );

        PlaceOrderResponseDTO response = createOrder(
                customer,
                address,
                request.getPaymentMethod(),
                List.of(checkoutItem)
        );

        ordersRepository.flush();

        log.debug(
                "Direct order prepared: orderId={}, userId={}, variationId={}, quantity={}",
                response.getOrderId(),
                userId,
                request.getProductVariationId(),
                request.getQuantity()
        );

        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<SellerOrderItemResponseDTO> getSellerOrderItems(
            UUID userId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    ) {
        sellerRepository.findByUserId(userId)
                .filter(seller ->
                        !seller.isDeleted()
                                && seller.isApproved()
                                && !seller.getUser().isDeleted()
                                && seller.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.seller-unavailable"),
                                403
                        ));

        PageRequest pageable = buildOrderPageRequest(
                pageNumber,
                pageSize,
                sort,
                order
        );

        Page<OrderProduct> items = orderProductRepository
                .findByProductVariation_Product_Seller_User_Id(
                        userId,
                        pageable
                );

        log.debug(
                "Seller order items loaded: userId={}, returned={}, total={}",
                userId,
                items.getNumberOfElements(),
                items.getTotalElements()
        );

        return items.map(item ->
                new SellerOrderItemResponseDTO(
                        item.getOrder().getId(),
                        item.getOrder().getCreatedDate(),
                        toOrderItemResponse(item)
                ));
    }



    private void restoreStock(
            ProductVariations variation,
            Long quantity
    ) {
        Long stock = variation.getQuantityAvailable();

        if (stock == null || stock < 0
                || quantity == null || quantity < 1) {
            throw new ApiException(
                    messageService.get("order.stock-invalid"),
                    409
            );
        }

        long restoredStock;

        try {
            restoredStock = Math.addExact(stock, quantity);
        } catch (ArithmeticException exception) {
            throw new ApiException(
                    messageService.get("order.stock-invalid"),
                    409
            );
        }

        variation.setQuantityAvailable(restoredStock);
    }

    @Override
    @Transactional
    public ApiResponseDTO cancelOrderItem(
            UUID userId,
            UUID itemId
    ) {
        customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        OrderProduct item = orderProductRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.item-not-found"),
                                404
                        ));

        UUID customerUserId = item.getOrder()
                .getCustomerUser()
                .getId();

        if (!customerUserId.equals(userId)) {
            throw new ApiException(
                    messageService.get("order.item-not-found"),
                    404
            );
        }

        OrderStatusType currentStatus = item.getCurrentStatus();

        if (currentStatus != OrderStatusType.ORDER_PLACED
                && currentStatus != OrderStatusType.ORDER_CONFIRMED) {
            throw new ApiException(
                    messageService.get("order.cancellation-not-allowed"),
                    400
            );
        }

        UUID variationId = item.getProductVariation().getId();

        ProductVariations variation = variationsRepository
                .findByIdForUpdate(variationId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        if (!Boolean.TRUE.equals(
                variation.getProduct().getIsCancellable()
        )) {
            throw new ApiException(
                    messageService.get("order.not-cancellable"),
                    400
            );
        }

        restoreStock(variation, item.getQuantity());

        OrderStatus transition = new OrderStatus();

        transition.setOrderProduct(item);
        transition.setFromStatus(currentStatus);
        transition.setToStatus(OrderStatusType.CANCELLED);
        transition.setTransitionNotesComments("Cancelled by customer");
        transition.setTransitionDate(LocalDateTime.now());

        item.getStatusHistory().add(transition);
        orderStatusRepository.save(transition);

        item.setCurrentStatus(OrderStatusType.CANCELLED);

        ordersRepository.flush();

        log.debug(
                "Customer cancellation prepared: userId={}, itemId={}, previousStatus={}",
                userId,
                itemId,
                currentStatus
        );

        return new ApiResponseDTO(
                messageService.get("order.cancelled"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO requestOrderItemReturn(
            UUID userId,
            UUID itemId
    ) {
        customerRepository.findByUserId(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        OrderProduct item = orderProductRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.item-not-found"),
                                404
                        ));

        UUID customerUserId = item.getOrder()
                .getCustomerUser()
                .getId();

        if (!customerUserId.equals(userId)) {
            throw new ApiException(
                    messageService.get("order.item-not-found"),
                    404
            );
        }

        if (item.getCurrentStatus() != OrderStatusType.DELIVERED) {
            throw new ApiException(
                    messageService.get("order.return-not-allowed"),
                    400
            );
        }

        Product product = item.getProductVariation().getProduct();

        if (!Boolean.TRUE.equals(product.getIsReturnable())) {
            throw new ApiException(
                    messageService.get("order.not-returnable"),
                    400
            );
        }

        OrderStatus transition = new OrderStatus();

        transition.setOrderProduct(item);
        transition.setFromStatus(OrderStatusType.DELIVERED);
        transition.setToStatus(OrderStatusType.RETURN_REQUESTED);
        transition.setTransitionNotesComments(
                "Return requested by customer"
        );
        transition.setTransitionDate(LocalDateTime.now());

        item.getStatusHistory().add(transition);
        orderStatusRepository.save(transition);

        item.setCurrentStatus(OrderStatusType.RETURN_REQUESTED);

        ordersRepository.flush();

        log.debug(
                "Customer return request prepared: userId={}, itemId={}",
                userId,
                itemId
        );

        return new ApiResponseDTO(
                messageService.get("order.return-requested"),
                200
        );
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminOrderResponseDTO> getOrdersForAdmin(
            UUID customerUserId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    ) {
        PageRequest pageable = buildOrderPageRequest(
                pageNumber,
                pageSize,
                sort,
                order
        );

        Page<Orders> orders = ordersRepository.findOrdersForAdmin(
                customerUserId,
                pageable
        );

        log.debug(
                "Admin orders loaded: customerUserId={}, returned={}, total={}",
                customerUserId,
                orders.getNumberOfElements(),
                orders.getTotalElements()
        );

        return orders.map(purchase ->
                new AdminOrderResponseDTO(
                        purchase.getCustomerUser().getId(),
                        purchase.getCustomerUser().getEmail(),
                        toOrderResponse(purchase)
                ));
    }

    @Override
    @Transactional
    public ApiResponseDTO changeSellerOrderItemStatus(
            UUID userId,
            UUID itemId,
            UpdateOrderStatusRequestDTO request
    ) {
        return changeOrderItemStatus(
                userId,
                itemId,
                request,
                false
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO changeAdminOrderItemStatus(
            UUID userId,
            UUID itemId,
            UpdateOrderStatusRequestDTO request
    ) {
        return changeOrderItemStatus(
                userId,
                itemId,
                request,
                true
        );
    }

    private ApiResponseDTO changeOrderItemStatus(
            UUID userId,
            UUID itemId,
            UpdateOrderStatusRequestDTO request,
            boolean admin
    ) {
        if (!admin) {
            sellerRepository.findByUserId(userId)
                    .filter(seller ->
                            !seller.isDeleted()
                                    && seller.isApproved()
                                    && !seller.getUser().isDeleted()
                                    && seller.getUser().isActive())
                    .orElseThrow(() ->
                            new ApiException(
                                    messageService.get("order.seller-unavailable"),
                                    403
                            ));
        }

        OrderProduct item = orderProductRepository
                .findByIdForUpdate(itemId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.item-not-found"),
                                404
                        ));

        UUID variationId = item.getProductVariation().getId();

        ProductVariations variation = variationsRepository
                .findByIdForUpdate(variationId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        if (!admin) {
            UUID ownerUserId = variation.getProduct()
                    .getSeller()
                    .getUser()
                    .getId();

            if (!ownerUserId.equals(userId)) {
                throw new ApiException(
                        messageService.get("order.item-not-found"),
                        404
                );
            }
        }

        OrderStatusType currentStatus = item.getCurrentStatus();
        OrderStatusType targetStatus = request.getToStatus();

        if (currentStatus == null
                || currentStatus != request.getFromStatus()) {
            throw new ApiException(
                    messageService.get("order.status-conflict"),
                    409
            );
        }

        boolean allowed = switch (currentStatus) {

            case ORDER_PLACED ->
                    targetStatus == OrderStatusType.ORDER_CONFIRMED
                            || targetStatus == OrderStatusType.ORDER_REJECTED;

            case ORDER_CONFIRMED ->
                    targetStatus == OrderStatusType.ORDER_SHIPPED;

            case ORDER_SHIPPED ->
                    targetStatus == OrderStatusType.DELIVERED;

            case DELIVERED, RETURN_REJECTED ->
                    targetStatus == OrderStatusType.CLOSED;

            case CANCELLED, ORDER_REJECTED ->
                    targetStatus == OrderStatusType.CLOSED
                            || targetStatus == OrderStatusType.REFUND_INITIATED;

            case RETURN_REQUESTED ->
                    targetStatus == OrderStatusType.RETURN_APPROVED
                            || targetStatus == OrderStatusType.RETURN_REJECTED;

            case RETURN_APPROVED ->
                    targetStatus == OrderStatusType.PICK_UP_INITIATED;

            case PICK_UP_INITIATED ->
                    targetStatus == OrderStatusType.PICK_UP_COMPLETED;

            case PICK_UP_COMPLETED ->
                    targetStatus == OrderStatusType.REFUND_INITIATED;

            case REFUND_INITIATED ->
                    targetStatus == OrderStatusType.REFUND_COMPLETED;

            case REFUND_COMPLETED ->
                    targetStatus == OrderStatusType.CLOSED;

            case CLOSED -> false;

            default -> false;
        };

        if (!allowed) {
            throw new ApiException(
                    messageService.get("order.invalid-transition"),
                    400
            );
        }

        boolean refundAction =
                targetStatus == OrderStatusType.REFUND_INITIATED
                        || targetStatus == OrderStatusType.REFUND_COMPLETED;

        if (refundAction && !admin) {
            throw new ApiException(
                    messageService.get("order.refund-admin-required"),
                    403
            );
        }

        if (targetStatus == OrderStatusType.REFUND_INITIATED) {
            validateRefundInitiation(item);
        }

        if (targetStatus == OrderStatusType.REFUND_COMPLETED) {
            completeOrderItemRefund(item, request);
        }

        if (targetStatus == OrderStatusType.DELIVERED) {
            recordCodCollection(item);
        }

        if (targetStatus == OrderStatusType.CLOSED) {
            validateOrderItemClosure(item, currentStatus);
        }

        boolean shouldRestoreStock =
                targetStatus == OrderStatusType.ORDER_REJECTED
                        || targetStatus == OrderStatusType.PICK_UP_COMPLETED;

        if (shouldRestoreStock) {
            restoreStock(variation, item.getQuantity());
        }

        OrderStatus transition = new OrderStatus();

        transition.setOrderProduct(item);
        transition.setFromStatus(currentStatus);
        transition.setToStatus(targetStatus);
        transition.setTransitionNotesComments(
                request.getNotes() == null
                        ? null
                        : request.getNotes().strip()
        );
        transition.setTransitionDate(LocalDateTime.now());

        item.getStatusHistory().add(transition);
        orderStatusRepository.save(transition);

        item.setCurrentStatus(targetStatus);

        ordersRepository.flush();

        log.debug(
                "Order status change prepared: userId={}, admin={}, itemId={}, from={}, to={}",
                userId,
                admin,
                itemId,
                currentStatus,
                targetStatus
        );

        return new ApiResponseDTO(
                messageService.get("order.status-updated"),
                200
        );
    }

    private void recordCodCollection(OrderProduct item) {

        Orders purchase = ordersRepository
                .findByIdForUpdate(item.getOrder().getId())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.not-found"),
                                404
                        ));

        if (purchase.getPaymentMethod() != PaymentMethod.COD) {
            throw new ApiException(
                    messageService.get("order.cod-required"),
                    400
            );
        }

        BigDecimal alreadyCollected = item.getAmountCollected();

        if (alreadyCollected == null
                || alreadyCollected.signum() < 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        if (alreadyCollected.signum() > 0) {
            throw new ApiException(
                    messageService.get("order.collection-already-recorded"),
                    409
            );
        }

        if (item.getQuantity() == null
                || item.getQuantity() <= 0
                || item.getPrice() == null
                || item.getPrice().signum() < 0
                || purchase.getAmountPaid() == null
                || purchase.getAmountPaid().signum() < 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        BigDecimal collectionAmount;
        BigDecimal updatedAmountPaid;

        try {
            collectionAmount = item.getPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()))
                    .setScale(2, RoundingMode.UNNECESSARY);

            updatedAmountPaid = purchase.getAmountPaid()
                    .add(collectionAmount)
                    .setScale(2, RoundingMode.UNNECESSARY);

        } catch (ArithmeticException exception) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        BigDecimal maximumAmount =
                new BigDecimal("99999999999999999.99");

        if (collectionAmount.compareTo(maximumAmount) > 0
                || updatedAmountPaid.compareTo(maximumAmount) > 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        item.setAmountCollected(collectionAmount);
        purchase.setAmountPaid(updatedAmountPaid);

        log.debug(
                "COD collection prepared: orderId={}, itemId={}, "
                        + "collectionAmount={}, updatedAmountPaid={}",
                purchase.getId(),
                item.getId(),
                collectionAmount,
                updatedAmountPaid
        );
    }

    private void validateOrderItemClosure(
            OrderProduct item,
            OrderStatusType currentStatus
    ) {
        BigDecimal collected = item.getAmountCollected();
        BigDecimal refunded = item.getAmountRefunded();

        if (collected == null
                || collected.signum() < 0
                || refunded == null
                || refunded.signum() < 0
                || refunded.compareTo(collected) > 0
                || item.getPrice() == null
                || item.getPrice().signum() < 0
                || item.getQuantity() == null
                || item.getQuantity() <= 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        BigDecimal itemTotal = item.getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        if (collected.compareTo(itemTotal) > 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        boolean customerKeepsItem =
                currentStatus == OrderStatusType.DELIVERED
                        || currentStatus == OrderStatusType.RETURN_REJECTED;

        if (customerKeepsItem) {

            if (collected.compareTo(itemTotal) != 0
                    || refunded.signum() != 0) {
                throw new ApiException(
                        messageService.get("order.collection-required"),
                        409
                );
            }

        } else if (currentStatus == OrderStatusType.REFUND_COMPLETED) {

            if (collected.signum() == 0
                    || refunded.compareTo(collected) != 0
                    || item.getRefundReference() == null
                    || item.getRefundReference().isBlank()
                    || item.getRefundedAt() == null) {
                throw new ApiException(
                        messageService.get("order.payment-invalid"),
                        409
                );
            }

        } else if (collected.signum() != 0
                || refunded.signum() != 0) {

            throw new ApiException(
                    messageService.get("order.refund-required-before-close"),
                    409
            );
        }
    }

    private void validateRefundInitiation(OrderProduct item) {

        BigDecimal collected = item.getAmountCollected();

        BigDecimal refunded = item.getAmountRefunded();

        if (refunded == null || refunded.signum() < 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        if (refunded.signum() > 0
                || item.getRefundReference() != null
                || item.getRefundedAt() != null) {
            throw new ApiException(
                    messageService.get("order.refund-already-recorded"),
                    409
            );
        }

        if (collected == null
                || collected.signum() < 0
                || item.getPrice() == null
                || item.getPrice().signum() < 0
                || item.getQuantity() == null
                || item.getQuantity() <= 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        if (collected.signum() == 0) {
            throw new ApiException(
                    messageService.get("order.no-refundable-payment"),
                    409
            );
        }

        BigDecimal itemTotal = item.getPrice()
                .multiply(BigDecimal.valueOf(item.getQuantity()));

        if (collected.compareTo(itemTotal) > 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        log.debug(
                "Refund initiation validated: itemId={}, amountCollected={}",
                item.getId(),
                collected
        );
    }

    private void completeOrderItemRefund(
            OrderProduct item,
            UpdateOrderStatusRequestDTO request
    ) {
        validateRefundInitiation(item);

        String reference = request.getRefundReference();

        if (reference == null || reference.isBlank()) {
            throw new ApiException(
                    messageService.get("order.refund-reference-required"),
                    400
            );
        }

        reference = reference.strip();

        if (reference.length() > 128) {
            throw new ApiException(
                    messageService.get("order.refund-reference-invalid"),
                    400
            );
        }

        Orders purchase = ordersRepository
                .findByIdForUpdate(item.getOrder().getId())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("order.not-found"),
                                404
                        ));

        BigDecimal paid = purchase.getAmountPaid();
        BigDecimal orderRefunded = purchase.getAmountRefunded();

        if (paid == null
                || paid.signum() < 0
                || orderRefunded == null
                || orderRefunded.signum() < 0
                || orderRefunded.compareTo(paid) > 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        BigDecimal refundAmount = item.getAmountCollected();

        BigDecimal updatedOrderRefunded =
                orderRefunded.add(refundAmount);

        if (updatedOrderRefunded.compareTo(paid) > 0
                || updatedOrderRefunded.compareTo(
                new BigDecimal("99999999999999999.99")
        ) > 0) {
            throw new ApiException(
                    messageService.get("order.payment-invalid"),
                    409
            );
        }

        item.setAmountRefunded(refundAmount);
        item.setRefundReference(reference);
        item.setRefundedAt(LocalDateTime.now());

        purchase.setAmountRefunded(updatedOrderRefunded);

        log.debug(
                "Refund completion prepared: orderId={}, itemId={}, "
                        + "refundAmount={}, updatedOrderRefunded={}",
                purchase.getId(),
                item.getId(),
                refundAmount,
                updatedOrderRefunded
        );
    }
}