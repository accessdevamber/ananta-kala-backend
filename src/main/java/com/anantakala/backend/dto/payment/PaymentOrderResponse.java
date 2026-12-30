package com.anantakala.backend.dto.payment;

import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentProvider;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentOrderResponse(
        UUID id,
        UUID orderId,
        PaymentProvider provider,
        String providerOrderId,
        String receipt,
        BigDecimal amount,
        BigDecimal amountPaid,
        String currency,
        PaymentOrderStatus status,
        String keyId,
        Instant createdAt,
        Instant updatedAt
) {
}
