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

    @NotBlank(message = "Address line is required")
    @Size(max = 50)
    private String addressLine;

    @NotBlank(message = "City is required")
    @Size(max = 20)
    private String city;

    @NotBlank(message = "State is required")
    @Size(max = 20)
    private String state;

    @NotBlank(message = "Country is required")
    @Size(max = 20)
    private String country;

    @NotBlank(message = "Postal code is required")
    @Size(max = 20)
    private String zipCode;

    @NotNull(message = "Address label is required")
    private AddressType label;
}
