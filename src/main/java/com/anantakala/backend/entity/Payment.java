package com.anantakala.backend.entity;

import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.enums.PaymentStatus;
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
@Table(name = "payments", schema = "public")
@Getter
@Setter
@Slf4j
public class Payment {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "payment_order_id",
            nullable = false,
            updatable = false,
            foreignKey = @ForeignKey(
                    name = "fk_payments_payment_order"
            )
    )
    private PaymentOrder paymentOrder;

    //Unique Razorpay-generated payment ID
    @Column(name = "provider_payment_id", nullable = false,
            unique = true, length = 100, updatable = false)
    private String providerPaymentId;

    @Column(nullable = false, precision = 12,
            scale = 2, updatable = false)
    private BigDecimal amount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(nullable = false, length = 3, updatable = false)
    private String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private PaymentMethod method;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(name = "amount_refunded", nullable = false,
            precision = 12, scale = 2)
    private BigDecimal amountRefunded = BigDecimal.ZERO;

    @Column(precision = 12, scale = 2)
    private BigDecimal fee;

    @Column(precision = 12, scale = 2)
    private BigDecimal tax;

    @Column(name = "error_code", length = 100)
    private String errorCode;

    @Column(name = "error_description", columnDefinition = "TEXT")
    private String errorDescription;

    @Column(name = "captured_at")
    private Instant capturedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {

        if (id == null) {
            id = UuidV7Generator.generate();
        }

        Instant now = Instant.now();

        createdAt = now;
        updatedAt = now;

        log.info("Persisting Payment with ID: {}", id);
    }

    @PreUpdate
    public void preUpdate() {
        log.info("Inside preUpdate()");
        updatedAt = Instant.now();

        log.info("Updating Payment with ID: {}", id);
    }
}
