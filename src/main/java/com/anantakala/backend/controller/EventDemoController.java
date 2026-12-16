package com.anantakala.backend.controller;

import com.anantakala.backend.service.EventDemoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events/demo")
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class EventDemoController {

    private final EventDemoService eventDemoService;

    @PostMapping("/order-created")
    public ResponseEntity<String> publishOrderCreatedEvent() {

        log.info("Received order created event demo request");

        long startTime = System.currentTimeMillis();

        eventDemoService.publishOrderCreatedEvent();

        long endTime = System.currentTimeMillis();

        log.info("Event processing duration: {} ms", endTime - startTime);

        log.info("Returning HTTP response");

        return ResponseEntity.ok(
                "Order created event published successfully");
    }
}