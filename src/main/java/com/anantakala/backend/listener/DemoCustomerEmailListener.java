package com.anantakala.backend.listener;

import com.anantakala.backend.event.DemoOrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@Profile("local-demo")
public class DemoCustomerEmailListener {

    @EventListener
    @Order(3)
    @Async("emailTaskExecutor")
    public void handleCustomerEmail(DemoOrderCreatedEvent event) {

        log.info("Customer email listener received event");

        log.info("Simulating customer email for order: {}", event.orderNumber());

        try {
            Thread.sleep(2000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Customer email processing interrupted", e);
        }

        log.info("Simulated customer email completed");
    }
}