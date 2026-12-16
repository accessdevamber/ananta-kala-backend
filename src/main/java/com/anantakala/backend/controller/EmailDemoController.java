package com.anantakala.backend.controller;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.dto.email.OrderReceivedEmailRequest;
import com.anantakala.backend.dto.email.SendEmailRequest;
import com.anantakala.backend.service.*;
import jakarta.mail.MessagingException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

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
    private final OrderEmailService orderEmailService;

    @Value("${app.email.owner-recipient}")
    private String ownerRecipient;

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

    @PostMapping("/simulate-async-failure")
    public ResponseEntity<String> simulateAsyncFailure() {

        log.info("Received async failure simulation request");

        CompletableFuture<Void> future = asyncEmailService.simulateEmailFailure();

        log.info("Future completed immediately: {}", future.isDone());

//        future.whenComplete((result, exception) -> {
//
//            log.info("Future completed: {}", future.isDone());
//
//            log.info("Future completed exceptionally: {}", future.isCompletedExceptionally());
//
//            if (exception != null) {
//
//                log.error("Async email failed. Exception type: {}", exception.getClass().getSimpleName());
//
//                log.error("Async email failure details", exception);
//
//            } else {
//
//                log.info("Async email completed successfully");
//            }
//        });

        future.whenComplete((result, exception) -> {

            log.info("Future completed: {}", future.isDone());

            log.info("Future completed exceptionally: {}", future.isCompletedExceptionally());

            if (exception != null) {

                Throwable cause = exception;

                if (exception instanceof CompletionException && exception.getCause() != null) {

                    cause = exception.getCause();
                }

                log.error("Received exception type: {}", exception.getClass().getSimpleName());

                log.error("Original exception type: {}", cause.getClass().getSimpleName());

                log.error("Original exception message: {}", cause.getMessage());

                log.error("Complete exception details", exception);

            } else {

                log.info("Async email completed successfully");
            }
        });

        log.info("Async failure simulation task submitted");

        return ResponseEntity.accepted()
                .body("Async failure simulation accepted");
    }

    @PostMapping("/simulate-void-async-failure")
    public ResponseEntity<String> simulateVoidAsyncFailure() {

        log.info("Received void async failure simulation request");

        asyncEmailService.simulateVoidEmailFailure();

        log.info("Void async failure simulation task submitted");

        return ResponseEntity.accepted()
                .body("Void async failure simulation accepted");
    }

    @PostMapping("/simulate-long-task/{taskId}")
    public ResponseEntity<String> simulateLongTask(
            @PathVariable Integer taskId) {

        log.info("Received simulated task: {}", taskId);

        try {

            CompletableFuture<Void> future = asyncEmailService.simulateLongRunningTask(taskId);

            future.whenComplete((result, exception) -> {

                if (exception != null) {

                    log.error("Simulated task {} failed", taskId, exception);
                } else {

                    log.info("Simulated task {} successful", taskId);
                }
            });

            log.info("Simulated task {} accepted", taskId);

            return ResponseEntity.accepted()
                    .body("Task " + taskId + " accepted");

        } catch (TaskRejectedException e) {

            log.warn("Simulated task {} rejected: executor unavailable", taskId);

            return ResponseEntity
                    .status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body("Task " + taskId + " rejected");
        }
    }

    @PostMapping("/simulate-exceptionally")
    public ResponseEntity<String> simulateExceptionally() {

        log.info("Received exceptionally simulation request");

        CompletableFuture<Void> originalFuture = asyncEmailService.simulateEmailFailure();

        CompletableFuture<Void> recoveredFuture =
                originalFuture.exceptionally(exception -> {

                    log.error("Exceptionally callback executed");

                    Throwable rootCause = NestedExceptionUtils.getMostSpecificCause(exception);

                    log.error("Root cause type: {}", rootCause.getClass().getSimpleName());

                    log.error("Root cause message: {}", rootCause.getMessage());

                    log.info("Recovering from async failure");

                    return null;
                });

        recoveredFuture.whenComplete((result, exception) -> {

            log.info("Original future completed: {}", originalFuture.isDone());

            log.info("Original future completed exceptionally: {}", originalFuture.isCompletedExceptionally());

            log.info("Recovered future completed: {}", recoveredFuture.isDone());

            log.info("Recovered future completed exceptionally: {}", recoveredFuture.isCompletedExceptionally());

            if (exception != null) {

                log.error("Recovered future failed", exception);

            } else {

                log.info("Recovered future completed normally");
            }
        });

        log.info("Exceptionally simulation task submitted");

        return ResponseEntity.accepted()
                .body("Exceptionally simulation accepted");
    }

    @PostMapping("/simulate-handle")
    public ResponseEntity<String> simulateHandle(
            @RequestParam boolean simulateFailure) {

        log.info("Received handle simulation request. Simulate failure: {}", simulateFailure);

        CompletableFuture<Void> originalFuture = asyncEmailService.simulateEmailProcessing(simulateFailure);

        CompletableFuture<String> handledFuture =
                originalFuture.handle((result, exception) -> {

                    log.info("Handle callback executed");

                    log.info("Original result: {}", result);

                    if (exception != null) {

                        Throwable rootCause = NestedExceptionUtils.getMostSpecificCause(exception);

                        log.error("Root cause type: {}", rootCause.getClass().getSimpleName());

                        log.error("Root cause message: {}", rootCause.getMessage());

                        log.info("Handling async failure");

                        return "FAILED";
                    }

                    log.info("Handling async success");

                    return "SUCCESS";
                });

        handledFuture.whenComplete((result, exception) -> {

            log.info("Original future completed: {}", originalFuture.isDone());

            log.info("Original future completed exceptionally: {}", originalFuture.isCompletedExceptionally());

            log.info("Handled future completed: {}", handledFuture.isDone());

            log.info("Handled future completed exceptionally: {}", handledFuture.isCompletedExceptionally());

            if (exception != null) {

                log.error("Handled future failed", exception);

            } else {

                log.info("Handled future result: {}", result);
            }
        });

        log.info("Handle simulation task submitted");

        return ResponseEntity.accepted()
                .body("Handle simulation accepted");
    }

    @PostMapping("/orders/{orderId}/send-owner")
    public ResponseEntity<String> sendOwnerEmail(
            @PathVariable UUID orderId
    ) throws MessagingException {

        log.info("Manual owner email request received for order ID: {}", orderId);

        OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(orderId);

        orderEmailService.sendOwnerNewOrderEmail(
                orderData,
                ownerRecipient
        );

        log.info("Manual owner email completed for order ID: {}", orderId);

        return ResponseEntity.ok(
                "Owner order email sent successfully"
        );
    }

}