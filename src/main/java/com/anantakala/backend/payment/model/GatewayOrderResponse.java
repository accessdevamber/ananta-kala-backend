package com.anantakala.backend.payment.model;

import com.anantakala.backend.enums.PaymentOrderStatus;
import java.math.BigDecimal;

public record GatewayOrderResponse(
        String providerOrderId,
        String receipt,
        BigDecimal amount,
        BigDecimal amountPaid,
        String currency,
        PaymentOrderStatus status
) {
}
