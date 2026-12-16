package com.anantakala.backend.service;

import com.anantakala.backend.event.DemoTransactionalOrderCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class TransactionalEventDemoService {

    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void publishWithCommit() {

        log.info("Transactional service method started");

        log.info("Actual transaction active: {}", TransactionSynchronizationManager.isActualTransactionActive());

        DemoTransactionalOrderCreatedEvent event =
                new DemoTransactionalOrderCreatedEvent(
                        "AK-TX-DEMO-001",
                        "Demo Customer",
                        new BigDecimal("2998.00")
                );

        log.info("Before publishing transactional event");

        eventPublisher.publishEvent(event);

        log.info("After publishing transactional event");

        log.info("Simulating additional transaction processing");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Transaction processing interrupted", e);
        }

        log.info("Additional transaction processing completed");

        log.info("Transactional service method ending");
    }

    @Transactional
    public void publishWithRollback() {

        log.info("Transactional rollback demo started");

        log.info("Actual transaction active: {}", TransactionSynchronizationManager.isActualTransactionActive());

        DemoTransactionalOrderCreatedEvent event =
                new DemoTransactionalOrderCreatedEvent(
                        "AK-TX-DEMO-002",
                        "Demo Customer",
                        new BigDecimal("2998.00")
                );

        log.info("Before publishing transactional event");

        eventPublisher.publishEvent(event);

        log.info("After publishing transactional event");

        log.info("Simulating additional transaction processing");

        try {
            Thread.sleep(3000);
        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException("Transaction processing interrupted", e);
        }

        log.info("Additional transaction processing completed");

        log.info("Simulating transaction failure");

        throw new IllegalStateException("Simulated order transaction failure");
    }

    public void publishWithoutTransaction() {

        log.info("Non-transactional event demo started");

        log.info("Actual transaction active: {}", TransactionSynchronizationManager.isActualTransactionActive());

        DemoTransactionalOrderCreatedEvent event =
                new DemoTransactionalOrderCreatedEvent(
                        "AK-TX-DEMO-003",
                        "Demo Customer",
                        new BigDecimal("2998.00")
                );

        log.info("Before publishing transactional event");

        eventPublisher.publishEvent(event);

        log.info("After publishing transactional event");

        log.info("Non-transactional service method ending");
    }
}