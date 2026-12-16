package com.anantakala.backend.listener;

import com.anantakala.backend.event.DemoOrderCreatedEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@Profile("local-demo")
public class DemoOrderEventListener {

    @EventListener
    @Order(1)
    public void handleOrderCreatedEvent(DemoOrderCreatedEvent event) {

        log.info("Order created event received");

        log.info("Order number: {}", event.orderNumber());

        log.info("Customer name: {}", event.customerName());

        log.info("Total amount: {}", event.totalAmount());

        log.info("Simulated event processing started");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Event processing interrupted", e);
        }

        log.info("Simulated event processing completed");
    }
}