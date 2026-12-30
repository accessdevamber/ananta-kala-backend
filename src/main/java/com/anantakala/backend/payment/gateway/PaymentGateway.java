package com.anantakala.backend.payment.gateway;

import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.payment.model.GatewayPaymentResponse;

import java.math.BigDecimal;

public interface PaymentGateway {

    PaymentProvider getProvider();

    GatewayOrderResponse createOrder(
            BigDecimal amount,
            String currency,
            String receipt
    );

    GatewayPaymentResponse fetchPayment(
            String providerPaymentId
    );

    boolean verifyPaymentSignature(
            String providerOrderId,
            String providerPaymentId,
            String signature
    );

    boolean verifyWebhookSignature(
            String rawPayload,
            String signature
    );
}
