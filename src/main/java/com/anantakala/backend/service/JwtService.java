package com.anantakala.backend.service;

import com.anantakala.backend.config.JwtProperties;
import com.anantakala.backend.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public String generateToken(CustomUserDetails principal) {

        Instant now = Instant.now();

        List<String> roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(principal.getUserId().toString())
                //.subject("invalid-user-id")
                .issuer(jwtProperties.issuer())
                //.issuer("invalid-issuer")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(
                        jwtProperties.accessTokenExpirationSeconds()))
                .claim("email", principal.getUsername())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader
                .with(MacAlgorithm.HS256)
                .type("JWT")
                .build();

        JwtEncoderParameters parameters = JwtEncoderParameters.from(header, claims);
        Jwt jwt = jwtEncoder.encode(parameters);

        return jwt.getTokenValue();
    }
}
//jwt.getHeaders();
//jwt.getClaims();
//jwt.getSubject();
//jwt.getIssuedAt();
//jwt.getExpiresAt();
//jwt.getTokenValue();