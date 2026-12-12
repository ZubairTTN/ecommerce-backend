package com.zubair.ecommerce.service;

import com.zubair.ecommerce.dto.*;
import org.springframework.data.domain.Page;

import java.util.UUID;

public interface OrderService {

    PlaceOrderResponseDTO placeOrder(
            UUID userId,
            PlaceOrderRequestDTO request
    );

    OrderResponseDTO getOrder(UUID userId, UUID orderId);

    Page<OrderResponseDTO> getOrders(
            UUID userId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    );

    PlaceOrderResponseDTO placePartialCartOrder(
            UUID userId,
            PartialCartOrderRequestDTO request
    );

    PlaceOrderResponseDTO placeDirectOrder(
            UUID userId,
            DirectOrderRequestDTO request
    );

    Page<SellerOrderItemResponseDTO> getSellerOrderItems(
            UUID userId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    );

    ApiResponseDTO changeSellerOrderItemStatus(
            UUID userId,
            UUID itemId,
            UpdateOrderStatusRequestDTO request
    );

    ApiResponseDTO cancelOrderItem(UUID userId, UUID itemId);

    ApiResponseDTO requestOrderItemReturn(
            UUID userId,
            UUID itemId
    );

    Page<AdminOrderResponseDTO> getOrdersForAdmin(
            UUID customerUserId,
            int pageNumber,
            int pageSize,
            String sort,
            String order
    );

    ApiResponseDTO changeAdminOrderItemStatus(
            UUID userId,
            UUID itemId,
            UpdateOrderStatusRequestDTO request
    );
}