package com.example.jpalocking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StatsResponse {
    private long successfulOrdersPessimistic;
    private long successfulOrdersOptimistic;
    private long failedOrdersOutOfStock;
    private long failedOrdersConflict;
    private long averageLockWaitTimeMs;
}
