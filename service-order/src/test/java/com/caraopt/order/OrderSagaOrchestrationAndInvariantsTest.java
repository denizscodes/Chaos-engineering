package com.caraopt.order;

import com.caraopt.common.dto.*;
import com.caraopt.common.model.OrderItem;
import com.caraopt.common.model.OrderStatus;
import com.caraopt.common.model.PaymentStatus;
import com.caraopt.order.repository.OrderRepository;
import com.caraopt.order.repository.OutboxRepository;
import com.caraopt.order.saga.OrderSagaOrchestrator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@SpringBootTest
public class OrderSagaOrchestrationAndInvariantsTest {

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OutboxRepository outboxRepository;

    @Autowired
    private OrderSagaOrchestrator sagaOrchestrator;

    private MockRestServiceServer mockServer;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        orderRepository.reset();
        outboxRepository.reset();

        RestTemplate restTemplate = (RestTemplate) ReflectionTestUtils.getField(sagaOrchestrator, "restTemplate");
        assertNotNull(restTemplate);
        mockServer = MockRestServiceServer.createServer(restTemplate);
    }

    @Test
    void testSagaHappyPath() throws Exception {
        // 1. Mock Inventory reserve -> SUCCESS
        ReserveStockResponse invRes = new ReserveStockResponse("dummy", true, "Reserved", List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(invRes), MediaType.APPLICATION_JSON));

        // 2. Mock Payment charge -> SUCCESS
        PaymentResponse payRes = new PaymentResponse("pay-101", "dummy", 50000.0, PaymentStatus.SUCCESS, "idem-1", "Success");
        mockServer.expect(requestTo("http://localhost:8004/payment/charge"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(payRes), MediaType.APPLICATION_JSON));

        // 3. Mock Inventory commit
        mockServer.expect(requestTo(org.hamcrest.Matchers.startsWith("http://localhost:8003/inventory/commit/")))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

        OrderCreateRequest req = new OrderCreateRequest("user-happy", List.of(
                new OrderItem("prod-1", 2, 25000.0)
        ), "idem-happy-1");

        OrderResponse order = sagaOrchestrator.executeOrderSaga(req, "trace-1");

        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertEquals(50000.0, order.getTotalAmount());
        mockServer.verify();

        // Invariant: Verify Outbox Log
        List<OutboxRepository.OutboxRecord> outbox = outboxRepository.findByOrderId(order.getOrderId());
        List<String> eventTypes = outbox.stream().map(OutboxRepository.OutboxRecord::getEventType).toList();
        assertTrue(eventTypes.contains("OrderCreated"));
        assertTrue(eventTypes.contains("InventoryReserved"));
        assertTrue(eventTypes.contains("PaymentInitiated"));
        assertTrue(eventTypes.contains("OrderConfirmed"));
    }

    @Test
    void testSagaInsufficientStockFailsSafely() throws Exception {
        // Mock Inventory reserve -> FAILURE
        ReserveStockResponse invRes = new ReserveStockResponse("dummy", false, "Yetersiz stok.", List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(invRes), MediaType.APPLICATION_JSON));

        OrderCreateRequest req = new OrderCreateRequest("user-fail-stock", List.of(
                new OrderItem("prod-1", 9999, 25000.0)
        ), "idem-fail-stock");

        OrderResponse order = sagaOrchestrator.executeOrderSaga(req, "trace-2");

        assertEquals(OrderStatus.FAILED, order.getStatus());
        assertTrue(order.getErrorMessage().contains("Yetersiz stok"));
        mockServer.verify();

        // Outbox check
        List<OutboxRepository.OutboxRecord> outbox = outboxRepository.findByOrderId(order.getOrderId());
        List<String> eventTypes = outbox.stream().map(OutboxRepository.OutboxRecord::getEventType).toList();
        assertTrue(eventTypes.contains("OrderCreated"));
        assertTrue(eventTypes.contains("StockReservationFailed"));
        assertFalse(eventTypes.contains("OrderConfirmed"));
    }

    @Test
    void testSagaPaymentFailureTriggersCompensation() throws Exception {
        // 1. Mock Inventory reserve -> SUCCESS
        ReserveStockResponse invRes = new ReserveStockResponse("dummy", true, "Reserved", List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(invRes), MediaType.APPLICATION_JSON));

        // 2. Mock Payment charge -> FAILED
        PaymentResponse payRes = new PaymentResponse("pay-fail", "dummy", 99999.0, PaymentStatus.FAILED, "idem-fail", "Bakiye yetersiz");
        mockServer.expect(requestTo("http://localhost:8004/payment/charge"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(payRes), MediaType.APPLICATION_JSON));

        // 3. Mock Inventory compensate -> Compensating transaction
        CompensateStockResponse compRes = new CompensateStockResponse("dummy", true, List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/compensate"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(compRes), MediaType.APPLICATION_JSON));

        OrderCreateRequest req = new OrderCreateRequest("user-comp", List.of(
                new OrderItem("prod-2", 5, 99999.0)
        ), "idem-comp");

        OrderResponse order = sagaOrchestrator.executeOrderSaga(req, "trace-3");

        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        mockServer.verify();

        // Outbox check
        List<OutboxRepository.OutboxRecord> outbox = outboxRepository.findByOrderId(order.getOrderId());
        List<String> eventTypes = outbox.stream().map(OutboxRepository.OutboxRecord::getEventType).toList();
        assertTrue(eventTypes.contains("InventoryReserved"));
        assertTrue(eventTypes.contains("OrderCancelledWithCompensation"));
        assertFalse(eventTypes.contains("OrderConfirmed"));
    }

    @Test
    void testSagaPaymentTimeoutPreservesPaymentPending() throws Exception {
        // 1. Mock Inventory reserve -> SUCCESS
        ReserveStockResponse invRes = new ReserveStockResponse("dummy", true, "Reserved", List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(invRes), MediaType.APPLICATION_JSON));

        // 2. Mock Payment timeout / gateway timeout
        mockServer.expect(requestTo("http://localhost:8004/payment/charge"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withGatewayTimeout());

        OrderCreateRequest req = new OrderCreateRequest("user-timeout", List.of(
                new OrderItem("prod-3", 1, 1200.0)
        ), "idem-timeout");

        OrderResponse order = sagaOrchestrator.executeOrderSaga(req, "trace-4");

        // CRITICAL INVARIANT: "Zaman aşımı tek başına ödeme başarısı sayılmaz. Ödeme bekliyor durumunda kalır."
        assertEquals(OrderStatus.PAYMENT_PENDING, order.getStatus());
        mockServer.verify();

        List<OutboxRepository.OutboxRecord> outbox = outboxRepository.findByOrderId(order.getOrderId());
        List<String> eventTypes = outbox.stream().map(OutboxRepository.OutboxRecord::getEventType).toList();
        assertTrue(eventTypes.contains("PaymentSuspendedDueToTimeout"));
        assertFalse(eventTypes.contains("OrderConfirmed"));
    }

    @Test
    void testTransactionalOutboxAtomicityInvariant() throws Exception {
        ReserveStockResponse invRes = new ReserveStockResponse("dummy", false, "Yetersiz", List.of());
        mockServer.expect(requestTo("http://localhost:8003/inventory/reserve"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(mapper.writeValueAsString(invRes), MediaType.APPLICATION_JSON));

        OrderCreateRequest req = new OrderCreateRequest("user-atom", List.of(
                new OrderItem("prod-1", 1, 25000.0)
        ), "idem-atom");

        OrderResponse order = sagaOrchestrator.executeOrderSaga(req, "trace-atom");

        assertNotNull(order.getOrderId());
        List<OutboxRepository.OutboxRecord> outbox = outboxRepository.findByOrderId(order.getOrderId());
        assertFalse(outbox.isEmpty());
        assertEquals("OrderCreated", outbox.get(0).getEventType());
    }
}
