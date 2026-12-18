package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class PendingOrderReminderDTO {

    private UUID sellerId;
    private String sellerEmail;

    private UUID orderId;
    private UUID orderItemId;

    private String productName;
    private Long quantity;
}