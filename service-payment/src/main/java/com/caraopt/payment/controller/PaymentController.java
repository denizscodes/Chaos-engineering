package com.caraopt.payment.controller;

import com.caraopt.common.dto.FaultConfig;
import com.caraopt.common.dto.PaymentRequest;
import com.caraopt.common.dto.PaymentResponse;
import com.caraopt.common.model.PaymentStatus;
import com.caraopt.payment.repository.PaymentRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@RestController
public class PaymentController {
    private final PaymentRepository paymentRepository;

    private final AtomicBoolean forceTimeout = new AtomicBoolean(false);
    private final AtomicBoolean forceFailure = new AtomicBoolean(false);
    private final AtomicReference<Double> delaySeconds = new AtomicReference<>(0.0);
    private final AtomicBoolean serviceUnavailable = new AtomicBoolean(false);

    public PaymentController(PaymentRepository paymentRepository) {
        this.paymentRepository = paymentRepository;
    }

    @GetMapping("/health")
    public ResponseEntity<?> healthCheck() {
        if (serviceUnavailable.get()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("error", "Payment service is down"));
        }
        return ResponseEntity.ok(Map.of("status", "ok", "service", "payment-service"));
    }

    @PostMapping("/fault-config")
    public Map<String, Object> updateFaultConfig(@RequestBody FaultConfig config) {
        if (config.getForceTimeout() != null) forceTimeout.set(config.getForceTimeout());
        if (config.getForceFailure() != null) forceFailure.set(config.getForceFailure());
        if (config.getDelaySeconds() != null) delaySeconds.set(config.getDelaySeconds());
        if (config.getServiceUnavailable() != null) serviceUnavailable.set(config.getServiceUnavailable());

        return Map.of(
                "force_timeout", forceTimeout.get(),
                "force_failure", forceFailure.get(),
                "delay_seconds", delaySeconds.get(),
                "service_unavailable", serviceUnavailable.get()
        );
    }

    @PostMapping("/payment/charge")
    public ResponseEntity<PaymentResponse> chargePayment(@RequestBody PaymentRequest request, HttpServletRequest httpRequest) {
        if (serviceUnavailable.get()) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
        }

        // Delay simulation
        double delay = delaySeconds.get();
        if (delay > 0) {
            try {
                Thread.sleep((long) (delay * 1000));
            } catch (InterruptedException ignored) {}
        }

        // Timeout simulation
        if (forceTimeout.get() || "true".equalsIgnoreCase(httpRequest.getHeader("X-Simulate-Timeout"))) {
            try {
                Thread.sleep(4000);
            } catch (InterruptedException ignored) {}
            return ResponseEntity.status(HttpStatus.GATEWAY_TIMEOUT).build();
        }

        // 1. STRICT IDEMPOTENCY CHECK (Sıfır Mükerrer Ödeme Değişmezi)
        Optional<PaymentResponse> existing = paymentRepository.findByIdempotencyKey(request.getIdempotencyKey());
        if (existing.isPresent()) {
            PaymentResponse cached = existing.get();
            PaymentResponse resp = new PaymentResponse(
                    cached.getPaymentId(),
                    cached.getOrderId(),
                    cached.getAmount(),
                    cached.getStatus(),
                    cached.getIdempotencyKey(),
                    "İdempotent yanıt: İşlem daha önce zaten gerçekleştirilmişti."
            );
            return ResponseEntity.ok(resp);
        }

        // 2. Failure simulation check
        boolean shouldFail = forceFailure.get()
                || "true".equalsIgnoreCase(httpRequest.getHeader("X-Simulate-Failure"))
                || request.getAmount() >= 99999.0;

        String paymentId = "pay-" + UUID.randomUUID().toString().substring(0, 10);

        if (shouldFail) {
            PaymentResponse failed = new PaymentResponse(
                    paymentId,
                    request.getOrderId(),
                    request.getAmount(),
                    PaymentStatus.FAILED,
                    request.getIdempotencyKey(),
                    "Ödeme reddedildi (Yetersiz bakiye / Simüle hata)."
            );
            paymentRepository.save(failed);
            return ResponseEntity.ok(failed);
        }

        // 3. Successful payment
        PaymentResponse success = new PaymentResponse(
                paymentId,
                request.getOrderId(),
                request.getAmount(),
                PaymentStatus.SUCCESS,
                request.getIdempotencyKey(),
                "Ödeme başarıyla tahsil edildi."
        );
        paymentRepository.save(success);
        return ResponseEntity.ok(success);
    }

    @GetMapping("/payment/order/{orderId}")
    public List<PaymentResponse> getOrderPayments(@PathVariable String orderId) {
        return paymentRepository.findByOrderId(orderId);
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        paymentRepository.reset();
        forceTimeout.set(false);
        forceFailure.set(false);
        delaySeconds.set(0.0);
        serviceUnavailable.set(false);
        return Map.of("status", "reset", "service", "payment-service");
    }
}
