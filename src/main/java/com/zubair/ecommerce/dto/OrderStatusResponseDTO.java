package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.OrderStatusType;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class OrderStatusResponseDTO {

    private UUID id;
    private OrderStatusType fromStatus;
    private OrderStatusType toStatus;
    private String notes;
    private LocalDateTime transitionDate;
}