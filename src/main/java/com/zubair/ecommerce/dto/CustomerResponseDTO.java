package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class CustomerResponseDTO {

    private UUID id;
    private String fullName;
    private String email;
    private boolean active;
    private String contact;
}