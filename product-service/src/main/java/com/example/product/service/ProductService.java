package com.example.product.service;

import com.example.common.dto.ProductDTO;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProductService {
    private final Map<Long, ProductDTO> productDatabase = new ConcurrentHashMap<>();

    @PostConstruct
    private void init() {
        productDatabase.put(101L, new ProductDTO(101L, "Spring Boot in Action", new BigDecimal("79.99")));
        productDatabase.put(102L, new ProductDTO(102L, "Microservices with Spring Cloud", new BigDecimal("99.50")));
        productDatabase.put(103L, new ProductDTO(103L, "Learning Docker", new BigDecimal("55.00")));
    }

    public ProductDTO findProductById(Long id) {
        // Simulate database lookup delay
        try {
            Thread.sleep(10); // 10ms delay
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return productDatabase.get(id);
    }
}