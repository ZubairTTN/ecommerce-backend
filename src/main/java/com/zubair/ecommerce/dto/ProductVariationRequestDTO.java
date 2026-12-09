package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
public class ProductVariationRequestDTO {

    @NotNull(message = "Quantity is required")
    @Min(value = 0, message = "Quantity must not be negative")
    private Long quantityAvailable;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00", message = "Price must not be negative")
    @Digits(
            integer = 10,
            fraction = 2,
            message = "Price supports up to 10 integer digits and 2 decimal places"
    )
    private BigDecimal price;

    @NotEmpty(message = "At least one metadata field is required")
    private Map<
            @NotBlank(message = "Metadata field name must not be blank")
            @Size(max = 40)
                    String,

            @NotBlank(message = "Metadata value must not be blank")
            @Size(max = 255)
                    String
            > metadata;
}

/* Eg. {
  "quantityAvailable": 10,
  "price": 15000.00,
  "metadata": {
    "RAM": "6GB",
    "Colour": "Black"
  }
} */