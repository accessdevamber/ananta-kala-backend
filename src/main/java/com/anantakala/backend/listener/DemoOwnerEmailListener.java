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
public class DemoOwnerEmailListener {

    @EventListener
    @Order(2)
    @Async("emailTaskExecutor")
    public void handleOwnerEmail(DemoOrderCreatedEvent event) {

        log.info("Owner email listener received event");

        log.info("Simulating owner email for order: {}", event.orderNumber());

        try {
            Thread.sleep(1000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Owner email processing interrupted", e);
        }

        //log.info("Simulated owner email completed");

        log.info("Simulating owner email failure");

        throw new IllegalStateException("Simulated owner email sending failure");
    }
}