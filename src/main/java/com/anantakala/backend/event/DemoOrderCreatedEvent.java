package com.anantakala.backend.event;

import java.math.BigDecimal;

public record DemoOrderCreatedEvent(
        String orderNumber,
        String customerName,
        BigDecimal totalAmount
) {
}