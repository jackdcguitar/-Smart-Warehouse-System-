package com.warehouse.entity.mysql;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Location {
    private Long id;
    private Long warehouseId;
    private String locationCode;
    private String zone;
    private String aisle;
    private String rack;
    private String level;
    private String position;
    private BigDecimal capacity;
    private BigDecimal occupied;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
