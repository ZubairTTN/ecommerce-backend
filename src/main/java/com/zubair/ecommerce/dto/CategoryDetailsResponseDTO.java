package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class CategoryDetailsResponseDTO {

    private UUID id;
    private String name;
    private List<CategoryResponseDTO> parentChain;
    private List<CategoryResponseDTO> children;

    private List<CategoryMetadataValuesResponseDTO> metadataFields;
}