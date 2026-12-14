package com.caraopt.cart.repository;

import com.caraopt.common.model.Cart;
import com.caraopt.common.model.CartItem;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class CartRepository {
    // userId -> (productId -> CartItem)
    private final Map<String, Map<String, CartItem>> userCarts = new ConcurrentHashMap<>();

    public Cart getCart(String userId) {
        Map<String, CartItem> itemsMap = userCarts.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        List<CartItem> items = new ArrayList<>(itemsMap.values());
        double total = items.stream().mapToDouble(i -> i.getQuantity() * i.getUnitPrice()).sum();
        return new Cart(userId, items, Math.round(total * 100.0) / 100.0);
    }

    public synchronized Cart addItem(String userId, CartItem item) {
        Map<String, CartItem> itemsMap = userCarts.computeIfAbsent(userId, k -> new ConcurrentHashMap<>());
        CartItem existing = itemsMap.get(item.getProductId());
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + item.getQuantity());
            existing.setUnitPrice(item.getUnitPrice());
        } else {
            itemsMap.put(item.getProductId(), new CartItem(item.getProductId(), item.getQuantity(), item.getUnitPrice()));
        }
        return getCart(userId);
    }

    public synchronized Cart removeItem(String userId, String productId) {
        Map<String, CartItem> itemsMap = userCarts.get(userId);
        if (itemsMap != null) {
            itemsMap.remove(productId);
        }
        return getCart(userId);
    }

    public synchronized void clearCart(String userId) {
        userCarts.remove(userId);
    }

    public synchronized void reset() {
        userCarts.clear();
    }
}
