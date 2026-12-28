package com.anantakala.backend.controller;

import com.anantakala.backend.dto.payment.WebhookEventResponse;
import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.service.WebhookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.json.JSONException;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/webhooks")
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class RazorpayWebhookController {

    private final PaymentGateway paymentGateway;
    private final WebhookService webhookService;

    @PostMapping(
            value = "/razorpay",
            consumes = MediaType.APPLICATION_JSON_VALUE
    )
    public ResponseEntity<WebhookEventResponse> handleWebhook(

            @RequestBody byte[] rawBody,

            @RequestHeader("X-Razorpay-Signature")
            String signature,

            @RequestHeader("x-razorpay-event-id")
            String eventId

    ) {

        String rawPayload = new String(
                rawBody,
                StandardCharsets.UTF_8
        );

        // 1. Verify signature
        boolean verified = paymentGateway.verifyWebhookSignature(
                rawPayload,
                signature
        );

        if (!verified) {

            log.warn("Invalid Razorpay webhook signature");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid webhook signature"
            );
        }

        // 2. Parse JSON only after verification
        JSONObject webhookPayload;

        try {
            webhookPayload = new JSONObject(rawPayload);

        } catch (JSONException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid webhook payload"
            );
        }

        // 3. Extract event name
        String event = webhookPayload.optString("event");

        if (event.isBlank() || eventId.isBlank()) {

            log.warn("Missing webhook event information");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Missing webhook event information"
            );
        }

        log.info(
                "Razorpay webhook received. Event: {}, Event ID: {}",
                event,
                eventId
        );

        WebhookEventResponse response = webhookService.processVerifiedWebhook(
                        eventId,
                        rawBody,
                        webhookPayload
                );

        return ResponseEntity.ok(response);
    }
}