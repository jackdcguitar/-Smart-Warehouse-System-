# 系統架構設計文件

## 一、整體架構

### 三層架構

```mermaid
graph TB
    subgraph "表現層"
        A[Vue 3 前端]
        B[QR 掃碼設備]
    end

    subgraph "應用層"
        C[Spring Boot 後端]
        D[REST API]
        E[Security Filter]
    end

    subgraph "資料層"
        F[MySQL]
        G[MongoDB]
        H[Redis]
    end

    A --> D
    B --> D
    D --> E
    E --> C
    C --> F
    C --> G
    C --> H
}
```

## 二、技術選型理由

### 為什麼選擇 MyBatis 而不是 JPA？

1. **更好的 SQL 控制**: 複雜查詢需要精確控制
2. **性能優化**: 可以手動優化 SQL
3. **團隊熟悉度**: 團隊更熟悉 SQL
4. **動態 SQL**: MyBatis 的動態 SQL 更靈活

### 為什麼使用 MongoDB 儲存事件？

1. **靈活的 Schema**: 事件結構可能變化
2. **寫入性能**: 適合高頻寫入場景
3. **文檔查詢**: 方便查詢嵌套數據
4. **水平擴展**: 支援 Sharding

### 為什麼需要 Redis？

1. **分布式鎖**: 防止併發問題
2. **快取**: 提升查詢性能
3. **Session 管理**: Token 黑名單
4. **MFA 驗證碼**: 臨時存儲

## 三、安全架構

詳見 [security.md](security.md)

## 四、部署架構

詳見 [deploy.md](deploy.md)
