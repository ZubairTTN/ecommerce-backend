package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
public class PartialCartOrderRequestDTO extends PlaceOrderRequestDTO {

    @NotEmpty(message = "Select at least one cart item")
    private List<
            @NotNull(message = "Product variation ID must not be null")
                    UUID
            > productVariationIds;
}