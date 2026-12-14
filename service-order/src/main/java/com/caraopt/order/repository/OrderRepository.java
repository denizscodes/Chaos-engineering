package com.caraopt.order.repository;

import com.caraopt.common.dto.OrderResponse;
import com.caraopt.common.model.OrderStatus;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class OrderRepository {
    private final Map<String, OrderResponse> orderStorage = new ConcurrentHashMap<>();

    public synchronized OrderResponse save(OrderResponse order) {
        orderStorage.put(order.getOrderId(), order);
        return order;
    }

    public Optional<OrderResponse> findById(String orderId) {
        return Optional.ofNullable(orderStorage.get(orderId));
    }

    public List<OrderResponse> findAll() {
        return new ArrayList<>(orderStorage.values());
    }

    public synchronized void updateStatus(String orderId, OrderStatus status, String errorMessage) {
        OrderResponse order = orderStorage.get(orderId);
        if (order != null) {
            order.setStatus(status);
            if (errorMessage != null) {
                order.setErrorMessage(errorMessage);
            }
        }
    }

    public synchronized void reset() {
        orderStorage.clear();
    }
}
