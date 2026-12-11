package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateProductRequestDTO {

    @Size(max = 50, message = "Product name cannot exceed 50 characters")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "Product name cannot be blank"
    )
    private String name;

    @Size(max = 100, message = "Description cannot exceed 100 characters")
    private String description;

    private Boolean cancellable;

    private Boolean returnable;
}