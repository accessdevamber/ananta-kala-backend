package com.anantakala.backend.integration;

import com.anantakala.backend.payment.gateway.PaymentGateway;
import com.razorpay.RazorpayClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.Timestamp;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.anantakala.backend.enums.PaymentProvider;
import com.anantakala.backend.enums.PaymentOrderStatus;
import com.anantakala.backend.payment.model.GatewayOrderResponse;

import java.util.Map;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;

import com.anantakala.backend.enums.PaymentMethod;
import com.anantakala.backend.enums.PaymentStatus;
import com.anantakala.backend.payment.model.GatewayPaymentResponse;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentGateway paymentGateway;

    @MockitoBean
    private RazorpayClient razorpayClient;

    @MockitoBean
    private JavaMailSender javaMailSender;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private UUID customerId;

    private UUID categoryId;
    private UUID productId;
    private UUID variantId;
    private UUID cartId;
    private UUID orderId;
    private String providerOrderId;

    private static final BigDecimal ORDER_AMOUNT = new BigDecimal("2499.00");

    @AfterEach
    void cleanUp() {

        if (orderId != null) {

            jdbcTemplate.update("""
                         DELETE FROM payments
                         WHERE payment_order_id IN (
                         SELECT id FROM payment_orders
                         WHERE order_id = ?
                    )
                    """,
                    orderId
            );

            jdbcTemplate.update(
                    "DELETE FROM payment_orders WHERE order_id = ?",
                    orderId
            );

            jdbcTemplate.update(
                    "DELETE FROM order_items WHERE order_id = ?",
                    orderId
            );

            jdbcTemplate.update(
                    "DELETE FROM orders WHERE id = ?",
                    orderId
            );
        }

        if (cartId != null) {
            jdbcTemplate.update(
                    "DELETE FROM carts WHERE id = ?",
                    cartId
            );
        }

        if (variantId != null) {
            jdbcTemplate.update(
                    "DELETE FROM product_variants WHERE id = ?",
                    variantId
            );
        }

        if (productId != null) {
            jdbcTemplate.update(
                    "DELETE FROM products WHERE id = ?",
                    productId
            );
        }

        if (categoryId != null) {
            jdbcTemplate.update(
                    "DELETE FROM categories WHERE id = ?",
                    categoryId
            );
        }

        if (customerId != null) {
            jdbcTemplate.update(
                    "DELETE FROM users WHERE id = ?",
                    customerId
            );
        }
    }

    @Test
    void shouldRejectPaymentInitiationWithoutAuthentication()
            throws Exception {

        UUID orderId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/payments/orders/{orderId}", orderId)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(paymentGateway);
    }

    @Test
    void shouldRejectPaymentInitiationForNonExistingOrder()
            throws Exception {

        String accessToken = registerAndLoginCustomer();

        UUID orderId = UUID.randomUUID();

        mockMvc.perform(
                        post("/api/payments/orders/{orderId}", orderId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                )
                .andExpect(status().isNotFound());

        verifyNoInteractions(paymentGateway);
    }

    @Test
    void shouldCreateUnpaidOrderForAuthenticatedCustomer()
            throws Exception {

        String accessToken = registerAndLoginCustomer();

        UUID createdOrderId = createPendingOrder(accessToken);

        // Verify ownership
        UUID actualCustomerId = jdbcTemplate.queryForObject(
                "SELECT user_id FROM orders WHERE id = ?",
                UUID.class,
                createdOrderId
        );

        assertEquals(customerId, actualCustomerId);

        // Verify order status
        String orderStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM orders WHERE id = ?",
                String.class,
                createdOrderId
        );

        assertEquals("PENDING", orderStatus);

        // Verify payment status
        String paymentStatus = jdbcTemplate.queryForObject(
                "SELECT payment_status FROM orders WHERE id = ?",
                String.class,
                createdOrderId
        );

        assertEquals("UNPAID", paymentStatus);

        // Verify total amount
        BigDecimal totalAmount = jdbcTemplate.queryForObject(
                "SELECT total_amount FROM orders WHERE id = ?",
                BigDecimal.class,
                createdOrderId
        );

        assertEquals(0, ORDER_AMOUNT.compareTo(totalAmount));

        verifyNoInteractions(paymentGateway);
    }

    @Test
    void shouldInitiatePaymentAndPersistPaymentOrder()
            throws Exception {

        // Arrange
        String accessToken = registerAndLoginCustomer();

        UUID createdOrderId = createPendingOrder(accessToken);

        // Act
        JSONObject response = initiatePayment(
                accessToken,
                createdOrderId
        );

        // Assert API response
        UUID paymentOrderId = UUID.fromString(
                response.getString("id")
        );

        assertEquals(
                createdOrderId.toString(),
                response.getString("orderId")
        );

        assertEquals(
                providerOrderId,
                response.getString("providerOrderId")
        );

        assertEquals("CREATED", response.getString("status"));

        // Assert actual database persistence
        Map<String, Object> savedPaymentOrder =
                jdbcTemplate.queryForMap("""
                    SELECT *
                    FROM payment_orders
                    WHERE order_id = ?
                    """,
                        createdOrderId
                );
        //System.out.println("savedPaymentOrder = " + savedPaymentOrder);

        assertEquals(
                paymentOrderId,
                savedPaymentOrder.get("id")
        );

        assertEquals(
                providerOrderId,
                savedPaymentOrder.get("provider_order_id")
        );

        assertEquals(
                paymentOrderId.toString(),
                savedPaymentOrder.get("receipt")
        );

        assertEquals(
                ORDER_AMOUNT,
                savedPaymentOrder.get("amount")
        );

        assertEquals(
                "CREATED",
                savedPaymentOrder.get("status")
        );

        // Business order must still be unpaid
        String orderPaymentStatus = jdbcTemplate.queryForObject(
                "SELECT payment_status FROM orders WHERE id = ?",
                String.class,
                createdOrderId
        );

        assertEquals("UNPAID", orderPaymentStatus);

        // Verify external gateway invocation
        verify(paymentGateway).createOrder(
                eq(ORDER_AMOUNT),
                eq("INR"),
                eq(paymentOrderId.toString())
        );
    }

    @Test
    void shouldReuseExistingPaymentOrderOnRepeatedInitiation()
            throws Exception {

        // Arrange
        String accessToken = registerAndLoginCustomer();

        UUID createdOrderId = createPendingOrder(accessToken);

        // First payment initiation
        JSONObject firstResponse = initiatePayment(
                accessToken,
                createdOrderId
        );

        // Second payment initiation
        String secondResponseBody = mockMvc.perform(
                        post("/api/payments/orders/{orderId}", createdOrderId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        JSONObject secondResponse = new JSONObject(secondResponseBody);

        // Verify same internal PaymentOrder
        assertEquals(
                firstResponse.getString("id"),
                secondResponse.getString("id")
        );

        // Verify same Razorpay order
        assertEquals(
                firstResponse.getString("providerOrderId"),
                secondResponse.getString("providerOrderId")
        );

        // Verify same receipt
        assertEquals(
                firstResponse.getString("receipt"),
                secondResponse.getString("receipt")
        );

        assertEquals(
                "CREATED",
                secondResponse.getString("status")
        );

        // Verify only one database record exists
        Long paymentOrderCount = jdbcTemplate.queryForObject("""
            SELECT COUNT(*)
            FROM payment_orders
            WHERE order_id = ?
            """,
                Long.class,
                createdOrderId
        );

        assertEquals(1L, paymentOrderCount);

        // Verify Razorpay order creation happened only once
        verify(paymentGateway, times(1)).createOrder(
                eq(ORDER_AMOUNT),
                eq("INR"),
                anyString()
        );
    }

    @Test
    void shouldVerifyPaymentAndPersistAllPaymentStatuses()
            throws Exception {

        // Arrange
        String accessToken = registerAndLoginCustomer();

        UUID createdOrderId = createPendingOrder(accessToken);

        JSONObject paymentOrderResponse = initiatePayment(
                accessToken,
                createdOrderId
        );

        UUID paymentOrderId = UUID.fromString(
                paymentOrderResponse.getString("id")
        );

        String providerPaymentId = "pay_it_" + UUID.randomUUID();

        mockCapturedPayment(providerPaymentId);

        // Act
        JSONObject response = verifyCapturedPayment(
                accessToken,
                createdOrderId,
                providerPaymentId
        );

        // Assert API response
        assertTrue(response.getBoolean("signatureVerified"));
        assertTrue(response.getBoolean("captured"));

        assertEquals(
                "CAPTURED",
                response.getString("paymentStatus")
        );

        assertEquals(
                "PAID",
                response.getString("paymentOrderStatus")
        );

        assertEquals(
                "PAID",
                response.getString("orderPaymentStatus")
        );

        UUID paymentId = UUID.fromString(
                response.getString("paymentId")
        );

        // Verify payments table
        Map<String, Object> savedPayment =
                jdbcTemplate.queryForMap("""
                    SELECT *
                    FROM payments
                    WHERE provider_payment_id = ?
                    """,
                        providerPaymentId
                );

        assertEquals(paymentId, savedPayment.get("id"));

        assertEquals(
                paymentOrderId,
                savedPayment.get("payment_order_id")
        );

        assertEquals("CAPTURED", savedPayment.get("status"));
        assertEquals("NETBANKING", savedPayment.get("method"));
        assertEquals(ORDER_AMOUNT, savedPayment.get("amount"));
        assertNotNull(savedPayment.get("captured_at"));

        // Verify payment_orders table
        Map<String, Object> savedPaymentOrder =
                jdbcTemplate.queryForMap("""
                    SELECT *
                    FROM payment_orders
                    WHERE id = ?
                    """,
                        paymentOrderId
                );

        assertEquals(
                "PAID",
                savedPaymentOrder.get("status")
        );

        assertEquals(
                ORDER_AMOUNT,
                savedPaymentOrder.get("amount_paid")
        );

        // Verify orders table
        String orderPaymentStatus = jdbcTemplate.queryForObject(
                "SELECT payment_status FROM orders WHERE id = ?",
                String.class,
                createdOrderId
        );

        assertEquals("PAID", orderPaymentStatus);

        // Verify gateway interaction
        verify(paymentGateway).fetchPayment(providerPaymentId);
    }

    @Test
    void shouldReuseExistingPaymentOnRepeatedVerification()
            throws Exception {

        // Arrange
        String accessToken = registerAndLoginCustomer();

        UUID createdOrderId = createPendingOrder(accessToken);

        JSONObject paymentOrderResponse = initiatePayment(
                accessToken,
                createdOrderId
        );

        UUID paymentOrderId = UUID.fromString(
                paymentOrderResponse.getString("id")
        );

        String providerPaymentId = "pay_it_" + UUID.randomUUID();

        mockCapturedPayment(providerPaymentId);

        // First verification
        JSONObject firstResponse = verifyCapturedPayment(
                accessToken,
                createdOrderId,
                providerPaymentId
        );

        UUID paymentId = UUID.fromString(
                firstResponse.getString("paymentId")
        );

        Timestamp firstCapturedAt = jdbcTemplate.queryForObject(
                "SELECT captured_at FROM payments WHERE id = ?",
                Timestamp.class,
                paymentId
        );

        assertNotNull(firstCapturedAt);

        // Second verification
        JSONObject secondResponse = verifyCapturedPayment(
                accessToken,
                createdOrderId,
                providerPaymentId
        );

        // Verify same internal Payment ID
        assertEquals(
                firstResponse.getString("paymentId"),
                secondResponse.getString("paymentId")
        );

        assertEquals(
                "CAPTURED",
                secondResponse.getString("paymentStatus")
        );

        assertEquals(
                "PAID",
                secondResponse.getString("orderPaymentStatus")
        );

        // Verify only one payment exists
        Long paymentCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM payments WHERE payment_order_id = ?",
                Long.class,
                paymentOrderId
        );

        assertEquals(1L, paymentCount);

        // Verify captured_at was not overwritten
        Timestamp secondCapturedAt = jdbcTemplate.queryForObject(
                "SELECT captured_at FROM payments WHERE id = ?",
                Timestamp.class,
                paymentId
        );

        assertEquals(firstCapturedAt, secondCapturedAt);

        // Verify amountPaid was not increased again
        BigDecimal amountPaid = jdbcTemplate.queryForObject(
                "SELECT amount_paid FROM payment_orders WHERE id = ?",
                BigDecimal.class,
                paymentOrderId
        );

        assertEquals(ORDER_AMOUNT, amountPaid);

        // Gateway payment details are fetched on both requests
        verify(paymentGateway, times(2))
                .fetchPayment(providerPaymentId);
    }

    private String registerAndLoginCustomer() throws Exception {

        String email = "payment-it-" + UUID.randomUUID()
                + "@example.com";

        String password = "Customer@123";

        // Register customer
        String registrationResponse = mockMvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "firstName": "Payment",
                                "lastName": "Test Customer",
                                "email": "%s",
                                "phone": "+919876543219",
                                "password": "%s"
                            }
                            """.formatted(email, password))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        customerId = UUID.fromString(
                new JSONObject(registrationResponse).getString("id")
        );
        //System.out.println("customerId = " + customerId);

        // Login customer
        String loginResponse = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "email": "%s",
                                "password": "%s"
                            }
                            """.formatted(email, password))
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId")
                        .value(customerId.toString()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        //System.out.println("loginResponse = " + loginResponse);
        return new JSONObject(loginResponse)
                .getString("accessToken");
    }

    private void createCatalogFixture() {

        categoryId = UUID.randomUUID();
        productId = UUID.randomUUID();
        variantId = UUID.randomUUID();

        // Category
        jdbcTemplate.update("""
            INSERT INTO categories (
                id, name, slug, active,
                created_at, updated_at
            )
            VALUES (?, ?, ?, true, NOW(), NOW())
            """,
                categoryId,
                "Payment Test Category",
                "payment-it-" + categoryId
        );

        // Product
        jdbcTemplate.update("""
            INSERT INTO products (
                id, category_id, name, slug, status,
                created_at, updated_at
            )
            VALUES (?, ?, ?, ?, 'ACTIVE', NOW(), NOW())
            """,
                productId,
                categoryId,
                "Payment Test Artwork",
                "payment-it-" + productId
        );

        // Product variant
        jdbcTemplate.update("""
            INSERT INTO product_variants (
                id, product_id, sku, product_type,
                price, currency, active,
                created_at, updated_at
            )
            VALUES (?, ?, ?, 'DIGITAL_DOWNLOAD',
                    ?, 'INR', true, NOW(), NOW())
            """,
                variantId,
                productId,
                "IT-" + variantId,
                ORDER_AMOUNT
        );
    }

    private UUID createPendingOrder(String accessToken)
            throws Exception {

        // 1. Prepare catalog
        createCatalogFixture();

        // 2. Create cart
        String cartResponse = mockMvc.perform(
                        post("/api/carts")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        cartId = UUID.fromString(
                new JSONObject(cartResponse).getString("id")
        );

        // 3. Add product to cart
        mockMvc.perform(
                        post("/api/carts/{cartId}/items", cartId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "productVariantId": "%s",
                                "quantity": 1
                            }
                            """.formatted(variantId))
                )
                .andExpect(status().isOk());

        // 4. Create Ananta Kala order
        String orderResponse = mockMvc.perform(
                        post("/api/orders")
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "cartId": "%s",
                                "contact": {
                                    "name": "Payment Test Customer",
                                    "email": "payment-it@example.com",
                                    "phone": "+919876543219"
                                }
                            }
                            """.formatted(cartId))
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        orderId = UUID.fromString(
                new JSONObject(orderResponse).getString("id")
        );

        return orderId;
    }

    private JSONObject initiatePayment(
            String accessToken,
            UUID createdOrderId
    ) throws Exception {

        providerOrderId = "order_it_" + UUID.randomUUID();

        when(paymentGateway.getProvider())
                .thenReturn(PaymentProvider.RAZORPAY);

        when(paymentGateway.createOrder(
                eq(ORDER_AMOUNT),
                eq("INR"),
                anyString()
        )).thenAnswer(invocation -> {

            String receipt = invocation.getArgument(2);

            return new GatewayOrderResponse(
                    providerOrderId,
                    receipt,
                    ORDER_AMOUNT,
                    BigDecimal.ZERO,
                    "INR",
                    PaymentOrderStatus.CREATED
            );
        });

        String response = mockMvc.perform(
                        post("/api/payments/orders/{orderId}", createdOrderId)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new JSONObject(response);
    }

    private void mockCapturedPayment(String providerPaymentId) {

        when(paymentGateway.fetchPayment(providerPaymentId))
                .thenReturn(new GatewayPaymentResponse(
                        providerPaymentId,
                        providerOrderId,
                        ORDER_AMOUNT,
                        "INR",
                        PaymentStatus.CAPTURED,
                        PaymentMethod.NETBANKING,
                        true,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        BigDecimal.ZERO,
                        null,
                        null
                ));
    }

    private JSONObject verifyCapturedPayment(
            String accessToken,
            UUID createdOrderId,
            String providerPaymentId
    ) throws Exception {

        String signature = "a".repeat(64);

        when(paymentGateway.verifyPaymentSignature(
                providerOrderId,
                providerPaymentId,
                signature
        )).thenReturn(true);

        String response = mockMvc.perform(
                        post(
                                "/api/payments/orders/{orderId}/verify",
                                createdOrderId
                        )
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken
                                )
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                            {
                                "providerOrderId": "%s",
                                "providerPaymentId": "%s",
                                "signature": "%s"
                            }
                            """.formatted(
                                        providerOrderId,
                                        providerPaymentId,
                                        signature
                                ))
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return new JSONObject(response);
    }

}