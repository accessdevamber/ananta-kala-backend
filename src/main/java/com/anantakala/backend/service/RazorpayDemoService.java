package com.anantakala.backend.service;

import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.util.UuidV7Generator;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Profile("local-demo")
public class RazorpayDemoService {

    private final RazorpayClient razorpayClient;
    private final PaymentGateway paymentGateway;

    public void testConnectivity() throws RazorpayException {

        JSONObject options = new JSONObject();
        options.put("count", 1);

        List<com.razorpay.Order> orders = razorpayClient.orders.fetchAll(options);

        log.info("Razorpay API connectivity successful");

        log.info("Razorpay orders returned: {}", orders.size());
    }

    public GatewayOrderResponse testCreateOrder() {

        String receipt = UuidV7Generator.generate().toString();

        GatewayOrderResponse response = paymentGateway.createOrder(
                new BigDecimal("2499.00"),
                "INR",
                receipt
        );

        log.info("Razorpay test order created: {}", response);

        return response;
    }
}
