package com.zubair.ecommerce.service.impl;

import com.zubair.ecommerce.dto.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import com.zubair.ecommerce.entity.Cart;
import com.zubair.ecommerce.entity.CartId;
import com.zubair.ecommerce.entity.Customer;
import com.zubair.ecommerce.entity.Product;
import com.zubair.ecommerce.entity.ProductVariations;
import com.zubair.ecommerce.exception.ApiException;
import com.zubair.ecommerce.repository.CartRepository;
import com.zubair.ecommerce.repository.CustomerRepository;
import com.zubair.ecommerce.repository.ProductVariationsRepository;
import com.zubair.ecommerce.service.CartService;
import com.zubair.ecommerce.service.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CartServiceImpl implements CartService {

    private final CartRepository cartRepository;
    private final CustomerRepository customerRepository;
    private final ProductVariationsRepository variationsRepository;
    private final MessageService messageService;

    @Override
    @Transactional
    public ApiResponseDTO addToCart(
            UUID userId,
            AddToCartRequestDTO request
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

        ProductVariations variation = variationsRepository
                .findById(request.getProductVariationId())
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

        CartId cartId = new CartId(
                userId,
                variation.getId()
        );

        Cart cart = cartRepository.findById(cartId).orElse(null);

        boolean newItem = cart == null;

        long existingQuantity =
                newItem || cart.isWishlistItem()
                        ? 0L
                        : cart.getQuantity();

        Long availableQuantity = variation.getQuantityAvailable();

        if (availableQuantity == null
                || availableQuantity < existingQuantity
                || request.getQuantity()
                > availableQuantity - existingQuantity) {
            throw new ApiException(
                    messageService.get("cart.insufficient-stock"),
                    400
            );
        }

        long resultingQuantity =
                existingQuantity + request.getQuantity();

        if (newItem) {
            cart = new Cart();
            cart.setId(cartId);
            cart.setCustomerUser(customer.getUser());
            cart.setProductVariation(variation);
        }

        cart.setQuantity(resultingQuantity);
        cart.setWishlistItem(false);

        cartRepository.save(cart);

        log.debug(
                "Cart item prepared: userId={}, variationId={}, quantity={}",
                userId,
                variation.getId(),
                resultingQuantity
        );

        return new ApiResponseDTO(
                messageService.get("cart.added"),
                newItem ? 201 : 200
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CartResponseDTO getCart(UUID userId) {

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

        List<Cart> records = cartRepository
                .findByCustomerUser_IdAndWishlistItemFalseOrderById_ProductVariationIdAsc(
                        userId
                );

        List<CartItemResponseDTO> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (Cart cart : records) {
            ProductVariations variation = cart.getProductVariation();
            Product product = variation.getProduct();

            boolean available =
                    Boolean.TRUE.equals(product.getIsActive())
                            && !Boolean.TRUE.equals(product.getIsDeleted())
                            && Boolean.TRUE.equals(variation.getIsActive());

            boolean stockSufficient =
                    variation.getQuantityAvailable() != null
                            && variation.getQuantityAvailable()
                            >= cart.getQuantity();

            BigDecimal lineTotal = variation.getPrice()
                    .multiply(BigDecimal.valueOf(cart.getQuantity()));

            ProductVariationSummaryDTO variationResponse =
                    new ProductVariationSummaryDTO(
                            variation.getId(),
                            variation.getMetadata(),
                            variation.getQuantityAvailable(),
                            variation.getPrice(),
                            Boolean.TRUE.equals(variation.getIsActive()),
                            variation.getPrimaryImageName()
                    );

            items.add(
                    new CartItemResponseDTO(
                            product.getId(),
                            product.getName(),
                            variationResponse,
                            cart.getQuantity(),
                            lineTotal,
                            available,
                            stockSufficient
                    )
            );

            total = total.add(lineTotal);
        }

        log.debug(
                "Cart loaded: userId={}, itemCount={}",
                userId,
                items.size()
        );

        return new CartResponseDTO(items, total);
    }

    @Override
    @Transactional
    public ApiResponseDTO updateQuantity(
            UUID userId,
            UUID variationId,
            UpdateCartQuantityRequestDTO request
    ) {
        customerRepository.findByUserIdForUpdate(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));

        Cart cart = cartRepository
                .findById(new CartId(userId, variationId))
                .filter(item -> !item.isWishlistItem())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.item-not-found"),
                                404
                        ));

        if (request.getQuantity() == 0L) {
            cartRepository.delete(cart);

            log.debug(
                    "Cart item marked for removal: userId={}, variationId={}",
                    userId,
                    variationId
            );

            return new ApiResponseDTO(
                    messageService.get("cart.removed"),
                    200
            );
        }

        ProductVariations variation = cart.getProductVariation();
        Product product = variation.getProduct();

        if (!Boolean.TRUE.equals(variation.getIsActive())
                || !Boolean.TRUE.equals(product.getIsActive())
                || Boolean.TRUE.equals(product.getIsDeleted())) {
            throw new ApiException(
                    messageService.get("cart.item-unavailable"),
                    400
            );
        }

        if (variation.getQuantityAvailable() == null
                || request.getQuantity()
                > variation.getQuantityAvailable()) {
            throw new ApiException(
                    messageService.get("cart.insufficient-stock"),
                    400
            );
        }

        cart.setQuantity(request.getQuantity());

        log.debug(
                "Cart quantity update prepared: userId={}, variationId={}, quantity={}",
                userId,
                variationId,
                request.getQuantity()
        );

        return new ApiResponseDTO(
                messageService.get("cart.updated"),
                200
        );
    }

    private Customer getCustomerForCartUpdate(UUID userId) {
        return customerRepository.findByUserIdForUpdate(userId)
                .filter(profile ->
                        !profile.isDeleted()
                                && !profile.getUser().isDeleted()
                                && profile.getUser().isActive())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.customer-unavailable"),
                                403
                        ));
    }

    @Override
    @Transactional
    public ApiResponseDTO removeItem(
            UUID userId,
            UUID variationId
    ) {
        getCustomerForCartUpdate(userId);

        Cart cart = cartRepository
                .findById(new CartId(userId, variationId))
                .filter(item -> !item.isWishlistItem())
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("cart.item-not-found"),
                                404
                        ));

        cartRepository.delete(cart);

        log.debug(
                "Cart item marked for removal: userId={}, variationId={}",
                userId,
                variationId
        );

        return new ApiResponseDTO(
                messageService.get("cart.removed"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO emptyCart(UUID userId) {
        getCustomerForCartUpdate(userId);

        long removedCount = cartRepository
                .deleteByCustomerUser_IdAndWishlistItemFalse(userId);

        log.debug(
                "Cart clear prepared: userId={}, removedCount={}",
                userId,
                removedCount
        );

        return new ApiResponseDTO(
                messageService.get("cart.emptied"),
                200
        );
    }

    @Override
    @Transactional
    public ApiResponseDTO addToWishlist(
            UUID userId,
            UUID variationId
    ) {
        Customer customer = getCustomerForCartUpdate(userId);

        ProductVariations variation = variationsRepository
                .findById(variationId)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("variation.not-found"),
                                404
                        ));

        if (Boolean.TRUE.equals(
                variation.getProduct().getIsDeleted()
        )) {
            throw new ApiException(
                    messageService.get("product.not-found"),
                    404
            );
        }

        CartId id = new CartId(userId, variationId);

        Cart entry = cartRepository.findById(id).orElse(null);

        boolean newEntry = entry == null;

        if (newEntry) {
            entry = new Cart();

            entry.setId(id);
            entry.setCustomerUser(customer.getUser());
            entry.setProductVariation(variation);
            entry.setQuantity(1L);
        }

        entry.setWishlistItem(true);

        cartRepository.save(entry);

        log.debug(
                "Wishlist entry prepared: userId={}, variationId={}, newEntry={}",
                userId,
                variationId,
                newEntry
        );

        return new ApiResponseDTO(
                messageService.get("wishlist.saved"),
                newEntry ? 201 : 200
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<WishlistItemResponseDTO> getWishlist(UUID userId) {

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

        List<Cart> entries = cartRepository
                .findByCustomerUser_IdAndWishlistItemTrueOrderById_ProductVariationIdAsc(
                        userId
                );

        log.debug(
                "Wishlist loaded: userId={}, itemCount={}",
                userId,
                entries.size()
        );

        return entries.stream()
                .map(entry -> {
                    ProductVariations variation =
                            entry.getProductVariation();

                    Product product = variation.getProduct();

                    boolean available =
                            Boolean.TRUE.equals(product.getIsActive())
                                    && !Boolean.TRUE.equals(
                                    product.getIsDeleted()
                            )
                                    && Boolean.TRUE.equals(
                                    variation.getIsActive()
                            )
                                    && variation.getQuantityAvailable() != null
                                    && variation.getQuantityAvailable() > 0;

                    ProductVariationSummaryDTO variationResponse =
                            new ProductVariationSummaryDTO(
                                    variation.getId(),
                                    variation.getMetadata(),
                                    variation.getQuantityAvailable(),
                                    variation.getPrice(),
                                    Boolean.TRUE.equals(
                                            variation.getIsActive()
                                    ),
                                    variation.getPrimaryImageName()
                            );

                    return new WishlistItemResponseDTO(
                            product.getId(),
                            product.getName(),
                            variationResponse,
                            available
                    );
                })
                .toList();
    }

    @Override
    @Transactional
    public ApiResponseDTO removeWishlistItem(
            UUID userId,
            UUID variationId
    ) {
        getCustomerForCartUpdate(userId);

        Cart entry = cartRepository
                .findById(new CartId(userId, variationId))
                .filter(Cart::isWishlistItem)
                .orElseThrow(() ->
                        new ApiException(
                                messageService.get("wishlist.item-not-found"),
                                404
                        ));

        cartRepository.delete(entry);

        log.debug(
                "Wishlist removal prepared: userId={}, variationId={}",
                userId,
                variationId
        );

        return new ApiResponseDTO(
                messageService.get("wishlist.removed"),
                200
        );
    }
}