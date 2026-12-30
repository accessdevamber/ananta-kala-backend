package com.anantakala.backend.dto.email;

import com.anantakala.backend.enums.PaymentMethod;

import java.math.BigDecimal;

public record PaymentConfirmationEmailData(

        OrderReceivedEmailData order,
        BigDecimal paymentAmount,
        String paymentCurrency,
        PaymentMethod paymentMethod,
        String providerPaymentId

) {
}