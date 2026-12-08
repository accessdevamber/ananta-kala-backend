//package com.anantakala.backend.security;
//
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.context.annotation.Profile;
//import org.springframework.stereotype.Component;
//
//import java.util.Optional;
//import java.util.UUID;
//
//@Component
//@Profile("registered-user-test")
//@Slf4j
//public class RegisteredTestCurrentUserProvider implements CurrentUserProvider {
//
//    private static final UUID TEST_USER_ID =
//            UUID.fromString(
//                    "01a2306f-154c-710a-945e-62e2d92aa5bc"
//            );
//
//    @Override
//    public Optional<UUID> getCurrentUserId() {
//
//        log.info("Simulating registered User: {}", TEST_USER_ID);
//
//        return Optional.of(TEST_USER_ID);
//    }
//}
