package com.anantakala.backend.repository;

import com.anantakala.backend.entity.WebhookEvent;
import com.anantakala.backend.enums.PaymentProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WebhookEventRepository extends JpaRepository<WebhookEvent, UUID> {

    Optional<WebhookEvent> findByProviderAndProviderEventId(
            PaymentProvider provider,
            String providerEventId
    );

    @Modifying
    @Query(value = """
            INSERT INTO public.webhook_events (
                id,
                provider,
                provider_event_id,
                event_type,
                provider_order_id,
                provider_payment_id,
                payload_hash,
                status
            )
            VALUES (
                :id,
                :provider,
                :providerEventId,
                :eventType,
                :providerOrderId,
                :providerPaymentId,
                :payloadHash,
                'RECEIVED'
            )
            ON CONFLICT (provider, provider_event_id)
            DO NOTHING
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("id") UUID id,
            @Param("provider") String provider,
            @Param("providerEventId") String providerEventId,
            @Param("eventType") String eventType,
            @Param("providerOrderId") String providerOrderId,
            @Param("providerPaymentId") String providerPaymentId,
            @Param("payloadHash") String payloadHash
    );
}