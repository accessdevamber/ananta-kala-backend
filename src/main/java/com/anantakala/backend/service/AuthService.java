package com.anantakala.backend.service;

import java.util.Locale;
import java.nio.charset.StandardCharsets;

import com.anantakala.backend.config.JwtProperties;
import com.anantakala.backend.dto.user.LoginRequest;
import com.anantakala.backend.dto.user.LoginResponse;
import com.anantakala.backend.dto.user.RegisterRequest;
import com.anantakala.backend.dto.user.RegisterResponse;
import com.anantakala.backend.entity.Role;
import com.anantakala.backend.entity.User;
import com.anantakala.backend.enums.RoleName;
import com.anantakala.backend.mapper.AuthMapper;
import com.anantakala.backend.repository.RoleRepository;
import com.anantakala.backend.repository.UserRepository;
import com.anantakala.backend.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthMapper authMapper;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    @Transactional
    public RegisterResponse register(RegisterRequest request) {

        // 1. Normalize email
        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        // 2. Check duplicate email
        if (userRepository.existsByEmailIgnoreCase(email)) {
            log.error("Email already registered");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Email already registered"
            );
        }

        // 3. Validate BCrypt password byte limit
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            log.error("Password must not exceed 72 bytes");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 bytes"
            );
        }

        // 4. Fetch CUSTOMER role
        Role customerRole = roleRepository
                .findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new IllegalStateException(
                        "CUSTOMER role not configured"
                ));

        // 5. Prepare user
        User user = new User();
        user.setFirstName(request.firstName().strip());
        user.setLastName(request.lastName().strip());
        user.setEmail(email);
        user.setPhone(request.phone());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setActive(true);
        user.getRoles().add(customerRole);

        // 6. Persist user
        User savedUser = userRepository.saveAndFlush(user);

        log.info("User registered successfully. User ID: {}", savedUser.getId());

        // 7. Return response
        return authMapper.toRegisterResponse(savedUser);
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.email()
                .strip()
                .toLowerCase(Locale.ROOT);

        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            log.error("Password must not exceed 72 bytes");
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials"
            );
        }

        Authentication authenticationRequest = new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()
                );

        Authentication authentication;

        try {
            authentication = authenticationManager.authenticate(authenticationRequest);

        } catch (BadCredentialsException | AccountStatusException ex) {

            log.debug("Login failed: {}", ex.getClass().getSimpleName());

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials"
            );
        }

        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();

        Set<String> roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .collect(Collectors.toSet());

        // Generate JWT after successful authentication
        String accessToken = jwtService.generateToken(principal);

        log.info("User logged in successfully. User ID: {}", principal.getUserId());

        return new LoginResponse(
                principal.getUserId(),
                principal.getUsername(),
                roles,
                accessToken,
                "Bearer",
                jwtProperties.accessTokenExpirationSeconds()
        );
    }

//    public LoginResponse login(LoginRequest request) {
//
//        String email = request.email()
//                .strip()
//                .toLowerCase(Locale.ROOT);
//
//        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
//            log.error("Password must not exceed 72 bytes");
//            throw new ResponseStatusException(
//                    HttpStatus.UNAUTHORIZED,
//                    "Invalid credentials"
//            );
//        }
//
//        // 1. Create unauthenticated token
//        Authentication authenticationRequest = new UsernamePasswordAuthenticationToken(
//                        email,
//                        request.password()
//                );
//
//        // 2. Authenticate
//        Authentication authentication;
//
//        try {
//            authentication = authenticationManager.authenticate(authenticationRequest);
//
//        } catch (BadCredentialsException | AccountStatusException ex) {//The order of exceptions separated by | does not matter.
//
//            log.debug("Login failed: {}", ex.getClass().getSimpleName());
//
//            throw new ResponseStatusException(
//                    HttpStatus.UNAUTHORIZED,
//                    "Invalid credentials"
//            );
//        }
//
//        // 3. Extract authenticated principal
//        CustomUserDetails principal = (CustomUserDetails) authentication.getPrincipal();
//
//        // 4. Extract roles
//        Set<String> roles = principal.getAuthorities().stream()
//                .map(GrantedAuthority::getAuthority)
//                .filter(authority -> authority.startsWith("ROLE_"))
//                .map(authority -> authority.substring(5))
//                .collect(Collectors.toSet());
//
//        log.info("User logged in successfully. User ID: {}", principal.getUserId());
//
//        // 5. Return response
//        return new LoginResponse(
//                principal.getUserId(),
//                principal.getUsername(),
//                roles
//        );
//    }
}
