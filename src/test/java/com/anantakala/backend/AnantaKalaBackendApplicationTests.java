package com.anantakala.backend;

import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.razorpay.RazorpayClient;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Slf4j
class AnantaKalaBackendApplicationTests {

    @MockitoBean
    private PaymentGateway paymentGateway;

    @MockitoBean
    private RazorpayClient razorpayClient;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {

        String databaseName = jdbcTemplate.queryForObject(
                "SELECT current_database()",
                String.class
        );

        //log.info("current database : {}", databaseName);
        assertEquals("ananta_kala_test_db", databaseName);
    }
}