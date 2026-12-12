package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.OrderStatusType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class OrderItemResponseDTO {

    private UUID id;
    private UUID productId;
    private UUID productVariationId;
    private String productName;

    private Long quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;

    private List<OrderStatusResponseDTO> statusHistory;

    private OrderStatusType currentStatus;
}