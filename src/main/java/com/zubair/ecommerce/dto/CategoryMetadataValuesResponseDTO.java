package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;
import java.util.UUID;

@Getter
@AllArgsConstructor
public class CategoryMetadataValuesResponseDTO {

    private UUID metadataFieldId;
    private String metadataFieldName;
    private List<String> values;
}