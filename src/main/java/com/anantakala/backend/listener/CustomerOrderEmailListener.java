package com.anantakala.backend.listener;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.dto.email.PaymentConfirmationEmailData;
import com.anantakala.backend.event.OrderCreatedEvent;
import com.anantakala.backend.event.PaymentCapturedEvent;
import com.anantakala.backend.service.OrderEmailDataService;
import com.anantakala.backend.service.OrderEmailService;
import jakarta.mail.MessagingException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class CustomerOrderEmailListener {

    private final OrderEmailDataService orderEmailDataService;
    private final OrderEmailService orderEmailService;

    @Value("${app.email.test-recipient}")
    private String testRecipient;

//    @Async("emailTaskExecutor")
//    @TransactionalEventListener(
//            phase = TransactionPhase.AFTER_COMMIT
//    )
//    public void handleOrderCreatedEvent(
//            OrderCreatedEvent event) throws MessagingException {
//
//        log.info("Customer email listener received OrderCreatedEvent. Order ID: {}", event.orderId());
//
//        // Step 1: Fetch committed order data
//
//        OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(event.orderId());
//
//        // Step 2: Send order acknowledgment email
//
//        orderEmailService.sendOrderReceivedEmail(
//                orderData,
//                testRecipient
//        );
//
//        log.info("Customer order email processing completed. Order number: {}", orderData.orderNumber());
//    }

    @Async("emailTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentCaptured(
            PaymentCapturedEvent event) throws MessagingException {

        log.info("Customer email listener received PaymentCapturedEvent. Order ID: {}", event.orderId());

        // Step 1: Fetch committed order data

        //OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(event.orderId());

        // Step 2: Send order acknowledgment email

//        orderEmailService.sendOrderReceivedEmail(
//                orderData,
//                testRecipient
//        );

        PaymentConfirmationEmailData emailData = orderEmailDataService.getPaymentConfirmationEmailData(
                        event.orderId(),
                        event.paymentId()
                );

        orderEmailService.sendPaymentConfirmedEmail(
                emailData,
                testRecipient
        );

        log.info("Customer payment email processing completed. Order number: {}", emailData.order().orderNumber());
    }
}