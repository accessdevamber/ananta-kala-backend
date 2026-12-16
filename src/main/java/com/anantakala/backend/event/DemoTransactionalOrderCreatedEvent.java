package com.anantakala.backend.event;

import java.math.BigDecimal;

public record DemoTransactionalOrderCreatedEvent(
        String orderNumber,
        String customerName,
        BigDecimal totalAmount
) {
}