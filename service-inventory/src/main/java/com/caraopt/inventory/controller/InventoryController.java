package com.caraopt.inventory.controller;

import com.caraopt.common.dto.CompensateStockRequest;
import com.caraopt.common.dto.CompensateStockResponse;
import com.caraopt.common.dto.ReserveStockRequest;
import com.caraopt.common.dto.ReserveStockResponse;
import com.caraopt.common.model.StockItem;
import com.caraopt.inventory.repository.InventoryRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
public class InventoryController {
    private final InventoryRepository inventoryRepository;

    public InventoryController(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @GetMapping("/health")
    public Map<String, String> healthCheck() {
        return Map.of("status", "ok", "service", "inventory-service");
    }

    @GetMapping("/inventory")
    public List<StockItem> listStock() {
        return inventoryRepository.findAll();
    }

    @GetMapping("/inventory/{productId}")
    public ResponseEntity<StockItem> getStock(@PathVariable String productId) {
        return inventoryRepository.findById(productId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/inventory/reserve")
    public ReserveStockResponse reserveStock(@RequestBody ReserveStockRequest request) {
        String failureReason = inventoryRepository.checkAvailability(request.getItems());
        if (failureReason == null) {
            inventoryRepository.reserve(request.getOrderId(), request.getItems());
            return new ReserveStockResponse(request.getOrderId(), true, "Stok başarıyla rezerve edildi.", request.getItems());
        } else {
            return new ReserveStockResponse(request.getOrderId(), false, failureReason, Collections.emptyList());
        }
    }

    @PostMapping("/inventory/replenish")
    public Map<String, Object> replenish(@RequestParam(defaultValue = "10000") int amount) {
        inventoryRepository.replenish(amount);
        return Map.of("status", "replenished", "added_qty", amount, "current_stock", inventoryRepository.findAll());
    }

    @PostMapping("/inventory/compensate")
    public CompensateStockResponse compensateStock(@RequestBody CompensateStockRequest request) {
        List<ReserveStockRequest.Item> released = inventoryRepository.compensate(request.getOrderId());
        return new CompensateStockResponse(request.getOrderId(), true, released);
    }

    @PostMapping("/inventory/commit/{orderId}")
    public Map<String, Object> commitStock(@PathVariable String orderId) {
        boolean committed = inventoryRepository.commit(orderId);
        return Map.of("order_id", orderId, "success", committed);
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        inventoryRepository.reset();
        return Map.of("status", "reset", "service", "inventory-service");
    }
}
