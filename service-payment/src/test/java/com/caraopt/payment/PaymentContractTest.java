package com.caraopt.payment;

import com.caraopt.common.dto.PaymentRequest;
import com.caraopt.common.dto.PaymentResponse;
import com.caraopt.common.model.PaymentStatus;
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
public class PaymentContractTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @BeforeEach
    void resetState() {
        restTemplate.postForEntity("/reset", null, Map.class);
    }

    @Test
    void testPaymentHealth() {
        ResponseEntity<Map> res = restTemplate.getForEntity("/health", Map.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("ok", res.getBody().get("status"));
    }

    @Test
    void testPaymentChargeSuccess() {
        PaymentRequest req = new PaymentRequest("ord-pay-1", 2500.0, "idem-key-101", "cust-1");
        ResponseEntity<PaymentResponse> res = restTemplate.postForEntity("/payment/charge", req, PaymentResponse.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertNotNull(res.getBody());
        assertEquals(PaymentStatus.SUCCESS, res.getBody().getStatus());
        assertEquals("ord-pay-1", res.getBody().getOrderId());
        assertEquals(2500.0, res.getBody().getAmount());
    }

    @Test
    void testPaymentStrictIdempotency() {
        PaymentRequest req = new PaymentRequest("ord-pay-2", 1200.0, "idem-unique-key-202", "cust-2");

        // First charge
        ResponseEntity<PaymentResponse> res1 = restTemplate.postForEntity("/payment/charge", req, PaymentResponse.class);
        assertEquals(HttpStatus.OK, res1.getStatusCode());
        String paymentId1 = res1.getBody().getPaymentId();

        // Second charge with SAME idempotency key (mükerrer istek)
        ResponseEntity<PaymentResponse> res2 = restTemplate.postForEntity("/payment/charge", req, PaymentResponse.class);
        assertEquals(HttpStatus.OK, res2.getStatusCode());
        String paymentId2 = res2.getBody().getPaymentId();

        // Invariant: Exact same payment id returned, zero duplicate charges!
        assertEquals(paymentId1, paymentId2);
        assertTrue(res2.getBody().getMessage().contains("İdempotent yanıt"));

        // Verify ledger has only 1 record
        ResponseEntity<List> historyRes = restTemplate.getForEntity("/payment/order/ord-pay-2", List.class);
        assertEquals(1, historyRes.getBody().size());
    }

    @Test
    void testPaymentSimulatedFailure() {
        PaymentRequest req = new PaymentRequest("ord-pay-3", 99999.0, "idem-fail-303", "cust-3");
        ResponseEntity<PaymentResponse> res = restTemplate.postForEntity("/payment/charge", req, PaymentResponse.class);
        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals(PaymentStatus.FAILED, res.getBody().getStatus());
        assertTrue(res.getBody().getMessage().contains("reddedildi"));
    }
}
