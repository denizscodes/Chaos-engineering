package com.caraopt.dashboard.service;

import com.caraopt.common.dto.OrderCreateRequest;
import com.caraopt.common.dto.OrderResponse;
import com.caraopt.common.model.OrderItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class LoadGeneratorService {
    private static final Logger log = LoggerFactory.getLogger(LoadGeneratorService.class);

    private final RestTemplate restTemplate;

    @Value("${caraopt.order-url:http://localhost:8005}")
    private String orderUrl;

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicInteger targetTps = new AtomicInteger(25);
    private final AtomicLong totalSent = new AtomicLong(0);
    private final AtomicLong successful = new AtomicLong(0);
    private final AtomicLong failed = new AtomicLong(0);

    private ScheduledExecutorService executor;

    public LoadGeneratorService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public synchronized Map<String, Object> startLoad(int tps) {
        if (running.get()) {
            stopLoad();
        }

        targetTps.set(Math.max(1, Math.min(100, tps)));
        running.set(true);

        executor = Executors.newScheduledThreadPool(4);
        long periodMicros = 1_000_000L / targetTps.get();

        executor.scheduleAtFixedRate(this::sendSingleOrder, 0, periodMicros, TimeUnit.MICROSECONDS);
        log.info("Sentetik yük başlatıldı: {} TPS", targetTps.get());

        return getStats();
    }

    public synchronized Map<String, Object> stopLoad() {
        if (running.get()) {
            running.set(false);
            if (executor != null) {
                executor.shutdownNow();
            }
            log.info("Sentetik yük durduruldu.");
        }
        return getStats();
    }

    private void sendSingleOrder() {
        if (!running.get()) return;

        totalSent.incrementAndGet();
        try {
            OrderCreateRequest req = new OrderCreateRequest(
                    "user-load-" + UUID.randomUUID().toString().substring(0, 6),
                    List.of(
                            new OrderItem("prod-1", 1, 25000.0),
                            new OrderItem("prod-2", 2, 450.0)
                    ),
                    "idem-load-" + UUID.randomUUID().toString().substring(0, 8)
            );

            ResponseEntity<OrderResponse> res = restTemplate.postForEntity(orderUrl + "/orders", req, OrderResponse.class);
            if (res.getStatusCode().is2xxSuccessful() && res.getBody() != null) {
                if ("CONFIRMED".equals(res.getBody().getStatus().name())) {
                    successful.incrementAndGet();
                } else {
                    failed.incrementAndGet();
                }
            } else {
                failed.incrementAndGet();
            }
        } catch (Exception e) {
            failed.incrementAndGet();
        }
    }

    public Map<String, Object> getStats() {
        return Map.of(
                "running", running.get(),
                "target_tps", targetTps.get(),
                "total_sent", totalSent.get(),
                "successful", successful.get(),
                "failed", failed.get()
        );
    }
}
