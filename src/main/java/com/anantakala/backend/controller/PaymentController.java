package com.anantakala.backend.controller;

import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.dto.payment.PaymentVerificationRequest;
import com.anantakala.backend.dto.payment.PaymentVerificationResponse;
import com.anantakala.backend.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/orders/{orderId}")
    public ResponseEntity<PaymentOrderResponse> initiatePayment(
            @PathVariable UUID orderId) {

        PaymentOrderResponse response = paymentService.initiatePayment(orderId);

        return ResponseEntity.ok(response);
    }

    @PostMapping("/orders/{orderId}/verify")
    public ResponseEntity<PaymentVerificationResponse> verifyPayment(
            @PathVariable UUID orderId,
            @Valid @RequestBody PaymentVerificationRequest request
    ) {

        PaymentVerificationResponse response = paymentService.verifyPayment(orderId, request);

        return ResponseEntity.ok(response);
    }
}
