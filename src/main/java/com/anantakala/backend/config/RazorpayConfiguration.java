package com.anantakala.backend.config;

import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RazorpayConfiguration {

    @Bean
    public RazorpayClient razorpayClient(RazorpayProperties razorpayProperties)
            throws RazorpayException {

        return new RazorpayClient(
                razorpayProperties.keyId(),
                razorpayProperties.keySecret()
        );
    }
}
