package com.anantakala.backend.security;

import com.anantakala.backend.entity.User;
import com.anantakala.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        log.debug("Loading user details for authentication");

        User user = userRepository
                .findByEmailWithRoles(email)
                .orElseThrow(() -> {
                            log.error("User not found for email : {}", email);
                            return new UsernameNotFoundException(
                                    "User not found"
                            );
                        }
                );

        CustomUserDetails userDetails = new CustomUserDetails(user);

        log.debug("User details loaded for user ID: {}", user.getId());

        return userDetails;
    }
}