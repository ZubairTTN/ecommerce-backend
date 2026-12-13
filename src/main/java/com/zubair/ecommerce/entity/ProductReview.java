package com.zubair.ecommerce.entity;


import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.UUID;

/* combination of customer and product must be unique
Customer A + Product X → allowed
Customer A + Product Y → allowed
Customer B + Product X → allowed
Customer A + Product X → duplicate, rejected */

@Entity
@Table(
        name = "product_review",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_product_review_customer_product",
                        columnNames = {"customer_id", "product_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class ProductReview {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(length = 100)
    private String review;

    @Min(0)
    @Max(5)
    private Integer rating;

    @ManyToOne
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;
}
