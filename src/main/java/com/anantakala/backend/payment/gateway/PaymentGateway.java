package com.anantakala.backend.payment.gateway;

import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.payment.model.GatewayOrderResponse;

import java.math.BigDecimal;

public interface PaymentGateway {

    PaymentProvider getProvider();

    GatewayOrderResponse createOrder(
            BigDecimal amount,
            String currency,
            String receipt
    );

    boolean verifyPaymentSignature(
            String providerOrderId,
            String providerPaymentId,
            String signature
    );
}
