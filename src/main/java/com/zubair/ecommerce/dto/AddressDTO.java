package com.zubair.ecommerce.dto;


import com.zubair.ecommerce.enums.AddressType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AddressDTO {

    @NotBlank(message = "{validation.address-line.required}")
    @Size(max = 50, message = "{validation.address-line.max}")
    private String addressLine;

    @NotBlank(message = "{validation.city.required}")
    @Size(max = 20, message = "{validation.address-field.max}")
    private String city;

    @NotBlank(message = "{validation.state.required}")
    @Size(max = 20, message = "{validation.address-field.max}")
    private String state;

    @NotBlank(message = "{validation.country.required}")
    @Size(max = 20, message = "{validation.address-field.max}")
    private String country;

    @NotBlank(message = "{validation.zip-code.required}")
    @Size(max = 20, message = "{validation.address-field.max}")
    private String zipCode;

    @NotNull(message = "{validation.address-label.required}")
    private AddressType label;
}
