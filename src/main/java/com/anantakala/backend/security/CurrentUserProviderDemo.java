package com.anantakala.backend.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class CurrentUserProviderDemo implements CommandLineRunner {

    private final CurrentUserProvider currentUserProvider;

    @Autowired
    Environment environment;

    @Override
    public void run(String... args) {

       /* Map<String, String> envProperties = System.getenv();

        log.info("mail test recipient : {}", envProperties.get("MAIL_TEST_RECIPIENT"));

        //log.info("--spring.profiles.include : {}", envProperties.get("spring.profiles.include"));
        // give null even with --spring.profiles.include

        log.info("active profiles using environment.getActiveProfiles(): {}",
                Arrays.toString(environment.getActiveProfiles()));

        log.info("mail test recipient using environment.getProperty() : {}",
                environment.getProperty("MAIL_TEST_RECIPIENT"));

        log.info("--spring.profiles.include using environment.getProperty() : {}",
                environment.getProperty("spring.profiles.include"));

        //log.info("mail test recipient : {}", args);

        for (String arg : args) {
            log.info("Argument: {}", arg);
        }*/


//========================================================================================
//        log.info("All option names: " + args.getOptionNames());
//        log.info("Env value: " + args.getOptionValues("env"));
//        log.info("Contains debug? " + args.containsOption("debug"));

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
