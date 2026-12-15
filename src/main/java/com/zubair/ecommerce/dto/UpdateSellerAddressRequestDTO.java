package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateSellerAddressRequestDTO {

    @Size(max = 50, message = "{validation.address-line.max}")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "{validation.address-line.required}"
    )
    private String addressLine;

    @Size(max = 20, message = "{validation.address-field.max}")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "{validation.city.required}"
    )
    private String city;

    @Size(max = 20, message = "{validation.address-field.max}")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "{validation.state.required}"
    )
    private String state;

    @Size(max = 20, message = "{validation.address-field.max}")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "{validation.country.required}"
    )
    private String country;

    @Size(max = 20, message = "{validation.address-field.max}")
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "{validation.zip-code.required}"
    )
    private String zipCode;
}