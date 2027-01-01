package com.anantakala.backend.controller;

import com.anantakala.backend.dto.payment.WebhookEventResponse;
import com.anantakala.backend.enums.WebhookEventStatus;
import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.service.WebhookService;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = RazorpayWebhookController.class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("local-demo")
class RazorpayWebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentGateway paymentGateway;

    @MockitoBean
    private WebhookService webhookService;

    @Test
    void handleWebhook_shouldRejectInvalidSignature()
            throws Exception {

        // Arrange
        String eventId = "event_test123";
        String signature = "invalid-signature";

        String rawPayload = """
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

        when(paymentGateway.verifyWebhookSignature(
                rawPayload,
                signature
        )).thenReturn(false);

        // Act + Assert
        mockMvc.perform(
                        post("/api/webhooks/razorpay")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("X-Razorpay-Signature", signature)
                                .header("x-razorpay-event-id", eventId)
                                .content(rawPayload.getBytes(StandardCharsets.UTF_8))
                )
                .andExpect(status().isBadRequest());

        // Verify
        verify(paymentGateway).verifyWebhookSignature(
                rawPayload,
                signature
        );

        verifyNoInteractions(webhookService);
    }

    @Test
    void handleWebhook_shouldAcceptValidSignature()
            throws Exception {

        // Arrange
        String eventId = "event_test123";
        String signature = "valid-signature";

        String rawPayload = """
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

        byte[] rawBody = rawPayload.getBytes(StandardCharsets.UTF_8);

        when(paymentGateway.verifyWebhookSignature(
                rawPayload,
                signature
        )).thenReturn(true);

        WebhookEventResponse response =
                new WebhookEventResponse(
                        "payment.captured",
                        eventId,
                        true,
                        WebhookEventStatus.PROCESSED,
                        false
                );

        when(webhookService.processVerifiedWebhook(
                eq(eventId),
                any(byte[].class),
                any(JSONObject.class)
        )).thenReturn(response);

        // Act + Assert
        mockMvc.perform(
                        post("/api/webhooks/razorpay")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("X-Razorpay-Signature", signature)
                                .header("x-razorpay-event-id", eventId)
                                .content(rawBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signatureVerified").value(true))
                .andExpect(jsonPath("$.duplicate").value(false));

        // Capture arguments
        ArgumentCaptor<byte[]> bodyCaptor =
                ArgumentCaptor.forClass(byte[].class);

        ArgumentCaptor<JSONObject> payloadCaptor =
                ArgumentCaptor.forClass(JSONObject.class);

        verify(webhookService).processVerifiedWebhook(
                eq(eventId),
                bodyCaptor.capture(),
                payloadCaptor.capture()
        );

        // Assert raw request body
        assertArrayEquals(rawBody, bodyCaptor.getValue());

        // Assert parsed JSON
        JSONObject capturedPayload = payloadCaptor.getValue();

        assertEquals(
                "payment.captured",
                capturedPayload.getString("event")
        );

        JSONObject paymentEntity = capturedPayload
                .getJSONObject("payload")
                .getJSONObject("payment")
                .getJSONObject("entity");

        assertEquals("pay_test123", paymentEntity.getString("id"));

        assertEquals(
                "order_test123",
                paymentEntity.getString("order_id")
        );

        verify(paymentGateway).verifyWebhookSignature(
                rawPayload,
                signature
        );
    }

    @Test
    void handleWebhook_shouldRejectMissingSignatureHeader()
            throws Exception {

        // Arrange
        String rawPayload = """
            {
                "event": "payment.captured"
            }
            """;

        // Act + Assert
        mockMvc.perform(
                        post("/api/webhooks/razorpay")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("x-razorpay-event-id", "event_test123")
                                .content(rawPayload)
                )
                .andExpect(status().isBadRequest());

        // Verify
        verifyNoInteractions(paymentGateway, webhookService);
    }

    @Test
    void handleWebhook_shouldRejectMalformedJson()
            throws Exception {

        // Arrange
        String rawPayload = "{\"event\":";
        String signature = "valid-signature";
        String eventId = "event_test123";

        when(paymentGateway.verifyWebhookSignature(
                rawPayload,
                signature
        )).thenReturn(true);

        // Act + Assert
        mockMvc.perform(
                        post("/api/webhooks/razorpay")
                                .contentType(MediaType.APPLICATION_JSON)
                                .header("X-Razorpay-Signature", signature)
                                .header("x-razorpay-event-id", eventId)
                                .content(rawPayload)
                )
                .andExpect(status().isBadRequest());

        // Verify
        verify(paymentGateway).verifyWebhookSignature(
                rawPayload,
                signature
        );

        verifyNoInteractions(webhookService);
    }

}