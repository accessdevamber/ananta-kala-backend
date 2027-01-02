package com.anantakala.backend.payment.gateway;

import com.anantakala.backend.config.RazorpayProperties;
import com.razorpay.RazorpayClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RazorpayPaymentGatewayTest {

    @Mock
    private RazorpayClient razorpayClient;

    @Mock
    private RazorpayProperties razorpayProperties;

    @InjectMocks
    private RazorpayPaymentGateway paymentGateway;

    private static final String WEBHOOK_SECRET = "dummy-webhook-secret-for-tests";
    private static final String KEY_SECRET = "dummy-api-secret-for-tests";

    @Test
    void verifyWebhookSignature_shouldAcceptValidSignature()
            throws Exception {

        // Arrange
        String rawPayload = """
                {
                    "event": "payment.captured"
                }
                """;

        when(razorpayProperties.webhookSecret())
                .thenReturn(WEBHOOK_SECRET);

        String signature = generateSignature(
                rawPayload,
                WEBHOOK_SECRET
        );

        // Act
        boolean verified = paymentGateway.verifyWebhookSignature(
                rawPayload,
                signature
        );

        // Assert
        assertTrue(verified);

        verifyNoInteractions(razorpayClient);
    }

    @Test
    void verifyWebhookSignature_shouldRejectTamperedPayload()
            throws Exception {

        // Arrange
        String originalPayload = """
                {
                    "event": "payment.failed"
                }
                """;

        String tamperedPayload = """
                {
                    "event": "payment.captured"
                }
                """;

        when(razorpayProperties.webhookSecret())
                .thenReturn(WEBHOOK_SECRET);

        String signature = generateSignature(
                originalPayload,
                WEBHOOK_SECRET
        );

        // Act
        boolean verified = paymentGateway.verifyWebhookSignature(
                tamperedPayload,
                signature
        );

        // Assert
        assertFalse(verified);

        verifyNoInteractions(razorpayClient);
    }

    @Test
    void verifyPaymentSignature_shouldAcceptValidSignature()
            throws Exception {

        // Arrange
        String providerOrderId = "order_test123";
        String providerPaymentId = "pay_test123";

        when(razorpayProperties.keySecret())
                .thenReturn(KEY_SECRET);

        String payload = providerOrderId + "|" + providerPaymentId;

        String signature = generateSignature(payload, KEY_SECRET);

        // Act
        boolean verified = paymentGateway.verifyPaymentSignature(
                providerOrderId,
                providerPaymentId,
                signature
        );

        // Assert
        assertTrue(verified);

        verifyNoInteractions(razorpayClient);
    }

    @Test
    void verifyPaymentSignature_shouldRejectModifiedPaymentId()
            throws Exception {

        // Arrange
        String providerOrderId = "order_test123";
        String originalPaymentId = "pay_original123";
        String modifiedPaymentId = "pay_modified456";

        when(razorpayProperties.keySecret())
                .thenReturn(KEY_SECRET);

        String payload = providerOrderId + "|" + originalPaymentId;

        String signature = generateSignature(payload, KEY_SECRET);

        // Act
        boolean verified = paymentGateway.verifyPaymentSignature(
                providerOrderId,
                modifiedPaymentId,
                signature
        );

        // Assert
        assertFalse(verified);

        verifyNoInteractions(razorpayClient);
    }

    private String generateSignature(
            String payload,
            String secret
    ) throws Exception {

        Mac mac = Mac.getInstance("HmacSHA256");

        SecretKeySpec secretKey = new SecretKeySpec(
                secret.getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        mac.init(secretKey);

        byte[] hash = mac.doFinal(
                payload.getBytes(StandardCharsets.UTF_8)
        );

        return HexFormat.of().formatHex(hash);
    }
}
