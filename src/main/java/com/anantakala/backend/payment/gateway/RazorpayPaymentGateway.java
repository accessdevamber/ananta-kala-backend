package com.anantakala.backend.payment.gateway;

import com.anantakala.backend.config.RazorpayProperties;
import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.enums.PaymentStatus;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.payment.model.GatewayPaymentResponse;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Locale;

@Component
@RequiredArgsConstructor
@Slf4j
public class RazorpayPaymentGateway implements PaymentGateway {

    private final RazorpayClient razorpayClient;
    private final RazorpayProperties razorpayProperties;

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.RAZORPAY;
    }

    @Override
    public GatewayOrderResponse createOrder(
            BigDecimal amount,
            String currency,
            String receipt) {

        long amountInPaise = toPaise(amount);

        JSONObject request = new JSONObject();

        request.put("amount", amountInPaise);
        request.put("currency", currency);
        request.put("receipt", receipt);
        request.put("partial_payment", false);

        try {

            log.info("Creating Razorpay order. Receipt: {}, Amount: {}", receipt, amount);

            com.razorpay.Order razorpayOrder = razorpayClient.orders.create(request);

            GatewayOrderResponse response = new GatewayOrderResponse(
                    razorpayOrder.get("id"),
                    razorpayOrder.get("receipt"),
                    toRupees(razorpayOrder.<Number>get("amount")),
                    toRupees(razorpayOrder.<Number>get("amount_paid")),
                    razorpayOrder.get("currency"),
                    PaymentOrderStatus.valueOf(
                            razorpayOrder.<String>get("status")
                                    .toUpperCase(Locale.ROOT)
                    )
            );

            log.info("Razorpay order created. Provider Order ID: {}", response.providerOrderId());

            return response;

        } catch (RazorpayException ex) {

            log.error("Razorpay order creation failed. Receipt: {}", receipt);

            throw new IllegalStateException("Unable to create Razorpay order", ex);
        }
    }

    @Override
    public GatewayPaymentResponse fetchPayment(
            String providerPaymentId
    ) {

        try {

            log.info("Fetching Razorpay payment: {}", providerPaymentId);

            com.razorpay.Payment payment = razorpayClient.payments.fetch(providerPaymentId);

            JSONObject data = payment.toJson();

            GatewayPaymentResponse response =
                    new GatewayPaymentResponse(
                            data.getString("id"),
                            data.optString("order_id", null),
                            toRupees(data.getNumber("amount")),
                            data.getString("currency"),
                            PaymentStatus.valueOf(
                                    data.getString("status")
                                            .toUpperCase(Locale.ROOT)
                            ),
                            mapPaymentMethod(
                                    data.optString("method", null)
                            ),
                            data.getBoolean("captured"),
                            toRupees(data.getNumber("amount_refunded")),
                            getOptionalAmount(data, "fee"),
                            getOptionalAmount(data, "tax"),
                            data.optString("error_code", null),
                            data.optString("error_description", null)
                    );

            log.info(
                    "Razorpay payment fetched. Payment ID: {}, Status: {}, Amount: {}",
                    response.providerPaymentId(),
                    response.status(),
                    response.amount()
            );

            return response;

        } catch (RazorpayException | JSONException | IllegalArgumentException ex) {

            log.error("Unable to fetch Razorpay payment: {}", providerPaymentId);

            throw new IllegalStateException(
                    "Unable to fetch payment details",
                    ex
            );
        }
    }

    @Override
    public boolean verifyPaymentSignature(
            String providerOrderId,
            String providerPaymentId,
            String signature
    ) {

        JSONObject attributes = new JSONObject();

        attributes.put("razorpay_order_id", providerOrderId);
        attributes.put("razorpay_payment_id", providerPaymentId);
        attributes.put("razorpay_signature", signature);

        try {

            return Utils.verifyPaymentSignature(
                    attributes,
                    razorpayProperties.keySecret()
            );

        } catch (RazorpayException ex) {

            log.error("Unable to verify payment signature");

            throw new IllegalStateException(
                    "Payment signature verification failed",
                    ex
            );
        }
    }

    @Override
    public boolean verifyWebhookSignature(
            String rawPayload,
            String signature
    ) {

        try {
            return Utils.verifyWebhookSignature(
                    rawPayload,
                    signature,
                    razorpayProperties.webhookSecret()
            );

        } catch (RazorpayException ex) {

            log.error("Unable to verify webhook signature");
            throw new IllegalStateException(
                    "Webhook signature verification failed",
                    ex
            );
        }
    }

    private long toPaise(BigDecimal amount) {
        long paise = amount.movePointRight(2)
                .longValueExact();

        log.info("amount in paise : {}", paise);
        return paise;
    }

    private BigDecimal toRupees(Number amountInPaise) {
        BigDecimal amountInRupees = new BigDecimal(amountInPaise.toString())
                .movePointLeft(2);

        //log.info("amount in Rupees : {}", amountInRupees);
        return amountInRupees;
    }

    private PaymentMethod mapPaymentMethod(String method) {

        if (method == null) {
            return null;
        }

        try {
            return PaymentMethod.valueOf(
                    method.toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {
            return PaymentMethod.OTHER;
        }
    }

    private BigDecimal getOptionalAmount(
            JSONObject data,
            String field
    ) {

        if (data.isNull(field)) {
            return null;
        }

        return toRupees(data.getNumber(field));
    }
}
