package com.warehouse.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class InboundRequest {
    @NotBlank
    private String productCode;

    @NotBlank
    private String locationCode;

    @NotNull
    @Positive
    private BigDecimal quantity;

    @NotBlank
    private String batchNumber;

    private LocalDate manufactureDate;
    private LocalDate expiryDate;
}
