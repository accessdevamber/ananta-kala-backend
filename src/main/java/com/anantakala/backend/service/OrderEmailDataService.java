package com.anantakala.backend.service;

import com.anantakala.backend.dto.email.OrderReceivedEmailData;
import com.anantakala.backend.entity.Order;
import com.anantakala.backend.mapper.OrderEmailMapper;
import com.anantakala.backend.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderEmailDataService {

    private final OrderRepository orderRepository;
    private final OrderEmailMapper orderEmailMapper;

    @Transactional(readOnly = true)
    public OrderReceivedEmailData getOrderEmailData(UUID orderId) {

        log.info("Fetching order email data for order ID: {}", orderId);

        // Step 1: Retrieve Order along with OrderItems
        Order order = orderRepository.findByIdForEmail(orderId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Order not found: " + orderId
                ));

        // Step 2: Convert entity into immutable email data
        OrderReceivedEmailData emailData = orderEmailMapper.toEmailData(order);

        log.info(
                "Order email data prepared. Order number: {}, Items: {}, Total: {}",
                emailData.orderNumber(),
                emailData.items().size(),
                emailData.totalAmount()
        );

        // Step 3: Return email data
        return emailData;
    }
}