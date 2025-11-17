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
public class Warehouse {
    private Long id;
    private String warehouseCode;
    private String warehouseName;
    private String address;
    private String contactPerson;
    private String contactPhone;
    private BigDecimal totalCapacity;
    private BigDecimal usedCapacity;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
