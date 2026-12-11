package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class CategoryFilterResponseDTO {

    private UUID categoryId;

    private List<CategoryMetadataValuesResponseDTO> metadataFields;

    private List<String> brands;

    private BigDecimal minPrice;

    private BigDecimal maxPrice;
}