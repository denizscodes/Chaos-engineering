package com.caraopt.order.repository;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class OutboxRepository {
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class OutboxRecord {
        private final long id;
        private final String orderId;
        private final String eventType;
        private final Object payload;
        private final String createdAt;
        private final String status;

        public OutboxRecord(long id, String orderId, String eventType, Object payload, String createdAt, String status) {
            this.id = id;
            this.orderId = orderId;
            this.eventType = eventType;
            this.payload = payload;
            this.createdAt = createdAt;
            this.status = status;
        }

        public long getId() { return id; }
        public String getOrderId() { return orderId; }
        public String getEventType() { return eventType; }
        public Object getPayload() { return payload; }
        public String getCreatedAt() { return createdAt; }
        public String getStatus() { return status; }
    }

    private final AtomicLong counter = new AtomicLong(1);
    private final Map<String, List<OutboxRecord>> outboxByOrder = new ConcurrentHashMap<>();

    public synchronized OutboxRecord append(String orderId, String eventType, Object payload) {
        long id = counter.getAndIncrement();
        String now = Instant.now().toString();
        OutboxRecord record = new OutboxRecord(id, orderId, eventType, payload, now, "PENDING");
        outboxByOrder.computeIfAbsent(orderId, k -> new ArrayList<>()).add(record);
        return record;
    }

    public List<OutboxRecord> findByOrderId(String orderId) {
        return outboxByOrder.getOrDefault(orderId, Collections.emptyList());
    }

    public synchronized void reset() {
        outboxByOrder.clear();
        counter.set(1);
    }
}
