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
public class OwnerOrderEmailListener {

    private final OrderEmailDataService orderEmailDataService;

    private final OrderEmailService orderEmailService;

    @Value("${app.email.owner-recipient}")
    private String ownerRecipient;

//    @Async("emailTaskExecutor")
//    @TransactionalEventListener(
//            phase = TransactionPhase.AFTER_COMMIT
//    )
//    public void handleOrderCreatedEvent(
//            OrderCreatedEvent event
//    ) throws MessagingException {
//
//        log.info("Owner email listener received OrderCreatedEvent. Order ID: {}", event.orderId());
//
//        OrderReceivedEmailData orderData = orderEmailDataService.getOrderEmailData(
//                        event.orderId()
//                );
//
//        orderEmailService.sendOwnerNewOrderEmail(
//                orderData,
//                ownerRecipient
//        );
//
//        log.info("Owner order email processing completed. Order number: {}", orderData.orderNumber());
//    }

    @Async("emailTaskExecutor")
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handlePaymentCaptured(
            PaymentCapturedEvent event
    ) throws MessagingException {

        log.info("Owner email listener received PaymentCapturedEvent. Order ID: {}", event.orderId());

        PaymentConfirmationEmailData emailData = orderEmailDataService.getPaymentConfirmationEmailData(
                        event.orderId(),
                        event.paymentId()
                );

        orderEmailService.sendOwnerPaidOrderEmail(
                emailData,
                ownerRecipient
        );

        log.info("Owner payment email processing completed. Order number: {}", emailData.order().orderNumber());
    }

}