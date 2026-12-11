package com.anantakala.backend.controller;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.dto.email.OrderReceivedEmailRequest;
import com.anantakala.backend.dto.email.SendEmailRequest;
import com.anantakala.backend.service.AsyncEmailService;
import com.anantakala.backend.service.EmailService;
import com.anantakala.backend.service.EmailTemplateService;
import com.anantakala.backend.service.OrderEmailDataService;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/emails/demo")
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class EmailDemoController {

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;
    private final OrderEmailDataService orderEmailDataService;
    private final AsyncEmailService asyncEmailService;

    @Value("${app.email.test-recipient}")
    private String testRecipient;

    @PostMapping("/send")
    public ResponseEntity<String> sendEmail(@Valid @RequestBody SendEmailRequest request) {

        log.info("Received email request for: {}", request.to());

        emailService.sendSimpleEmail(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "Email submitted successfully"
        );
    }

    @PostMapping("/send-html")
    public ResponseEntity<String> sendHtmlEmail(@Valid @RequestBody SendEmailRequest request)
            throws MessagingException {

        log.info("Received HTML email request for: {}", request.to());

        emailService.sendHtmlEmail(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "HTML email submitted successfully"
        );
    }

    @PostMapping("/send-attachment")
    public ResponseEntity<String> sendEmailWithAttachment(@Valid @RequestBody SendEmailRequest request)
            throws MessagingException {

        log.info("Received email with attachment request for: {}", request.to());

        emailService.sendEmailWithAttachment(
                request.to(),
                request.subject(),
                request.body()
        );

        return ResponseEntity.ok(
                "Email with attachment submitted successfully"
        );
    }

    @PostMapping("/order-received")
    public ResponseEntity<String> sendOrderReceivedEmail(@Valid @RequestBody OrderReceivedEmailRequest request)
            throws MessagingException {

        log.info("Received order email request for order: {}", request.orderNumber());

        // Step 1: Generate HTML using Thymeleaf
        String html = emailTemplateService.generateOrderReceivedEmail(
                request.customerName(),
                request.orderNumber(),
                request.orderStatus(),
                request.totalAmount()
        );

        // Step 2: Prepare email subject
        String subject = "Ananta Kala - Order Received - " + request.orderNumber();

        // Step 3: Send the generated HTML email
        emailService.sendHtmlEmail(
                request.to(),
                subject,
                html
        );

        return ResponseEntity.ok(
                "Order received email submitted successfully"
        );
    }

    @PostMapping("/order-received-detailed")
    public ResponseEntity<String> sendDetailedOrderReceivedEmail(@RequestBody OrderReceivedEmailData orderData)
            throws MessagingException {

        log.info("Received detailed order email request for order: {}", orderData.orderNumber());

        // Step 1: Generate detailed HTML using Thymeleaf
        String html = emailTemplateService.generateDetailedOrderReceivedEmail(orderData);

        // Step 2: Prepare email subject
        String subject = "Ananta Kala - Order Received - " + orderData.orderNumber();

        // Step 3: Send HTML email
        emailService.sendHtmlEmail(
                orderData.customerEmail(),
                subject,
                html
        );

        return ResponseEntity.ok(
                "Detailed order received email submitted successfully"
        );
    }

    @PostMapping("/orders/{orderId}/send")
    public ResponseEntity<String> sendEmailFromOrder(@PathVariable UUID orderId)
            throws MessagingException {

        log.info("Received database order email request for order ID: {}", orderId);

        // Step 1: Retrieve actual order data from PostgreSQL
        OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(orderId);

        // Step 2: Generate HTML using Thymeleaf
        String html = emailTemplateService.generateDetailedOrderReceivedEmail(orderData);

        // Step 3: Prepare email subject
        String subject = "Ananta Kala - Order Received - " + orderData.orderNumber();

        // Step 4: Send email to controlled test recipient
        emailService.sendHtmlEmail(
                testRecipient,
                subject,
                html
        );

        log.info("Database order email submitted successfully for order: {}", orderData.orderNumber());

        return ResponseEntity.ok(
                "Database order email submitted successfully"
        );
    }

    @PostMapping("/orders/{orderId}/send-async")
    public ResponseEntity<String> sendAsyncEmailFromOrder(@PathVariable UUID orderId)
            throws MessagingException {

        log.info("Received async order email request for order ID: {}", orderId);

        // Step 1: Retrieve data synchronously from PostgreSQL
        OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(orderId);

        // Step 2: Submit asynchronous email task
        CompletableFuture<Void> future = asyncEmailService.sendOrderReceivedEmail(
                        orderData,
                        testRecipient
                );

        // Step 3: Observe asynchronous completion
        future.whenComplete((result, exception) -> {

            if (exception != null) {

                log.error("Async email failed for order: {}", orderData.orderNumber(), exception);

            } else {

                log.info("Async email successful for order: {}", orderData.orderNumber());
            }
        });

        // Step 4: Return without waiting for email delivery
        log.info("Async email task submitted for order: {}", orderData.orderNumber());

        return ResponseEntity.accepted()
                .body("Order email accepted for asynchronous processing");
    }

}