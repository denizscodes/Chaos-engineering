package com.caraopt.order.saga;

import com.caraopt.common.dto.*;
import com.caraopt.common.model.OrderItem;
import com.caraopt.common.model.OrderStatus;
import com.caraopt.common.model.PaymentStatus;
import com.caraopt.order.repository.OrderRepository;
import com.caraopt.order.repository.OutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class OrderSagaOrchestrator {
    private static final Logger log = LoggerFactory.getLogger(OrderSagaOrchestrator.class);

    private final OrderRepository orderRepository;
    private final OutboxRepository outboxRepository;
    private final RestTemplate restTemplate;

    @Value("${caraopt.inventory-url:http://localhost:8003}")
    private String inventoryUrl;

    @Value("${caraopt.payment-url:http://localhost:8004}")
    private String paymentUrl;

    public OrderSagaOrchestrator(OrderRepository orderRepository, OutboxRepository outboxRepository, RestTemplateBuilder builder) {
        this.orderRepository = orderRepository;
        this.outboxRepository = outboxRepository;
        this.restTemplate = builder
                .setConnectTimeout(Duration.ofMillis(2000))
                .setReadTimeout(Duration.ofMillis(3000))
                .build();
    }

    public OrderResponse executeOrderSaga(OrderCreateRequest request, String traceId) {
        String orderId = "ord-" + UUID.randomUUID().toString().substring(0, 10);
        String idempotencyKey = (request.getIdempotencyKey() != null && !request.getIdempotencyKey().isBlank())
                ? request.getIdempotencyKey()
                : "idem-" + orderId;

        double totalAmount = request.getItems().stream()
                .mapToDouble(i -> i.getPrice() * i.getQuantity())
                .sum();
        totalAmount = Math.round(totalAmount * 100.0) / 100.0;

        String now = Instant.now().toString();

        // -------------------------------------------------------------
        // Step 1: Create Order & Outbox Record Atomically (Status: CREATED)
        // -------------------------------------------------------------
        OrderResponse order = new OrderResponse(
                orderId,
                request.getUserId(),
                request.getItems(),
                totalAmount,
                OrderStatus.CREATED,
                idempotencyKey,
                now,
                null
        );
        orderRepository.save(order);
        outboxRepository.append(orderId, "OrderCreated", order);
        log.info("Saga [{}]: Order created atomically with outbox log.", orderId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Trace-ID", traceId != null ? traceId : UUID.randomUUID().toString());

        // -------------------------------------------------------------
        // Step 2: Reserve Stock (Inventory Service)
        // -------------------------------------------------------------
        List<ReserveStockRequest.Item> reserveItems = request.getItems().stream()
                .map(i -> new ReserveStockRequest.Item(i.getProductId(), i.getQuantity()))
                .collect(Collectors.toList());
        ReserveStockRequest reserveReq = new ReserveStockRequest(orderId, reserveItems);

        try {
            HttpEntity<ReserveStockRequest> entity = new HttpEntity<>(reserveReq, headers);
            ResponseEntity<ReserveStockResponse> res = restTemplate.postForEntity(
                    inventoryUrl + "/inventory/reserve", entity, ReserveStockResponse.class);

            ReserveStockResponse invData = res.getBody();
            if (invData == null || !invData.isSuccess()) {
                String errMsg = invData != null ? invData.getMessage() : "Stok yetersiz.";
                log.warn("Saga [{}]: Stock reservation failed: {}", orderId, errMsg);
                orderRepository.updateStatus(orderId, OrderStatus.FAILED, errMsg);
                outboxRepository.append(orderId, "StockReservationFailed", Map.of("error", errMsg));
                order.setStatus(OrderStatus.FAILED);
                order.setErrorMessage(errMsg);
                return order;
            }

            // Stock reserved
            orderRepository.updateStatus(orderId, OrderStatus.INVENTORY_RESERVED, null);
            outboxRepository.append(orderId, "InventoryReserved", invData);
            order.setStatus(OrderStatus.INVENTORY_RESERVED);
            log.info("Saga [{}]: Stock reserved successfully.", orderId);

        } catch (Exception e) {
            String errMsg = "Stok servisi bağlantı hatası: " + e.getMessage();
            log.error("Saga [{}]: {}", orderId, errMsg);
            orderRepository.updateStatus(orderId, OrderStatus.FAILED, errMsg);
            outboxRepository.append(orderId, "InventoryServiceUnreachable", Map.of("error", e.getMessage()));
            order.setStatus(OrderStatus.FAILED);
            order.setErrorMessage(errMsg);
            return order;
        }

        // -------------------------------------------------------------
        // Step 3: Process Payment (Simulated Payment Service)
        // -------------------------------------------------------------
        orderRepository.updateStatus(orderId, OrderStatus.PAYMENT_PENDING, null);
        outboxRepository.append(orderId, "PaymentInitiated", Map.of("amount", totalAmount, "idempotency_key", idempotencyKey));
        order.setStatus(OrderStatus.PAYMENT_PENDING);

        PaymentRequest payReq = new PaymentRequest(orderId, totalAmount, idempotencyKey, request.getUserId());
        HttpEntity<PaymentRequest> payEntity = new HttpEntity<>(payReq, headers);

        PaymentResponse payData;
        try {
            ResponseEntity<PaymentResponse> payRes = restTemplate.postForEntity(
                    paymentUrl + "/payment/charge", payEntity, PaymentResponse.class);
            payData = payRes.getBody();
        } catch (ResourceAccessException | HttpStatusCodeException timeoutOrConnErr) {
            // CRITICAL INVARIANT: Timeout or network drop is NEVER considered success!
            // Order stays in PAYMENT_PENDING for reconciliation/investigation.
            String errMsg = "Ödeme servisi zaman aşımı / kesinti: " + timeoutOrConnErr.getMessage();
            log.error("Saga [{}]: {} -> Status stays PAYMENT_PENDING.", orderId, errMsg);
            orderRepository.updateStatus(orderId, OrderStatus.PAYMENT_PENDING, errMsg);
            outboxRepository.append(orderId, "PaymentSuspendedDueToTimeout", Map.of("error", timeoutOrConnErr.getMessage()));
            order.setStatus(OrderStatus.PAYMENT_PENDING);
            order.setErrorMessage(errMsg);
            return order;
        } catch (Exception generalErr) {
            String errMsg = "Ödeme servisi hatası: " + generalErr.getMessage();
            log.error("Saga [{}]: {}", orderId, errMsg);
            orderRepository.updateStatus(orderId, OrderStatus.PAYMENT_PENDING, errMsg);
            outboxRepository.append(orderId, "PaymentError", Map.of("error", generalErr.getMessage()));
            order.setStatus(OrderStatus.PAYMENT_PENDING);
            order.setErrorMessage(errMsg);
            return order;
        }

        // -------------------------------------------------------------
        // Step 4: Evaluate Payment Result
        // -------------------------------------------------------------
        if (payData != null && payData.getStatus() == PaymentStatus.SUCCESS) {
            // Success: Commit stock and confirm order
            try {
                restTemplate.postForEntity(inventoryUrl + "/inventory/commit/" + orderId, new HttpEntity<>(headers), Map.class);
            } catch (Exception commitErr) {
                log.warn("Saga [{}]: Stock commit notification warning: {}", orderId, commitErr.getMessage());
            }

            orderRepository.updateStatus(orderId, OrderStatus.CONFIRMED, null);
            outboxRepository.append(orderId, "OrderConfirmed", Map.of("payment_id", payData.getPaymentId()));
            order.setStatus(OrderStatus.CONFIRMED);
            log.info("Saga [{}]: Order confirmed successfully!", orderId);
            return order;
        } else {
            // Failure: Trigger COMPENSATING TRANSACTION (Release reserved stock)
            log.warn("Saga [{}]: Payment failed. Triggering compensation...", orderId);
            try {
                CompensateStockRequest compReq = new CompensateStockRequest(orderId, reserveItems);
                restTemplate.postForEntity(inventoryUrl + "/inventory/compensate", new HttpEntity<>(compReq, headers), CompensateStockResponse.class);
            } catch (Exception compErr) {
                log.error("Saga [{}]: Compensation failed: {}", orderId, compErr.getMessage());
            }

            String errMsg = payData != null ? payData.getMessage() : "Ödeme başarısız oldu.";
            orderRepository.updateStatus(orderId, OrderStatus.CANCELLED, errMsg);
            outboxRepository.append(orderId, "OrderCancelledWithCompensation", Map.of("reason", errMsg));
            order.setStatus(OrderStatus.CANCELLED);
            order.setErrorMessage(errMsg);
            return order;
        }
    }
}
