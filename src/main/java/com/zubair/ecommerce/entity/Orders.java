package com.zubair.ecommerce.entity;

import com.zubair.ecommerce.auditing.ApplicationAudit;
import com.zubair.ecommerce.enums.AddressType;
import com.zubair.ecommerce.enums.PaymentMethod;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Orders extends ApplicationAudit {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_user_id", nullable = false)
    private User customerUser;

    @Column(
            name = "amount_paid",
            nullable = false,
            precision = 19,
            scale = 2
    )
    private BigDecimal amountPaid;

    @Column(
            name = "amount_refunded",
            nullable = false,
            precision = 19,
            scale = 2,
            columnDefinition = "decimal(19,2) default 0"
    )
    private BigDecimal amountRefunded = new BigDecimal("0.00");

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Column(
            name = "customer_address_city",
            nullable = false,
            length = 20
    )
    private String customerAddressCity;

    @Column(
            name = "customer_address_state",
            nullable = false,
            length = 20
    )
    private String customerAddressState;

    @Column(
            name = "customer_address_country",
            nullable = false,
            length = 20
    )
    private String customerAddressCountry;

    @Column(
            name = "customer_address_address_line",
            nullable = false,
            length = 50
    )
    private String customerAddressLine;

    @Column(
            name = "customer_address_zip_code",
            nullable = false,
            length = 20
    )
    private String customerAddressZipCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "customer_address_label", nullable = false)
    private AddressType customerAddressLabel;

    @OneToMany(mappedBy = "order")
    private List<OrderProduct> orderProducts = new ArrayList<>();

}