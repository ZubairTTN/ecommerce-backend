package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class ProductRequestDTO {

    @NotBlank(message = "Product name is required")
    @Size(max = 50)
    private String name;

    @NotBlank(message = "Brand is required")
    @Size(max = 255)
    private String brand;

    @NotNull(message = "Category ID is required")
    private UUID categoryId;

    @Size(max = 100)
    private String description;

    private Boolean cancellable = false;

    private Boolean returnable = false;
}