# 資料庫設計文件

## 一、MySQL 資料庫設計（結構化資料）

### ER 圖

```mermaid
erDiagram
    users ||--o{ user_role : has
    roles ||--o{ user_role : assigns
    roles ||--o{ role_permission : has
    permissions ||--o{ role_permission : grants

    products ||--o{ inventory : stored_in
    warehouses ||--o{ locations : contains
    locations ||--o{ inventory : holds

    users ||--o{ audit_log : creates

    users {
        bigint id PK
        varchar username UK
        varchar password
        varchar email UK
        varchar phone
        varchar full_name
        boolean enabled
        boolean account_non_locked
        datetime created_at
        datetime updated_at
        varchar created_by
        varchar updated_by
    }

    roles {
        bigint id PK
        varchar role_name UK
        varchar description
        boolean enabled
        datetime created_at
        datetime updated_at
    }

    permissions {
        bigint id PK
        varchar permission_name UK
        varchar resource
        varchar action
        varchar description
        datetime created_at
    }

    user_role {
        bigint id PK
        bigint user_id FK
        bigint role_id FK
        datetime assigned_at
        varchar assigned_by
    }

    role_permission {
        bigint id PK
        bigint role_id FK
        bigint permission_id FK
        datetime granted_at
    }

    products {
        bigint id PK
        varchar product_code UK
        varchar product_name
        varchar category
        varchar specification
        varchar unit
        decimal weight
        decimal volume
        boolean active
        datetime created_at
        datetime updated_at
        varchar created_by
        varchar updated_by
    }

    warehouses {
        bigint id PK
        varchar warehouse_code UK
        varchar warehouse_name
        varchar address
        varchar contact_person
        varchar contact_phone
        boolean active
        datetime created_at
        datetime updated_at
    }

    locations {
        bigint id PK
        bigint warehouse_id FK
        varchar location_code UK
        varchar zone
        varchar aisle
        varchar rack
        varchar level
        varchar position
        decimal capacity
        boolean active
        datetime created_at
        datetime updated_at
    }

    inventory {
        bigint id PK
        bigint product_id FK
        bigint location_id FK
        decimal quantity
        decimal reserved_quantity
        decimal available_quantity
        varchar batch_number
        date manufacture_date
        date expiry_date
        datetime last_inbound_at
        datetime last_outbound_at
        datetime updated_at
    }

    audit_log {
        bigint id PK
        bigint user_id FK
        varchar action_type
        varchar resource_type
        varchar resource_id
        text old_value
        text new_value
        varchar ip_address
        varchar user_agent
        boolean success
        text error_message
        datetime created_at
    }
```

### 表結構說明

#### 1. users（用戶表）
- 儲存系統用戶基本資料
- 包含帳號鎖定狀態、啟用狀態
- 密碼需經過 BCrypt 加密

#### 2. roles（角色表）
- 定義系統角色（如：ADMIN, WAREHOUSE_MANAGER, OPERATOR）
- 支援角色啟用/停用

#### 3. permissions（權限表）
- 細粒度權限定義
- 包含資源（resource）和操作（action）

#### 4. user_role（用戶角色關聯表）
- 多對多關係
- 記錄分配時間和分配人

#### 5. role_permission（角色權限關聯表）
- 多對多關係
- 實現 RBAC 模型

#### 6. products（商品表）
- 商品基本資料
- product_code 為唯一識別碼（用於 QR Code）

#### 7. warehouses（倉庫表）
- 倉庫基本資料
- 支援多倉庫管理

#### 8. locations（庫位表）
- 詳細的庫位編碼系統
- 包含區域、通道、貨架、層級、位置
- 關聯到具體倉庫

#### 9. inventory（庫存表）
- 即時庫存數據
- available_quantity = quantity - reserved_quantity
- 支援批次管理（batch_number）
- 支援保質期管理

#### 10. audit_log（審計日誌表）
- 記錄所有重要操作
- 支援變更追蹤（old_value, new_value）
- 記錄 IP 和 User Agent

---

## 二、MongoDB 資料庫設計（事件流資料）

### Document Model 圖

```mermaid
graph TB
    subgraph "MongoDB Collections"
        A[inbound_events<br/>入庫事件]
        B[outbound_events<br/>出庫事件]
        C[stocktaking_events<br/>盤點事件]
        D[scanner_logs<br/>掃描紀錄]
        E[risk_records<br/>風險記錄]
        F[access_tokens<br/>Token文件]
    end

    subgraph "Event Flow"
        G[掃碼] --> D
        D --> A
        D --> B
        A --> H[庫存變更]
        B --> H
        C --> H
    end

    subgraph "Security Flow"
        I[登入] --> E
        I --> F
        F --> J[Token驗證]
    end
```

### Document 結構定義

#### 1. inbound_events（入庫事件）

```json
{
  "_id": "ObjectId",
  "eventId": "INB-2025-001",
  "eventType": "INBOUND",
  "warehouseCode": "WH001",
  "locationCode": "WH001-A-01-02-03",
  "productCode": "PROD-12345",
  "productName": "商品名稱",
  "quantity": 100,
  "batchNumber": "BATCH-2025-001",
  "manufactureDate": "2025-01-01",
  "expiryDate": "2027-01-01",
  "qrCodeData": {
    "raw": "INBOUND|PROD-12345|100|BATCH-2025-001",
    "scannedAt": "2025-11-17T10:30:00Z",
    "scannerId": "SCANNER-001"
  },
  "operator": {
    "userId": 123,
    "username": "operator01",
    "fullName": "張三"
  },
  "status": "COMPLETED",
  "metadata": {
    "temperature": 25.5,
    "humidity": 60,
    "notes": "正常入庫"
  },
  "createdAt": "2025-11-17T10:30:00Z",
  "completedAt": "2025-11-17T10:35:00Z",
  "duration": 300
}
```

#### 2. outbound_events（出庫事件）

```json
{
  "_id": "ObjectId",
  "eventId": "OUT-2025-001",
  "eventType": "OUTBOUND",
  "warehouseCode": "WH001",
  "locationCode": "WH001-A-01-02-03",
  "productCode": "PROD-12345",
  "productName": "商品名稱",
  "requestedQuantity": 50,
  "actualQuantity": 50,
  "batchNumber": "BATCH-2025-001",
  "qrCodeData": {
    "raw": "OUTBOUND|PROD-12345|50|BATCH-2025-001",
    "scannedAt": "2025-11-17T14:30:00Z",
    "scannerId": "SCANNER-002"
  },
  "operator": {
    "userId": 124,
    "username": "operator02",
    "fullName": "李四"
  },
  "destination": {
    "type": "CUSTOMER_ORDER",
    "referenceNo": "ORDER-2025-100",
    "recipient": "客戶 A"
  },
  "status": "COMPLETED",
  "metadata": {
    "pickingTime": 180,
    "notes": "緊急出貨"
  },
  "createdAt": "2025-11-17T14:30:00Z",
  "completedAt": "2025-11-17T14:35:00Z",
  "duration": 300
}
```

#### 3. stocktaking_events（盤點事件）

```json
{
  "_id": "ObjectId",
  "eventId": "STK-2025-001",
  "eventType": "STOCKTAKING",
  "warehouseCode": "WH001",
  "locationCode": "WH001-A-01-02-03",
  "productCode": "PROD-12345",
  "productName": "商品名稱",
  "batchNumber": "BATCH-2025-001",
  "systemQuantity": 100,
  "actualQuantity": 98,
  "difference": -2,
  "differenceRate": -2.0,
  "status": "VARIANCE_FOUND",
  "operator": {
    "userId": 125,
    "username": "supervisor01",
    "fullName": "王五"
  },
  "reviewer": {
    "userId": 101,
    "username": "manager01",
    "fullName": "趙六",
    "reviewedAt": "2025-11-17T18:00:00Z",
    "approved": true,
    "comments": "差異已確認，批准調整"
  },
  "adjustmentReason": "破損",
  "metadata": {
    "photos": ["photo1.jpg", "photo2.jpg"],
    "notes": "發現兩件破損品"
  },
  "createdAt": "2025-11-17T16:00:00Z",
  "completedAt": "2025-11-17T18:00:00Z"
}
```

#### 4. scanner_logs（掃描紀錄）

```json
{
  "_id": "ObjectId",
  "scannerId": "SCANNER-001",
  "scanType": "QR_CODE",
  "rawData": "INBOUND|PROD-12345|100|BATCH-2025-001",
  "decodedData": {
    "action": "INBOUND",
    "productCode": "PROD-12345",
    "quantity": 100,
    "batchNumber": "BATCH-2025-001"
  },
  "operator": {
    "userId": 123,
    "username": "operator01"
  },
  "location": {
    "warehouseCode": "WH001",
    "locationCode": "WH001-A-01-02-03",
    "gps": {
      "latitude": 25.0330,
      "longitude": 121.5654
    }
  },
  "device": {
    "deviceId": "DEVICE-001",
    "deviceType": "HANDHELD_SCANNER",
    "os": "Android 12",
    "appVersion": "1.0.0"
  },
  "scanStatus": "SUCCESS",
  "errorMessage": null,
  "processingTime": 50,
  "createdAt": "2025-11-17T10:30:00Z"
}
```

#### 5. risk_records（風險記錄）

```json
{
  "_id": "ObjectId",
  "userId": 123,
  "username": "user01",
  "eventType": "LOGIN_ATTEMPT",
  "riskLevel": "HIGH",
  "riskFactors": [
    {
      "factor": "UNUSUAL_LOCATION",
      "description": "從未登入過的國家",
      "score": 30
    },
    {
      "factor": "UNUSUAL_TIME",
      "description": "非工作時間登入",
      "score": 20
    },
    {
      "factor": "MULTIPLE_FAILED_ATTEMPTS",
      "description": "5 分鐘內 3 次失敗",
      "score": 50
    }
  ],
  "totalRiskScore": 100,
  "actionTaken": "MFA_REQUIRED",
  "ipAddress": "192.168.1.100",
  "userAgent": "Mozilla/5.0...",
  "geoLocation": {
    "country": "US",
    "city": "New York",
    "latitude": 40.7128,
    "longitude": -74.0060
  },
  "deviceFingerprint": "abc123def456",
  "success": false,
  "mfaVerified": false,
  "createdAt": "2025-11-17T02:30:00Z"
}
```

#### 6. access_tokens（QR Token 文件）

```json
{
  "_id": "ObjectId",
  "tokenId": "QRT-2025-00001",
  "tokenType": "INBOUND_AUTHORIZATION",
  "qrCodeImage": "base64_encoded_image",
  "productCode": "PROD-12345",
  "authorizedQuantity": 100,
  "batchNumber": "BATCH-2025-001",
  "warehouseCode": "WH001",
  "locationCode": "WH001-A-01-02-03",
  "issuer": {
    "userId": 101,
    "username": "manager01"
  },
  "validFrom": "2025-11-17T00:00:00Z",
  "validUntil": "2025-11-18T23:59:59Z",
  "maxUsageCount": 1,
  "usageCount": 0,
  "status": "ACTIVE",
  "usedBy": [],
  "createdAt": "2025-11-17T09:00:00Z",
  "expiresAt": "2025-11-18T23:59:59Z"
}
```

### 索引設計

```javascript
// inbound_events
db.inbound_events.createIndex({ "eventId": 1 }, { unique: true })
db.inbound_events.createIndex({ "productCode": 1, "createdAt": -1 })
db.inbound_events.createIndex({ "warehouseCode": 1, "locationCode": 1 })
db.inbound_events.createIndex({ "operator.userId": 1 })
db.inbound_events.createIndex({ "createdAt": -1 })

// outbound_events
db.outbound_events.createIndex({ "eventId": 1 }, { unique: true })
db.outbound_events.createIndex({ "productCode": 1, "createdAt": -1 })
db.outbound_events.createIndex({ "destination.referenceNo": 1 })
db.outbound_events.createIndex({ "createdAt": -1 })

// stocktaking_events
db.stocktaking_events.createIndex({ "eventId": 1 }, { unique: true })
db.stocktaking_events.createIndex({ "status": 1, "createdAt": -1 })
db.stocktaking_events.createIndex({ "warehouseCode": 1, "createdAt": -1 })

// scanner_logs
db.scanner_logs.createIndex({ "scannerId": 1, "createdAt": -1 })
db.scanner_logs.createIndex({ "operator.userId": 1, "createdAt": -1 })
db.scanner_logs.createIndex({ "scanStatus": 1 })
db.scanner_logs.createIndex({ "createdAt": -1 }, { expireAfterSeconds: 7776000 }) // 90 天自動刪除

// risk_records
db.risk_records.createIndex({ "userId": 1, "createdAt": -1 })
db.risk_records.createIndex({ "riskLevel": 1, "createdAt": -1 })
db.risk_records.createIndex({ "ipAddress": 1 })
db.risk_records.createIndex({ "createdAt": -1 }, { expireAfterSeconds: 15552000 }) // 180 天自動刪除

// access_tokens
db.access_tokens.createIndex({ "tokenId": 1 }, { unique: true })
db.access_tokens.createIndex({ "status": 1, "validUntil": -1 })
db.access_tokens.createIndex({ "expiresAt": 1 }, { expireAfterSeconds: 0 }) // TTL 索引
```

---

## 三、跨資料庫數據流向

### 架構圖

```mermaid
graph TB
    subgraph "前端層"
        A[Vue3 前端]
    end

    subgraph "後端層 Spring Boot"
        B[Controller]
        C[Service Layer]
        D[MyBatis Mapper]
        E[MongoTemplate]
        F[Redis Cache]
    end

    subgraph "持久層"
        G[(MySQL<br/>結構化資料)]
        H[(MongoDB<br/>事件資料)]
        I[(Redis<br/>快取/MFA/Lock)]
    end

    A --> B
    B --> C
    C --> D
    C --> E
    C --> F
    D --> G
    E --> H
    F --> I

    style G fill:#4CAF50
    style H fill:#FF9800
    style I fill:#F44336
```

### 數據一致性策略

#### 1. 最終一致性（Eventual Consistency）
- MySQL 為主數據源（Source of Truth）
- MongoDB 記錄事件流
- 透過應用層邏輯保證最終一致

#### 2. 補償機制
- 入庫/出庫失敗時回滾 MySQL 和 MongoDB
- 使用 @Transactional 管理 MySQL 事務
- MongoDB 操作失敗時記錄補償任務

#### 3. 冪等性設計
- 所有事件都有唯一 eventId
- 支援重複執行不會造成數據錯誤

---

## 四、資料同步與備份

### 同步策略

1. **MySQL → MongoDB（事件推送）**
   - 每次庫存變更後，推送事件到 MongoDB
   - 非同步處理，不阻塞主流程

2. **MongoDB → MySQL（數據修復）**
   - 定期對賬任務
   - 發現差異時觸發告警

### 備份策略

1. **MySQL**
   - 每日全量備份
   - 每小時增量備份（binlog）
   - 保留 30 天

2. **MongoDB**
   - 每日快照備份
   - Oplog 增量備份
   - 保留 90 天（符合索引 TTL）

---

## 五、性能優化

### MySQL 優化
- 使用適當的索引
- 分區表（按時間分區 audit_log）
- 讀寫分離（主從複製）

### MongoDB 優化
- 合理的索引設計
- TTL 索引自動清理舊數據
- Sharding（水平擴展）

### 快取策略
- Redis 快取熱門商品資訊
- 快取庫存數據（短 TTL）
- 分布式鎖防止超賣
