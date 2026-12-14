package com.anantakala.backend.service;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.concurrent.CompletableFuture;

@Service
@RequiredArgsConstructor
@Slf4j
public class AsyncEmailService {

    //private final EmailService emailService;
    //private final EmailTemplateService emailTemplateService;
    private final OrderEmailService orderEmailService;

//    @Async("emailTaskExecutor")
//    public CompletableFuture<Void> sendOrderReceivedEmail(
//            OrderReceivedEmailData orderData,
//            String recipient) throws MessagingException {
//
//        log.info("Async email processing started for order: {}", orderData.orderNumber());
//
//        // Step 1: Generate HTML using Thymeleaf
//        String html = emailTemplateService.generateDetailedOrderReceivedEmail(orderData);
//
//        // Step 2: Prepare subject
//        String subject = "Ananta Kala - Order Received - " + orderData.orderNumber();
//
//        // Step 3: Send email
//        emailService.sendHtmlEmail(recipient, subject, html);
//
//        log.info("Async email processing completed for order: {}", orderData.orderNumber());
//
//        return CompletableFuture.completedFuture(null);
//    }

    @Async("emailTaskExecutor")
    public CompletableFuture<Void> sendOrderReceivedEmail(
            OrderReceivedEmailData orderData,
            String recipient) throws MessagingException {

        log.info("Async email processing started for order: {}", orderData.orderNumber());

        orderEmailService.sendOrderReceivedEmail(orderData, recipient);

        log.info("Async email processing completed for order: {}", orderData.orderNumber());

        return CompletableFuture.completedFuture(null);
    }

    @Async("emailTaskExecutor")
    public CompletableFuture<Void> simulateEmailFailure() {

        log.info("Simulated async email processing started");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException("Async email task interrupted", e);
        }

        log.info("Simulating email processing failure");

        throw new IllegalStateException("Simulated email sending failure");
    }

    @Async("emailTaskExecutor")
    public void simulateVoidEmailFailure() {

        log.info("Simulated void async email processing started");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Void async email task interrupted", e);
        }

        log.info("Simulating void async email failure");

        throw new IllegalStateException("Simulated void email sending failure");
    }

    @Async("emailTaskExecutor")
    public CompletableFuture<Void> simulateLongRunningTask(
            Integer taskId) {

        log.info("Simulated task {} started", taskId);

        try {

            Thread.sleep(10000);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Simulated task interrupted: " + taskId, e);
        }

        log.info("Simulated task {} completed", taskId);

        return CompletableFuture.completedFuture(null);
    }

    @Async("emailTaskExecutor")
    public CompletableFuture<Void> simulateEmailProcessing(
            boolean simulateFailure) {

        log.info("Simulated email processing started");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Simulated email processing interrupted", e);
        }

        if (simulateFailure) {

            log.info("Simulating email processing failure");

            throw new IllegalStateException(
                    "Simulated email sending failure");
        }

        log.info("Simulated email processing completed successfully");

        return CompletableFuture.completedFuture(null);
    }

}