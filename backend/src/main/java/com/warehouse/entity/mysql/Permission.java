package com.warehouse.entity.mysql;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Permission {
    private Long id;
    private String permissionName;
    private String permissionCode;
    private String resource;
    private String action;
    private String description;
    private LocalDateTime createdAt;
}
