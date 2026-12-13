package com.zubair.ecommerce.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
@AllArgsConstructor
public class ProductReviewResponseDTO {

    private UUID id;
    private String customerName;
    private String review;
    private Integer rating;
}
