# 技術重點與最佳實踐

## 目錄

- [Spring Boot 3 技術重點](#spring-boot-3-技術重點)
- [Spring Security 6 技術重點](#spring-security-6-技術重點)
- [MyBatis 技術重點](#mybatis-技術重點)
- [MongoDB 技術重點](#mongodb-技術重點)
- [Redis 技術重點](#redis-技術重點)
- [跨資料庫協作](#跨資料庫協作)
- [QR Code 技術重點](#qr-code-技術重點)
- [Vue 3 技術重點](#vue-3-技術重點)
- [Kubernetes 技術重點](#kubernetes-技術重點)
- [CI/CD 技術重點](#cicd-技術重點)

---

## Spring Boot 3 技術重點

### 1. 為什麼選擇 Spring Boot 3？

- **Jakarta EE 9+**: 使用 `jakarta.*` 取代 `javax.*`
- **原生映像支援**: 支援 GraalVM Native Image（本專案未啟用）
- **Java 17 基線**: 充分利用 Java 17 新特性（Record、Pattern Matching、Sealed Classes）
- **性能提升**: 啟動時間和記憶體使用優化

### 2. 核心配置說明

#### application.yml 分層設計

```yaml
# 開發環境
spring:
  profiles:
    active: dev
  datasource:
    hikari:
      maximum-pool-size: 10  # 開發環境連接池較小

---
# 生產環境
spring:
  profiles:
    active: prod
  datasource:
    hikari:
      maximum-pool-size: 50  # 生產環境連接池較大
```

**重點**：
- 使用 `---` 分隔多個 Profile
- 環境變數注入：`${MYSQL_HOST:localhost}`
- 預設值設定：冒號後為預設值

### 3. HikariCP 連接池優化

```yaml
hikari:
  maximum-pool-size: 50          # 最大連接數
  minimum-idle: 5                # 最小空閒連接
  connection-timeout: 30000      # 連接超時（30秒）
  idle-timeout: 600000           # 空閒超時（10分鐘）
  max-lifetime: 1800000          # 連接最大存活時間（30分鐘）
  connection-test-query: SELECT 1 # 連接測試查詢
```

**最佳實踐**：
- `maximum-pool-size` = (核心數 × 2) + 磁碟數量
- 設置 `connection-test-query` 檢測連接有效性
- 定期回收長時間連接（`max-lifetime`）

### 4. @Transactional 事務管理

```java
@Transactional(rollbackFor = Exception.class)
public InboundResponse processInbound(InboundRequest request) {
    // MySQL 操作
    inventoryMapper.update(inventory);

    // MongoDB 操作（包含在同一事務中）
    mongoTemplate.insert(event);

    // 任何異常都會回滾 MySQL
}
```

**注意事項**：
- `rollbackFor = Exception.class`：checked 異常也回滾
- 預設只回滾 RuntimeException 和 Error
- MongoDB 不支援多文檔事務（單機），需要應用層補償

---

## Spring Security 6 技術重點

### 1. SecurityFilterChain 配置（取代 WebSecurityConfigurerAdapter）

Spring Security 6 移除了 `WebSecurityConfigurerAdapter`，改用函數式配置：

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    http
        .csrf(AbstractHttpConfigurer::disable)
        .cors(cors -> cors.configurationSource(corsConfigurationSource()))
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers("/auth/**").permitAll()
            .anyRequest().authenticated()
        );
    return http.build();
}
```

**重點**：
- Lambda 風格配置更簡潔
- STATELESS：不創建 Session，完全依賴 JWT
- CSRF 禁用：JWT 不需要 CSRF 保護

### 2. JWT 認證流程

```
Client Request
     ↓
[JwtAuthFilter]
     ↓ 提取 Token
     ↓ 驗證簽名和過期時間
     ↓ 檢查黑名單（Redis）
     ↓ 加載用戶詳情
     ↓ 設置 SecurityContext
     ↓
[Controller]
     ↓ @PreAuthorize("hasAuthority('XXX')")
     ↓
Business Logic
```

**技術細節**：
- Token 格式：`Authorization: Bearer {jwt}`
- Token 組成：Header.Payload.Signature
- 簽名算法：HS256（HMAC-SHA256）
- 密鑰長度：≥256 bits

### 3. RBAC 權限模型

```
User (用戶)
  ↓ N:M
Role (角色)
  ↓ N:M
Permission (權限)
```

**權限檢查方式**：

1. **方法級別**：
```java
@PreAuthorize("hasAuthority('INBOUND_EXECUTE')")
public InboundResponse processInbound(InboundRequest request) {
    // ...
}
```

2. **URL 級別**：
```java
.requestMatchers(HttpMethod.POST, "/inbound/**")
    .hasAuthority("INBOUND_EXECUTE")
```

3. **表達式級別**：
```java
@PreAuthorize("hasRole('ADMIN') or @securityService.isOwner(#userId)")
```

### 4. Token 黑名單機制

**為什麼需要黑名單？**
- JWT 無狀態，無法直接撤銷
- 用戶登出後，Token 仍在有效期內
- 需要主動將 Token 加入黑名單

**實現方式**：
```java
// 登出時加入黑名單
String key = "blacklist:token:" + token;
long ttl = jwtProvider.getExpirationTime(token); // Token 剩餘有效期
redisTemplate.opsForValue().set(key, "1", ttl, TimeUnit.MILLISECONDS);
```

**性能優化**：
- Redis O(1) 查詢
- TTL 自動過期
- 不影響請求速度

---

## MyBatis 技術重點

### 1. 為什麼選擇 MyBatis 而不是 JPA？

| 特性 | MyBatis | JPA/Hibernate |
|------|---------|---------------|
| **SQL 控制** | 完全控制 | 自動生成（有時不優化） |
| **複雜查詢** | 靈活自如 | 需要 Native Query |
| **學習曲線** | 低（熟悉 SQL 即可） | 高（需學習 HQL/JPQL） |
| **性能調優** | 直接優化 SQL | 需要理解底層生成邏輯 |
| **團隊熟悉度** | SQL 是通用技能 | 需要 ORM 經驗 |

### 2. Mapper 接口與 XML 分離

**接口定義**：
```java
@Mapper
public interface ProductMapper {
    Product findByProductCode(String productCode);
    List<Product> findAllActive();
    int insert(Product product);
}
```

**XML 實現**：
```xml
<mapper namespace="com.warehouse.mapper.ProductMapper">
    <select id="findByProductCode" resultType="Product">
        SELECT * FROM products WHERE product_code = #{productCode}
    </select>
</mapper>
```

**優點**：
- 接口定義清晰
- SQL 與 Java 代碼分離
- 便於複用和維護

### 3. 動態 SQL

```xml
<select id="searchProducts" resultType="Product">
    SELECT * FROM products
    <where>
        <if test="category != null">
            AND category = #{category}
        </if>
        <if test="active != null">
            AND active = #{active}
        </if>
    </where>
</select>
```

**常用標籤**：
- `<if>`：條件判斷
- `<choose>/<when>/<otherwise>`：多分支選擇
- `<foreach>`：循環（批次操作）
- `<where>`：智能處理 AND/OR

### 4. 悲觀鎖實現

```java
@Select("SELECT * FROM inventory
         WHERE product_id = #{productId} AND location_id = #{locationId}
         FOR UPDATE")
Inventory selectForUpdate(Long productId, Long locationId);
```

**注意事項**：
- 必須在事務中使用
- 會鎖定查詢的資料行
- 其他事務必須等待
- 防止髒讀和不可重複讀

---

## MongoDB 技術重點

### 1. 為什麼使用 MongoDB 儲存事件？

**優勢**：
- **Schema 靈活**：事件結構可能變化，不需要 ALTER TABLE
- **嵌套文檔**：可以直接儲存複雜對象（如 qrCodeData、operator）
- **寫入性能**：適合高頻寫入場景
- **水平擴展**：支援 Sharding
- **時間序列**：適合儲存歷史事件

### 2. Document 設計原則

**入庫事件範例**：
```json
{
  "_id": "ObjectId",
  "eventId": "INB-2025-001",
  "eventType": "INBOUND",
  "productCode": "PROD-001",
  "quantity": 100,
  "operator": {              // 嵌套文檔
    "userId": 123,
    "username": "operator01"
  },
  "qrCodeData": {            // 嵌套文檔
    "raw": "INBOUND|PROD-001|100",
    "scannedAt": ISODate("...")
  },
  "createdAt": ISODate("...")
}
```

**設計原則**：
- 相關數據嵌套在一起（減少 JOIN）
- 使用有意義的欄位名
- 日期使用 ISODate 類型
- 加上索引的欄位

### 3. MongoTemplate 使用

**插入文檔**：
```java
InboundEvent event = InboundEvent.builder()
    .eventId("INB-001")
    .productCode("PROD-001")
    .build();

mongoTemplate.insert(event, "inbound_events");
```

**查詢文檔**：
```java
Query query = new Query();
query.addCriteria(Criteria.where("productCode").is("PROD-001"));
query.addCriteria(Criteria.where("createdAt").gte(startDate).lte(endDate));

List<InboundEvent> events = mongoTemplate.find(query, InboundEvent.class);
```

**更新文檔**：
```java
Query query = new Query(Criteria.where("eventId").is("INB-001"));
Update update = new Update().set("status", "COMPLETED");

mongoTemplate.updateFirst(query, update, InboundEvent.class);
```

### 4. 索引設計

```javascript
// 唯一索引
db.inbound_events.createIndex({ "eventId": 1 }, { unique: true })

// 複合索引（查詢商品的所有入庫記錄）
db.inbound_events.createIndex({ "productCode": 1, "createdAt": -1 })

// TTL 索引（90 天後自動刪除）
db.scanner_logs.createIndex({ "createdAt": -1 }, { expireAfterSeconds: 7776000 })
```

**索引策略**：
- 高頻查詢欄位加索引
- 複合索引注意順序（最左前綴原則）
- TTL 索引自動清理舊數據
- 避免過多索引（影響寫入性能）

---

## Redis 技術重點

### 1. Redis 在本專案的三大用途

#### 用途 1：分布式鎖

**場景**：防止同一商品同一庫位併發入庫

```java
String lockKey = "inbound:lock:" + productCode + ":" + locationCode;
Boolean locked = redisTemplate.opsForValue()
    .setIfAbsent(lockKey, "1", 10, TimeUnit.SECONDS);

if (Boolean.FALSE.equals(locked)) {
    throw new RuntimeException("併發衝突");
}
```

**原理**：
- `SETNX`（SET if Not eXists）
- 原子操作，保證只有一個客戶端成功
- 設置過期時間防止死鎖

#### 用途 2：Token 黑名單

**場景**：用戶登出後撤銷 JWT Token

```java
String key = "blacklist:token:" + token;
long ttl = jwtProvider.getRemainingTime(token);
redisTemplate.opsForValue().set(key, "1", ttl, TimeUnit.MILLISECONDS);
```

**特點**：
- TTL 設置為 Token 剩餘有效期
- 過期自動刪除，節省空間
- O(1) 查詢性能

#### 用途 3：快取

**場景**：快取熱門商品資訊

```java
@Cacheable(value = "products", key = "#productCode")
public Product getProductByCode(String productCode) {
    return productMapper.findByProductCode(productCode);
}

@CacheEvict(value = "products", key = "#productCode")
public void updateProduct(String productCode, Product product) {
    productMapper.update(product);
}
```

### 2. Redis 數據結構選擇

| 數據結構 | 使用場景 | 範例 |
|---------|---------|------|
| **String** | 分布式鎖、計數器 | `SET lock:key 1 EX 10 NX` |
| **Hash** | 快取對象 | `HSET product:001 name "商品A" price 100` |
| **List** | 消息隊列 | `LPUSH queue:task task1` |
| **Set** | 去重、標籤 | `SADD product:tags tag1 tag2` |
| **Sorted Set** | 排行榜 | `ZADD leaderboard 100 user1` |

---

## 跨資料庫協作

### 1. 為什麼需要跨資料庫？

| 資料庫 | 用途 | 特性 |
|--------|------|------|
| **MySQL** | 即時庫存、商品、用戶 | 強一致性、事務支援、結構化查詢 |
| **MongoDB** | 入庫/出庫/盤點事件 | 靈活 Schema、高寫入性能、事件溯源 |
| **Redis** | 快取、鎖、黑名單 | 極高性能、過期機制、原子操作 |

### 2. 數據一致性保證

#### 最終一致性策略

```
MySQL 操作成功
    ↓
MongoDB 操作成功 → 提交事務
    ↓
MongoDB 操作失敗 → 回滾 MySQL
```

**實現代碼**：
```java
@Transactional(rollbackFor = Exception.class)
public void processInbound() {
    // 1. MySQL 操作
    inventoryMapper.update(inventory);

    // 2. MongoDB 操作
    try {
        mongoTemplate.insert(event);
    } catch (MongoException e) {
        // MongoDB 失敗，拋出異常觸發 MySQL 回滾
        throw new RuntimeException("MongoDB 寫入失敗", e);
    }

    // 3. Redis 快取更新（異步，不影響事務）
    asyncService.evictCache(cacheKey);
}
```

### 3. 數據對賬機制

**定時任務**：每天凌晨 2 點執行

```java
@Scheduled(cron = "0 0 2 * * ?")
public void reconcileInventory() {
    // 1. 從 MySQL 讀取所有庫存
    List<Inventory> mysqlInventories = inventoryMapper.selectAll();

    // 2. 從 MongoDB 計算事件流得到的庫存
    Map<String, BigDecimal> mongoInventories = calculateFromEvents();

    // 3. 比對差異
    List<Discrepancy> discrepancies = compare(mysqlInventories, mongoInventories);

    // 4. 差異超過閾值則告警
    if (!discrepancies.isEmpty()) {
        alertService.sendAlert(discrepancies);
    }
}
```

---

## QR Code 技術重點

### 1. ZXing 庫選型

**為什麼選擇 ZXing？**
- Google 開源，社區活躍
- 支援多種條碼格式（QR Code, EAN, Code128 等）
- Java 原生支援，無需 JNI
- 性能優秀，準確率高

### 2. 容錯級別選擇

| 級別 | 容錯率 | 數據密度 | 適用場景 |
|------|--------|---------|---------|
| L | 7% | 高 | 乾淨環境 |
| M | 15% | 中高 | 一般場景 |
| Q | 25% | 中低 | 可能磨損 |
| **H** | **30%** | **低** | **倉庫環境（推薦）** |

**本專案選擇 H 級別**：
- 倉庫環境可能有灰塵、油污
- 標籤可能磨損
- 犧牲部分數據密度換取穩定性

### 3. QR Code 數據格式設計

```
INBOUND|PROD-001|100|BATCH-2025-001
   ↑       ↑      ↑         ↑
  操作    商品   數量      批次
```

**設計原則**：
- 使用 `|` 分隔（不會出現在業務數據中）
- 第一個欄位是操作類型（路由到不同處理器）
- 包含核心業務數據，減少後續查詢
- 長度適中（過長影響識別速度）

---

## Vue 3 技術重點

### 1. 為什麼選擇 Optional API？

**Composition API vs Optional API**：

```javascript
// Optional API（本專案採用）
export default {
  name: 'InboundScan',
  data() {
    return {
      form: {
        productCode: '',
        quantity: 0
      }
    }
  },
  methods: {
    async handleSubmit() {
      await axios.post('/api/inbound', this.form)
    }
  }
}
```

**選擇理由**：
- 團隊熟悉 Vue 2 語法
- 學習曲線平緩
- 適合中小型專案
- 邏輯清晰易理解

### 2. Pinia 狀態管理

**為什麼用 Pinia 而不是 Vuex？**
- 更簡潔的 API
- TypeScript 支援更好
- 自動 DevTools 整合
- 不需要 mutations

**範例**：
```javascript
export const useAuthStore = defineStore('auth', {
  state: () => ({
    user: null,
    accessToken: localStorage.getItem('accessToken')
  }),

  getters: {
    isAuthenticated: (state) => !!state.accessToken
  },

  actions: {
    async login(username, password) {
      const res = await axios.post('/api/auth/login', { username, password })
      this.accessToken = res.data.accessToken
      localStorage.setItem('accessToken', res.data.accessToken)
    }
  }
})
```

### 3. Axios 攔截器

**請求攔截器**：自動添加 JWT Token
```javascript
axios.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})
```

**響應攔截器**：統一錯誤處理
```javascript
axios.interceptors.response.use(
  response => response,
  error => {
    if (error.response?.status === 401) {
      // Token 過期，跳轉登入頁
      router.push('/login')
    }
    return Promise.reject(error)
  }
)
```

---

## Kubernetes 技術重點

### 1. 為什麼選擇 Kubernetes？

**優勢**：
- **自動擴縮容**：根據負載自動調整 Pod 數量
- **自我修復**：Pod 崩潰自動重啟
- **服務發現**：自動 DNS 和負載均衡
- **滾動更新**：零停機部署
- **聲明式配置**：YAML 定義期望狀態

### 2. 部署策略

**滾動更新**：
```yaml
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxUnavailable: 1  # 最多停止 1 個 Pod
      maxSurge: 1        # 最多額外創建 1 個 Pod
```

**流程**：
```
原有 3 個 Pod: [A] [B] [C]
  ↓ 創建新 Pod
[A] [B] [C] [D]
  ↓ 停止舊 Pod
[A] [B] [D]
  ↓ 創建新 Pod
[A] [B] [D] [E]
  ↓ 停止舊 Pod
[B] [D] [E]
  ↓ 創建新 Pod
[B] [D] [E] [F]
  ↓ 停止舊 Pod
[D] [E] [F]
```

### 3. 健康檢查

**Liveness Probe**：檢測 Pod 是否存活
```yaml
livenessProbe:
  httpGet:
    path: /actuator/health
    port: 8080
  initialDelaySeconds: 120
  periodSeconds: 30
```

**Readiness Probe**：檢測 Pod 是否就緒
```yaml
readinessProbe:
  httpGet:
    path: /actuator/health
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 10
```

**區別**：
- Liveness 失敗 → 重啟 Pod
- Readiness 失敗 → 從 Service 移除，不接收流量

---

## CI/CD 技術重點

### 1. Jenkins Pipeline 階段

```
┌─────────────┐
│  Checkout   │ ← 拉取代碼
└──────┬──────┘
       │
┌──────▼──────┐
│    Build    │ ← Maven 構建
└──────┬──────┘
       │
┌──────▼──────┐
│    Test     │ ← 單元測試
└──────┬──────┘
       │
┌──────▼──────┐
│   Quality   │ ← SonarQube 掃描
│    Gate     │
└──────┬──────┘
       │
┌──────▼──────┐
│   Docker    │ ← 構建鏡像
│    Build    │
└──────┬──────┘
       │
┌──────▼──────┐
│  Security   │ ← Trivy 掃描
│    Scan     │
└──────┬──────┘
       │
┌──────▼──────┐
│   Push to   │ ← 推送 Nexus
│    Nexus    │
└──────┬──────┘
       │
┌──────▼──────┐
│   Deploy    │ ← 部署 K8s
│     K8s     │
└──────┬──────┘
       │
┌──────▼──────┐
│   Verify    │ ← 驗證部署
└─────────────┘
```

### 2. Nexus 三大功能

1. **Maven Repository**：儲存 JAR 包
2. **Docker Registry**：儲存 Docker 鏡像
3. **Proxy Repository**：代理 Maven Central、Docker Hub

### 3. GitOps 工作流

```
開發 → Push Code → Jenkins 自動觸發
              ↓
         構建 + 測試
              ↓
         推送鏡像到 Nexus
              ↓
       更新 K8s Deployment
              ↓
         K8s 滾動更新
              ↓
          驗證部署
```

---

## 總結

本專案綜合運用了多項企業級技術，每項技術的選型都有明確的理由：

- **Spring Boot 3**：現代化 Java 框架
- **MyBatis**：靈活的 SQL 控制
- **MongoDB**：事件溯源和靈活 Schema
- **Redis**：高性能快取和分布式鎖
- **JWT**：無狀態認證
- **Vue 3**：漸進式前端框架
- **Kubernetes**：容器編排
- **Jenkins + Nexus**：完整 CI/CD

這些技術組合形成了一個高性能、高可用、易維護的智能倉儲管理系統。
