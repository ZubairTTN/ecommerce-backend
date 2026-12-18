package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class SellerOrderItemResponseDTO {

    private UUID orderId;
    private LocalDateTime orderCreatedDate;
    private OrderItemResponseDTO item;
}