package com.anantakala.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfiguration {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        http.authorizeHttpRequests(auth -> auth

                // Public APIs
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/products",
                        "/api/products/**"
                ).permitAll()

                // Admin-only API
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/orders"
                ).hasRole("ADMIN")
                //).hasAuthority("ADMIN")

                // Customer-only API
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/orders/me"
                ).hasRole("CUSTOMER")

                // Both customer and admin
                .requestMatchers(
                        HttpMethod.GET,
                        "/api/categories",
                        "/api/categories/**"
                ).hasAnyRole("CUSTOMER", "ADMIN")

                // Remaining APIs
                .anyRequest().authenticated()
        );

        http.httpBasic(Customizer.withDefaults());
        //http.authenticationProvider(authenticationProvider);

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
}