package com.example.order.service;

import com.example.common.dto.OrderDTO;
import com.example.common.dto.ProductDTO;
import com.example.order.client.ProductServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderService.class);
    private final ProductServiceClient productServiceClient;
    private final AtomicLong orderIdGenerator = new AtomicLong(0);

    public OrderService(ProductServiceClient productServiceClient) {
        this.productServiceClient = productServiceClient;
    }

    public OrderDTO createOrder(Long productId, int quantity) {
        // 1. RPC call to get product info
        ProductDTO product = productServiceClient.getProductById(productId);

        // 2. Validate product existence
        if (product == null) {
            log.error("Cannot create order. Product with ID {} not found or service is unavailable.", productId);
            return null; // Return null to indicate failure
        }
        
        // 3. Create order object
        BigDecimal totalPrice = product.getPrice().multiply(new BigDecimal(quantity));
        OrderDTO order = new OrderDTO();
        order.setOrderId(orderIdGenerator.incrementAndGet());
        order.setProductId(productId);
        order.setProductName(product.getName());
        order.setQuantity(quantity);
        order.setTotalPrice(totalPrice);
        order.setOrderTimestamp(LocalDateTime.now());
        
        log.info("Order created successfully: Order ID {}, Total Price {}", order.getOrderId(), order.getTotalPrice());
        return order;
    }
}