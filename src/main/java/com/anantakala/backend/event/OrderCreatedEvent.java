package com.anantakala.backend.event;

import java.util.UUID;

public record OrderCreatedEvent(
        UUID orderId
) {
}