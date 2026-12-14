package com.caraopt.cart;

import com.caraopt.common.model.Cart;
import com.caraopt.common.model.CartItem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CartContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void resetState() {
        restTemplate.postForEntity("/reset", null, Map.class);
    }

    @Test
    void testCartHealth() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("ok", res.getBody().get("status"));
    }

    @Test
    void testCartEmptyInitially() {
        String userId = "user-alice";
        ResponseEntity<Cart> res = restTemplate.getForEntity("/cart/" + userId, Cart.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals(userId, res.getBody().getUserId());
        assertTrue(res.getBody().getItems().isEmpty());
        assertEquals(0.0, res.getBody().getTotalAmount());
    }

    @Test
    void testCartAddAndAggregateItems() {
        String userId = "user-bob";
        CartItem item1 = new CartItem("prod-1", 1, 25000.0);
        ResponseEntity<Cart> res1 = restTemplate.postForEntity("/cart/" + userId + "/items", item1, Cart.class);
        assertEquals(HttpStatus.OK, res1.getStatusCode());
        assertEquals(1, res1.getBody().getItems().size());
        assertEquals(25000.0, res1.getBody().getTotalAmount());

        CartItem item2 = new CartItem("prod-2", 2, 450.0);
        ResponseEntity<Cart> res2 = restTemplate.postForEntity("/cart/" + userId + "/items", item2, Cart.class);
        assertEquals(HttpStatus.OK, res2.getStatusCode());
        assertEquals(2, res2.getBody().getItems().size());
        assertEquals(25900.0, res2.getBody().getTotalAmount());
    }

    @Test
    void testCartRemoveItem() {
        String userId = "user-charlie";
        restTemplate.postForEntity("/cart/" + userId + "/items", new CartItem("prod-1", 1, 25000.0), Cart.class);
        restTemplate.postForEntity("/cart/" + userId + "/items", new CartItem("prod-2", 1, 450.0), Cart.class);

        restTemplate.delete("/cart/" + userId + "/items/prod-2");

        ResponseEntity<Cart> res = restTemplate.getForEntity("/cart/" + userId, Cart.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(1, res.getBody().getItems().size());
        assertEquals("prod-1", res.getBody().getItems().get(0).getProductId());
    }

    @Test
    void testCartClear() {
        String userId = "user-dave";
        restTemplate.postForEntity("/cart/" + userId + "/items", new CartItem("prod-3", 2, 1200.0), Cart.class);

        restTemplate.delete("/cart/" + userId);

        ResponseEntity<Cart> res = restTemplate.getForEntity("/cart/" + userId, Cart.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(res.getBody().getItems().isEmpty());
    }
}
