package com.example.order.client;

import com.example.common.dto.ProductDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Component
public class ProductServiceClient {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceClient.class);
    private final RestTemplate restTemplate;

    @Value("${product.service.url}")
    private String productServiceUrl;

    public ProductServiceClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public ProductDTO getProductById(Long productId) {
        String url = productServiceUrl + "/" + productId;
        try {
            log.info("Calling product service at URL: {}", url);
            return restTemplate.getForObject(url, ProductDTO.class);
        } catch (HttpClientErrorException.NotFound notFound) {
            log.warn("Product not found from remote service for ID: {}", productId);
            return null;
        } catch (ResourceAccessException ex) {
            log.error("Error connecting to product service at URL: {}. Message: {}", url, ex.getMessage());
            return null;
        } catch (Exception e) {
            log.error("An unexpected error occurred while calling product service for ID: {}", productId, e);
            return null;
        }
    }
}