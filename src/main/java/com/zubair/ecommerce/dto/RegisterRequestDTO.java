package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/* customer-specific field */

@Getter
@Setter
public class RegisterRequestDTO extends BaseRegistrationDTO{

    @NotBlank(message = "{validation.phone.required}")
    @Pattern(
            regexp = "^[0-9]{10}$",
            message = "{validation.phone.invalid}"
    )
    private String phoneNumber;
}
