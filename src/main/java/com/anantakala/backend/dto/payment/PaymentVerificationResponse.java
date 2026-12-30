package com.anantakala.backend.dto.payment;

import com.anantakala.backend.enums.OrderPaymentStatus;
import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentStatus;

import java.math.BigDecimal;
import java.util.UUID;

public record PaymentVerificationResponse(

        UUID orderId,
        String providerOrderId,
        String providerPaymentId,
        boolean signatureVerified,
        BigDecimal amount,
        String currency,
        PaymentStatus paymentStatus,
        PaymentMethod paymentMethod,
        boolean captured,
        UUID paymentId,
        PaymentOrderStatus paymentOrderStatus,
        OrderPaymentStatus orderPaymentStatus

) {
}