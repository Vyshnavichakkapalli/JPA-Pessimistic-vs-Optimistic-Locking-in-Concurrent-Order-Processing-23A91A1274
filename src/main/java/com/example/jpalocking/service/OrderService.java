package com.example.jpalocking.service;

import com.example.jpalocking.dto.OrderRequest;
import com.example.jpalocking.dto.OrderResponse;
import com.example.jpalocking.entity.Order;
import com.example.jpalocking.entity.Product;
import com.example.jpalocking.repository.OrderRepository;
import com.example.jpalocking.repository.ProductRepository;
import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {
    
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderStatsService statsService;
    
    @Transactional
    public OrderResponse createOrderWithPessimisticLocking(OrderRequest request) {
        log.info("Processing pessimistic order: productId={}, quantity={}", request.getProductId(), request.getQuantity());
        
        // Fetch product with pessimistic lock
        Optional<Product> productOpt = productRepository.findByIdWithPessimisticLock(request.getProductId());
        
        if (productOpt.isEmpty()) {
            throw new IllegalArgumentException("Product not found");
        }
        
        Product product = productOpt.get();
        
        if (product.getStock() < request.getQuantity()) {
            log.warn("Insufficient stock: productId={}, available={}, requested={}", 
                    request.getProductId(), product.getStock(), request.getQuantity());
            statsService.incrementFailedOrdersOutOfStock();
            throw new InsufficientStockException("Not enough stock available");
        }
        
        // Update stock
        product.setStock(product.getStock() - request.getQuantity());
        Product updatedProduct = productRepository.save(product);
        
        // Create order record
        Order order = Order.create(request.getProductId(), request.getQuantity(), request.getUserId(), "PESSIMISTIC");
        orderRepository.save(order);
        
        statsService.incrementSuccessfulOrdersPessimistic();
        log.info("Pessimistic order created: orderId={}, remainingStock={}", order.getId(), updatedProduct.getStock());
        
        return OrderResponse.builder()
                .orderId(order.getId())
                .productId(order.getProductId())
                .quantity(order.getQuantity())
                .remainingStock(updatedProduct.getStock())
                .build();
    }
    
    @Transactional
    public OrderResponse createOrderWithOptimisticLocking(OrderRequest request) {
        log.info("Processing optimistic order: productId={}, quantity={}", request.getProductId(), request.getQuantity());

        try {
            Optional<Product> productOpt = productRepository.findById(request.getProductId());

            if (productOpt.isEmpty()) {
                throw new IllegalArgumentException("Product not found");
            }

            Product product = productOpt.get();

            if (product.getStock() < request.getQuantity()) {
                log.warn("Insufficient stock: productId={}, available={}, requested={}",
                        request.getProductId(), product.getStock(), request.getQuantity());
                statsService.incrementFailedOrdersOutOfStock();
                throw new InsufficientStockException("Not enough stock available");
            }

            // Delay increases overlap across concurrent requests for conflict demonstration.
            try {
                Thread.sleep(120);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("Interrupted while processing optimistic order", ie);
            }

            product.setStock(product.getStock() - request.getQuantity());
            Product updatedProduct = productRepository.saveAndFlush(product);

            Order order = Order.create(request.getProductId(), request.getQuantity(), request.getUserId(), "OPTIMISTIC");
            orderRepository.save(order);

            statsService.incrementSuccessfulOrdersOptimistic();
            log.info("Optimistic order created: orderId={}, remainingStock={}, version={}",
                    order.getId(), updatedProduct.getStock(), updatedProduct.getVersion());

            return OrderResponse.builder()
                    .orderId(order.getId())
                    .productId(order.getProductId())
                    .quantity(order.getQuantity())
                    .remainingStock(updatedProduct.getStock())
                    .build();
        } catch (OptimisticLockingFailureException | OptimisticLockException e) {
            statsService.incrementFailedOrdersConflict();
            log.warn("Optimistic lock conflict: {}", e.getMessage());
            throw new OptimisticLockConflictException("Conflict detected. Please try again.");
        }
    }
    
    // Custom exceptions
    public static class InsufficientStockException extends RuntimeException {
        public InsufficientStockException(String message) {
            super(message);
        }
    }
    
    public static class OptimisticLockConflictException extends RuntimeException {
        public OptimisticLockConflictException(String message) {
            super(message);
        }
    }
}
