package com.zubair.ecommerce.entity;

import com.zubair.ecommerce.auditing.ApplicationAudit;
import com.zubair.ecommerce.enums.OrderStatusType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "order_product")
@Getter
@Setter
@NoArgsConstructor
public class OrderProduct extends ApplicationAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Orders order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_variation_id", nullable = false)
    private ProductVariations productVariation;

    @Column(nullable = false)
    private Long quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(
            name = "amount_collected",
            nullable = false,
            precision = 19,
            scale = 2,
            columnDefinition = "decimal(19,2) default 0"
    )
    private BigDecimal amountCollected = new BigDecimal("0.00");

    @Column(
            name = "amount_refunded",
            nullable = false,
            precision = 19,
            scale = 2,
            columnDefinition = "decimal(19,2) default 0"
    )
    private BigDecimal amountRefunded = new BigDecimal("0.00");

    @Column(
            name = "refund_reference",
            length = 128,
            unique = true
    )
    private String refundReference;

    @Column(name = "refunded_at")
    private LocalDateTime refundedAt;

    @OneToMany(mappedBy = "orderProduct")
    @OrderBy("transitionDate ASC, id ASC")
    private List<OrderStatus> statusHistory = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(
            name = "current_status",
            nullable = false,
            length = 30
    )
    private OrderStatusType currentStatus;
}