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
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "stocktaking_events")
public class StocktakingEvent {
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
    private String batchNumber;
    private BigDecimal systemQuantity;
    private BigDecimal actualQuantity;
    private BigDecimal difference;
    private Double differenceRate;
    @Indexed
    private String status;
    private InboundEvent.OperatorInfo operator;
    private ReviewerInfo reviewer;
    private String adjustmentReason;
    private MetadataWithPhotos metadata;
    @Indexed
    private LocalDateTime createdAt;
    private LocalDateTime completedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewerInfo {
        private Long userId;
        private String username;
        private String fullName;
        private LocalDateTime reviewedAt;
        private Boolean approved;
        private String comments;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MetadataWithPhotos {
        private List<String> photos;
        private String notes;
    }
}
