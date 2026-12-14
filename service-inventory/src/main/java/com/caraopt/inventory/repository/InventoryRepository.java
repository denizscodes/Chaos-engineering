package com.caraopt.inventory.repository;

import com.caraopt.common.dto.ReserveStockRequest;
import com.caraopt.common.model.StockItem;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InventoryRepository {
    private final Map<String, StockItem> stockStorage = new ConcurrentHashMap<>();
    // orderId -> List of reservations (productId, quantity, status)
    private final Map<String, List<ReservationRecord>> reservations = new ConcurrentHashMap<>();

    public static class ReservationRecord {
        private final String productId;
        private final int quantity;
        private String status; // RESERVED, COMPENSATED, COMMITTED

        public ReservationRecord(String productId, int quantity, String status) {
            this.productId = productId;
            this.quantity = quantity;
            this.status = status;
        }

        public String getProductId() { return productId; }
        public int getQuantity() { return quantity; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public InventoryRepository() {
        seedInitial();
    }

    public synchronized void seedInitial() {
        stockStorage.clear();
        reservations.clear();
        stockStorage.put("prod-1", new StockItem("prod-1", 10, 0));
        stockStorage.put("prod-2", new StockItem("prod-2", 50, 0));
        stockStorage.put("prod-3", new StockItem("prod-3", 30, 0));
        stockStorage.put("prod-4", new StockItem("prod-4", 15, 0));
        stockStorage.put("prod-5", new StockItem("prod-5", 25, 0));
    }

    public List<StockItem> findAll() {
        return new ArrayList<>(stockStorage.values());
    }

    public Optional<StockItem> findById(String productId) {
        return Optional.ofNullable(stockStorage.get(productId));
    }

    public synchronized String checkAvailability(List<ReserveStockRequest.Item> items) {
        for (ReserveStockRequest.Item item : items) {
            StockItem stock = stockStorage.get(item.getProductId());
            if (stock == null) {
                return "Ürün depoda bulunamadı: " + item.getProductId();
            }
            if (stock.getAvailableQty() < item.getQuantity()) {
                return "Yetersiz stok: " + item.getProductId() + " tükendi (Mevcut: " + stock.getAvailableQty() + ", Talep: " + item.getQuantity() + ")";
            }
        }
        return null;
    }

    public synchronized void replenish(int amount) {
        for (StockItem item : stockStorage.values()) {
            item.setAvailableQty(item.getAvailableQty() + amount);
        }
    }

    public synchronized boolean reserve(String orderId, List<ReserveStockRequest.Item> items) {
        // Step 1: Check availability for all items
        for (ReserveStockRequest.Item item : items) {
            StockItem stock = stockStorage.get(item.getProductId());
            if (stock == null || stock.getAvailableQty() < item.getQuantity()) {
                return false; // Insufficient stock
            }
        }

        // Step 2: Apply reservation atomically
        List<ReservationRecord> orderReservations = new ArrayList<>();
        for (ReserveStockRequest.Item item : items) {
            StockItem stock = stockStorage.get(item.getProductId());
            stock.setAvailableQty(stock.getAvailableQty() - item.getQuantity());
            stock.setReservedQty(stock.getReservedQty() + item.getQuantity());
            orderReservations.add(new ReservationRecord(item.getProductId(), item.getQuantity(), "RESERVED"));
        }
        reservations.put(orderId, orderReservations);
        return true;
    }

    public synchronized List<ReserveStockRequest.Item> compensate(String orderId) {
        List<ReservationRecord> records = reservations.get(orderId);
        List<ReserveStockRequest.Item> released = new ArrayList<>();
        if (records != null) {
            for (ReservationRecord record : records) {
                if ("RESERVED".equals(record.getStatus())) {
                    StockItem stock = stockStorage.get(record.getProductId());
                    if (stock != null) {
                        stock.setAvailableQty(stock.getAvailableQty() + record.getQuantity());
                        stock.setReservedQty(stock.getReservedQty() - record.getQuantity());
                    }
                    record.setStatus("COMPENSATED");
                    released.add(new ReserveStockRequest.Item(record.getProductId(), record.getQuantity()));
                }
            }
        }
        return released;
    }

    public synchronized boolean commit(String orderId) {
        List<ReservationRecord> records = reservations.get(orderId);
        if (records != null) {
            for (ReservationRecord record : records) {
                if ("RESERVED".equals(record.getStatus())) {
                    StockItem stock = stockStorage.get(record.getProductId());
                    if (stock != null) {
                        stock.setReservedQty(stock.getReservedQty() - record.getQuantity());
                    }
                    record.setStatus("COMMITTED");
                }
            }
            return true;
        }
        return false;
    }

    public synchronized void reset() {
        seedInitial();
    }
}
