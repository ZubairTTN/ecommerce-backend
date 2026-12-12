package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class WishlistItemResponseDTO {

    private UUID productId;
    private String productName;

    private ProductVariationSummaryDTO variation;

    private boolean available;
}