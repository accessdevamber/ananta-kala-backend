package com.anantakala.backend.event;

import java.util.UUID;

public record PaymentCapturedEvent(
        UUID orderId,
        UUID paymentId
) {
}