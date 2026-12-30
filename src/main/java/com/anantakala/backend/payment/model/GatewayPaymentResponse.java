package com.anantakala.backend.payment.model;

import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.enums.PaymentStatus;

import java.math.BigDecimal;

public record GatewayPaymentResponse(

        String providerPaymentId,
        String providerOrderId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        PaymentMethod method,
        boolean captured,
        BigDecimal amountRefunded,
        BigDecimal fee,
        BigDecimal tax,
        String errorCode,
        String errorDescription

) {
}
