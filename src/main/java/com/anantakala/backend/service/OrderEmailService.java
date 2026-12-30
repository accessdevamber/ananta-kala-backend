package com.anantakala.backend.service;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.dto.email.PaymentConfirmationEmailData;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEmailService {

    private final EmailService emailService;
    private final EmailTemplateService emailTemplateService;

    public void sendOrderReceivedEmail(
            OrderReceivedEmailData orderData,
            String recipient) throws MessagingException {

        log.info("Order email processing started for order: {}", orderData.orderNumber());

        // Step 1: Generate HTML using Thymeleaf
        String html = emailTemplateService.generateDetailedOrderReceivedEmail(orderData);

        // Step 2: Prepare subject
        String subject = "Ananta Kala - Order Received - " + orderData.orderNumber();

        // Step 3: Send email
        emailService.sendHtmlEmail(recipient, subject, html);

        log.info("Order email processing completed for order: {}", orderData.orderNumber());
    }

    // New owner email method

    public void sendOwnerNewOrderEmail(
            OrderReceivedEmailData orderData,
            String recipient) throws MessagingException {

        log.info("Owner email processing started for order: {}", orderData.orderNumber());

        String html = emailTemplateService.generateOwnerNewOrderEmail(orderData);

        String subject = "Ananta Kala - New Order - " + orderData.orderNumber();

        emailService.sendHtmlEmail(recipient, subject, html);

        log.info("Owner email processing completed for order: {}", orderData.orderNumber());
    }

    public void sendPaymentConfirmedEmail(
            PaymentConfirmationEmailData emailData,
            String recipient
    ) throws MessagingException {

        String orderNumber = emailData.order().orderNumber();

        log.info("Customer payment email processing started. Order: {}", orderNumber);

        String html = emailTemplateService.generateCustomerPaymentConfirmedEmail(emailData);

        String subject = "Ananta Kala - Payment Successful - " + orderNumber;

        emailService.sendHtmlEmail(recipient, subject, html);

        log.info("Customer payment email processing completed. Order: {}", orderNumber);
    }

    public void sendOwnerPaidOrderEmail(
            PaymentConfirmationEmailData emailData,
            String recipient
    ) throws MessagingException {

        String orderNumber = emailData.order().orderNumber();

        log.info("Owner paid order email processing started. Order: {}", orderNumber);

        String html = emailTemplateService.generateOwnerPaidOrderEmail(emailData);

        String subject = "Ananta Kala - New Paid Order - " + orderNumber;

        emailService.sendHtmlEmail(recipient, subject, html);

        log.info("Owner paid order email processing completed. Order: {}", orderNumber);
    }
}