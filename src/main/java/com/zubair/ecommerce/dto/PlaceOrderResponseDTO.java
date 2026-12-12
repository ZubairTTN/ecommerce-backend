package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class PlaceOrderResponseDTO {

    private UUID orderId;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;
    private PaymentMethod paymentMethod;
    private String message;
}