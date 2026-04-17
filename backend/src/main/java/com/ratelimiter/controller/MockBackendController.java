package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Mock backend for testing the gateway proxy.
 * In production, this would be your actual backend API server on a different host/port.
 * For development, we expose these endpoints so the gateway has something to forward to.
 */
@RestController
@RequestMapping("/mock-backend")
public class MockBackendController {

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers() {
        return ResponseEntity.ok(Map.of(
                "users", new String[]{"alice", "bob", "charlie"},
                "total", 3,
                "timestamp", LocalDateTime.now().toString()
        ));
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> getUser(@PathVariable String id) {
        return ResponseEntity.ok(Map.of(
                "id", id,
                "name", "User " + id,
                "email", "user" + id + "@example.com"
        ));
    }

    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> createOrder(@RequestBody(required = false) Map<String, Object> orderData) {
        return ResponseEntity.ok(Map.of(
                "orderId", "ORD-" + System.currentTimeMillis(),
                "status", "created",
                "data", orderData != null ? orderData : Map.of()
        ));
    }

    @GetMapping("/products")
    public ResponseEntity<Map<String, Object>> getProducts() {
        return ResponseEntity.ok(Map.of(
                "products", new String[]{"laptop", "phone", "headphones"},
                "count", 3
        ));
    }

    @GetMapping("/echo")
    public ResponseEntity<Map<String, Object>> echo() {
        return ResponseEntity.ok(Map.of(
                "message", "Hello from mock backend!",
                "timestamp", LocalDateTime.now().toString()
        ));
    }
}
