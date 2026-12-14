package com.caraopt.product.repository;

import com.caraopt.common.model.Product;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class ProductRepository {
    private final Map<String, Product> storage = new ConcurrentHashMap<>();

    public ProductRepository() {
        seedInitial();
    }

    public synchronized void seedInitial() {
        storage.clear();
        save(new Product("prod-1", "Laptop Pro 15", "Yüksek performanslı dizüstü bilgisayar", 25000.0, "electronics"));
        save(new Product("prod-2", "Kablosuz Mouse", "Ergonomik optik mouse", 450.0, "accessories"));
        save(new Product("prod-3", "Mekanik Klavye", "RGB aydınlatmalı Türkçe Q klavye", 1200.0, "accessories"));
        save(new Product("prod-4", "27 inç 4K Monitör", "IPS panel profesyonel monitör", 9500.0, "electronics"));
        save(new Product("prod-5", "Bluetooth Kulaklık", "Aktif gürültü önleyici kulaklık", 1850.0, "audio"));
    }

    public List<Product> findAll() {
        return new ArrayList<>(storage.values());
    }

    public Optional<Product> findById(String id) {
        return Optional.ofNullable(storage.get(id));
    }

    public Product save(Product product) {
        storage.put(product.getId(), product);
        return product;
    }

    public boolean existsById(String id) {
        return storage.containsKey(id);
    }

    public void reset() {
        seedInitial();
    }
}
