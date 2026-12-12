package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class CartItemResponseDTO {

    private UUID productId;
    private String productName;

    private ProductVariationSummaryDTO variation;

    private Long quantity;
    private BigDecimal lineTotal;

    private boolean available;
    private boolean stockSufficient;
}