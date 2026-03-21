package com.example.jpalocking.service;

import lombok.Data;
import org.springframework.stereotype.Service;
import java.util.concurrent.atomic.AtomicLong;

@Service
@Data
public class OrderStatsService {
    
    private final AtomicLong successfulOrdersPessimistic = new AtomicLong(0);
    private final AtomicLong successfulOrdersOptimistic = new AtomicLong(0);
    private final AtomicLong failedOrdersOutOfStock = new AtomicLong(0);
    private final AtomicLong failedOrdersConflict = new AtomicLong(0);
    
    public void incrementSuccessfulOrdersPessimistic() {
        successfulOrdersPessimistic.incrementAndGet();
    }
    
    public void incrementSuccessfulOrdersOptimistic() {
        successfulOrdersOptimistic.incrementAndGet();
    }
    
    public void incrementFailedOrdersOutOfStock() {
        failedOrdersOutOfStock.incrementAndGet();
    }
    
    public void incrementFailedOrdersConflict() {
        failedOrdersConflict.incrementAndGet();
    }
    
    public void reset() {
        successfulOrdersPessimistic.set(0);
        successfulOrdersOptimistic.set(0);
        failedOrdersOutOfStock.set(0);
        failedOrdersConflict.set(0);
    }
    
    public long getSuccessfulOrdersPessimistic() {
        return successfulOrdersPessimistic.get();
    }
    
    public long getSuccessfulOrdersOptimistic() {
        return successfulOrdersOptimistic.get();
    }
    
    public long getFailedOrdersOutOfStock() {
        return failedOrdersOutOfStock.get();
    }
    
    public long getFailedOrdersConflict() {
        return failedOrdersConflict.get();
    }
}
