package com.example.jpalocking.controller;

import com.example.jpalocking.dto.*;
import com.example.jpalocking.entity.Product;
import com.example.jpalocking.service.OrderService;
import com.example.jpalocking.service.OrderStatsService;
import com.example.jpalocking.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
public class OrderController {
    
    private static final Long INITIAL_PRODUCT_ID = 1L;
    private static final int INITIAL_STOCK = 20;
    
    private final OrderService orderService;
    private final ProductService productService;
    private final OrderStatsService statsService;
    
    @PostMapping("/orders/pessimistic")
    public ResponseEntity<?> createPessimisticOrder(@RequestBody OrderRequest request) {
        try {
            OrderResponse response = orderService.createOrderWithPessimisticLocking(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (OrderService.InsufficientStockException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Not enough stock available"));
        } catch (Exception e) {
            log.error("Error processing pessimistic order", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Internal server error"));
        }
    }
    
    @PostMapping("/orders/optimistic")
    public ResponseEntity<?> createOptimisticOrder(@RequestBody OrderRequest request) {
        try {
            OrderResponse response = orderService.createOrderWithOptimisticLocking(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (OrderService.InsufficientStockException e) {
            return ResponseEntity.badRequest().body(new ErrorResponse("Not enough stock available"));
        } catch (OrderService.OptimisticLockConflictException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorResponse("Conflict detected. Please try again."));
        } catch (Exception e) {
            log.error("Error processing optimistic order", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Internal server error"));
        }
    }
    
    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProduct(@PathVariable Long id) {
        Optional<Product> product = productService.getProduct(id);
        
        if (product.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new ErrorResponse("Product not found"));
        }
        
        Product p = product.get();
        ProductResponse response = ProductResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .stock(p.getStock())
                .version(p.getVersion())
                .build();
        
        return ResponseEntity.ok(response);
    }
    
    @PostMapping("/products/reset")
    public ResponseEntity<?> resetSystem() {
        try {
            productService.resetProduct(INITIAL_PRODUCT_ID, INITIAL_STOCK);
            productService.resetAllStats();
            
            return ResponseEntity.ok(new ResetResponse("success", "System has been reset to initial state."));
        } catch (Exception e) {
            log.error("Error resetting system", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(new ErrorResponse("Failed to reset system"));
        }
    }
    
    @GetMapping("/orders/stats")
    public ResponseEntity<?> getStats() {
        StatsResponse response = StatsResponse.builder()
                .successfulOrdersPessimistic(statsService.getSuccessfulOrdersPessimistic())
                .successfulOrdersOptimistic(statsService.getSuccessfulOrdersOptimistic())
                .failedOrdersOutOfStock(statsService.getFailedOrdersOutOfStock())
                .failedOrdersConflict(statsService.getFailedOrdersConflict())
                .averageLockWaitTimeMs(-1)
                .build();
        
        return ResponseEntity.ok(response);
    }
    
    // Inner classes for responses
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ErrorResponse {
        private String error;
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class ResetResponse {
        private String status;
        private String message;
    }
}
