package com.zubair.ecommerce.dto;

import com.zubair.ecommerce.enums.OrderStatusType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateOrderStatusRequestDTO {

    @NotNull(message = "Current status is required")
    private OrderStatusType fromStatus;

    @NotNull(message = "Target status is required")
    private OrderStatusType toStatus;

    @Size(max = 500, message = "Notes cannot exceed 500 characters")
    private String notes;

    @Size(
            max = 128,
            message = "Refund reference cannot exceed 128 characters"
    )
    private String refundReference;
}