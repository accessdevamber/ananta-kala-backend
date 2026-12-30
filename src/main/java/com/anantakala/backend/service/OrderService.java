package com.anantakala.backend.service;

import com.anantakala.backend.dto.PageResponse;
import com.anantakala.backend.dto.order.CreateOrderRequest;
import com.anantakala.backend.dto.order.OrderAddressRequest;
import com.anantakala.backend.dto.order.OrderResponse;
import com.anantakala.backend.dto.order.UpdateOrderStatusRequest;
import com.anantakala.backend.entity.*;
import com.anantakala.backend.enums.*;
import com.anantakala.backend.event.OrderCreatedEvent;
import com.anantakala.backend.mapper.OrderAddressMapper;
import com.anantakala.backend.mapper.OrderContactMapper;
import com.anantakala.backend.mapper.OrderMapper;
import com.anantakala.backend.repository.*;
import com.anantakala.backend.security.CurrentUserProvider;
import jakarta.persistence.OrderColumn;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final OrderMapper orderMapper;
    private final CurrentUserProvider currentUserProvider;
    private final OrderContactMapper orderContactMapper;
    private final OrderAddressMapper orderAddressMapper;
    private final UserAddressRepository userAddressRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final PaymentOrderRepository paymentOrderRepository;

    //@OrderColumn
    @Transactional
    public OrderResponse create(CreateOrderRequest request) {

        Cart cart = cartRepository
                .findByIdForUpdate(request.cartId())
                .orElseThrow(() -> {
                    log.warn("Cart not found: {}", request.cartId());
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Cart not found: " + request.cartId()
                    );
                });


        // NEW: Validate Cart ownership

        validateCartOwnership(cart);

        // Validate Cart status

        if (cart.getStatus() != CartStatus.ACTIVE) {
            log.warn("Cart is not ACTIVE");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cart is not active: " + cart.getId()
            );
        }

        // Prevent duplicate checkout

        if (orderRepository.existsByCart_Id(cart.getId())) {
            log.warn("Order already exists for this Cart");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order already exists for Cart: " + cart.getId()
            );
        }


        // Retrieve CartItems

        //List<CartItem> cartItems = cartItemRepository.findByCart_IdOrderByCreatedAtAscIdAsc(cart.getId());
        List<CartItem> cartItems = cartItemRepository.findAllForCheckout(cart.getId());

        if (cartItems.isEmpty()) {
            log.warn("Cannot create Order from an empty Cart");
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Cannot create Order from an empty Cart"
            );
        }

        // NEW: V8 — Determine whether shipping is required

        boolean shippingRequired = requiresShipping(cartItems);

        log.info(
                "Cart ID: {}, Shipping required: {}",
                cart.getId(),
                shippingRequired
        );

        // NEW: V8 — Validate shipping address requirement

//        validateShippingAddress(
//                shippingRequired,
//                request.shippingAddress()
//        );
        validateShippingAddress(
                shippingRequired,
                request.shippingAddressId(),
                request.shippingAddress()
        );


        // Create Order

        Order order = new Order();
        order.setCart(cart);

        // NEW: Associate User with Order
        order.setUser(cart.getUser());

        order.setOrderNumber(generateOrderNumber());
        order.setStatus(OrderStatus.PENDING);
        order.setCurrency("INR");

        //Create customer contact snapshot (V7)
        OrderContact contact = orderContactMapper.toEntity(request.contact());
        contact.setName(contact.getName().strip());//sanitise
        contact.setEmail(contact.getEmail().strip());//sanitise
        order.setContact(contact);

        // NEW: V8 — Create shipping address snapshot

        if (shippingRequired) {

            OrderAddress shippingAddress = resolveShippingAddress(request);
            // Establish both sides of the relationship

            order.setShippingAddress(shippingAddress);
            //shippingAddress.setOrder(order);
        }

//        if (shippingRequired) {
//
//            OrderAddress shippingAddress =
//                    createShippingAddress(
//                            request.shippingAddress()
//                    );
//
//            // Establish both sides of the relationship
//
//            order.setShippingAddress(shippingAddress);
//
//            //shippingAddress.setOrder(order);
//        }

        BigDecimal subtotal = BigDecimal.ZERO;

        // Create OrderItems from CartItems

        for (CartItem cartItem : cartItems) {

            ProductVariant variant = cartItem.getProductVariant();

            Product product = variant.getProduct();

            // Validate ProductVariant

            if (!variant.isActive()) {
                log.warn("ProductVariant is inactive: {}", variant.getId());
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product variant is inactive: "
                                + variant.getId()
                );
            }

            // Validate Product

            if (product.getStatus() != ProductStatus.ACTIVE) {
                log.warn("Product is inactive: {}", product.getId());
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Product is not active: "
                                + product.getId()
                );
            }

            // Validate currency

            if (!"INR".equals(variant.getCurrency())) {
                log.warn("Unsupported currency: {}", variant.getCurrency());
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Unsupported currency: "
                                + variant.getCurrency()
                );
            }

            // Calculate price

            BigDecimal unitPrice = variant.getPrice();

            BigDecimal lineTotal = unitPrice.multiply(
                    BigDecimal.valueOf(cartItem.getQuantity())
            );

            // Create OrderItem snapshot

            OrderItem orderItem = new OrderItem();

            orderItem.setProductVariant(variant);

            orderItem.setProductName(product.getName());

            orderItem.setSku(variant.getSku());

            orderItem.setProductType(variant.getProductType());

            orderItem.setSizeLabel(variant.getSizeLabel());

            orderItem.setFrameFinish(variant.getFrameFinish());

            orderItem.setQuantity(cartItem.getQuantity());

            orderItem.setUnitPrice(unitPrice);

            orderItem.setLineTotal(lineTotal);

            order.addItem(orderItem);

            subtotal = subtotal.add(lineTotal);
        }

        // Calculate Order totals

        BigDecimal shippingAmount = BigDecimal.ZERO;
        BigDecimal discountAmount = BigDecimal.ZERO;
        BigDecimal totalAmount = subtotal
                .add(shippingAmount)
                .subtract(discountAmount);

        order.setSubtotal(subtotal);
        order.setShippingAmount(shippingAmount);
        order.setDiscountAmount(discountAmount);
        order.setTotalAmount(totalAmount);


        // Persist Order and OrderItems

        Order savedOrder = orderRepository.saveAndFlush(order);

        // Mark Cart as CHECKED_OUT

        cart.setStatus(CartStatus.CHECKED_OUT);

        cartRepository.flush();

//        log.info(
//                "Order created. Order ID: {}, Cart ID: {}, User ID: {}",
//                savedOrder.getId(),
//                cart.getId(),
//                cart.getUser() == null
//                        ? null
//                        : cart.getUser().getId()
//        );

        log.info(
                "Order created. Order ID: {}, Cart ID: {}, "
                        + "User ID: {}, Shipping required: {}",
                savedOrder.getId(),
                cart.getId(),
                cart.getUser() == null
                        ? null
                        : cart.getUser().getId(),
                shippingRequired
        );

        // Convert to response

        OrderResponse response = orderMapper.toResponse(savedOrder);

        // Publish order-created event

        log.info("Publishing OrderCreatedEvent for order ID: {}", savedOrder.getId());

        eventPublisher.publishEvent(new OrderCreatedEvent(savedOrder.getId()));

        log.info("OrderCreatedEvent published for order ID: {}", savedOrder.getId());

        // TEMPORARY: Simulate transaction failure

//        log.warn(
//                "Simulating transaction rollback after event publication. Order ID: {}",
//                savedOrder.getId()
//        );
//
//        throw new IllegalStateException(
//                "Simulated order creation failure after event publication"
//        );
        return response;

    }

//    @Transactional
//    public OrderResponse create(CreateOrderRequest request) {
//
//        UUID cartId = request.cartId();
//
//        log.info("Creating Order for Cart ID: {}", cartId);
//
//        // 1. Fetch and lock Cart
//        Cart cart = cartRepository.findByIdForUpdate(cartId)
//                .orElseThrow(() -> {
//                    log.warn("Cart not found: {}", cartId);
//                    return new ResponseStatusException(
//                            HttpStatus.NOT_FOUND,
//                            "Cart not found: " + cartId
//                    );
//                });
//
//        // 2. Validate Cart status
//        if (cart.getStatus() != CartStatus.ACTIVE) {
//            log.warn("Cart is not ACTIVE");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Cart is not ACTIVE"
//            );
//        }
//
//        // 3. Check if Order already exists
//        if (orderRepository.existsByCart_Id(cartId)) {
//            log.warn("Order already exists for this Cart");
//            throw new ResponseStatusException(
//                    HttpStatus.CONFLICT,
//                    "Order already exists for this Cart"
//            );
//        }
//
//        // 4. Fetch CartItems
//        List<CartItem> cartItems = cartItemRepository.findByCart_IdOrderByCreatedAtAscIdAsc(cartId);
//
//        // 5. Validate Cart is not empty
//        if (cartItems.isEmpty()) {
//            log.warn("Cannot create Order from an empty Cart");
//            throw new ResponseStatusException(
//                    HttpStatus.BAD_REQUEST,
//                    "Cannot create Order from an empty Cart"
//            );
//        }
//
//        // 6. Create Order
//        Order order = new Order();
//
//        order.setCart(cart);
//        order.setOrderNumber(generateOrderNumber());
//        order.setStatus(OrderStatus.PENDING);
//        order.setCurrency("INR");
//
//        BigDecimal subtotal = BigDecimal.ZERO;
//
//        // 7. Convert CartItems into OrderItems
//        for (CartItem cartItem : cartItems) {
//
//            ProductVariant variant = cartItem.getProductVariant();
//
//            Product product = variant.getProduct();
//
//            // Validate ProductVariant
//            if (!variant.isActive()) {
//                log.warn("ProductVariant is inactive: {}", variant.getId());
//                throw new ResponseStatusException(
//                        HttpStatus.CONFLICT,
//                        "ProductVariant is inactive: "
//                                + variant.getId()
//                );
//            }
//
//            // Validate Product
//            if (product.getStatus() != ProductStatus.ACTIVE) {
//                log.warn("Product is inactive: {}", product.getId());
//                throw new ResponseStatusException(
//                        HttpStatus.CONFLICT,
//                        "Product is not ACTIVE: "
//                                + product.getId()
//                );
//            }
//
//            // Validate currency
//            if (!"INR".equals(variant.getCurrency())) {
//                log.warn("Unsupported currency: {}", variant.getCurrency());
//                throw new ResponseStatusException(
//                        HttpStatus.CONFLICT,
//                        "Unsupported currency: "
//                                + variant.getCurrency()
//                );
//            }
//
//            // Calculate line total
//            BigDecimal unitPrice = variant.getPrice();
//
//            BigDecimal lineTotal = unitPrice.multiply(
//                    BigDecimal.valueOf(cartItem.getQuantity())
//            );
//
//            // Create OrderItem
//            OrderItem orderItem = new OrderItem();
//
//            orderItem.setProductVariant(variant);
//
//            // Product snapshot
//            orderItem.setProductName(product.getName());
//            orderItem.setSku(variant.getSku());
//            orderItem.setProductType(variant.getProductType());
//            orderItem.setSizeLabel(variant.getSizeLabel());
//            orderItem.setFrameFinish(variant.getFrameFinish());
//
//            // Quantity and price snapshot
//            orderItem.setQuantity(cartItem.getQuantity());
//            orderItem.setUnitPrice(unitPrice);
//            orderItem.setLineTotal(lineTotal);
//
//            // Synchronize both sides
//            order.addItem(orderItem);
//
//            // Add line total to subtotal
//            subtotal = subtotal.add(lineTotal);
//        }
//
//        // 8. Calculate final Order amount
//        BigDecimal shippingAmount = BigDecimal.ZERO;
//        BigDecimal discountAmount = BigDecimal.ZERO;
//
//        BigDecimal totalAmount = subtotal
//                .add(shippingAmount)
//                .subtract(discountAmount);
//
//        order.setSubtotal(subtotal);
//        order.setShippingAmount(shippingAmount);
//        order.setDiscountAmount(discountAmount);
//        order.setTotalAmount(totalAmount);
//
//        // 9. Persist Order and OrderItems
//        Order savedOrder = orderRepository.saveAndFlush(order);
//
//        // 10. Update Cart status
//        cart.setStatus(CartStatus.CHECKED_OUT);
//
//        cartRepository.flush();
//
//        log.info(
//                "Order created successfully. Order ID: {}, "
//                        + "Order Number: {}, Total Amount: {}",
//                savedOrder.getId(),
//                savedOrder.getOrderNumber(),
//                savedOrder.getTotalAmount()
//        );
//
//        // 11. Convert to response
//        return orderMapper.toResponse(savedOrder);
//    }

//    @Transactional(readOnly = true)
//    public OrderResponse getById(UUID orderId) {
//
//        Order order = getOwnedOrderWithItems(orderId);
//
//        return orderMapper.toResponse(order);
//    }

    @Transactional(readOnly = true)
    public OrderResponse getById(UUID orderId) {

        log.info("Fetching Order with ID: {}", orderId);

        //no optimisation
//        Order order = orderRepository.findById(orderId)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND,
//                        "Order not found: " + orderId
//                ));

        //with @EntityGraph(attributePaths = "items")
//        Order order = orderRepository.findByIdWithItemsUsingEntityGraph(orderId)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND,
//                        "Order not found: " + orderId
//                ));

        //with @Query("""
        //        SELECT o
        //        FROM Order o
        //        LEFT JOIN FETCH o.items
        //        WHERE o.id = :orderId
        //        """)
//        Order order = orderRepository.findByIdWithItemsUsingJoinFetch(orderId)
//                .orElseThrow(() -> new ResponseStatusException(
//                        HttpStatus.NOT_FOUND,
//                        "Order not found: " + orderId
//                ));

        //this method fetches order with items after user and ownership validation
        Order order = getOwnedOrderWithItems(orderId);
//        OrderContact contact = order.getContact();
//
//        log.info(
//                "Order ID: {}, Contact present: {}",
//                order.getId(),
//                contact != null
//        );

//        OrderAddress shippingAddress = order.getShippingAddress();
//
//        log.info(
//                "Order ID: {}, Shipping address present: {}",
//                order.getId(),
//                shippingAddress != null
//        );

        OrderResponse response = orderMapper.toResponse(order);

        log.info(
                "Order fetched successfully. Order ID: {}, "
                        + "Order Number: {}, Total Amount: {}",
                response.id(),
                response.orderNumber(),
                response.totalAmount()
        );

        return response;
    }


    //This endpoint retrieves all Orders, irrespective of ownership.
    //
    //This will become an ADMIN-only endpoint. Until we implement Spring Security,
    // it remains available for local development and testing only.
    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getAll(
            Pageable pageable
    ) {

        log.info(
                "Fetching Orders. Page: {}, Size: {}, Sort: {}",
                pageable.getPageNumber(),
                pageable.getPageSize(),
                pageable.getSort()
        );

        // Fetch paginated Orders along with OrderItems
        Page<Order> orderPage = orderRepository.findAllWithItems(pageable);

        // Convert Page<Order> into Page<OrderResponse>
        Page<OrderResponse> responsePage = orderPage.map(orderMapper::toResponse);

        log.info(
                "Orders fetched successfully. Page: {}, "
                        + "Returned Orders: {}, Total Orders: {}, "
                        + "Total Pages: {}",
                responsePage.getNumber(),
                responsePage.getNumberOfElements(),
                responsePage.getTotalElements(),
                responsePage.getTotalPages()
        );

        return PageResponse.from(responsePage);
    }

    @Transactional
    public OrderResponse updateStatus(
            UUID orderId,
            UpdateOrderStatusRequest request
    ) {

        log.info("Updating Order status. Order ID: {}, Requested status: {}", orderId, request.status());

        // Fetch Order with pessimistic lock
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found: {}", orderId);
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Order not found: " + orderId
                    );
                });

        OrderStatus currentStatus = order.getStatus();
        OrderStatus requestedStatus = request.status();

        // Same status requested — no update required
        if (currentStatus == requestedStatus) {

            log.info(
                    "Order already has requested status. Order ID: {}, Status: {}",
                    orderId,
                    currentStatus
            );

            return orderMapper.toResponse(order);
        }

        // Cancellation is handled by a separate endpoint
        if (requestedStatus == OrderStatus.CANCELLED) {
            log.warn("Use the Order cancellation endpoint");
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Use the Order cancellation endpoint"
            );
        }

        if (order.getPaymentStatus() != OrderPaymentStatus.PAID) {

            log.warn(
                    "Cannot update Order status. Payment status: {}",
                    order.getPaymentStatus()
            );

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order must be paid before proceeding with fulfillment"
            );
        }

        // Validate business rules
        validateStatusTransition(order, requestedStatus);

        // Update Order status
        order.setStatus(requestedStatus);

        // Flush changes to database
        orderRepository.flush();

        log.info(
                "Order status updated successfully. Order ID: {}, "
                        + "Previous status: {}, New status: {}",
                orderId,
                currentStatus,
                requestedStatus
        );

        return orderMapper.toResponse(order);
    }

    private void validateStatusTransition(
            Order order,
            OrderStatus requestedStatus
    ) {

        OrderStatus currentStatus = order.getStatus();

        boolean validTransition = switch (currentStatus) {

            case PENDING ->
                    requestedStatus == OrderStatus.CONFIRMED;

            case CONFIRMED ->
                    requestedStatus == OrderStatus.PROCESSING;

            case PROCESSING -> {

                boolean hasPhysicalItems = order.getItems()
                        .stream()
                        .anyMatch(item ->
                                item.getProductType()
                                        == ProductType.FRAMED_CANVAS
                        );

                if (hasPhysicalItems) {

                    yield requestedStatus == OrderStatus.SHIPPED;

                } else {

                    yield requestedStatus == OrderStatus.COMPLETED;
                }
            }

            case SHIPPED ->
                    requestedStatus == OrderStatus.COMPLETED;

            case COMPLETED, CANCELLED ->
                    false;
        };

        if (!validTransition) {
            log.warn("Invalid Order status transition: {} -> {}", currentStatus, requestedStatus);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Invalid Order status transition: "
                            + currentStatus
                            + " -> "
                            + requestedStatus
            );
        }
    }

    private boolean requiresShipping(List<CartItem> cartItems) {

        return cartItems.stream()
                .anyMatch(cartItem ->
                        cartItem.getProductVariant().getProductType()
                                == ProductType.FRAMED_CANVAS
                );
    }

    private OrderAddress resolveShippingAddress(
            CreateOrderRequest request
    ) {

        // Scenario 1: Customer selected a saved address

        if (request.shippingAddressId() != null) {

            UUID currentUserId = currentUserProvider
                    .getCurrentUserId()
                    .orElseThrow(() -> {
                        log.warn("Authentication is required to use a saved address");
                        return new ResponseStatusException(
                                HttpStatus.UNAUTHORIZED,
                                "Authentication is required to use a saved address"
                        );
                    });

            UserAddress userAddress = userAddressRepository
                    .findByIdAndUser_Id(
                            request.shippingAddressId(),
                            currentUserId
                    )
                    .orElseThrow(() -> {
                        log.warn("Saved shipping address not found");
                        return new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Saved shipping address not found"
                        );
                    });

            log.info(
                    "Using saved shipping address. Address ID: {}, User ID: {}",
                    userAddress.getId(),
                    currentUserId
            );

            return orderAddressMapper.toEntity(userAddress);
        }


        // Scenario 2: Customer provided a new address

        log.info("Using shipping address provided in checkout request");

        return createShippingAddress(
                request.shippingAddress()
        );
    }

    private void validateShippingAddress(
            boolean shippingRequired,
            UUID shippingAddressId,
            OrderAddressRequest shippingAddress
    ) {

        boolean hasSavedAddress = shippingAddressId != null;

        boolean hasNewAddress = shippingAddress != null;


        // Digital-only order

        if (!shippingRequired) {

            if (hasSavedAddress || hasNewAddress) {

                log.warn("Shipping address provided for a digital-only Order");

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Shipping address is not required for digital-only orders"
                );
            }

            return;
        }


        // Physical or mixed order without address

        if (!hasSavedAddress && !hasNewAddress) {

            log.warn("Shipping address is required");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipping address is required for orders containing physical products"
            );
        }


        // Both saved and new address provided

        if (hasSavedAddress && hasNewAddress) {

            log.warn("Both saved and new shipping addresses provided");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide either shippingAddressId or shippingAddress, not both"
            );
        }
    }

    /*private void validateShippingAddress(
            boolean shippingRequired,
            OrderAddressRequest shippingAddress) {

        // Physical or mixed Order without shipping address
        if (shippingRequired && shippingAddress == null) {

            log.warn("Shipping address is required for physical products");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipping address is required for orders containing physical products"
            );
        }

        // Digital-only Order with unnecessary shipping address
        if (!shippingRequired && shippingAddress != null) {

            log.warn("Shipping address provided for a digital-only Order");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Shipping address is not required for digital-only orders"
            );
        }
    }*/

    private OrderAddress createShippingAddress(
            OrderAddressRequest request) {

        OrderAddress address = orderAddressMapper.toEntity(request);

        address.setRecipientName(
                address.getRecipientName().strip()
        );

        address.setAddressLine1(
                address.getAddressLine1().strip()
        );

        address.setCity(
                address.getCity().strip()
        );

        address.setState(
                address.getState().strip()
        );

        // Normalize optional addressLine2
        if (address.getAddressLine2() != null) {

            String addressLine2 = address.getAddressLine2().strip();

            address.setAddressLine2(
                    addressLine2.isEmpty() ? null : addressLine2
            );
        }

        return address;
    }

    @Transactional
    public OrderResponse cancel(UUID orderId) {

        log.info("Cancelling Order with ID: {}", orderId);

        // Fetch Order with pessimistic lock
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> {
                    log.warn("Order not found: {}", orderId);
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Order not found: " + orderId
                    );
                });

        // NEW: Validate Order ownership

        validateOrderOwnership(order);

        if (order.getPaymentStatus() != OrderPaymentStatus.UNPAID) {

            log.warn("Cannot cancel Order with payment status: {}", order.getPaymentStatus());

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order cannot be cancelled without payment resolution"
            );
        }

        OrderStatus currentStatus = order.getStatus();

        // Already cancelled — no update required
        if (currentStatus == OrderStatus.CANCELLED) {

            log.info("Order is already cancelled. Order ID: {}", orderId);
            return orderMapper.toResponse(order);
        }

        // Validate cancellation business rules
        boolean cancellationAllowed = switch (currentStatus) {

            case PENDING, CONFIRMED, PROCESSING -> true;

            case SHIPPED, COMPLETED, CANCELLED -> false;
        };

        if (!cancellationAllowed) {
            log.warn("Cannot cancel Order with status: {}", currentStatus);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot cancel Order with status: " + currentStatus
            );
        }

        // Prevent cancellation after payment initiation
        if (paymentOrderRepository.existsByOrder_Id(orderId)) {

            log.warn("Cannot cancel order after payment initiation. Order ID: {}", orderId);
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Order cannot be cancelled after payment initiation"
            );
        }

        // Cancel Order
        order.setStatus(OrderStatus.CANCELLED);

        // Flush changes and trigger @PreUpdate
        orderRepository.flush();

        log.info(
                "Order cancelled successfully. Order ID: {}, "
                        + "Previous status: {}, New status: {}",
                orderId,
                currentStatus,
                order.getStatus()
        );

        return orderMapper.toResponse(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<OrderResponse> getMyOrders(
            Pageable pageable
    ) {

        UUID currentUserId = currentUserProvider
                .getCurrentUserId()
                .orElseThrow(() -> {
                    log.warn("Authentication is required");
                    return new ResponseStatusException(
                            HttpStatus.UNAUTHORIZED,
                            "Authentication is required"
                    );
                });

        Page<Order> orderPage = orderRepository.findAllByUserIdWithItems(
                        currentUserId,
                        pageable
                );

        Page<OrderResponse> responsePage = orderPage.map(orderMapper::toResponse);

        return PageResponse.from(responsePage);
    }

//    @Transactional(readOnly = true)
//    public void demonstrateCollectionPagination() {
//
//        Pageable pageable = PageRequest.of(
//                0,
//                2,
//                Sort.by(
//                        Sort.Order.desc("createdAt"),
//                        Sort.Order.desc("id")
//                )
//        );
//
//        Page<Order> orderPage = orderRepository.findAllWithItemsUsingPagination(pageable);
//
//        //Page<Order> orderPage = orderRepository.findAllWithItemsUsingJoinFetch(pageable);
//
//        log.info("Total Orders: {}", orderPage.getTotalElements());
//
//        log.info("Total Pages: {}", orderPage.getTotalPages());
//
//        log.info(
//                "Current Page Elements: {}",
//                orderPage.getNumberOfElements()
//        );
//
//        for (Order order : orderPage.getContent()) {
//
//            log.info(
//                    "Order ID: {}, Number of items: {}",
//                    order.getId(),
//                    order.getItems().size()
//            );
//            log.info("======================================");
//        }
//    }

    //demo
//    @Transactional(readOnly = true)
//    public void demonstrateNPlusOne() {
//
//        //List<Order> orders = orderRepository.findAll();
//        List<Order> orders = orderRepository.findAllWithItems();
//
//        log.info("Total Orders: {}", orders.size());
//
//        for (Order order : orders) {
//
//            log.info(
//                    "Order ID: {}, Number of items: {}",
//                    order.getId(),
//                    order.getItems().size()
//            );
//        }
//    }

    private String generateOrderNumber() {

        LocalDate now = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        log.info("LocalDate now : {}", now);
        String date = now.format(DateTimeFormatter.BASIC_ISO_DATE);

        return "AK-" + date + "-" + UUID.randomUUID();
    }

    private void validateCartOwnership(Cart cart) {

        UUID currentUserId = currentUserProvider
                .getCurrentUserId()
                .orElse(null);

        UUID cartUserId = cart.getUser() == null
                ? null
                : cart.getUser().getId();

        if (!Objects.equals(currentUserId, cartUserId)) {
            log.warn("currentUserId {} and cartUserId {} do not match", currentUserId, cartUserId);
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cart not found: " + cart.getId()
            );
        }
    }

    private void validateOrderOwnership(Order order) {

        UUID currentUserId = currentUserProvider
                .getCurrentUserId()
                .orElse(null);

        UUID orderUserId = order.getUser() == null
                ? null
                : order.getUser().getId();

        if (!Objects.equals(currentUserId, orderUserId)) {
            log.warn("currentUserId {} and orderUserId {} do not match", currentUserId, orderUserId);
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found: " + order.getId()
            );
        }
    }

    private Order getOwnedOrderWithItems(UUID orderId) {

        Optional<UUID> currentUserId = currentUserProvider.getCurrentUserId();

        Optional<Order> orderOptional;

        if (currentUserId.isPresent()) {
            log.info("Found authenticated user");
            orderOptional = orderRepository
                    .findByIdAndUser_Id(
                            orderId,
                            currentUserId.get()
                    );

        } else {
            log.info("Found guest user");
            orderOptional = orderRepository.findByIdAndUserIsNull(orderId);
        }

        return orderOptional.orElseThrow(
                () ->  {
                    log.warn("Order not found: {}", orderId);
                    return new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Order not found: " + orderId
                    );
                }
        );
    }
}
