package com.anantakala.backend.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfiguration {

//    @Bean
//    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
//
//        http.authorizeHttpRequests(auth -> auth
//
//                // Public APIs
//                .requestMatchers(
//                        HttpMethod.GET,
//                        "/api/products",
//                        "/api/products/**"
//                ).permitAll()
//
//                // Admin-only API
//                .requestMatchers(
//                        HttpMethod.GET,
//                        "/api/orders"
//                ).hasRole("ADMIN")
//                //).hasAuthority("ADMIN")
//
//                // Customer-only API
//                .requestMatchers(
//                        HttpMethod.GET,
//                        "/api/orders/me"
//                ).hasRole("CUSTOMER")
//
//                // Both customer and admin
//                .requestMatchers(
//                        HttpMethod.GET,
//                        "/api/categories",
//                        "/api/categories/**"
//                ).hasAnyRole("CUSTOMER", "ADMIN")
//
//                // Remaining APIs
//                .anyRequest().authenticated()
//        );
//
//        http.httpBasic(Customizer.withDefaults());
//        //http.authenticationProvider(authenticationProvider);
//
//        return http.build();
//    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter
    ) throws Exception {

        // 1. Disable CSRF for local API testing
        http.csrf(AbstractHttpConfigurer::disable);
        //http.csrf(csrf -> csrf.disable());

        // 2. Stateless authentication
        http.sessionManagement(session -> session
                .sessionCreationPolicy(
                        SessionCreationPolicy.STATELESS
                )
        );

        // 3. API authorization
        http.authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                // Public user registration
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/auth/register",
                        "/api/auth/login"
                ).permitAll()

                // Public catalog browsing
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/products",
                        "/api/products/**",
                        "/api/categories",
                        "/api/categories/**",
                        "/api/product-variants",
                        "/api/product-variants/**",
                        "/api/product-images",
                        "/api/product-images/**"
                ).permitAll()

                // Security demo for authenticated users
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/security/demo/authentication"
                ).authenticated()

                // All Cart APIs
                .requestMatchers(
                        "/api/carts",
                        "/api/carts/**"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                // Admin: Fetch all orders
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/orders"
                ).hasRole("ADMIN")

                // Admin: Update order status
                .requestMatchers(
                        HttpMethod.PATCH,
                        "/api/orders/{orderId}/status"
                ).hasRole("ADMIN")

                // Customer/Admin: Create order
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/orders"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                // Customer/Admin: Own orders
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/orders/me",
                        "/api/orders/{orderId}"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                // Customer/Admin: Cancel own order
                .requestMatchers(
                        HttpMethod.POST,
                        "/api/orders/{orderId}/cancel"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                .requestMatchers(
                        "/api/user-addresses",
                        "/api/user-addresses/**"
                )
                .hasAnyRole("CUSTOMER", "ADMIN")

                .requestMatchers(
                        HttpMethod.GET,
                        "/api/demo/razorpay/connectivity"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/demo/razorpay/orders"
                ).hasRole("ADMIN")

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/payments/orders/{orderId}",
                        "/api/payments/orders/{orderId}/verify"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                .requestMatchers(
                        HttpMethod.GET,
                        "/razorpay-demo.html"
                ).permitAll()

                .requestMatchers(
                        HttpMethod.POST,
                        "/api/webhooks/razorpay"
                ).permitAll()

                // Public application health check
                .requestMatchers(
                        HttpMethod.GET,
                        "/actuator/health",
                        "/actuator/info"
                ).permitAll()

                // Deny remaining APIs for now
                .anyRequest().denyAll()
        );

        // 4. HTTP Basic Authentication
        //http.httpBasic(Customizer.withDefaults());
        http.httpBasic(AbstractHttpConfigurer::disable);

        // Enable JWT Bearer authentication
        http.oauth2ResourceServer(oauth2 -> oauth2
                .jwt(jwt -> jwt
                        .jwtAuthenticationConverter(
                                jwtAuthenticationConverter
                        )
                )
        );
        //Configuration	Responsibility
        //oauth2ResourceServer()	Enables Bearer token authentication
        //.jwt()	Configures JWT-based token authentication
        //.jwtAuthenticationConverter()	Registers our custom authority conversion logic

        return http.build();
    }

/*    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {

//        UserDetails customer = User.builder()
//                .username("customer")
//                .password("{noop}Customer@123")
//                .roles("CUSTOMER")
//                .build();
//
//        UserDetails admin = User.builder()
//                .username("admin")
//                .password("{noop}Admin@123")
//                .roles("ADMIN")
//                .build();

        UserDetails customer = User.builder()
                .username("customer")
                .password(passwordEncoder.encode("Customer@123"))
                .roles("CUSTOMER")
                .build();

        UserDetails admin = User.builder()
                .username("admin")
                .password(passwordEncoder.encode("Admin@123"))
                .roles("ADMIN")
                .build();

        return new InMemoryUserDetailsManager(
                customer,
                admin
        );
    }*/

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(
            UserDetailsService userDetailsService,
            PasswordEncoder passwordEncoder
    ) {

        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);

        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}