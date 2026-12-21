package com.anantakala.backend.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
@Slf4j
public class JwtConfiguration {

    @Bean
    public SecretKey jwtSecretKey(JwtProperties jwtProperties) {

        byte[] keyBytes = Base64.getDecoder()
                .decode(jwtProperties.secret());

        if (keyBytes.length < 32) {
            log.warn("JWT secret must be at least 256 bits");
            throw new IllegalStateException(
                    "JWT secret must be at least 256 bits"
            );
        }

        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {

        return NimbusJwtEncoder
                .withSecretKey(jwtSecretKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }

//    @Bean
//    public JwtDecoder jwtDecoder(
//            SecretKey jwtSecretKey,
//            JwtProperties jwtProperties) {
//
//        NimbusJwtDecoder decoder = NimbusJwtDecoder
//                .withSecretKey(jwtSecretKey)
//                .macAlgorithm(MacAlgorithm.HS256)
//                .build();
//
//        decoder.setJwtValidator(
//                JwtValidators.createDefaultWithIssuer(
//                        jwtProperties.issuer()
//                )
//        );
//
//        return decoder;
//    }

    @Bean
    public JwtDecoder jwtDecoder(
            SecretKey jwtSecretKey,
            JwtProperties jwtProperties) {

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> defaultValidator =
                JwtValidators.createDefaultWithIssuer(
                        jwtProperties.issuer()
                );

        OAuth2TokenValidator<Jwt> expirationValidator =
                new JwtClaimValidator<Instant>(
                        JwtClaimNames.EXP,
                        Objects::nonNull
                );

        OAuth2TokenValidator<Jwt> subjectValidator =
                new JwtClaimValidator<String>(
                        JwtClaimNames.SUB,
                        this::isValidUuid
                );

        decoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        defaultValidator,
                        expirationValidator,
                        subjectValidator
                )
        );

        return decoder;
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter authenticationConverter = new JwtAuthenticationConverter();

        authenticationConverter.setJwtGrantedAuthoritiesConverter(
                authoritiesConverter
        );

        return authenticationConverter;
    }

    private boolean isValidUuid(String subject) {

        if (subject == null || subject.isBlank()) {
            return false;
        }

        try {
            UUID uuid = UUID.fromString(subject);

            return uuid.toString().equalsIgnoreCase(subject);

        } catch (IllegalArgumentException ex) {
            return false;
        }
    }
}
