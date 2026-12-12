package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class ProductResponseDTO {

    private UUID id;
    private String name;
    private String brand;
    private String description;

    private boolean active;
    private boolean cancellable;
    private boolean returnable;

    private CategoryResponseDTO category;
}