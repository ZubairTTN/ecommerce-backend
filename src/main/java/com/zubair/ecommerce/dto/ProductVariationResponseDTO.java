package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class ProductVariationResponseDTO {

    private UUID id;
    private Map<String, String> metadata;
    private Long quantityAvailable;
    private BigDecimal price;
    private boolean active;
    private String primaryImageName;

    private ProductResponseDTO product;
}