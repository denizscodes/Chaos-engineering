package com.caraopt.inventory;

import com.caraopt.common.dto.CompensateStockRequest;
import com.caraopt.common.dto.CompensateStockResponse;
import com.caraopt.common.dto.ReserveStockRequest;
import com.caraopt.common.dto.ReserveStockResponse;
import com.caraopt.common.model.StockItem;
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
public class InventoryContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void resetState() {
        restTemplate.postForEntity("/reset", null, Map.class);
    }

    @Test
    void testInventoryHealth() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("ok", res.getBody().get("status"));
    }

    @Test
    void testListAndGetStock() {
        ResponseEntity<List> res = restTemplate.getForEntity("/inventory", List.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().size() >= 5);

        ResponseEntity<StockItem> resItem = restTemplate.getForEntity("/inventory/prod-1", StockItem.class);
        assertEquals(HttpStatus.OK, resItem.getStatusCode());
        assertNotNull(resItem.getBody());
        assertEquals("prod-1", resItem.getBody().getProductId());
        assertEquals(10, resItem.getBody().getAvailableQty());
        assertEquals(0, resItem.getBody().getReservedQty());
    }

    @Test
    void testReserveStockSuccess() {
        ReserveStockRequest req = new ReserveStockRequest("ord-test-101", List.of(
                new ReserveStockRequest.Item("prod-1", 2),
                new ReserveStockRequest.Item("prod-2", 5)
        ));

        ResponseEntity<ReserveStockResponse> res = restTemplate.postForEntity("/inventory/reserve", req, ReserveStockResponse.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertTrue(res.getBody().isSuccess());
        assertEquals(2, res.getBody().getReservedItems().size());

        // Verify stock updated
        StockItem stock1 = restTemplate.getForEntity("/inventory/prod-1", StockItem.class).getBody();
        assertEquals(8, stock1.getAvailableQty());
        assertEquals(2, stock1.getReservedQty());
    }

    @Test
    void testReserveStockInsufficientFailure() {
        ReserveStockRequest req = new ReserveStockRequest("ord-test-102", List.of(
                new ReserveStockRequest.Item("prod-1", 999)
        ));

        ResponseEntity<ReserveStockResponse> res = restTemplate.postForEntity("/inventory/reserve", req, ReserveStockResponse.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertFalse(res.getBody().isSuccess());

        // Stock invariant: not changed
        StockItem stock1 = restTemplate.getForEntity("/inventory/prod-1", StockItem.class).getBody();
        assertEquals(10, stock1.getAvailableQty());
        assertEquals(0, stock1.getReservedQty());
    }

    @Test
    void testCompensateStock() {
        String orderId = "ord-test-103";
        ReserveStockRequest req = new ReserveStockRequest(orderId, List.of(
                new ReserveStockRequest.Item("prod-3", 4)
        ));
        restTemplate.postForEntity("/inventory/reserve", req, ReserveStockResponse.class);

        CompensateStockRequest compReq = new CompensateStockRequest(orderId, List.of(
                new ReserveStockRequest.Item("prod-3", 4)
        ));
        ResponseEntity<CompensateStockResponse> compRes = restTemplate.postForEntity("/inventory/compensate", compReq, CompensateStockResponse.class);
        assertEquals(HttpStatus.OK, compRes.getStatusCode());
        assertTrue(compRes.getBody().isSuccess());

        // Restored
        StockItem stock3 = restTemplate.getForEntity("/inventory/prod-3", StockItem.class).getBody();
        assertEquals(30, stock3.getAvailableQty());
        assertEquals(0, stock3.getReservedQty());
    }
}
