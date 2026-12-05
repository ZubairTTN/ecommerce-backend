package com.zubair.ecommerce.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateSellerProfileRequestDTO {

    @Size(max = 30)
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "First name must not be blank"
    )
    private String firstName;

    @Size(max = 30)
    private String middleName;

    @Size(max = 30)
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "Last name must not be blank"
    )
    private String lastName;

    @Size(max = 30)
    @Pattern(
            regexp = "(?s).*\\S.*",
            message = "Company name must not be blank"
    )
    private String companyName;

    @Pattern(
            regexp = "[0-9]{10}",
            message = "Company contact must contain exactly 10 digits"
    )
    private String companyContact;
}