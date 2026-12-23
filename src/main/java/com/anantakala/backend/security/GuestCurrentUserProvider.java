package com.anantakala.backend.security;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

//@Component
////@Profile("!registered-user-test")
//public class GuestCurrentUserProvider implements CurrentUserProvider {
//
//    @Override
//    public Optional<UUID> getCurrentUserId() {
//
//        return Optional.empty();
//    }
//}

//What does !registered-user-test mean?
//
//Spring will create this bean only when the registered-user-test profile is not active.