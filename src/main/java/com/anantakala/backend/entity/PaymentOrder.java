package com.anantakala.backend.entity;

import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.util.UuidV7Generator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_orders", schema = "public")
@Getter
@Setter
@Slf4j
public class PaymentOrder {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    //owning side of relationship
    //fetch = LAZY	Avoid loading Order unnecessarily
    //optional = false	PaymentOrder must belong to an Order
    //nullable = false	Foreign key cannot be null
    //unique = true	One PaymentOrder per Order
    //updatable = false	Cannot associate it with another Order through normal JPA updates
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "order_id",
            nullable = false,
            unique = true,
            updatable = false,
            foreignKey = @ForeignKey(
                    name = "fk_payment_orders_order"
            )
    )
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private PaymentProvider provider = PaymentProvider.RAZORPAY;

    @Column(name = "provider_order_id", nullable = false,
            unique = true, length = 100, updatable = false)
    private String providerOrderId;

    @Column(nullable = false, unique = true,
            length = 40, updatable = false)
    private String receipt;

    @Column(nullable = false, precision = 12,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @Column(name = "amount_paid", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal amountPaid = BigDecimal.ZERO;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3, updatable = false)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentOrderStatus status = PaymentOrderStatus.CREATED;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {

        if (id == null) {
            //id = UuidCreator.getTimeOrderedEpoch();
            id = UuidV7Generator.generate();
        }

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;

        log.info("Persisting PaymentOrder with ID: {}", id);
    }

    @PreUpdate
    public void preUpdate() {
        log.info("Inside preUpdate()");
        updatedAt = Instant.now();

        log.info("Updating PaymentOrder with ID: {}", id);
    }
}
