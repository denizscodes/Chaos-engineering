package com.caraopt.order.controller;

import com.caraopt.common.dto.OrderCreateRequest;
import com.caraopt.common.dto.OrderResponse;
import com.caraopt.order.repository.OrderRepository;
import com.caraopt.order.repository.OutboxRepository;
import com.caraopt.order.saga.OrderSagaOrchestrator;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
public class OrderController {
    private final OrderRepository orderRepository;
    private final OutboxRepository outboxRepository;
    private final OrderSagaOrchestrator sagaOrchestrator;

    public OrderController(OrderRepository orderRepository, OutboxRepository outboxRepository, OrderSagaOrchestrator sagaOrchestrator) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.sagaOrchestrator = sagaOrchestrator;
    }

    @GetMapping("/health")
    public Map<String, String> healthCheck() {
        return Map.of("status", "ok", "service", "order-service");
    }

    @PostMapping("/orders")
    public ResponseEntity<OrderResponse> createOrder(@RequestBody OrderCreateRequest request, HttpServletRequest httpRequest) {
        String traceId = httpRequest.getHeader("X-Trace-ID");
        OrderResponse response = sagaOrchestrator.executeOrderSaga(request, traceId);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/orders/{orderId}")
    public ResponseEntity<OrderResponse> getOrder(@PathVariable String orderId) {
        return orderRepository.findById(orderId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/orders")
    public List<OrderResponse> listOrders() {
        return orderRepository.findAll();
    }

    @GetMapping("/orders/{orderId}/outbox")
    public List<OutboxRepository.OutboxRecord> getOutbox(@PathVariable String orderId) {
        return outboxRepository.findByOrderId(orderId);
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        orderRepository.reset();
        outboxRepository.reset();
        return Map.of("status", "reset", "service", "order-service");
    }
}
