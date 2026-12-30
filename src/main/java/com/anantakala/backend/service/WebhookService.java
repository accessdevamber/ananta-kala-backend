package com.anantakala.backend.service;

import com.anantakala.backend.dto.payment.WebhookEventResponse;
import com.anantakala.backend.entity.WebhookEvent;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.enums.WebhookEventStatus;
import com.anantakala.backend.repository.WebhookEventRepository;
import com.anantakala.backend.util.UuidV7Generator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookService {

    private final WebhookEventRepository webhookEventRepository;
    private final PaymentService paymentService;

    @Transactional
    public WebhookEventResponse processVerifiedWebhook(
            String eventId,
            byte[] rawBody,
            JSONObject payload
    ) {

        String eventType = payload.getString("event");

        if (eventId.isBlank() || eventId.length() > 150
                || eventType.isBlank() || eventType.length() > 100) {

            log.warn("Invalid webhook event information");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid webhook event information"
            );
        }

        String payloadHash = calculatePayloadHash(rawBody);

        UUID webhookEventId = UuidV7Generator.generate();

        String providerOrderId = null;
        String providerPaymentId = null;

        if ("payment.captured".equals(eventType)
                || "payment.failed".equals(eventType)) {

            try {

                JSONObject paymentEntity = payload
                        .getJSONObject("payload")
                        .getJSONObject("payment")
                        .getJSONObject("entity");

                providerOrderId = paymentEntity.getString("order_id");

                providerPaymentId = paymentEntity.getString("id");

            } catch (JSONException ex) {

                log.warn("Invalid webhook payment payload");
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid webhook payment payload"
                );
            }

            if (providerOrderId.isBlank()
                    || providerOrderId.length() > 100
                    || providerPaymentId.isBlank()
                    || providerPaymentId.length() > 100) {

                log.warn("Invalid webhook payment identifiers");
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid webhook payment identifiers"
                );
            }
        }

        // 1. Attempt atomic insertion
        int inserted = webhookEventRepository.insertIfAbsent(
                webhookEventId,
                PaymentProvider.RAZORPAY.name(),
                eventId,
                eventType,
                providerOrderId,
                providerPaymentId,
                payloadHash
        );

        // 2. Handle duplicate event
        if (inserted == 0) {

            //log.info("Found duplicate webhook event : {}", eventId);
            WebhookEvent existingEvent = webhookEventRepository
                    .findByProviderAndProviderEventId(
                            PaymentProvider.RAZORPAY,
                            eventId
                    )
                    .orElseThrow(() -> new IllegalStateException(
                            "Existing webhook event not found"
                    ));

            if (!existingEvent.getPayloadHash().equals(payloadHash)) {

                log.warn("Webhook event payload mismatch");
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Webhook event payload mismatch"
                );
            }

            if (existingEvent.getStatus() == WebhookEventStatus.RECEIVED) {

                log.warn("Webhook event not yet processed");
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Webhook event not yet processed"
                );
            }

            log.info("Duplicate webhook event: {}", eventId);

            return new WebhookEventResponse(
                    eventType,
                    eventId,
                    true,
                    existingEvent.getStatus(),
                    true
            );
        }

        // 3. Fetch newly inserted event
        WebhookEvent webhookEvent = webhookEventRepository
                .findById(webhookEventId)
                .orElseThrow(() -> {
                    log.warn("Inserted webhook event not found");
                    return new IllegalStateException(
                            "Inserted webhook event not found"
                    );
                });

        switch (eventType) {

            case "payment.captured" -> {

                paymentService.confirmPaymentFromWebhook(
                        providerOrderId,
                        providerPaymentId
                );

                webhookEvent.setStatus(
                        WebhookEventStatus.PROCESSED
                );
            }

            case "payment.failed" -> {

                paymentService.recordFailedPaymentFromWebhook(
                        providerOrderId,
                        providerPaymentId
                );

                webhookEvent.setStatus(
                        WebhookEventStatus.PROCESSED
                );
            }

            case "demo.signature_test" -> {

                webhookEvent.setStatus(
                        WebhookEventStatus.IGNORED
                );
            }

            default -> throw new ResponseStatusException(
                    HttpStatus.NOT_IMPLEMENTED,
                    "Webhook event processing not implemented"
            );
        }

        webhookEvent.setProcessedAt(Instant.now());

        webhookEventRepository.saveAndFlush(webhookEvent);

        // TEMPORARY: Only accept synthetic test events
//        if (!"demo.signature_test".equals(eventType)) {
//
//            throw new ResponseStatusException(
//                    HttpStatus.NOT_IMPLEMENTED,
//                    "Webhook event processing not implemented"
//            );
//        }

        // 4. Mark test event as ignored
//        webhookEvent.setStatus(WebhookEventStatus.IGNORED);
//        webhookEvent.setProcessedAt(Instant.now());
//
//        webhookEventRepository.saveAndFlush(webhookEvent);

        log.info("Webhook event recorded: {}", eventId);

        return new WebhookEventResponse(
                eventType,
                eventId,
                true,
                webhookEvent.getStatus(),
                false
        );
    }

    private String calculatePayloadHash(byte[] rawBody) {

        try {

            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(rawBody);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {

            log.warn("Unable to calculate payload hash", ex);
            throw new IllegalStateException(
                    "Unable to calculate payload hash",
                    ex
            );
        }
    }
}

//{
//    "entity": "event",
//    "event": "payment.captured",
//    "payload": {
//        "payment": {
//            "entity": {
//                "id": "pay_UH1yAfcT0rycSl",
//                "order_id": "order_UH1ttEP1jRwPyR",
//                "amount": 249900,
//                "currency": "INR",
//                "status": "captured",
//                "method": "netbanking"
//            }
//        }
//    }
//}

//Both services use Spring's default Propagation.REQUIRED.
//
//Therefore, PaymentService.confirmPaymentFromWebhook() joins the existing transaction started by WebhookService.
//
//If payment confirmation fails, our WebhookEvent insertion also rolls back. This allows the event to be processed again on retry.