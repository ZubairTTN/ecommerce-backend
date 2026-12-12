package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MetadataFieldRequestDTO {

    @NotBlank(message = "Metadata field name is required")
    @Size(
            max = 40,
            message = "Metadata field name must not exceed 40 characters"
    )
    @Pattern(
            regexp = "^[A-Za-z _-]+$",
            message = "Metadata field name may contain only letters, spaces, hyphens, and underscores"
    )
    private String name;
}

/* Eg.
{
  "name": "Colour"
} */