package com.anantakala.backend.service;

import com.anantakala.backend.config.RazorpayProperties;
import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.entity.PaymentOrder;
import com.anantakala.backend.enums.OrderPaymentStatus;
import com.anantakala.backend.enums.OrderStatus;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.mapper.PaymentOrderMapper;
import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import com.anantakala.backend.repository.OrderRepository;
import com.anantakala.backend.repository.PaymentOrderRepository;
import com.anantakala.backend.security.CurrentUserProvider;
import com.anantakala.backend.util.UuidV7Generator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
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
}
