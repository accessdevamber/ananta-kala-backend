package com.anantakala.backend.listener;

import com.anantakala.backend.event.DemoTransactionalOrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@Slf4j
@Profile("local-demo")
public class DemoTransactionalOrderEventListener {

    @Order(2)
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
            //fallbackExecution = false
    )
    @Async("emailTaskExecutor")
    public void handleOrderCreatedEvent(DemoTransactionalOrderCreatedEvent event) {

        log.info("AFTER_COMMIT listener received event");

        log.info("Order number: {}", event.orderNumber());

        log.info("Customer name: {}", event.customerName());

        log.info("Total amount: {}", event.totalAmount());

        log.info("Simulating post-commit email processing");

        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Post-commit processing interrupted", e);
        }

        log.info("Post-commit email processing completed");
    }

    @Order(1)
    @TransactionalEventListener(
            phase = TransactionPhase.BEFORE_COMMIT
    )
    public void handleBeforeCommit(DemoTransactionalOrderCreatedEvent event) {

        log.info("BEFORE_COMMIT listener received event");

        log.info("BEFORE_COMMIT - Order number: {}", event.orderNumber());
    }

    @Order(3)
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_ROLLBACK
    )
    public void handleAfterRollback(DemoTransactionalOrderCreatedEvent event) {

        log.info("AFTER_ROLLBACK listener received event");

        log.info("AFTER_ROLLBACK - Order number: {}", event.orderNumber());
    }

    @Order(4)
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMPLETION
    )
    public void handleAfterCompletion(DemoTransactionalOrderCreatedEvent event) {

        log.info("AFTER_COMPLETION listener received event");

        log.info("AFTER_COMPLETION - Order number: {}", event.orderNumber());
    }
}

//Scenario	                fallbackExecution = false	fallbackExecution = true
//Transaction commits	    Executes after commit	    Executes after commit
//Transaction rolls back	Skipped	                    Skipped
//No active transaction	    Skipped	                    Executes immediately