package com.anantakala.backend.service;

import com.anantakala.backend.event.DemoOrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class EventDemoService {

    private final ApplicationEventPublisher eventPublisher;

    public void publishOrderCreatedEvent() {

        log.info("Preparing order created event");

        DemoOrderCreatedEvent event = new DemoOrderCreatedEvent(
                        "AK-DEMO-001",
                        "Demo Customer",
                        new BigDecimal("2998.00")
                );

        log.info("Before publishing order created event");

        eventPublisher.publishEvent(event);

        log.info("After publishing order created event");
    }
}