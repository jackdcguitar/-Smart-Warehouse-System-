package com.warehouse.entity.mongo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "outbound_events")
public class OutboundEvent {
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
    private BigDecimal requestedQuantity;
    private BigDecimal actualQuantity;
    private String batchNumber;
    private InboundEvent.QRCodeData qrCodeData;
    private InboundEvent.OperatorInfo operator;
    private DestinationInfo destination;
    @Indexed
    private String status;
    private InboundEvent.Metadata metadata;
    @Indexed
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;
    private Long duration;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DestinationInfo {
        private String type;
        private String referenceNo;
        private String recipient;
    }
}
