package com.caraopt.product.controller;

import com.caraopt.common.model.Product;
import com.caraopt.product.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class ProductController {
    private final ProductRepository productRepository;

    public ProductController(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @GetMapping("/health")
    public Map<String, String> healthCheck() {
        return Map.of("status", "ok", "service", "product-service");
    }

    @GetMapping("/products")
    public List<Product> listProducts() {
        return productRepository.findAll();
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable String id) {
        return productRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/products")
    public ResponseEntity<?> createProduct(@RequestBody Product product) {
        if (product.getId() == null || product.getId().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Product ID cannot be empty"));
        }
        if (productRepository.existsById(product.getId())) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Product ID already exists"));
        }
        Product saved = productRepository.save(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        productRepository.reset();
        return Map.of("status", "reset", "service", "product-service");
    }
}
