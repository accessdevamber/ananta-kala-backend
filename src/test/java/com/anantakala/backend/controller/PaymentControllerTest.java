package com.anantakala.backend.controller;

import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.dto.payment.PaymentVerificationRequest;
import com.anantakala.backend.dto.payment.PaymentVerificationResponse;
import com.anantakala.backend.enums.*;
import com.anantakala.backend.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = PaymentController.class)
@AutoConfigureMockMvc(addFilters = false)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void initiatePayment_shouldReturn200WithPaymentOrder()
            throws Exception {

        // Arrange
        UUID orderId = UUID.randomUUID();
        UUID paymentOrderId = UUID.randomUUID();

        PaymentOrderResponse response =
                new PaymentOrderResponse(
                        paymentOrderId,
                        orderId,
                        PaymentProvider.RAZORPAY,
                        "order_test123",
                        paymentOrderId.toString(),
                        new BigDecimal("2499.00"),
                        BigDecimal.ZERO,
                        "INR",
                        PaymentOrderStatus.CREATED,
                        "rzp_test_demo",
                        Instant.now(),
                        Instant.now()
                );

        when(paymentService.initiatePayment(orderId))
                .thenReturn(response);

        // Act + Assert
        mockMvc.perform(
                        post("/api/payments/orders/{orderId}", orderId)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id")
                        .value(paymentOrderId.toString()))
                .andExpect(jsonPath("$.orderId")
                        .value(orderId.toString()))
                .andExpect(jsonPath("$.provider")
                        .value("RAZORPAY"))
                .andExpect(jsonPath("$.providerOrderId")
                        .value("order_test123"))
                .andExpect(jsonPath("$.amount").value(2499.00))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.status").value("CREATED"));

        // Verify
        verify(paymentService).initiatePayment(orderId);
        //verify(paymentService, times(1)).initiatePayment(orderId);
    }

    @Test
    void initiatePayment_shouldReturn409ForCancelledOrder()
            throws Exception {

        // Arrange
        UUID orderId = UUID.randomUUID();

        when(paymentService.initiatePayment(orderId))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only pending orders can be paid"
                ));

        // Act + Assert
        mockMvc.perform(
                        post("/api/payments/orders/{orderId}", orderId)
                )
                .andExpect(status().isConflict());

        // Verify
        verify(paymentService).initiatePayment(orderId);
    }

    @Test
    void verifyPayment_shouldReturn400ForInvalidRequest()
            throws Exception {

        // Arrange
        UUID orderId = UUID.randomUUID();

        String requestBody = """
            {
                "providerOrderId": "order_test123"
            }
            """;

        // Act + Assert
        mockMvc.perform(
                        post("/api/payments/orders/{orderId}/verify", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isBadRequest());

        // Verify
        verifyNoInteractions(paymentService);
    }

    @Test
    void verifyPayment_shouldReturn200WithCapturedPayment()
            throws Exception {

        // Arrange
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();

        String providerOrderId = "order_test123";
        String providerPaymentId = "pay_test123";
        String signature = "a".repeat(64);

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        providerOrderId,
                        providerPaymentId,
                        signature
                );

        PaymentVerificationResponse response =
                new PaymentVerificationResponse(
                        orderId,
                        providerOrderId,
                        providerPaymentId,
                        true,
                        new BigDecimal("2499.00"),
                        "INR",
                        PaymentStatus.CAPTURED,
                        PaymentMethod.NETBANKING,
                        true,
                        paymentId,
                        PaymentOrderStatus.PAID,
                        OrderPaymentStatus.PAID
                );

        when(paymentService.verifyPayment(orderId, request))
                .thenReturn(response);

        String requestBody = """
            {
                "providerOrderId": "%s",
                "providerPaymentId": "%s",
                "signature": "%s"
            }
            """.formatted(
                providerOrderId,
                providerPaymentId,
                signature
        );

        // Act + Assert
        mockMvc.perform(
                        post("/api/payments/orders/{orderId}/verify", orderId)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.providerOrderId").value(providerOrderId))
                .andExpect(jsonPath("$.providerPaymentId").value(providerPaymentId))
                .andExpect(jsonPath("$.paymentId").value(paymentId.toString()))
                .andExpect(jsonPath("$.signatureVerified").value(true))
                .andExpect(jsonPath("$.amount").value(2499.00))
                .andExpect(jsonPath("$.currency").value("INR"))
                .andExpect(jsonPath("$.paymentStatus").value("CAPTURED"))
                .andExpect(jsonPath("$.paymentMethod").value("NETBANKING"))
                .andExpect(jsonPath("$.captured").value(true))
                .andExpect(jsonPath("$.paymentOrderStatus").value("PAID"))
                .andExpect(jsonPath("$.orderPaymentStatus").value("PAID"));

        // Verify
        verify(paymentService).verifyPayment(orderId, request);
    }
    
}