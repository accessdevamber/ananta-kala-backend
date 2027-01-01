package com.anantakala.backend.service;

import com.anantakala.backend.dto.payment.WebhookEventResponse;
import com.anantakala.backend.entity.WebhookEvent;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.enums.WebhookEventStatus;
import com.anantakala.backend.repository.WebhookEventRepository;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock
    private WebhookEventRepository webhookEventRepository;

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private WebhookService webhookService;

    @Test
    void processVerifiedWebhook_shouldIgnoreDuplicateEvent()
            throws Exception {

        // Arrange
        String eventId = "event_test123";
        String providerOrderId = "order_test123";
        String providerPaymentId = "pay_test123";

        String requestBody = """
                {
                    "event": "payment.captured",
                    "payload": {
                        "payment": {
                            "entity": {
                                "id": "pay_test123",
                                "order_id": "order_test123"
                            }
                        }
                    }
                }
                """;

        byte[] rawBody =
                requestBody.getBytes(StandardCharsets.UTF_8);

        JSONObject payload = new JSONObject(requestBody);

        String payloadHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(rawBody)
        );

        WebhookEvent existingEvent = new WebhookEvent();

        existingEvent.setPayloadHash(payloadHash);
        existingEvent.setStatus(WebhookEventStatus.PROCESSED);

        when(webhookEventRepository.insertIfAbsent(
                any(UUID.class),
                eq(PaymentProvider.RAZORPAY.name()),
                eq(eventId),
                eq("payment.captured"),
                eq(providerOrderId),
                eq(providerPaymentId),
                eq(payloadHash)
        )).thenReturn(0);

        when(webhookEventRepository.findByProviderAndProviderEventId(
                PaymentProvider.RAZORPAY,
                eventId
        )).thenReturn(Optional.of(existingEvent));

        // Act
        WebhookEventResponse result = webhookService.processVerifiedWebhook(
                        eventId,
                        rawBody,
                        payload
                );

        // Assert
        WebhookEventResponse expectedResponse =
                new WebhookEventResponse(
                        "payment.captured",
                        eventId,
                        true,
                        WebhookEventStatus.PROCESSED,
                        true
                );

        assertEquals(expectedResponse, result);

        // Verify
        verifyNoInteractions(paymentService);

        verify(webhookEventRepository, never())
                .saveAndFlush(any(WebhookEvent.class));
    }

    @Test
    void processVerifiedWebhook_shouldRejectDuplicateWithDifferentPayload()
            throws Exception {

        // Arrange
        String eventId = "event_test123";

        String requestBody = """
            {
                "event": "payment.captured",
                "payload": {
                    "payment": {
                        "entity": {
                            "id": "pay_changed123",
                            "order_id": "order_test123"
                        }
                    }
                }
            }
            """;

        byte[] rawBody = requestBody.getBytes(StandardCharsets.UTF_8);

        JSONObject payload = new JSONObject(requestBody);

        // Simulate the original webhook body
        String originalBody = requestBody.replace(
                "pay_changed123",
                "pay_original123"
        );

        String originalHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(originalBody.getBytes(StandardCharsets.UTF_8))
        );

        WebhookEvent existingEvent = new WebhookEvent();

        existingEvent.setPayloadHash(originalHash);
        existingEvent.setStatus(WebhookEventStatus.PROCESSED);

        when(webhookEventRepository.insertIfAbsent(
                any(UUID.class),
                eq(PaymentProvider.RAZORPAY.name()),
                eq(eventId),
                eq("payment.captured"),
                eq("order_test123"),
                eq("pay_changed123"),
                anyString()
        )).thenReturn(0);

        when(webhookEventRepository.findByProviderAndProviderEventId(
                PaymentProvider.RAZORPAY,
                eventId
        )).thenReturn(Optional.of(existingEvent));

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> webhookService.processVerifiedWebhook(
                        eventId,
                        rawBody,
                        payload
                )
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Webhook event payload mismatch", exception.getReason());

        // Verify
        verifyNoInteractions(paymentService);

        verify(webhookEventRepository, never())
                .saveAndFlush(any(WebhookEvent.class));
    }

    @Test
    void processVerifiedWebhook_shouldProcessCapturedPayment()
            throws Exception {

        // Arrange
        String eventId = "event_new123";
        String providerOrderId = "order_test123";
        String providerPaymentId = "pay_test123";

        String requestBody = """
            {
                "event": "payment.captured",
                "payload": {
                    "payment": {
                        "entity": {
                            "id": "pay_test123",
                            "order_id": "order_test123"
                        }
                    }
                }
            }
            """;

        byte[] rawBody =
                requestBody.getBytes(StandardCharsets.UTF_8);

        JSONObject payload = new JSONObject(requestBody);

        String payloadHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(rawBody)
        );

        WebhookEvent webhookEvent = new WebhookEvent();

        webhookEvent.setStatus(WebhookEventStatus.RECEIVED);
        webhookEvent.setPayloadHash(payloadHash);

        when(webhookEventRepository.insertIfAbsent(
                any(UUID.class),
                eq(PaymentProvider.RAZORPAY.name()),
                eq(eventId),
                eq("payment.captured"),
                eq(providerOrderId),
                eq(providerPaymentId),
                eq(payloadHash)
        )).thenReturn(1);

        when(webhookEventRepository.findById(any(UUID.class)))
                .thenAnswer(invocation -> {

                    UUID generatedId = invocation.getArgument(0);

                    webhookEvent.setId(generatedId);

                    return Optional.of(webhookEvent);
                });

        // Act
        WebhookEventResponse result =
                webhookService.processVerifiedWebhook(
                        eventId,
                        rawBody,
                        payload
                );

        // Assert
        WebhookEventResponse expectedResponse =
                new WebhookEventResponse(
                        "payment.captured",
                        eventId,
                        true,
                        WebhookEventStatus.PROCESSED,
                        false
                );

        assertEquals(expectedResponse, result);

        assertEquals(
                WebhookEventStatus.PROCESSED,
                webhookEvent.getStatus()
        );

        assertNotNull(webhookEvent.getProcessedAt());

        // Verify
        verify(webhookEventRepository).insertIfAbsent(
                webhookEvent.getId(),
                PaymentProvider.RAZORPAY.name(),
                eventId,
                "payment.captured",
                providerOrderId,
                providerPaymentId,
                payloadHash
        );

        verify(webhookEventRepository).findById(webhookEvent.getId());

        verify(paymentService).confirmPaymentFromWebhook(
                providerOrderId,
                providerPaymentId
        );

        verify(webhookEventRepository).saveAndFlush(webhookEvent);
    }

    @Test
    void processVerifiedWebhook_shouldProcessFailedPayment()
            throws Exception {

        // Arrange
        String eventId = "event_failed123";
        String providerOrderId = "order_test123";
        String providerPaymentId = "pay_failed123";

        String requestBody = """
            {
                "event": "payment.failed",
                "payload": {
                    "payment": {
                        "entity": {
                            "id": "pay_failed123",
                            "order_id": "order_test123"
                        }
                    }
                }
            }
            """;

        byte[] rawBody = requestBody.getBytes(StandardCharsets.UTF_8);

        JSONObject payload = new JSONObject(requestBody);

        String payloadHash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256")
                        .digest(rawBody)
        );

        WebhookEvent webhookEvent = new WebhookEvent();

        webhookEvent.setStatus(WebhookEventStatus.RECEIVED);
        webhookEvent.setPayloadHash(payloadHash);

        when(webhookEventRepository.insertIfAbsent(
                any(UUID.class),
                eq(PaymentProvider.RAZORPAY.name()),
                eq(eventId),
                eq("payment.failed"),
                eq(providerOrderId),
                eq(providerPaymentId),
                eq(payloadHash)
        )).thenReturn(1);

        when(webhookEventRepository.findById(any(UUID.class)))
                .thenAnswer(invocation -> {

                    UUID generatedId = invocation.getArgument(0);

                    webhookEvent.setId(generatedId);

                    return Optional.of(webhookEvent);
                });

        // Act
        WebhookEventResponse result =
                webhookService.processVerifiedWebhook(
                        eventId,
                        rawBody,
                        payload
                );

        // Assert
        assertEquals(
                new WebhookEventResponse(
                        "payment.failed",
                        eventId,
                        true,
                        WebhookEventStatus.PROCESSED,
                        false
                ),
                result
        );

        assertEquals(
                WebhookEventStatus.PROCESSED,
                webhookEvent.getStatus()
        );

        assertNotNull(webhookEvent.getProcessedAt());

        // Verify
        verify(paymentService).recordFailedPaymentFromWebhook(
                providerOrderId,
                providerPaymentId
        );

        verify(paymentService, never()).confirmPaymentFromWebhook(
                anyString(),
                anyString()
        );

        verify(webhookEventRepository).saveAndFlush(webhookEvent);
    }

}