package com.anantakala.backend.service;

import com.anantakala.backend.config.RazorpayProperties;
import com.anantakala.backend.dto.payment.PaymentVerificationRequest;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.entity.User;
import com.anantakala.backend.enums.OrderPaymentStatus;
import com.anantakala.backend.enums.OrderStatus;
import com.anantakala.backend.mapper.PaymentOrderMapper;
import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.anantakala.backend.repository.OrderRepository;
import com.anantakala.backend.repository.PaymentOrderRepository;
import com.anantakala.backend.repository.PaymentRepository;
import com.anantakala.backend.security.CurrentUserProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import com.anantakala.backend.dto.payment.PaymentOrderResponse;
import com.anantakala.backend.entity.PaymentOrder;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.payment.model.GatewayOrderResponse;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.anantakala.backend.dto.payment.PaymentVerificationResponse;
import com.anantakala.backend.entity.Payment;
import com.anantakala.backend.enums.PaymentStatus;
import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.event.PaymentCapturedEvent;
import com.anantakala.backend.payment.model.GatewayPaymentResponse;

import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentOrderRepository paymentOrderRepository;

    @Mock
    private PaymentGateway paymentGateway;

    @Mock
    private PaymentOrderMapper paymentOrderMapper;

    @Mock
    private RazorpayProperties razorpayProperties;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private PaymentService paymentService;

    private UUID userId;
    private UUID orderId;
    private Order order;

    @BeforeEach
    void setUp() {

        userId = UUID.randomUUID();
        orderId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);

        order = new Order();
        order.setId(orderId);
        order.setUser(user);
        order.setStatus(OrderStatus.PENDING);
        order.setPaymentStatus(OrderPaymentStatus.UNPAID);
        order.setTotalAmount(new BigDecimal("2499.00"));
        order.setCurrency("INR");
    }

    @Test
    void initiatePayment_shouldRejectCancelledOrder() {

        // Arrange
        order.setStatus(OrderStatus.CANCELLED);
        mockAuthenticatedOrder();

        //ignoring returned value as :
        //public interface Executable {
        //    void execute() throws Throwable;
        //}
        Executable executable = () -> {
            paymentService.initiatePayment(orderId);
        };

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                //() -> paymentService.initiatePayment(orderId)
                executable
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Only pending orders can be paid", exception.getReason());

        // Verify
        verify(orderRepository).findByIdForUpdate(orderId);

        verifyNoInteractions(
                paymentOrderRepository,
                paymentGateway,
                paymentRepository,
                eventPublisher
        );
    }

    @Test
    void initiatePayment_shouldRejectUnauthenticatedUser() {

        when(currentUserProvider.getCurrentUserId())
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.initiatePayment(orderId)
        );

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        assertEquals("Authentication is required", exception.getReason());

        verifyNoInteractions(
                orderRepository,
                paymentOrderRepository,
                paymentGateway
        );
    }

    @Test
    void initiatePayment_shouldRejectOrderBelongingToAnotherUser() {

        // Change the order owner
        User anotherUser = new User();
        anotherUser.setId(UUID.randomUUID());

        order.setUser(anotherUser);

        mockAuthenticatedOrder();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.initiatePayment(orderId)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("Order not found", exception.getReason());

        verify(orderRepository).findByIdForUpdate(orderId);

        verifyNoInteractions(
                paymentOrderRepository,
                paymentGateway
        );
    }

    @Test
    void initiatePayment_shouldRejectAlreadyPaidOrder() {

        // Arrange
        order.setPaymentStatus(OrderPaymentStatus.PAID);
        mockAuthenticatedOrder();

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.initiatePayment(orderId)
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());

        assertEquals(
                "Order is not eligible for payment",
                exception.getReason()
        );

        // Verify
        verifyNoInteractions(
                paymentOrderRepository,
                paymentGateway,
                paymentRepository,
                eventPublisher
        );
    }

    @Test
    void initiatePayment_shouldCreateNewPaymentOrder() {

        // Arrange
        mockAuthenticatedOrder();

        BigDecimal amount = new BigDecimal("2499.00");
        String providerOrderId = "order_test123";
        String keyId = "rzp_test_demo";

        when(paymentOrderRepository.findByOrder_Id(orderId))
                .thenReturn(Optional.empty());

        when(paymentGateway.getProvider())
                .thenReturn(PaymentProvider.RAZORPAY);

        when(paymentGateway.createOrder(
                eq(amount),
                eq("INR"),
                anyString()
        )).thenAnswer(invocation -> {

            String receipt = invocation.getArgument(2);

            return new GatewayOrderResponse(
                    providerOrderId,
                    receipt,
                    amount,
                    BigDecimal.ZERO,
                    "INR",
                    PaymentOrderStatus.CREATED
            );
        });

        when(paymentOrderRepository.saveAndFlush(
                any(PaymentOrder.class)
        )).thenAnswer(invocation -> invocation.getArgument(0));

        when(razorpayProperties.keyId())
                .thenReturn(keyId);

        PaymentOrderResponse expectedResponse =
                mock(PaymentOrderResponse.class);

        when(paymentOrderMapper.toResponse(
                any(PaymentOrder.class),
                eq(keyId)
        )).thenReturn(expectedResponse);

        // Act
        PaymentOrderResponse result =
                paymentService.initiatePayment(orderId);

        // Capture the PaymentOrder passed to the repository
        ArgumentCaptor<PaymentOrder> captor =
                ArgumentCaptor.forClass(PaymentOrder.class);

        verify(paymentOrderRepository)
                .saveAndFlush(captor.capture());

        PaymentOrder savedPaymentOrder = captor.getValue();

        // Assert
        assertSame(expectedResponse, result);

        assertNotNull(savedPaymentOrder.getId());
        assertEquals(orderId, savedPaymentOrder.getOrder().getId());

        assertEquals(
                savedPaymentOrder.getId().toString(),
                savedPaymentOrder.getReceipt()
        );

        assertEquals(providerOrderId, savedPaymentOrder.getProviderOrderId());
        assertEquals(PaymentProvider.RAZORPAY, savedPaymentOrder.getProvider());
        assertEquals(amount, savedPaymentOrder.getAmount());
        assertEquals(BigDecimal.ZERO, savedPaymentOrder.getAmountPaid());
        assertEquals("INR", savedPaymentOrder.getCurrency());
        assertEquals(PaymentOrderStatus.CREATED, savedPaymentOrder.getStatus());

        // Verify
        verify(paymentGateway).createOrder(
                amount,
                "INR",
                savedPaymentOrder.getReceipt()
        );

        verify(paymentOrderMapper).toResponse(savedPaymentOrder, keyId);

        assertEquals(OrderPaymentStatus.UNPAID, order.getPaymentStatus());

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void initiatePayment_shouldReuseExistingPaymentOrder() {

        // Arrange
        mockAuthenticatedOrder();

        String keyId = "rzp_test_demo";

        PaymentOrder existingPaymentOrder = new PaymentOrder();

        existingPaymentOrder.setId(UUID.randomUUID());
        existingPaymentOrder.setOrder(order);
        existingPaymentOrder.setProvider(PaymentProvider.RAZORPAY);
        existingPaymentOrder.setProviderOrderId("order_existing123");
        existingPaymentOrder.setReceipt(
                existingPaymentOrder.getId().toString()
        );
        existingPaymentOrder.setAmount(order.getTotalAmount());
        existingPaymentOrder.setAmountPaid(BigDecimal.ZERO);
        existingPaymentOrder.setCurrency("INR");
        existingPaymentOrder.setStatus(PaymentOrderStatus.ATTEMPTED);

        when(paymentOrderRepository.findByOrder_Id(orderId))
                .thenReturn(Optional.of(existingPaymentOrder));

        when(razorpayProperties.keyId())
                .thenReturn(keyId);

        PaymentOrderResponse expectedResponse =
                mock(PaymentOrderResponse.class);

        when(paymentOrderMapper.toResponse(existingPaymentOrder, keyId))
                .thenReturn(expectedResponse);

        // Act
        PaymentOrderResponse result =
                paymentService.initiatePayment(orderId);

        // Assert
        assertSame(expectedResponse, result);

        // Verify
        verify(paymentOrderRepository).findByOrder_Id(orderId);

        verify(paymentOrderMapper)
                .toResponse(existingPaymentOrder, keyId);

        verify(paymentOrderRepository, never())
                .saveAndFlush(any(PaymentOrder.class));

        verifyNoInteractions(
                paymentGateway,
                paymentRepository,
                eventPublisher
        );
    }

    @Test
    void initiatePayment_shouldRejectGatewayAmountMismatch() {

        // Arrange
        mockAuthenticatedOrder();

        when(paymentOrderRepository.findByOrder_Id(orderId))
                .thenReturn(Optional.empty());

        when(paymentGateway.createOrder(
                eq(order.getTotalAmount()),
                eq("INR"),
                anyString()
        )).thenAnswer(invocation -> {

            String receipt = invocation.getArgument(2);

            return new GatewayOrderResponse(
                    "order_invalid123",
                    receipt,
                    new BigDecimal("1999.00"),
                    BigDecimal.ZERO,
                    "INR",
                    PaymentOrderStatus.CREATED
            );
        });

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.initiatePayment(orderId)
        );

        // Assert
        assertEquals(
                HttpStatus.BAD_GATEWAY,
                exception.getStatusCode()
        );

        assertEquals(
                "Invalid payment gateway response",
                exception.getReason()
        );

        // Verify
        verify(paymentGateway).createOrder(
                eq(order.getTotalAmount()),
                eq("INR"),
                anyString()
        );

        verify(paymentOrderRepository, never())
                .saveAndFlush(any(PaymentOrder.class));

        verifyNoInteractions(
                paymentOrderMapper,
                paymentRepository,
                eventPublisher
        );
    }

    @Test
    void verifyPayment_shouldRejectInvalidSignature() {

        // Arrange
        mockAuthenticatedOrder();

        PaymentOrder paymentOrder = mockExistingPaymentOrder();

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        paymentOrder.getProviderOrderId(),
                        "pay_test123",
                        "invalid-signature"
                );

        when(paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                request.providerPaymentId(),
                request.signature()
        )).thenReturn(false);

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(orderId, request)
        );

        // Assert
        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        assertEquals(
                "Invalid payment signature",
                exception.getReason()
        );

        assertEquals(
                OrderPaymentStatus.UNPAID,
                order.getPaymentStatus()
        );

        assertEquals(
                PaymentOrderStatus.CREATED,
                paymentOrder.getStatus()
        );

        // Verify
        verify(paymentGateway).verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                request.providerPaymentId(),
                request.signature()
        );

        verify(paymentGateway, never()).fetchPayment(anyString());

        verifyNoInteractions(
                paymentRepository,
                eventPublisher
        );
    }

    @Test
    void verifyPayment_shouldPersistCapturedPaymentAndPublishEvent() {

        // Arrange
        mockAuthenticatedOrder();

        PaymentOrder paymentOrder = mockExistingPaymentOrder();

        String providerPaymentId = "pay_test123";

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        paymentOrder.getProviderOrderId(),
                        providerPaymentId,
                        "valid-signature"
                );

        when(paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                providerPaymentId,
                request.signature()
        )).thenReturn(true);

        GatewayPaymentResponse gatewayResponse =
                new GatewayPaymentResponse(
                        providerPaymentId,
                        paymentOrder.getProviderOrderId(),
                        order.getTotalAmount(),
                        "INR",
                        PaymentStatus.CAPTURED,
                        PaymentMethod.NETBANKING,
                        true,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        when(paymentGateway.fetchPayment(providerPaymentId))
                .thenReturn(gatewayResponse);

        when(paymentRepository.findByProviderPaymentId(providerPaymentId))
                .thenReturn(Optional.empty());

        when(paymentRepository.existsByPaymentOrder_IdAndStatus(
                paymentOrder.getId(),
                PaymentStatus.CAPTURED
        )).thenReturn(false);

        when(paymentRepository.save(any(Payment.class)))
                .thenAnswer(invocation -> {

                    Payment payment = invocation.getArgument(0);

                    if (payment.getId() == null) {
                        payment.setId(UUID.randomUUID());
                    }

                    return payment;
                });

        // Act
        PaymentVerificationResponse result =
                paymentService.verifyPayment(orderId, request);

        // Capture Payment
        ArgumentCaptor<Payment> paymentCaptor =
                ArgumentCaptor.forClass(Payment.class);

        verify(paymentRepository).save(paymentCaptor.capture());

        Payment savedPayment = paymentCaptor.getValue();

        // Assert Payment
        assertNotNull(savedPayment.getId());
        assertEquals(providerPaymentId, savedPayment.getProviderPaymentId());
        assertEquals(PaymentStatus.CAPTURED, savedPayment.getStatus());
        assertEquals(PaymentMethod.NETBANKING, savedPayment.getMethod());
        assertEquals(order.getTotalAmount(), savedPayment.getAmount());
        assertSame(paymentOrder, savedPayment.getPaymentOrder());

        // Assert PaymentOrder
        assertEquals(PaymentOrderStatus.PAID, paymentOrder.getStatus());
        assertEquals(order.getTotalAmount(), paymentOrder.getAmountPaid());

        // Assert Order
        assertEquals(OrderPaymentStatus.PAID, order.getPaymentStatus());
        assertEquals(OrderStatus.PENDING, order.getStatus());

        // Assert API response
        assertTrue(result.signatureVerified());
        assertTrue(result.captured());
        assertEquals(savedPayment.getId(), result.paymentId());
        assertEquals(PaymentStatus.CAPTURED, result.paymentStatus());
        assertEquals(PaymentOrderStatus.PAID, result.paymentOrderStatus());
        assertEquals(OrderPaymentStatus.PAID, result.orderPaymentStatus());

        // Verify explicit persistence
        verify(paymentOrderRepository).save(paymentOrder);
        verify(orderRepository).save(order);
        verify(paymentRepository).flush();

        // Capture published event
        ArgumentCaptor<PaymentCapturedEvent> eventCaptor =
                ArgumentCaptor.forClass(PaymentCapturedEvent.class);

        verify(eventPublisher).publishEvent(eventCaptor.capture());

        PaymentCapturedEvent event = eventCaptor.getValue();

        assertEquals(orderId, event.orderId());
        assertEquals(savedPayment.getId(), event.paymentId());
    }

    @Test
    void verifyPayment_shouldReturnExistingCapturedPayment() {

        // Arrange
        mockAuthenticatedOrder();

        PaymentOrder paymentOrder = mockExistingPaymentOrder();

        String providerPaymentId = "pay_existing123";

        // Simulate an already paid order
        order.setPaymentStatus(OrderPaymentStatus.PAID);

        paymentOrder.setStatus(PaymentOrderStatus.PAID);
        paymentOrder.setAmountPaid(order.getTotalAmount());

        Payment existingPayment = new Payment();

        existingPayment.setId(UUID.randomUUID());
        existingPayment.setPaymentOrder(paymentOrder);
        existingPayment.setProviderPaymentId(providerPaymentId);
        existingPayment.setAmount(order.getTotalAmount());
        existingPayment.setCurrency("INR");
        existingPayment.setStatus(PaymentStatus.CAPTURED);
        existingPayment.setMethod(PaymentMethod.NETBANKING);

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        paymentOrder.getProviderOrderId(),
                        providerPaymentId,
                        "valid-signature"
                );

        when(paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                providerPaymentId,
                request.signature()
        )).thenReturn(true);

        GatewayPaymentResponse gatewayResponse =
                new GatewayPaymentResponse(
                        providerPaymentId,
                        paymentOrder.getProviderOrderId(),
                        order.getTotalAmount(),
                        "INR",
                        PaymentStatus.CAPTURED,
                        PaymentMethod.NETBANKING,
                        true,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        when(paymentGateway.fetchPayment(providerPaymentId))
                .thenReturn(gatewayResponse);

        when(paymentRepository.findByProviderPaymentId(providerPaymentId))
                .thenReturn(Optional.of(existingPayment));

        // Act
        PaymentVerificationResponse result =
                paymentService.verifyPayment(orderId, request);

        // Assert
        assertTrue(result.signatureVerified());
        assertTrue(result.captured());

        assertEquals(existingPayment.getId(), result.paymentId());
        assertEquals(providerPaymentId, result.providerPaymentId());
        assertEquals(PaymentStatus.CAPTURED, result.paymentStatus());
        assertEquals(PaymentOrderStatus.PAID, result.paymentOrderStatus());
        assertEquals(OrderPaymentStatus.PAID, result.orderPaymentStatus());

        // Verify
        verify(paymentRepository)
                .findByProviderPaymentId(providerPaymentId);

        verify(paymentRepository, never())
                .save(any(Payment.class));

        verify(paymentOrderRepository, never())
                .save(any(PaymentOrder.class));

        verify(orderRepository, never())
                .save(any(Order.class));

        verify(paymentRepository, never()).flush();

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void verifyPayment_shouldRejectNonCapturedPayment() {

        // Arrange
        mockAuthenticatedOrder();

        PaymentOrder paymentOrder = mockExistingPaymentOrder();

        String providerPaymentId = "pay_authorized123";

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        paymentOrder.getProviderOrderId(),
                        providerPaymentId,
                        "valid-signature"
                );

        when(paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                providerPaymentId,
                request.signature()
        )).thenReturn(true);

        GatewayPaymentResponse gatewayResponse =
                new GatewayPaymentResponse(
                        providerPaymentId,
                        paymentOrder.getProviderOrderId(),
                        order.getTotalAmount(),
                        "INR",
                        PaymentStatus.AUTHORIZED,
                        PaymentMethod.NETBANKING,
                        false,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        when(paymentGateway.fetchPayment(providerPaymentId))
                .thenReturn(gatewayResponse);

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(orderId, request)
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Payment is not captured", exception.getReason());

        assertEquals(OrderPaymentStatus.UNPAID, order.getPaymentStatus());
        assertEquals(PaymentOrderStatus.CREATED, paymentOrder.getStatus());
        assertEquals(BigDecimal.ZERO, paymentOrder.getAmountPaid());

        // Verify
        verify(paymentGateway).fetchPayment(providerPaymentId);

        verify(paymentOrderRepository, never())
                .save(any(PaymentOrder.class));

        verify(orderRepository, never())
                .save(any(Order.class));

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    @Test
    void verifyPayment_shouldRejectPaymentAmountMismatch() {

        // Arrange
        mockAuthenticatedOrder();

        PaymentOrder paymentOrder = mockExistingPaymentOrder();

        String providerPaymentId = "pay_mismatch123";

        PaymentVerificationRequest request =
                new PaymentVerificationRequest(
                        paymentOrder.getProviderOrderId(),
                        providerPaymentId,
                        "valid-signature"
                );

        when(paymentGateway.verifyPaymentSignature(
                paymentOrder.getProviderOrderId(),
                providerPaymentId,
                request.signature()
        )).thenReturn(true);

        GatewayPaymentResponse gatewayResponse =
                new GatewayPaymentResponse(
                        providerPaymentId,
                        paymentOrder.getProviderOrderId(),
                        new BigDecimal("1999.00"),
                        "INR",
                        PaymentStatus.CAPTURED,
                        PaymentMethod.NETBANKING,
                        true,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null
                );

        when(paymentGateway.fetchPayment(providerPaymentId))
                .thenReturn(gatewayResponse);

        // Act
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.verifyPayment(orderId, request)
        );

        // Assert
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals("Payment amount mismatch", exception.getReason());

        assertEquals(OrderPaymentStatus.UNPAID, order.getPaymentStatus());
        assertEquals(PaymentOrderStatus.CREATED, paymentOrder.getStatus());

        // Verify
        verify(paymentOrderRepository, never())
                .save(any(PaymentOrder.class));

        verify(orderRepository, never())
                .save(any(Order.class));

        verifyNoInteractions(paymentRepository, eventPublisher);
    }

    private void mockAuthenticatedOrder() {

        when(currentUserProvider.getCurrentUserId())
                .thenReturn(Optional.of(userId));

        when(orderRepository.findByIdForUpdate(orderId))
                .thenReturn(Optional.of(order));
    }

    private PaymentOrder mockExistingPaymentOrder() {

        PaymentOrder paymentOrder = new PaymentOrder();

        paymentOrder.setId(UUID.randomUUID());
        paymentOrder.setOrder(order);
        paymentOrder.setProvider(PaymentProvider.RAZORPAY);
        paymentOrder.setProviderOrderId("order_test123");
        paymentOrder.setReceipt(paymentOrder.getId().toString());
        paymentOrder.setAmount(order.getTotalAmount());
        paymentOrder.setAmountPaid(BigDecimal.ZERO);
        paymentOrder.setCurrency("INR");
        paymentOrder.setStatus(PaymentOrderStatus.CREATED);

        when(paymentOrderRepository.findByOrder_Id(orderId))
                .thenReturn(Optional.of(paymentOrder));

        return paymentOrder;
    }

}