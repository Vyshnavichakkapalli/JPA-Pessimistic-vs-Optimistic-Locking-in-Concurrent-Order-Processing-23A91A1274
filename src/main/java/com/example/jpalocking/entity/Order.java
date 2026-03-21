package com.example.jpalocking.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "orders")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    
    @Id
    private String id;
    
    @Column(nullable = false)
    private Long productId;
    
    @Column(nullable = false)
    private int quantity;
    
    @Column(nullable = false)
    private Long userId;
    
    @Column(nullable = false)
    private String lockingStrategy; // PESSIMISTIC or OPTIMISTIC
    
    @Column(nullable = false)
    private LocalDateTime createdAt;
    
    public static Order create(Long productId, int quantity, Long userId, String lockingStrategy) {
        Order order = new Order();
        order.setId(UUID.randomUUID().toString());
        order.setProductId(productId);
        order.setQuantity(quantity);
        order.setUserId(userId);
        order.setLockingStrategy(lockingStrategy);
        order.setCreatedAt(LocalDateTime.now());
        return order;
    }
}
