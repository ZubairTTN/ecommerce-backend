package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class AdminProductResponseDTO {

    private ProductResponseDTO product;
    private boolean deleted;
    private List<ProductVariationSummaryDTO> variations;
}