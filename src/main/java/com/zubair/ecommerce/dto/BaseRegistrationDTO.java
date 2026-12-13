package com.zubair.ecommerce.dto;


import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public abstract class BaseRegistrationDTO {

    @NotBlank(message = "{validation.email.required}")
    @Email(message = "{validation.email.invalid}")
    private String email;

    @NotBlank(message = "{validation.password.required}")
    @Size(min = 8, max = 15, message = "{validation.password.length}")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9\\s])\\S+$",
            message = "{validation.password.complexity}"
    )
    private String password;

    @NotBlank(message = "{validation.confirm-password.required}")
    private String confirmPassword;

    @NotBlank(message = "{validation.first-name.required}")
    @Size(max = 30, message = "{validation.name.max}")
    private String firstName;

    @Size(max = 30, message = "{validation.name.max}")
    private String middleName;

    @NotBlank(message = "{validation.last-name.required}")
    @Size(max = 30, message = "{validation.name.max}")
    private String lastName;
}
