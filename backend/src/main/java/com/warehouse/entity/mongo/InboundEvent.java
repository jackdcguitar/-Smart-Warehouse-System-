package com.warehouse.entity.mongo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Inbound Event MongoDB Document
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "inbound_events")
public class InboundEvent {

    @Id
    private String id;

    @Indexed(unique = true)
    private String eventId;

    private String eventType;

    @Indexed
    private String warehouseCode;

    @Indexed
    private String locationCode;

    @Indexed
    private String productCode;

    private String productName;

    private BigDecimal quantity;

    private String batchNumber;

    private LocalDate manufactureDate;

    private LocalDate expiryDate;

    private QRCodeData qrCodeData;

    private OperatorInfo operator;

    @Indexed
    private String status;

    private Metadata metadata;

    @Indexed
    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    private Long duration;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class QRCodeData {
        private String raw;
        private LocalDateTime scannedAt;
        private String scannerId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OperatorInfo {
        private Long userId;
        private String username;
        private String fullName;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Metadata {
        private Double temperature;
        private Double humidity;
        private String notes;
    }
}
