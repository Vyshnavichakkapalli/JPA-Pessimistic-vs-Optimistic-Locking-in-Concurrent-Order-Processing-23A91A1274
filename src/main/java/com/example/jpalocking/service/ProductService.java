package com.example.jpalocking.service;

import com.example.jpalocking.entity.Product;
import com.example.jpalocking.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {
    
    private final ProductRepository productRepository;
    private final OrderStatsService statsService;
    
    public Optional<Product> getProduct(Long id) {
        return productRepository.findById(id);
    }
    
    @Transactional
    public void resetProduct(Long id, int initialStock) {
        int updatedRows = productRepository.resetStockAndVersion(id, initialStock);

        if (updatedRows > 0) {
            log.info("Product reset: id={}, stock={}, version=0", id, initialStock);
        } else {
            log.warn("Product not found for reset: id={}", id);
        }
    }
    
    @Transactional
    public void resetAllStats() {
        statsService.reset();
        log.info("All stats have been reset");
    }
}
