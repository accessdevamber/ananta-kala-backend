package com.anantakala.backend.dto.payment;

import com.anantakala.backend.enums.WebhookEventStatus;

public record WebhookEventResponse(

        String event,
        String eventId,
        boolean signatureVerified,
        WebhookEventStatus status,
        boolean duplicate

) {
}