package com.anantakala.backend.controller;

import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/security/demo")
@Profile("local-demo")
public class SecurityDemoController {

    @GetMapping("/authentication")
    public Map<String, Object> getAuthentication() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("username", authentication.getName());

        response.put("principalClass", authentication.getPrincipal().getClass().getSimpleName());

        response.put("authenticationClass", authentication.getClass().getSimpleName());

        response.put("authenticated", authentication.isAuthenticated());

        response.put("authorities", authentication.getAuthorities());

        response.put("credentialsErased", authentication.getCredentials() == null);

        response.put("thread", Thread.currentThread().getName());

        return response;
    }

    @GetMapping("/username")
    public String getUsername(Authentication authentication) {

        return authentication.getName();
    }

    @GetMapping("/password-encoder")
    public Map<String, Object> testPasswordEncoder() {

        PasswordEncoder encoder = new BCryptPasswordEncoder();

        String rawPassword = "DemoPassword@123";

        String hash1 = encoder.encode(rawPassword);
        String hash2 = encoder.encode(rawPassword);

        Map<String, Object> response = new LinkedHashMap<>();

        response.put("hash1", hash1);
        response.put("hash2", hash2);

        response.put("hashesEqual", hash1.equals(hash2));

        response.put("passwordMatchesHash1", encoder.matches(rawPassword, hash1));

        response.put("passwordMatchesHash2", encoder.matches(rawPassword, hash2));

        response.put("wrongPasswordMatches", encoder.matches("wrongpassword", hash1));

        return response;
    }

    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken csrfToken) {
        return csrfToken;
    }
}