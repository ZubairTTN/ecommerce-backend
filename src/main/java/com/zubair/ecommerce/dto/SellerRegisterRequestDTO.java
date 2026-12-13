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

    @NotBlank(message = "{validation.gst.required}")
    @Pattern(
            regexp = "^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]{3}$",
            message = "{validation.gst.invalid}"
    )
    private String gst;

    @NotBlank(message = "{validation.company-name.required}")
    @Size(max = 30, message = "{validation.company-name.max}")
    private String companyName;

    @NotBlank(message = "{validation.company-contact.required}")
    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "{validation.company-contact.invalid}"
    )
    private String companyContact;

    @NotNull(message = "{validation.address.required}")
    @Valid
    private AddressDTO address;
}
