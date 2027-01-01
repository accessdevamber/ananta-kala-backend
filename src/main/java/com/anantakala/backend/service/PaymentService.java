package com.anantakala.backend.service;

import com.anantakala.backend.config.RazorpayProperties;
import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.dto.payment.PaymentVerificationRequest;
import com.anantakala.backend.dto.payment.PaymentVerificationResponse;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.entity.Payment;
import com.anantakala.backend.entity.PaymentOrder;
import com.anantakala.backend.enums.OrderPaymentStatus;
import com.anantakala.backend.enums.OrderStatus;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentStatus;
import com.anantakala.backend.mapper.PaymentOrderMapper;
import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.payment.model.GatewayPaymentResponse;
import com.anantakala.backend.repository.OrderRepository;
import com.anantakala.backend.repository.PaymentOrderRepository;
import com.anantakala.backend.repository.PaymentRepository;
import com.anantakala.backend.security.CurrentUserProvider;
import com.anantakala.backend.util.UuidV7Generator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.anantakala.backend.event.PaymentCapturedEvent;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final PaymentGateway paymentGateway;
    private final PaymentOrderMapper paymentOrderMapper;
    private final RazorpayProperties razorpayProperties;
    private final CurrentUserProvider currentUserProvider;
    private final PaymentRepository paymentRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public PaymentOrderResponse initiatePayment(UUID orderId) {

        UUID currentUserId = currentUserProvider.getCurrentUserId()
                .orElseThrow(() ->  {
                    log.warn("Authentication is required");
                    return new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Authentication is required"
                    );
                });

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Order not found"
                    );
                });

        validateOrderOwnership(order, currentUserId);
        validatePaymentEligibility(order);

        // Reuse an existing Razorpay Order
        PaymentOrder existingPaymentOrder = paymentOrderRepository
                .findByOrder_Id(orderId)
                .orElse(null);

        if (existingPaymentOrder != null) {

            log.info("Reusing existing payment order");
            if (existingPaymentOrder.getStatus() == PaymentOrderStatus.PAID) {

                log.warn("Payment order is already paid");
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment order is already paid"
                );
            }

            log.info("Reusing existing payment order. Order ID: {}, "
                            + "Provider Order ID: {}",
                    orderId,
                    existingPaymentOrder.getProviderOrderId());

            return paymentOrderMapper.toResponse(
                    existingPaymentOrder,
                    razorpayProperties.keyId()
            );
        }

        log.info("Creating internal PaymentOrder");
        // Generate our internal PaymentOrder ID
        UUID paymentOrderId = UuidV7Generator.generate();

        String receipt = paymentOrderId.toString();

        // Create Razorpay Order
        GatewayOrderResponse gatewayResponse = paymentGateway.createOrder(
                        order.getTotalAmount(),
                        order.getCurrency(),
                        receipt
                );

        validateGatewayResponse(order, receipt, gatewayResponse);

        // Create our local PaymentOrder
        PaymentOrder paymentOrder = new PaymentOrder();

        paymentOrder.setId(paymentOrderId);
        paymentOrder.setOrder(order);
        paymentOrder.setProvider(paymentGateway.getProvider());
        paymentOrder.setProviderOrderId(gatewayResponse.providerOrderId());
        paymentOrder.setReceipt(gatewayResponse.receipt());
        paymentOrder.setAmount(gatewayResponse.amount());
        paymentOrder.setAmountPaid(gatewayResponse.amountPaid());
        paymentOrder.setCurrency(gatewayResponse.currency());
        paymentOrder.setStatus(gatewayResponse.status());

        PaymentOrder savedPaymentOrder = paymentOrderRepository.saveAndFlush(paymentOrder);

        log.info("Payment order created. Order ID: {}, "
                        + "Payment Order ID: {}, Provider Order ID: {}",
                orderId,
                savedPaymentOrder.getId(),
                savedPaymentOrder.getProviderOrderId());

        return paymentOrderMapper.toResponse(
                savedPaymentOrder,
                razorpayProperties.keyId()
        );
    }

    @Transactional
    public PaymentVerificationResponse verifyPayment(
            UUID orderId,
            PaymentVerificationRequest request
    ) {

        UUID currentUserId = currentUserProvider.getCurrentUserId()
                .orElseThrow(() -> {
                    log.warn("Authentication is required");
                    return new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Authentication is required"
                    );
                });

        // 1. Fetch our internal Order
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Order not found"
                    );
                });

        // 2. Validate ownership
        validateOrderOwnership(order, currentUserId);

        // 3. Fetch our local PaymentOrder
        PaymentOrder paymentOrder = paymentOrderRepository
                .findByOrder_Id(orderId)
                .orElseThrow(() -> {
                    log.warn("Payment order not found");
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Payment order not found"
                    );
                });

        // 4. Validate provider order ID
        if (!paymentOrder.getProviderOrderId()
                .equals(request.providerOrderId())) {

            log.warn("Provider order ID mismatch");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid provider order ID"
            );
        }

        // 5. Verify the signature
        //HMAC-SHA256(
        //    providerOrderId + "|" + providerPaymentId,
        //    keySecret
        //)
        boolean verified = paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                request.providerPaymentId(),
                request.signature()
        );

        if (!verified) {

            log.warn("Payment signature verification failed");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment signature"
            );
        }

        log.info(
                "Payment signature verified. Order ID: {}, Provider Payment ID: {}",
                orderId,
                request.providerPaymentId()
        );

//        GatewayPaymentResponse gatewayPayment;
//
//        try {
//
//            gatewayPayment = paymentGateway.fetchPayment(
//                    request.providerPaymentId()
//            );
//
//        } catch (IllegalStateException ex) {
//            log.warn("Unable to fetch payment details");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_GATEWAY,
//                    "Unable to fetch payment details",
//                    ex
//            );
//        }
//
//        validateFetchedPayment(
//                order,
//                paymentOrder,
//                request,
//                gatewayPayment
//        );
//
//
//        Payment payment = persistCapturedPayment(
//                order,
//                paymentOrder,
//                gatewayPayment
//        );

        Payment payment = confirmCapturedPayment(
                order,
                paymentOrder,
                request.providerPaymentId()
        );

//        return new PaymentVerificationResponse(
//                orderId,
//                paymentOrder.getProviderOrderId(),
//                gatewayPayment.providerPaymentId(),
//                true,
//                gatewayPayment.amount(),
//                gatewayPayment.currency(),
//                gatewayPayment.status(),
//                gatewayPayment.method(),
//                gatewayPayment.captured(),
//                payment.getId(),
//                paymentOrder.getStatus(),
//                order.getPaymentStatus()
//        );

        return new PaymentVerificationResponse(
                orderId,
                paymentOrder.getProviderOrderId(),
                payment.getProviderPaymentId(),
                true,
                payment.getAmount(),
                payment.getCurrency(),
                payment.getStatus(),
                payment.getMethod(),
                payment.getStatus() == PaymentStatus.CAPTURED,
                payment.getId(),
                paymentOrder.getStatus(),
                order.getPaymentStatus()
        );
    }

//    @Transactional
//    public void confirmPaymentFromWebhook(
//            String providerOrderId,
//            String providerPaymentId
//    ) {
//
//        // 1. Resolve internal Order ID
//        UUID orderId = paymentOrderRepository
//                .findOrderIdByProviderOrderId(providerOrderId)
//                .orElseThrow(() -> {
//                    log.warn("Payment order not found");
//                    return new ResponseStatusException(
//                            HttpStatus.NOT_FOUND,
//                            "Payment order not found"
//                    );
//                });
//
//        // 2. Acquire pessimistic write lock
//        Order order = orderRepository.findByIdForUpdate(orderId)
//                .orElseThrow(() -> {
//                    log.warn("Order not found");
//                    return new ResponseStatusException(
//                            HttpStatus.NOT_FOUND,
//                            "Order not found"
//                    );
//                });
//
//        // 3. Fetch PaymentOrder after acquiring lock
//        PaymentOrder paymentOrder = paymentOrderRepository
//                .findByOrder_Id(orderId)
//                .orElseThrow(() -> {
//                    log.warn("Payment order not found");
//                    return new ResponseStatusException(
//                            HttpStatus.NOT_FOUND,
//                            "Payment order not found"
//                    );
//                });
//
//        // 4. Validate provider order ID
//        if (!paymentOrder.getProviderOrderId()
//                .equals(providerOrderId)) {
//
//            log.warn("Provider order ID mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Provider order ID mismatch"
//            );
//        }
//
//        // 5. Reuse common payment confirmation logic
//        confirmCapturedPayment(
//                order,
//                paymentOrder,
//                providerPaymentId
//        );
//    }

    @Transactional
    public void recordFailedPaymentFromWebhook(
            String providerOrderId,
            String providerPaymentId
    ) {

        PaymentOrder paymentOrder = findLockedPaymentOrder(providerOrderId);

        Order order = paymentOrder.getOrder();

        GatewayPaymentResponse gatewayPayment;

        try {

            gatewayPayment = paymentGateway.fetchPayment(
                    providerPaymentId
            );

        } catch (IllegalStateException ex) {

            log.warn("Unable to fetch payment details", ex);
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to fetch payment details",
                    ex
            );
        }

        validatePaymentDetails(
                order,
                paymentOrder,
                providerPaymentId,
                gatewayPayment
        );

        //The webhook could be delayed.
        //
        //For example, the payment could have become CAPTURED by the time we receive an earlier failure event.
        //
        //We must not overwrite the latest payment state with an older failure.
        // Our captured-payment flow remains responsible for confirming successful payments.
        if (gatewayPayment.status() != PaymentStatus.FAILED) {

            log.info("Ignoring failure event because current payment status is {}", gatewayPayment.status());

            return;
        }

        if (gatewayPayment.captured()) {

            log.warn("Inconsistent failed payment status");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inconsistent failed payment status"
            );
        }

        persistFailedPayment(
                order,
                paymentOrder,
                gatewayPayment
        );
    }

    @Transactional
    public void confirmPaymentFromWebhook(
            String providerOrderId,
            String providerPaymentId
    ) {

        PaymentOrder paymentOrder = findLockedPaymentOrder(providerOrderId);

        confirmCapturedPayment(
                paymentOrder.getOrder(),
                paymentOrder,
                providerPaymentId
        );
    }

    private PaymentOrder findLockedPaymentOrder(
            String providerOrderId
    ) {

        UUID orderId = paymentOrderRepository
                .findOrderIdByProviderOrderId(providerOrderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment order not found"
                ));

        // Acquire pessimistic write lock on Order
        orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found"
                ));

        // Fetch PaymentOrder after acquiring lock
        PaymentOrder paymentOrder = paymentOrderRepository
                .findByOrder_Id(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Payment order not found"
                ));

        if (!paymentOrder.getProviderOrderId()
                .equals(providerOrderId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Provider order ID mismatch"
            );
        }

        return paymentOrder;
    }

    private void persistFailedPayment(
            Order order,
            PaymentOrder paymentOrder,
            GatewayPaymentResponse gatewayPayment
    ) {

        // 1. Check whether Payment already exists
        Payment existingPayment = paymentRepository
                .findByProviderPaymentId(
                        gatewayPayment.providerPaymentId()
                )
                .orElse(null);

        if (existingPayment != null) {

            if (!paymentOrder.getId().equals(
                    existingPayment.getPaymentOrder().getId())) {

                log.warn("Payment belongs to another payment order");

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment belongs to another payment order"
                );
            }

            log.info("Payment already recorded. Status: {}", existingPayment.getStatus());

            return;
        }

        // 2. Validate refund amount
        if (gatewayPayment.amountRefunded() != null
                && gatewayPayment.amountRefunded().signum() != 0) {

            log.warn("Inconsistent failed payment refund amount");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Inconsistent failed payment refund amount"
            );
        }

        // 3. Create failed Payment
        Payment payment = new Payment();

        payment.setPaymentOrder(paymentOrder);
        payment.setProviderPaymentId(gatewayPayment.providerPaymentId());
        payment.setAmount(gatewayPayment.amount());
        payment.setCurrency(gatewayPayment.currency());
        payment.setMethod(gatewayPayment.method());
        payment.setStatus(PaymentStatus.FAILED);
        payment.setAmountRefunded(BigDecimal.ZERO);
        payment.setFee(gatewayPayment.fee());
        payment.setTax(gatewayPayment.tax());
        payment.setErrorCode(gatewayPayment.errorCode());
        payment.setErrorDescription(gatewayPayment.errorDescription());

        // 4. Persist Payment
        Payment savedPayment = paymentRepository.save(payment);

        // 5. Update PaymentOrder only if applicable
        if (paymentOrder.getStatus() == PaymentOrderStatus.CREATED
                && order.getPaymentStatus() == OrderPaymentStatus.UNPAID
                && paymentOrder.getAmountPaid().signum() == 0) {

            paymentOrder.setStatus(PaymentOrderStatus.ATTEMPTED);

            paymentOrderRepository.save(paymentOrder);
        }

        // 6. Flush pending changes
        paymentRepository.flush();

        log.info(
                "Failed payment recorded. Order ID: {}, Payment ID: {}",
                order.getId(),
                savedPayment.getId()
        );
    }

    private void validateOrderOwnership(
            Order order, UUID currentUserId) {

        if (order.getUser() == null ||
                !Objects.equals(order.getUser().getId(), currentUserId)) {
            log.warn("Order not found");
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
            );
        }
    }

    private void validatePaymentEligibility(Order order) {

        if (order.getPaymentStatus() != OrderPaymentStatus.UNPAID) {

            log.warn("Order is not eligible for payment");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order is not eligible for payment"
            );
        }

        if (order.getStatus() != OrderStatus.PENDING) {

            log.warn("Only pending orders can be paid");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only pending orders can be paid"
            );
        }

        if (order.getTotalAmount() == null ||
                order.getTotalAmount().compareTo(BigDecimal.ZERO) <= 0) {

            log.warn("Invalid order amount");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order amount"
            );
        }

        if (!"INR".equals(order.getCurrency())) {

            log.warn("Unsupported payment currency");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported payment currency"
            );
        }
    }

    private void validateGatewayResponse(
            Order order,
            String receipt,
            GatewayOrderResponse response) {

        if (response.providerOrderId() == null ||
                response.providerOrderId().isBlank() ||
                !receipt.equals(response.receipt()) ||
                response.amount() == null ||
                order.getTotalAmount().compareTo(response.amount()) != 0 ||
                !order.getCurrency().equals(response.currency()) ||
                response.amountPaid() == null ||
                response.amountPaid().compareTo(BigDecimal.ZERO) != 0 ||
                response.status() != PaymentOrderStatus.CREATED) {

            log.warn("Invalid payment gateway response");
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Invalid payment gateway response"
            );
        }
    }

//    private void validateFetchedPayment(
//            Order order,
//            PaymentOrder paymentOrder,
//            PaymentVerificationRequest request,
//            GatewayPaymentResponse gatewayPayment
//    ) {
//
//        if (!request.providerPaymentId()
//                .equals(gatewayPayment.providerPaymentId())) {
//
//            log.warn("Provider payment ID mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_GATEWAY,
//                    "Provider payment ID mismatch"
//            );
//        }
//
//        if (!paymentOrder.getProviderOrderId()
//                .equals(gatewayPayment.providerOrderId())) {
//
//            log.warn("Provider order ID mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_GATEWAY,
//                    "Provider order ID mismatch"
//            );
//        }
//
//        if (paymentOrder.getAmount().compareTo(gatewayPayment.amount()) != 0
//                || order.getTotalAmount().compareTo(gatewayPayment.amount()) != 0) {
//
//            log.warn("Payment amount mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment amount mismatch"
//            );
//        }
//
//        if (!paymentOrder.getCurrency().equals(gatewayPayment.currency())
//                || !order.getCurrency().equals(gatewayPayment.currency())) {
//
//            log.warn("Payment currency mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment currency mismatch"
//            );
//        }
//
//        if (gatewayPayment.status() != PaymentStatus.CAPTURED
//                || !gatewayPayment.captured()) {
//
//            log.warn("Payment is not captured");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment is not captured"
//            );
//        }
//
//        //signum() -> -1, 0, or 1 as the value of this BigDecimal is negative, zero, or positive.
//        if (gatewayPayment.amountRefunded().signum() != 0) {
//
//            log.warn("Payment has already been refunded");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment has already been refunded"
//            );
//        }
//    }

//    private void validateFetchedPayment(
//            Order order,
//            PaymentOrder paymentOrder,
//            String providerPaymentId,
//            GatewayPaymentResponse gatewayPayment
//    ) {
//
//        if (!providerPaymentId
//                .equals(gatewayPayment.providerPaymentId())) {
//
//            log.warn("Provider payment ID mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_GATEWAY,
//                    "Provider payment ID mismatch"
//            );
//        }
//
//        if (!paymentOrder.getProviderOrderId()
//                .equals(gatewayPayment.providerOrderId())) {
//
//            log.warn("Provider order ID mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_GATEWAY,
//                    "Provider order ID mismatch"
//            );
//        }
//
//        if (paymentOrder.getAmount().compareTo(gatewayPayment.amount()) != 0
//                || order.getTotalAmount().compareTo(gatewayPayment.amount()) != 0) {
//
//            log.warn("Payment amount mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment amount mismatch"
//            );
//        }
//
//        if (!paymentOrder.getCurrency().equals(gatewayPayment.currency())
//                || !order.getCurrency().equals(gatewayPayment.currency())) {
//
//            log.warn("Payment currency mismatch");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment currency mismatch"
//            );
//        }
//
//        if (gatewayPayment.status() != PaymentStatus.CAPTURED
//                || !gatewayPayment.captured()) {
//
//            log.warn("Payment is not captured");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment is not captured"
//            );
//        }
//
//        //signum() -> -1, 0, or 1 as the value of this BigDecimal is negative, zero, or positive.
//        if (gatewayPayment.amountRefunded().signum() != 0) {
//
//            log.warn("Payment has already been refunded");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Payment has already been refunded"
//            );
//        }
//    }

    private void validateFetchedPayment(
            Order order,
            PaymentOrder paymentOrder,
            String providerPaymentId,
            GatewayPaymentResponse gatewayPayment
    ) {

        // Common validations
        validatePaymentDetails(
                order,
                paymentOrder,
                providerPaymentId,
                gatewayPayment
        );

        // Captured payment specific validations
        if (gatewayPayment.status() != PaymentStatus.CAPTURED
                || !gatewayPayment.captured()) {

            log.warn("Payment is not captured");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment is not captured"
            );
        }

        if (gatewayPayment.amountRefunded().signum() != 0) {

            log.warn("Payment has already been refunded");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment has already been refunded"
            );
        }
    }

    private void validatePaymentDetails(
            Order order,
            PaymentOrder paymentOrder,
            String providerPaymentId,
            GatewayPaymentResponse gatewayPayment
    ) {

        if (!providerPaymentId.equals(
                gatewayPayment.providerPaymentId())) {

            log.warn("Provider payment ID mismatch");
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Provider payment ID mismatch"
            );
        }

        if (!paymentOrder.getProviderOrderId().equals(
                gatewayPayment.providerOrderId())) {

            log.warn("Provider order ID mismatch");
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Provider order ID mismatch"
            );
        }

        if (gatewayPayment.amount() == null
                || paymentOrder.getAmount().compareTo(gatewayPayment.amount()) != 0
                || order.getTotalAmount().compareTo(gatewayPayment.amount()) != 0) {

            log.warn("Payment amount mismatch");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment amount mismatch"
            );
        }

        if (!paymentOrder.getCurrency().equals(gatewayPayment.currency())
                || !order.getCurrency().equals(gatewayPayment.currency())) {

            log.warn("Payment currency mismatch");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment currency mismatch"
            );
        }
    }

    private Payment confirmCapturedPayment(
            Order order,
            PaymentOrder paymentOrder,
            String providerPaymentId
    ) {

        // 1. Fetch payment directly from Razorpay
        GatewayPaymentResponse gatewayPayment;

        try {

            gatewayPayment = paymentGateway.fetchPayment(
                    providerPaymentId
            );

        } catch (IllegalStateException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to fetch payment details",
                    ex
            );
        }

        // 2. Validate fetched payment
        validateFetchedPayment(
                order,
                paymentOrder,
                providerPaymentId,
                gatewayPayment
        );

        // 3. Persist payment and update payment statuses
        return persistCapturedPayment(
                order,
                paymentOrder,
                gatewayPayment
        );
    }

    private Payment persistCapturedPayment(
            Order order,
            PaymentOrder paymentOrder,
            GatewayPaymentResponse gatewayPayment
    ) {

        // 1. Check whether the payment is already recorded
        Payment existingPayment = paymentRepository
                .findByProviderPaymentId(
                        gatewayPayment.providerPaymentId()
                )
                .orElse(null);

        if (existingPayment != null) {

            log.info("Payment already exists");
            if (!paymentOrder.getId().equals(
                    existingPayment.getPaymentOrder().getId())) {

                log.warn("Payment belongs to another payment order");
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Payment belongs to another payment order"
                );
            }

            if (existingPayment.getStatus() == PaymentStatus.CAPTURED
                    && paymentOrder.getStatus() == PaymentOrderStatus.PAID
                    && order.getPaymentStatus() == OrderPaymentStatus.PAID
                    && order.getStatus() != OrderStatus.CANCELLED) {

                log.info("Payment already recorded: {}", existingPayment.getId());

                return existingPayment;
            }

            if (existingPayment.getStatus() != PaymentStatus.FAILED) {

                log.warn("Existing payment requires reconciliation");
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Existing payment requires reconciliation"
                );
            }

            log.info("Previously failed payment is now captured: {}", existingPayment.getId());

//            log.warn("Existing payment requires reconciliation");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Existing payment requires reconciliation"
//            );
        }

        log.info("New payment detected. Validating payment eligibility.");
        // 2. Validate current Order eligibility
        validatePaymentEligibility(order);

        // 3. Prevent a second captured payment
        if (paymentOrder.getStatus() == PaymentOrderStatus.PAID
                || paymentOrder.getAmountPaid().signum() != 0
                || paymentRepository.existsByPaymentOrder_IdAndStatus(
                paymentOrder.getId(),
                PaymentStatus.CAPTURED
        )) {

            log.warn("Payment order is already paid or requires reconciliation");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Payment order is already paid or requires reconciliation"
            );
        }

        // 4. Create Payment entity
        //Payment payment = new Payment();

        // 4. Create or reuse Payment entity
        Payment payment;

        if (existingPayment != null) {
            payment = existingPayment;
        } else {
            payment = new Payment();
        }

        payment.setPaymentOrder(paymentOrder);
        payment.setProviderPaymentId(
                gatewayPayment.providerPaymentId()
        );
        payment.setAmount(gatewayPayment.amount());
        payment.setCurrency(gatewayPayment.currency());
        payment.setMethod(gatewayPayment.method());
        payment.setStatus(gatewayPayment.status());
        payment.setAmountRefunded(gatewayPayment.amountRefunded());
        payment.setFee(gatewayPayment.fee());
        payment.setTax(gatewayPayment.tax());
        payment.setErrorCode(null);
        payment.setErrorDescription(null);
        payment.setCapturedAt(Instant.now()); // NEW

        // 5. Persist Payment
        Payment savedPayment = paymentRepository.save(payment);

        // 6. Update and persist PaymentOrder
        paymentOrder.setAmountPaid(gatewayPayment.amount());
        paymentOrder.setStatus(PaymentOrderStatus.PAID);

        paymentOrderRepository.save(paymentOrder);

        // 7. Update and persist Order
        order.setPaymentStatus(OrderPaymentStatus.PAID);

        orderRepository.save(order);

        // 8. Flush all pending database changes
        paymentRepository.flush();

        // 9. Publish payment captured event
        eventPublisher.publishEvent(
                new PaymentCapturedEvent(
                        order.getId(),
                        savedPayment.getId()
                )
        );

        // TEMPORARY: Transaction rollback testing only
//        if (order.getId().toString().equals("01a2b6ed-179d-7676-8103-65b0da190ca1")) {
//
//            log.warn("Simulating payment transaction failure");
//
//            throw new IllegalStateException(
//                    "Simulated payment transaction failure"
//            );
//        }

        log.info(
                "Payment recorded. Order ID: {}, Payment ID: {}",
                order.getId(),
                savedPayment.getId()
        );

        return savedPayment;
    }
}
