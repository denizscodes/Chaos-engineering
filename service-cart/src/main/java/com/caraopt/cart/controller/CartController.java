package com.caraopt.cart.controller;

import com.caraopt.cart.repository.CartRepository;
import com.caraopt.common.model.Cart;
import com.caraopt.common.model.CartItem;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class CartController {
    private final CartRepository cartRepository;

    public CartController(CartRepository cartRepository) {
        this.cartRepository = cartRepository;
    }

    @GetMapping("/health")
    public Map<String, String> healthCheck() {
        return Map.of("status", "ok", "service", "cart-service");
    }

    @GetMapping("/cart/{userId}")
    public Cart getCart(@PathVariable String userId) {
        return cartRepository.getCart(userId);
    }

    @PostMapping("/cart/{userId}/items")
    public Cart addItem(@PathVariable String userId, @RequestBody CartItem item) {
        return cartRepository.addItem(userId, item);
    }

    @DeleteMapping("/cart/{userId}/items/{productId}")
    public Cart removeItem(@PathVariable String userId, @PathVariable String productId) {
        return cartRepository.removeItem(userId, productId);
    }

    @DeleteMapping("/cart/{userId}")
    public Map<String, String> clearCart(@PathVariable String userId) {
        cartRepository.clearCart(userId);
        return Map.of("status", "cleared", "user_id", userId);
    }

    @PostMapping("/reset")
    public Map<String, String> reset() {
        cartRepository.reset();
        return Map.of("status", "reset", "service", "cart-service");
    }
}
