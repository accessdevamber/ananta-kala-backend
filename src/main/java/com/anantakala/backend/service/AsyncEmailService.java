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

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;

    @Async("emailTaskExecutor")
    public CompletableFuture<Void> sendOrderReceivedEmail(
            OrderReceivedEmailData orderData,
            String recipient) throws MessagingException {

        log.info("Async email processing started for order: {}", orderData.orderNumber());

        // Step 1: Generate HTML using Thymeleaf
        String html = emailTemplateService.generateDetailedOrderReceivedEmail(orderData);

        // Step 2: Prepare subject
        String subject = "Ananta Kala - Order Received - " + orderData.orderNumber();

        // Step 3: Send email
        emailService.sendHtmlEmail(recipient, subject, html);

        log.info("Async email processing completed for order: {}", orderData.orderNumber());

        return CompletableFuture.completedFuture(null);
    }
}