package com.caraopt.payment.repository;

import com.caraopt.common.dto.PaymentResponse;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class PaymentRepository {
    private final Map<String, PaymentResponse> idempotencyStore = new ConcurrentHashMap<>();
    private final Map<String, List<PaymentResponse>> orderLedger = new ConcurrentHashMap<>();

    public Optional<PaymentResponse> findByIdempotencyKey(String key) {
        return Optional.ofNullable(idempotencyStore.get(key));
    }

    public synchronized PaymentResponse save(PaymentResponse payment) {
        idempotencyStore.put(payment.getIdempotencyKey(), payment);
        orderLedger.computeIfAbsent(payment.getOrderId(), k -> new ArrayList<>()).add(payment);
        return payment;
    }

    public List<PaymentResponse> findByOrderId(String orderId) {
        return orderLedger.getOrDefault(orderId, Collections.emptyList());
    }

    public synchronized void reset() {
        idempotencyStore.clear();
        orderLedger.clear();
    }
}
