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
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "scanner_logs")
public class ScannerLog {
    @Id
    private String id;
    @Indexed
    private String scannerId;
    private String scanType;
    private String rawData;
    private Map<String, Object> decodedData;
    @Indexed
    private InboundEvent.OperatorInfo operator;
    private LocationInfo location;
    private DeviceInfo device;
    @Indexed
    private String scanStatus;
    private String errorMessage;
    private Long processingTime;
    @Indexed
    private LocalDateTime createdAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LocationInfo {
        private String warehouseCode;
        private String locationCode;
        private GpsCoordinates gps;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class GpsCoordinates {
        private Double latitude;
        private Double longitude;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeviceInfo {
        private String deviceId;
        private String deviceType;
        private String os;
        private String appVersion;
    }
}
