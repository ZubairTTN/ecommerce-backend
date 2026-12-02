package com.zubair.ecommerce.dto;


import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SellerRegisterRequestDTO extends BaseRegistrationDTO{

    @NotBlank(message = "GST number is required")
    @Pattern(
            regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]{3}$",
            message = "GST number has an invalid format"
    )
    private String gst;

    @NotBlank(message = "Company name is required")
    @Size(max = 30)
    private String companyName;

    @NotBlank(message = "Company contact is required")
    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "Company contact must contain exactly 10 digits"
    )
    private String companyContact;

    @NotNull(message = "Address is required")
    @Valid
    private AddressDTO address;
}
