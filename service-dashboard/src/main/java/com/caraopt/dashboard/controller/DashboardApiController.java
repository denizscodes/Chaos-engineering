package com.caraopt.dashboard.controller;

import com.caraopt.dashboard.service.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class DashboardApiController {

    private final TelemetryService telemetryService;
    private final ChaosService chaosService;
    private final CaraOptControllerService caraOptControllerService;
    private final LoadGeneratorService loadGeneratorService;
    private final ParetoService paretoService;
    private final RestTemplate restTemplate;

    @Value("${caraopt.product-url:http://localhost:8001}")
    private String productUrl;

    @Value("${caraopt.cart-url:http://localhost:8002}")
    private String cartUrl;

    @Value("${caraopt.inventory-url:http://localhost:8003}")
    private String inventoryUrl;

    @Value("${caraopt.payment-url:http://localhost:8004}")
    private String paymentUrl;

    @Value("${caraopt.order-url:http://localhost:8005}")
    private String orderUrl;

    public DashboardApiController(TelemetryService telemetryService,
                                  ChaosService chaosService,
                                  CaraOptControllerService caraOptControllerService,
                                  LoadGeneratorService loadGeneratorService,
                                  ParetoService paretoService,
                                  RestTemplate restTemplate) {
        this.telemetryService = telemetryService;
        this.chaosService = chaosService;
        this.caraOptControllerService = caraOptControllerService;
        this.loadGeneratorService = loadGeneratorService;
        this.paretoService = paretoService;
        this.restTemplate = restTemplate;
    }

    @GetMapping("/status")
    public Map<String, Object> getFullStatus() {
        Map<String, Object> result = new HashMap<>();
        result.put("topology", telemetryService.getTopologyAndHealth());
        result.put("order_stats", telemetryService.getOrderStatsAndInvariants());
        result.put("chaos", chaosService.getStatus());
        result.put("load", loadGeneratorService.getStats());
        return result;
    }

    @PostMapping("/chaos/inject")
    public Map<String, Object> injectChaos(@RequestBody Map<String, Object> payload) {
        String scenario = (String) payload.getOrDefault("scenario", "F0");
        return chaosService.injectFault(scenario, payload);
    }

    @PostMapping("/chaos/reset")
    public Map<String, Object> resetChaos() {
        chaosService.resetFaults();
        return chaosService.getStatus();
    }

    @PostMapping("/load/start")
    public Map<String, Object> startLoad(@RequestBody Map<String, Object> payload) {
        int tps = Integer.parseInt(payload.getOrDefault("tps", 25).toString());
        return loadGeneratorService.startLoad(tps);
    }

    @PostMapping("/load/stop")
    public Map<String, Object> stopLoad() {
        return loadGeneratorService.stopLoad();
    }

    @GetMapping("/cara-opt/evaluate")
    public Map<String, Object> evaluateCaraOpt() {
        return caraOptControllerService.evaluateDecisionLoop();
    }

    @GetMapping("/pareto")
    public Map<String, Object> getPareto() {
        return paretoService.getParetoFrontier();
    }

    @PostMapping("/inventory/replenish")
    public Map<String, Object> replenishStock(@RequestParam(defaultValue = "10000") int amount) {
        try {
            return restTemplate.postForObject(inventoryUrl + "/inventory/replenish?amount=" + amount, null, Map.class);
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/system/reset-all")
    public Map<String, String> resetAllSystem() {
        chaosService.resetFaults();
        loadGeneratorService.stopLoad();
        try { restTemplate.postForEntity(productUrl + "/reset", null, Map.class); } catch (Exception ignored) {}
        try { restTemplate.postForEntity(cartUrl + "/reset", null, Map.class); } catch (Exception ignored) {}
        try { restTemplate.postForEntity(inventoryUrl + "/reset", null, Map.class); } catch (Exception ignored) {}
        try { restTemplate.postForEntity(paymentUrl + "/reset", null, Map.class); } catch (Exception ignored) {}
        try { restTemplate.postForEntity(orderUrl + "/reset", null, Map.class); } catch (Exception ignored) {}
        return Map.of("status", "all_services_reset");
    }
}
