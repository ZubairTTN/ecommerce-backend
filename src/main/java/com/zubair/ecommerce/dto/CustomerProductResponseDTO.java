package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Getter
@AllArgsConstructor
public class CustomerProductResponseDTO {

    private ProductResponseDTO product;
    private List<ProductVariationSummaryDTO> variations;
}