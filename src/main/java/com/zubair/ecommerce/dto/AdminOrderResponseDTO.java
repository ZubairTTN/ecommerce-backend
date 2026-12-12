package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class AdminOrderResponseDTO {

    private UUID customerUserId;
    private String customerEmail;
    private OrderResponseDTO order;
}