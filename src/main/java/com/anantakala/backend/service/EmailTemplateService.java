package com.anantakala.backend.service;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.dto.email.PaymentConfirmationEmailData;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailTemplateService {

    private final SpringTemplateEngine templateEngine;

    public String generateOrderReceivedEmail(
            String customerName,
            String orderNumber,
            String orderStatus,
            String totalAmount) {

        log.info("Generating order received email for order: {}", orderNumber);

        Context context = new Context();

        context.setVariable("customerName", customerName);
        context.setVariable("orderNumber", orderNumber);
        context.setVariable("orderStatus", orderStatus);
        context.setVariable("totalAmount", totalAmount);

        String html = templateEngine.process(
                "email/order-received",
                context
        );

        log.info("Email template generated successfully for order: {}", orderNumber);

        return html;
    }

    public String generateDetailedOrderReceivedEmail(
            OrderReceivedEmailData orderData) {

        log.info("Generating detailed order received email for order: {}", orderData.orderNumber());

        Context context = new Context();

        context.setVariable("order", orderData);

        String html = templateEngine.process(
                "email/order-received-detailed",
                context
        );

        log.info("Detailed email template generated successfully for order: {}", orderData.orderNumber());

        return html;
    }

    public String generateOwnerNewOrderEmail(
            OrderReceivedEmailData orderData) {

        log.info("Generating owner new order email for order: {}", orderData.orderNumber());

        Context context = new Context();

        context.setVariable("order", orderData);

        String html = templateEngine.process(
                "email/owner-new-order",
                context
        );

        log.info("Owner new order email template generated successfully for order: {}", orderData.orderNumber());

        return html;
    }

    public String generateCustomerPaymentConfirmedEmail(
            PaymentConfirmationEmailData emailData
    ) {

        Context context = new Context();

        context.setVariable("order", emailData.order());
        context.setVariable("payment", emailData);

        return templateEngine.process(
                "email/customer-payment-confirmed",
                context
        );
    }

    public String generateOwnerPaidOrderEmail(
            PaymentConfirmationEmailData emailData
    ) {

        Context context = new Context();

        context.setVariable("order", emailData.order());
        context.setVariable("payment", emailData);

        return templateEngine.process(
                "email/owner-paid-order",
                context
        );
    }
}