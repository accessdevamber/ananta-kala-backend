package com.anantakala.backend.entity;

import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.enums.WebhookEventStatus;
import com.anantakala.backend.util.UuidV7Generator;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "webhook_events", schema = "public")
@Getter
@Setter
@Slf4j
public class WebhookEvent {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private PaymentProvider provider;

    @Column(name = "provider_event_id", nullable = false,
            length = 150, updatable = false)
    private String providerEventId;

    @Column(name = "event_type", nullable = false,
            length = 100, updatable = false)
    private String eventType;

    @Column(name = "provider_order_id",
            length = 100, updatable = false)
    private String providerOrderId;

    @Column(name = "provider_payment_id",
            length = 100, updatable = false)
    private String providerPaymentId;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "payload_hash", nullable = false,
            length = 64, updatable = false)
    private String payloadHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private WebhookEventStatus status = WebhookEventStatus.RECEIVED;

    @Column(name = "received_at", nullable = false,
            updatable = false)
    private Instant receivedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

//    @PrePersist
//    public void prePersist() {
//
//        if (id == null) {
//            id = UuidV7Generator.generate();
//        }
//
//        if (receivedAt == null) {
//            receivedAt = Instant.now();
//        }
//        log.info("Persisting WebhookEvent with ID: {}", id);
//    }
}