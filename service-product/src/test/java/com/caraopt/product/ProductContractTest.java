package com.caraopt.product;

import com.caraopt.common.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class ProductContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void resetState() {
        restTemplate.postForEntity("/reset", null, Map.class);
    }

    @Test
    void testProductHealth() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("ok", res.getBody().get("status"));
        assertEquals("product-service", res.getBody().get("service"));
    }

    @Test
    void testListProducts() {
        ResponseEntity<List> res = restTemplate.getForEntity("/products", List.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().size() >= 5);
    }

    @Test
    void testGetProductByIdSuccess() {
        ResponseEntity<Product> res = restTemplate.getForEntity("/products/prod-1", Product.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals("prod-1", res.getBody().getId());
        assertEquals(25000.0, res.getBody().getPrice());
    }

    @Test
    void testGetProductByIdNotFound() {
        ResponseEntity<Product> res = restTemplate.getForEntity("/products/non-existent-id", Product.class);
        assertEquals(HttpStatus.NOT_FOUND, res.getStatusCode());
    }

    @Test
    void testCreateProductSuccess() {
        Product newProduct = new Product("prod-test-99", "Test Donanım", "Test ürün", 750.0, "test");
        ResponseEntity<Product> res = restTemplate.postForEntity("/products", newProduct, Product.class);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals("prod-test-99", res.getBody().getId());
    }

    @Test
    void testCreateDuplicateProductConflict() {
        Product duplicate = new Product("prod-1", "Duplicate Laptop", "Tekrar", 20000.0, "electronics");
        ResponseEntity<Map> res = restTemplate.postForEntity("/products", duplicate, Map.class);
        assertEquals(HttpStatus.CONFLICT, res.getStatusCode());
    }
}
