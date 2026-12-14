package com.anantakala.backend.controller;

import com.anantakala.backend.service.TransactionalEventDemoService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events/demo/transactional")
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class TransactionalEventDemoController {

    private final TransactionalEventDemoService
            transactionalEventDemoService;

    @PostMapping("/commit")
    public ResponseEntity<String> publishWithCommit() {

        log.info("Received transactional event demo request");

        long startTime = System.currentTimeMillis();

        transactionalEventDemoService.publishWithCommit();

        long endTime = System.currentTimeMillis();

        log.info("Total processing duration: {} ms", endTime - startTime);

        log.info("Returning HTTP response");

        return ResponseEntity.ok(
                "Transactional event processed successfully");
    }

    @PostMapping("/rollback")
    public ResponseEntity<String> publishWithRollback() {

        log.info("Received transactional rollback demo request");

        long startTime = System.currentTimeMillis();

        transactionalEventDemoService.publishWithRollback();

        long endTime = System.currentTimeMillis();

        log.info("Total processing duration: {} ms", endTime - startTime);

        log.info("Returning HTTP response");

        return ResponseEntity.ok(
                "Transactional event processed successfully");
    }

    @PostMapping("/no-transaction")
    public ResponseEntity<String> publishWithoutTransaction() {

        log.info("Received non-transactional event demo request");

        long startTime = System.currentTimeMillis();

        transactionalEventDemoService.publishWithoutTransaction();

        long endTime = System.currentTimeMillis();

        log.info("Total processing duration: {} ms", endTime - startTime);

        log.info("Returning HTTP response");

        return ResponseEntity.ok(
                "Event published without transaction");
    }
}