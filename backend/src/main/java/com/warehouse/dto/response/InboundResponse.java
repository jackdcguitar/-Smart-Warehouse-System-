package com.warehouse.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class InboundResponse {
    private String eventId;
    private Boolean success;
    private String message;
}
