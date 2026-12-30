package com.anantakala.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.razorpay")
public record RazorpayProperties(

        String keyId,
        String keySecret,
        String webhookSecret
) {

    @Override
    public String toString() {
        return "RazorpayProperties[keyId=" + keyId
                + ", keySecret=REDACTED"
                + ", webhookSecret=REDACTED]";
    }
}
