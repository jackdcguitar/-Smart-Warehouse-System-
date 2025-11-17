# 跨資料庫協作流程設計

## 一、入庫作業流程（Inbound Operation）

### 流程圖

```mermaid
sequenceDiagram
    participant F as 前端 Vue3
    participant C as Controller
    participant S as InboundService
    participant M as MyBatis (MySQL)
    participant Mo as MongoTemplate
    participant R as Redis
    participant Q as QRCodeService

    F->>C: POST /api/inbound/scan
    Note over F,C: 掃描 QR Code 數據

    C->>S: processInbound(qrData)

    S->>Q: decodeQRCode(qrData)
    Q-->>S: DecodedData

    S->>R: acquireLock("product:"+productCode)
    Note over S,R: 分布式鎖防止併發

    S->>M: SELECT product WHERE product_code = ?
    M-->>S: Product Entity

    alt 商品不存在
        S-->>C: ProductNotFoundException
        C-->>F: 404 Not Found
    end

    S->>M: SELECT location WHERE location_code = ?
    M-->>S: Location Entity

    alt 庫位不存在或不可用
        S-->>C: LocationNotFoundException
        C-->>F: 404 Not Found
    end

    S->>M: BEGIN TRANSACTION

    S->>M: SELECT inventory WHERE product_id = ? AND location_id = ? FOR UPDATE
    M-->>S: Inventory Entity (locked)

    alt 庫存記錄存在
        S->>M: UPDATE inventory SET quantity = quantity + ?
    else 庫存記錄不存在
        S->>M: INSERT INTO inventory
    end

    S->>Mo: insert InboundEvent document
    Mo-->>S: Event Saved

    alt MongoDB 寫入失敗
        S->>M: ROLLBACK
        S-->>C: DatabaseException
        C-->>F: 500 Internal Error
    end

    S->>M: INSERT INTO audit_log
    M-->>S: Audit Logged

    S->>M: COMMIT TRANSACTION

    S->>R: releaseLock("product:"+productCode)

    S->>R: DELETE cache("inventory:"+productId+":"+locationId)

    S-->>C: InboundResponse
    C-->>F: 200 OK + Event Details

    Note over F: 顯示入庫成功
```

### 關鍵步驟說明

#### 1. QR Code 解碼
```java
// QR Code 格式: INBOUND|PROD-12345|100|BATCH-2025-001
DecodedQRData data = qrCodeService.decode(rawQrData);
```

#### 2. 分布式鎖
```java
String lockKey = "inbound:product:" + productCode + ":location:" + locationCode;
boolean locked = redisLockService.tryLock(lockKey, 10, TimeUnit.SECONDS);
if (!locked) {
    throw new ConcurrentOperationException("該商品正在處理中");
}
```

#### 3. MySQL 事務邊界
```java
@Transactional(rollbackFor = Exception.class)
public InboundResponse processInbound(InboundRequest request) {
    // 1. 驗證商品
    Product product = productMapper.selectByProductCode(request.getProductCode());

    // 2. 驗證庫位
    Location location = locationMapper.selectByLocationCode(request.getLocationCode());

    // 3. 更新庫存（悲觀鎖）
    Inventory inventory = inventoryMapper.selectForUpdate(product.getId(), location.getId());
    if (inventory == null) {
        inventory = createNewInventory(product, location, request);
        inventoryMapper.insert(inventory);
    } else {
        inventory.setQuantity(inventory.getQuantity().add(request.getQuantity()));
        inventoryMapper.updateById(inventory);
    }

    // 4. 寫入 MongoDB（在事務內）
    InboundEvent event = buildInboundEvent(request, product, location);
    mongoTemplate.insert(event, "inbound_events");

    // 5. 審計日誌
    auditLogMapper.insert(buildAuditLog("INBOUND", product.getId()));

    return buildResponse(event);
}
```

#### 4. 錯誤處理與回滾

```java
try {
    // MySQL + MongoDB 操作
    transactionTemplate.execute(status -> {
        // MySQL 操作
        updateInventory();

        // MongoDB 操作
        try {
            mongoTemplate.insert(event);
        } catch (MongoException e) {
            // 標記事務回滾
            status.setRollbackOnly();
            throw new DatabaseException("MongoDB 寫入失敗", e);
        }

        return null;
    });
} finally {
    redisLockService.unlock(lockKey);
}
```

---

## 二、出庫作業流程（Outbound Operation）

### 流程圖

```mermaid
sequenceDiagram
    participant F as 前端 Vue3
    participant C as Controller
    participant S as OutboundService
    participant M as MyBatis (MySQL)
    participant Mo as MongoTemplate
    participant R as Redis

    F->>C: POST /api/outbound/scan

    C->>S: processOutbound(qrData)

    S->>R: acquireLock("outbound:"+productCode)

    S->>M: SELECT inventory WHERE product_id = ? AND location_id = ? FOR UPDATE
    M-->>S: Inventory Entity (locked)

    alt 庫存不足
        S->>R: releaseLock()
        S-->>C: InsufficientStockException
        C-->>F: 400 Bad Request
    end

    S->>M: BEGIN TRANSACTION

    S->>M: UPDATE inventory SET quantity = quantity - ?, available_quantity = available_quantity - ?

    S->>Mo: insert OutboundEvent document
    Mo-->>S: Event Saved

    S->>M: INSERT INTO audit_log

    S->>M: COMMIT TRANSACTION

    S->>R: releaseLock()

    S->>R: DELETE cache("inventory:*")

    S-->>C: OutboundResponse
    C-->>F: 200 OK
```

### 庫存檢查邏輯

```java
@Transactional(rollbackFor = Exception.class)
public OutboundResponse processOutbound(OutboundRequest request) {
    String lockKey = "outbound:product:" + request.getProductCode();

    try {
        redisLockService.lock(lockKey, 10, TimeUnit.SECONDS);

        // 1. 悲觀鎖查詢庫存
        Inventory inventory = inventoryMapper.selectForUpdate(
            request.getProductId(),
            request.getLocationId()
        );

        // 2. 驗證可用庫存
        if (inventory == null ||
            inventory.getAvailableQuantity().compareTo(request.getQuantity()) < 0) {
            throw new InsufficientStockException(
                "庫存不足。需要: " + request.getQuantity() +
                ", 可用: " + (inventory != null ? inventory.getAvailableQuantity() : 0)
            );
        }

        // 3. 扣減庫存
        inventory.setQuantity(inventory.getQuantity().subtract(request.getQuantity()));
        inventory.setAvailableQuantity(
            inventory.getAvailableQuantity().subtract(request.getQuantity())
        );
        inventoryMapper.updateById(inventory);

        // 4. 記錄出庫事件
        OutboundEvent event = buildOutboundEvent(request);
        mongoTemplate.insert(event, "outbound_events");

        // 5. 審計
        auditLogMapper.insert(buildAuditLog("OUTBOUND", request.getProductId()));

        // 6. 清除快取
        cacheService.evictInventoryCache(request.getProductId());

        return buildResponse(event);

    } finally {
        redisLockService.unlock(lockKey);
    }
}
```

---

## 三、盤點作業流程（Stocktaking Operation）

### 流程圖

```mermaid
flowchart TD
    A[開始盤點] --> B[掃描庫位 QR Code]
    B --> C[查詢系統庫存<br/>MySQL]
    C --> D[掃描商品 QR Code]
    D --> E[輸入實際數量]
    E --> F{系統數量 vs 實際數量}

    F -->|一致| G[記錄盤點事件<br/>MongoDB]
    F -->|差異| H[標記差異]

    H --> I[拍照記錄]
    I --> J[填寫差異原因]
    J --> K[提交審核]

    K --> L{主管審核}

    L -->|批准| M[BEGIN MySQL Transaction]
    M --> N[更新庫存數量]
    N --> O[記錄盤點事件<br/>MongoDB]
    O --> P[記錄審計日誌]
    P --> Q[COMMIT Transaction]
    Q --> R[發送通知]

    L -->|拒絕| S[記錄拒絕原因<br/>MongoDB]
    S --> T[通知重新盤點]

    G --> U[盤點完成]
    R --> U
    T --> U

    style F fill:#FFF9C4
    style L fill:#FFCCBC
    style M fill:#C8E6C9
```

### 盤點服務實作

```java
@Service
public class StocktakingService {

    /**
     * 提交盤點結果
     */
    @Transactional(rollbackFor = Exception.class)
    public StocktakingResponse submitStocktaking(StocktakingRequest request) {
        // 1. 查詢系統庫存
        Inventory systemInventory = inventoryMapper.selectByProductAndLocation(
            request.getProductId(),
            request.getLocationId()
        );

        BigDecimal systemQuantity = systemInventory != null ?
            systemInventory.getQuantity() : BigDecimal.ZERO;
        BigDecimal actualQuantity = request.getActualQuantity();
        BigDecimal difference = actualQuantity.subtract(systemQuantity);

        // 2. 創建盤點事件（先寫入 MongoDB）
        StocktakingEvent event = StocktakingEvent.builder()
            .eventId(generateEventId())
            .productCode(request.getProductCode())
            .locationCode(request.getLocationCode())
            .systemQuantity(systemQuantity)
            .actualQuantity(actualQuantity)
            .difference(difference)
            .status(difference.compareTo(BigDecimal.ZERO) == 0 ?
                "MATCH" : "VARIANCE_FOUND")
            .operator(getCurrentOperator())
            .metadata(buildMetadata(request))
            .createdAt(LocalDateTime.now())
            .build();

        mongoTemplate.insert(event, "stocktaking_events");

        // 3. 如果有差異且未審核，標記為待審核
        if (difference.compareTo(BigDecimal.ZERO) != 0 && !request.isAutoApprove()) {
            event.setStatus("PENDING_REVIEW");
            mongoTemplate.save(event, "stocktaking_events");

            // 發送審核通知
            notificationService.sendStocktakingReviewNotification(event);

            return StocktakingResponse.builder()
                .eventId(event.getEventId())
                .status("PENDING_REVIEW")
                .message("盤點差異需要主管審核")
                .build();
        }

        // 4. 無差異或自動批准 - 直接調整庫存
        if (difference.compareTo(BigDecimal.ZERO) == 0 || request.isAutoApprove()) {
            adjustInventory(systemInventory, actualQuantity, event);
        }

        return StocktakingResponse.builder()
            .eventId(event.getEventId())
            .status(event.getStatus())
            .difference(difference)
            .build();
    }

    /**
     * 審核盤點結果
     */
    @Transactional(rollbackFor = Exception.class)
    public void reviewStocktaking(String eventId, ReviewRequest reviewRequest) {
        // 1. 查詢盤點事件
        StocktakingEvent event = mongoTemplate.findOne(
            Query.query(Criteria.where("eventId").is(eventId)),
            StocktakingEvent.class,
            "stocktaking_events"
        );

        if (event == null) {
            throw new EventNotFoundException("盤點事件不存在");
        }

        // 2. 更新審核資訊
        event.setReviewer(buildReviewer(reviewRequest));
        event.setStatus(reviewRequest.isApproved() ? "APPROVED" : "REJECTED");
        mongoTemplate.save(event, "stocktaking_events");

        // 3. 如果批准，調整庫存
        if (reviewRequest.isApproved()) {
            Inventory inventory = inventoryMapper.selectByProductAndLocation(
                event.getProductId(),
                event.getLocationId()
            );

            adjustInventory(inventory, event.getActualQuantity(), event);

            // 記錄審計日誌
            auditLogMapper.insert(AuditLog.builder()
                .userId(reviewRequest.getReviewerId())
                .actionType("STOCKTAKING_APPROVED")
                .resourceType("INVENTORY")
                .resourceId(inventory.getId().toString())
                .oldValue(event.getSystemQuantity().toString())
                .newValue(event.getActualQuantity().toString())
                .build());
        }
    }

    /**
     * 調整庫存（私有方法）
     */
    private void adjustInventory(Inventory inventory, BigDecimal newQuantity, StocktakingEvent event) {
        if (inventory == null) {
            // 創建新庫存記錄
            inventory = Inventory.builder()
                .productId(event.getProductId())
                .locationId(event.getLocationId())
                .quantity(newQuantity)
                .availableQuantity(newQuantity)
                .reservedQuantity(BigDecimal.ZERO)
                .build();
            inventoryMapper.insert(inventory);
        } else {
            // 更新現有庫存
            BigDecimal reserved = inventory.getReservedQuantity();
            inventory.setQuantity(newQuantity);
            inventory.setAvailableQuantity(newQuantity.subtract(reserved));
            inventoryMapper.updateById(inventory);
        }

        // 更新事件狀態
        event.setStatus("COMPLETED");
        event.setCompletedAt(LocalDateTime.now());
        mongoTemplate.save(event, "stocktaking_events");

        // 清除快取
        cacheService.evictInventoryCache(inventory.getProductId());
    }
}
```

---

## 四、資料一致性保證機制

### 1. 兩階段提交模擬（Application-Level 2PC）

```java
@Component
public class CrossDatabaseTransactionManager {

    @Autowired
    private DataSourceTransactionManager mysqlTransactionManager;

    @Autowired
    private MongoTemplate mongoTemplate;

    public <T> T executeInCrossDbTransaction(CrossDbTransactionCallback<T> callback) {
        TransactionStatus mysqlTransaction = null;
        String compensationId = UUID.randomUUID().toString();

        try {
            // Phase 1: Prepare
            mysqlTransaction = mysqlTransactionManager.getTransaction(
                new DefaultTransactionDefinition()
            );

            // 執行業務邏輯
            T result = callback.doInTransaction();

            // Phase 2: Commit
            mysqlTransactionManager.commit(mysqlTransaction);

            // 清除補償記錄
            mongoTemplate.remove(
                Query.query(Criteria.where("compensationId").is(compensationId)),
                "compensations"
            );

            return result;

        } catch (Exception e) {
            // Rollback MySQL
            if (mysqlTransaction != null) {
                mysqlTransactionManager.rollback(mysqlTransaction);
            }

            // 記錄 MongoDB 補償任務
            CompensationTask task = CompensationTask.builder()
                .compensationId(compensationId)
                .taskType("ROLLBACK_MONGO_OPERATIONS")
                .status("PENDING")
                .errorMessage(e.getMessage())
                .createdAt(LocalDateTime.now())
                .build();
            mongoTemplate.insert(task, "compensations");

            // 觸發補償
            compensationService.executeCompensation(compensationId);

            throw new CrossDatabaseTransactionException("跨資料庫事務失敗", e);
        }
    }
}
```

### 2. Saga 模式（長事務）

```mermaid
stateDiagram-v2
    [*] --> ValidateProduct
    ValidateProduct --> ValidateLocation: 驗證成功
    ValidateProduct --> Compensate1: 驗證失敗

    ValidateLocation --> UpdateInventory: 驗證成功
    ValidateLocation --> Compensate2: 驗證失敗

    UpdateInventory --> WriteMongoEvent: 更新成功
    UpdateInventory --> Compensate3: 更新失敗

    WriteMongoEvent --> WriteAuditLog: 寫入成功
    WriteMongoEvent --> Compensate4: 寫入失敗

    WriteAuditLog --> [*]: 完成

    Compensate1 --> [*]
    Compensate2 --> [*]
    Compensate3 --> RollbackInventory
    Compensate4 --> RollbackInventory
    RollbackInventory --> DeleteMongoEvent
    DeleteMongoEvent --> [*]
```

### 3. 冪等性設計

```java
@Service
public class IdempotentService {

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    /**
     * 冪等性檢查
     */
    public boolean isProcessed(String eventId) {
        String key = "idempotent:event:" + eventId;
        return Boolean.TRUE.equals(redisTemplate.hasKey(key));
    }

    /**
     * 標記為已處理
     */
    public void markAsProcessed(String eventId) {
        String key = "idempotent:event:" + eventId;
        redisTemplate.opsForValue().set(key, "1", 24, TimeUnit.HOURS);
    }

    /**
     * 冪等性包裝器
     */
    public <T> T executeIdempotent(String eventId, Supplier<T> operation) {
        if (isProcessed(eventId)) {
            throw new DuplicateOperationException("事件已處理: " + eventId);
        }

        T result = operation.get();
        markAsProcessed(eventId);

        return result;
    }
}
```

---

## 五、數據對賬機制

### 對賬流程

```java
@Scheduled(cron = "0 0 2 * * ?") // 每天凌晨 2 點
public void reconcileInventoryData() {
    log.info("開始執行庫存數據對賬...");

    // 1. 從 MySQL 讀取所有庫存
    List<Inventory> mysqlInventories = inventoryMapper.selectAll();

    // 2. 從 MongoDB 計算事件流得到的庫存
    Map<String, BigDecimal> mongoCalculatedInventories = calculateInventoryFromEvents();

    // 3. 對比差異
    List<ReconciliationDiscrepancy> discrepancies = new ArrayList<>();

    for (Inventory mysqlInv : mysqlInventories) {
        String key = mysqlInv.getProductId() + ":" + mysqlInv.getLocationId();
        BigDecimal mongoQuantity = mongoCalculatedInventories.getOrDefault(key, BigDecimal.ZERO);

        if (mysqlInv.getQuantity().compareTo(mongoQuantity) != 0) {
            discrepancies.add(ReconciliationDiscrepancy.builder()
                .productId(mysqlInv.getProductId())
                .locationId(mysqlInv.getLocationId())
                .mysqlQuantity(mysqlInv.getQuantity())
                .mongoCalculatedQuantity(mongoQuantity)
                .difference(mysqlInv.getQuantity().subtract(mongoQuantity))
                .detectedAt(LocalDateTime.now())
                .build());
        }
    }

    // 4. 保存差異報告
    if (!discrepancies.isEmpty()) {
        mongoTemplate.insert(ReconciliationReport.builder()
            .reportId(generateReportId())
            .discrepancies(discrepancies)
            .totalDiscrepancies(discrepancies.size())
            .createdAt(LocalDateTime.now())
            .build(), "reconciliation_reports");

        // 5. 發送告警
        alertService.sendReconciliationAlert(discrepancies);
    }

    log.info("庫存對賬完成，發現 {} 筆差異", discrepancies.size());
}

private Map<String, BigDecimal> calculateInventoryFromEvents() {
    Map<String, BigDecimal> result = new HashMap<>();

    // 計算所有入庫
    List<InboundEvent> inboundEvents = mongoTemplate.find(
        new Query(),
        InboundEvent.class,
        "inbound_events"
    );
    for (InboundEvent event : inboundEvents) {
        String key = event.getProductId() + ":" + event.getLocationId();
        result.merge(key, event.getQuantity(), BigDecimal::add);
    }

    // 扣除所有出庫
    List<OutboundEvent> outboundEvents = mongoTemplate.find(
        new Query(),
        OutboundEvent.class,
        "outbound_events"
    );
    for (OutboundEvent event : outboundEvents) {
        String key = event.getProductId() + ":" + event.getLocationId();
        result.merge(key, event.getActualQuantity(), BigDecimal::subtract);
    }

    return result;
}
```

---

## 六、故障恢復策略

### 1. MySQL 故障

```java
@Component
public class DatabaseFailoverHandler {

    @EventListener(ApplicationReadyEvent.class)
    public void checkDatabaseHealth() {
        // 定期健康檢查
        scheduler.scheduleAtFixedRate(() -> {
            try {
                mysqlDataSource.getConnection().isValid(5);
            } catch (SQLException e) {
                handleMySQLFailure(e);
            }
        }, 0, 30, TimeUnit.SECONDS);
    }

    private void handleMySQLFailure(SQLException e) {
        log.error("MySQL 連接失敗", e);

        // 1. 切換到唯讀模式
        systemStateManager.setReadOnlyMode(true);

        // 2. 通知運維
        alertService.sendDatabaseAlert("MySQL 故障", e);

        // 3. 嘗試切換到從庫
        dataSourceRouter.switchToSlave();
    }
}
```

### 2. MongoDB 故障

```java
private void handleMongoFailure(MongoException e) {
    log.error("MongoDB 寫入失敗", e);

    // 1. 記錄失敗事件到本地檔案
    eventBackupService.backupToLocalFile(event);

    // 2. 加入重試隊列
    retryQueue.offer(event);

    // 3. MySQL 事務繼續（降級處理）
    // MongoDB 事件稍後補償
}
```

---

## 七、性能優化

### 1. 批次處理

```java
@Service
public class BatchInboundService {

    private static final int BATCH_SIZE = 100;

    public BatchInboundResponse processBatchInbound(List<InboundRequest> requests) {
        List<List<InboundRequest>> batches = Lists.partition(requests, BATCH_SIZE);

        for (List<InboundRequest> batch : batches) {
            processBatch(batch);
        }
    }

    @Transactional
    private void processBatch(List<InboundRequest> batch) {
        // 批次更新 MySQL
        List<Inventory> inventoriesToUpdate = new ArrayList<>();
        List<InboundEvent> eventsToInsert = new ArrayList<>();

        for (InboundRequest request : batch) {
            // 準備數據
            Inventory inventory = prepareInventory(request);
            InboundEvent event = prepareEvent(request);

            inventoriesToUpdate.add(inventory);
            eventsToInsert.add(event);
        }

        // 批次操作
        inventoryMapper.batchUpdate(inventoriesToUpdate);
        mongoTemplate.insert(eventsToInsert, "inbound_events");
    }
}
```

### 2. 非同步處理

```java
@Service
public class AsyncEventProcessor {

    @Async("eventExecutor")
    public CompletableFuture<Void> processEventAsync(WarehouseEvent event) {
        return CompletableFuture.runAsync(() -> {
            mongoTemplate.insert(event, getCollectionName(event));
        });
    }
}
```

---

## 八、監控與告警

### 關鍵指標

1. **跨資料庫事務成功率**
2. **MySQL 與 MongoDB 數據一致性**
3. **分布式鎖等待時間**
4. **庫存對賬差異數量**
5. **補償任務執行狀況**

### 告警規則

- 事務成功率 < 99% → 立即告警
- 對賬差異 > 10 筆 → 每日報告
- 分布式鎖超時 > 5 秒 → 性能告警
- MongoDB 寫入失敗率 > 1% → 立即告警
