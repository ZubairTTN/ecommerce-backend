package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.PaymentMethod;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class OrderResponseDTO {

    private UUID id;
    private LocalDateTime createdDate;

    private PaymentMethod paymentMethod;
    private BigDecimal totalAmount;
    private BigDecimal amountPaid;

    private AddressResponseDTO deliveryAddress;

    private List<OrderItemResponseDTO> items;

    private BigDecimal amountRefunded;
    private BigDecimal netAmountPaid;
}