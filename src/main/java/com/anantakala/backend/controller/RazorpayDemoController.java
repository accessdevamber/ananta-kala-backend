package com.anantakala.backend.controller;

import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.service.RazorpayDemoService;
import com.razorpay.RazorpayException;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/demo/razorpay")
@RequiredArgsConstructor
@Profile("local-demo")
public class RazorpayDemoController {

    private final RazorpayDemoService razorpayDemoService;

    @GetMapping("/connectivity")
    public String testConnectivity() throws RazorpayException {

        razorpayDemoService.testConnectivity();

        return "Razorpay API connectivity successful";
    }

    @PostMapping("/orders")
    public GatewayOrderResponse testCreateOrder() {

        return razorpayDemoService.testCreateOrder();
    }

}
