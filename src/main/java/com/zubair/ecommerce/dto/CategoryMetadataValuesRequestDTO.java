package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class CategoryMetadataValuesRequestDTO {

    @NotNull(message = "Metadata field ID is required")
    private UUID metadataFieldId;

    @NotEmpty(message = "At least one value is required")
    private List<
            @NotBlank(message = "Metadata value must not be blank")
            @Size(
                    max = 255,
                    message = "Metadata value must not exceed 255 characters"
            )
                    String> values;
}