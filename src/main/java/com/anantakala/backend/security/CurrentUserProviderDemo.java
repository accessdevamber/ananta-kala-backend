package com.anantakala.backend.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class CurrentUserProviderDemo implements CommandLineRunner {

    private final CurrentUserProvider currentUserProvider;

    @Override
    public void run(String... args) {

//        log.info("=====Inside CommandLineRunner=====");
//        Optional<UUID> currentUserId = currentUserProvider.getCurrentUserId();
//
//        log.info("CurrentUserProvider implementation: {}", currentUserProvider.getClass().getSimpleName());
//
//        log.info("Current User ID: {}", currentUserId);
//
//        log.info("Is Guest: {}", currentUserId.isEmpty());
//
//        log.info("Is Authenticated: {}", currentUserId.isPresent());
    }
}
