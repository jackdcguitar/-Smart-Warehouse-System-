package com.warehouse.entity.mysql;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Inventory {
    private Long id;
    private Long productId;
    private Long locationId;
    private BigDecimal quantity;
    private BigDecimal reservedQuantity;
    private BigDecimal availableQuantity;
    private String batchNumber;
    private LocalDate manufactureDate;
    private LocalDate expiryDate;
    private LocalDateTime lastInboundAt;
    private LocalDateTime lastOutboundAt;
    private LocalDateTime lastStocktakingAt;
    private LocalDateTime updatedAt;
}
