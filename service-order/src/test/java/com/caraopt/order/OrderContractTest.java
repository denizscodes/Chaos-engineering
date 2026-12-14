package com.caraopt.order;

import com.caraopt.common.dto.OrderResponse;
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
public class OrderContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void resetState() {
        restTemplate.postForEntity("/reset", null, Map.class);
    }

    @Test
    void testOrderHealth() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("ok", res.getBody().get("status"));
    }

    @Test
    void testOrderListingEmptyInitially() {
        ResponseEntity<List> res = restTemplate.getForEntity("/orders", List.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
    }

    @Test
    void testOrderNotFound() {
        ResponseEntity<OrderResponse> res = restTemplate.getForEntity("/orders/non-existent-id", OrderResponse.class);
        assertEquals(HttpStatus.NOT_FOUND, res.getStatusCode());
    }
}
