package com.example.product.controller;

import com.example.common.dto.ProductDTO;
import com.example.product.service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductDTO> getProductById(@PathVariable Long id) {
        log.info("Received request for product ID: {}", id);
        ProductDTO product = productService.findProductById(id);
        if (product != null) {
            return ResponseEntity.ok(product);
        } else {
            log.warn("Product with ID: {} not found", id);
            return ResponseEntity.notFound().build();
        }
    }
}