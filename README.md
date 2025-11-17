# Smart Warehouse System - 智能倉儲管理系統

[![Java](https://img.shields.io/badge/Java-17-orange)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.2.1-brightgreen)](https://spring.io/projects/spring-boot)
[![Vue](https://img.shields.io/badge/Vue-3.4-green)](https://vuejs.org/)
[![License](https://img.shields.io/badge/License-MIT-blue)](LICENSE)

企業級智能倉儲管理系統，採用 **Spring Boot 3 + Vue 3 + MongoDB + MySQL + Redis** 架構，支援 QR Code 掃碼入庫/出庫、即時庫存管理、跨資料庫協作、RBAC 權限控制等完整功能。

## 目錄

- [功能特性](#功能特性)
- [技術棧](#技術棧)
- [技術重點](#技術重點)
- [系統架構](#系統架構)
- [快速開始](#快速開始)
- [部署指南](#部署指南)
- [API 文檔](#api-文檔)
- [開發指南](#開發指南)
- [貢獻指南](#貢獻指南)
- [授權協議](#授權協議)

## 功能特性

### 🎯 核心功能

- ✅ **QR Code 掃碼作業**
  - 入庫掃碼自動識別商品
  - 出庫掃碼驗證庫存
  - 盤點掃碼快速錄入

- ✅ **即時庫存管理**
  - 多倉庫多庫位管理
  - 批次管理與追溯
  - 保質期預警
  - 庫存預留機制

- ✅ **跨資料庫協作**
  - MySQL 儲存結構化資料
  - MongoDB 儲存事件流資料
  - Redis 提供快取與分布式鎖
  - 保證最終一致性

- ✅ **權限管理（RBAC）**
  - 基於角色的訪問控制
  - 細粒度權限管理
  - 用戶、角色、權限三層設計

- ✅ **安全機制**
  - JWT 認證 + Refresh Token
  - Token 黑名單
  - MFA 多因素認證（可選）
  - 登入風險檢測

- ✅ **審計日誌**
  - 所有關鍵操作記錄
  - 變更追蹤（Old/New Value）
  - IP 與 User Agent 記錄

### 📊 業務功能

| 模組 | 功能 |
|------|------|
| **商品管理** | 商品基本資料、分類管理、規格管理 |
| **倉庫管理** | 倉庫資料、庫位管理、容量管理 |
| **入庫作業** | QR 掃碼入庫、批次管理、品質檢驗 |
| **出庫作業** | QR 掃碼出庫、庫存驗證、揀貨路徑 |
| **盤點作業** | 定期盤點、差異處理、審核流程 |
| **庫存查詢** | 即時庫存、批次查詢、到期預警 |
| **報表統計** | 入出庫報表、庫存報表、作業效率 |

## 技術棧

### 後端

| 技術 | 版本 | 說明 |
|------|------|------|
| Java | 17 | 主要開發語言 |
| Spring Boot | 3.2.1 | 應用框架 |
| Spring Security | 6 | 安全框架 |
| MyBatis | 3.0.3 | ORM 框架（不使用 JPA） |
| MySQL | 8.0 | 主資料庫 |
| MongoDB | 7.0 | 事件資料庫 |
| Redis | 7.0 | 快取與分布式鎖 |
| JWT | 0.12.3 | 認證 Token |
| ZXing | 3.5.2 | QR Code 生成與解析 |
| MapStruct | 1.5.5 | 物件映射 |
| Lombok | - | 簡化代碼 |

### 前端

| 技術 | 版本 | 說明 |
|------|------|------|
| Vue | 3.4 | 前端框架（Optional API） |
| Pinia | 2.1 | 狀態管理 |
| Vue Router | 4.2 | 路由管理 |
| Axios | 1.6 | HTTP 客戶端 |
| qrcode.vue | 3.4 | QR Code 顯示 |
| vue-qrcode-reader | 5.5 | QR Code 掃描 |
| 純 CSS | - | 樣式設計（無 UI 框架） |

### 部署

| 技術 | 版本 | 說明 |
|------|------|------|
| Docker | Latest | 容器化 |
| Kubernetes | 1.28+ | 容器編排（Docker Desktop） |
| Jenkins | Latest | CI/CD 工具 |
| Nexus | 3.x | 私有倉庫 |
| Rocky Linux | 9.6 | 伺服器作業系統 |

## 技術重點

本專案採用多項企業級技術，每項技術都有其特定的使用場景和最佳實踐：

### 🔥 核心技術亮點

1. **跨資料庫協作**
   - MySQL：即時庫存（強一致性）
   - MongoDB：事件溯源（靈活 Schema）
   - Redis：快取 + 分布式鎖（高性能）
   - 詳見：[docs/cross-db.md](docs/cross-db.md)

2. **Spring Security 6 + JWT**
   - 無狀態認證，支援水平擴展
   - Token 黑名單機制（Redis）
   - RBAC 細粒度權限控制
   - 詳見：[docs/security.md](docs/security.md)

3. **MyBatis vs JPA**
   - 為什麼選擇 MyBatis？
   - 複雜查詢需要精確 SQL 控制
   - 性能調優更靈活
   - 團隊熟悉 SQL

4. **QR Code 掃碼**
   - ZXing 庫（Google 開源）
   - 容錯級別 H（30% 損壞仍可識別）
   - 自定義數據格式：`INBOUND|PROD-001|100|BATCH-001`

5. **分布式鎖**
   - Redis SETNX 實現
   - 防止併發入庫導致數據不一致
   - 自動過期防止死鎖

6. **事件溯源**
   - MongoDB 儲存完整業務事件
   - 支援審計和數據恢復
   - 便於問題追溯

7. **Vue 3 Optional API**
   - 簡潔易懂，學習曲線平緩
   - 適合中小型團隊
   - 純 CSS 設計（無 UI 框架依賴）

8. **Kubernetes 部署**
   - 自動擴縮容
   - 滾動更新（零停機）
   - 自我修復

9. **CI/CD 流水線**
   - Jenkins + Nexus
   - 自動構建、測試、掃描、部署
   - 支援回滾

### 📚 詳細技術文檔

完整的技術重點和最佳實踐請參考：

- **[docs/tech-highlights.md](docs/tech-highlights.md)** - 🌟 詳細技術重點說明
  - Spring Boot 3 配置
  - Spring Security 6 認證流程
  - MyBatis 最佳實踐
  - MongoDB 文檔設計
  - Redis 使用場景
  - 跨資料庫協作
  - QR Code 技術細節
  - Vue 3 開發指南
  - Kubernetes 部署策略
  - CI/CD 流程

- **[docs/cross-db.md](docs/cross-db.md)** - 跨資料庫協作詳細流程
- **[docs/security.md](docs/security.md)** - 安全設計
- **[docs/architecture.md](docs/architecture.md)** - 系統架構
- **[docs/db.md](docs/db.md)** - 資料庫設計

## 系統架構

### 整體架構圖

```
┌─────────────────────────────────────────────────────────────┐
│                         用戶層                               │
├─────────────────────────────────────────────────────────────┤
│  手持掃碼設備  │  PC 瀏覽器  │  平板  │  行動裝置            │
└───────────┬─────────────────────────────────────────────────┘
            │
            ├───────────────────────────┐
            │                           │
┌───────────▼───────────┐   ┌───────────▼───────────┐
│    Vue 3 前端         │   │   QR Code 掃碼         │
│  - 作業頁面           │   │  - 入庫掃描            │
│  - 管理後台           │   │  - 出庫掃描            │
│  - 即時庫存           │   │  - 盤點掃描            │
└───────────┬───────────┘   └───────────┬───────────┘
            │                           │
            └───────────┬───────────────┘
                        │
        ┌───────────────▼───────────────┐
        │      Ingress (Nginx)          │
        └───────────────┬───────────────┘
                        │
    ┌───────────────────┴───────────────────┐
    │                                       │
┌───▼──────────────────────┐    ┌──────────▼─────────────┐
│   Spring Boot 後端       │    │   靜態資源服務          │
│  - REST API              │    │  - 前端資源             │
│  - Security + JWT        │    │  - QR 圖片              │
│  - Service 層            │    └────────────────────────┘
│  - MyBatis Mapper        │
└───┬──────────────────────┘
    │
    ├──────────┬──────────┬──────────┐
    │          │          │          │
┌───▼────┐ ┌──▼──────┐ ┌─▼───────┐ ┌▼────────┐
│ MySQL  │ │ MongoDB │ │  Redis  │ │  File   │
│ (主DB) │ │ (事件)  │ │ (快取)  │ │ Storage │
└────────┘ └─────────┘ └─────────┘ └─────────┘
```

### 資料流架構

詳見 [docs/cross-db.md](docs/cross-db.md)

### 部署架構

```
┌─────────────────────────────────────────────┐
│           Kubernetes Cluster                │
│  ┌───────────────────────────────────────┐  │
│  │  Ingress Controller (Nginx)           │  │
│  └─────────────┬─────────────────────────┘  │
│                │                             │
│  ┌─────────────┴─────────────┐              │
│  │                           │              │
│  ▼                           ▼              │
│ ┌──────────────┐      ┌──────────────┐     │
│ │  Frontend    │      │   Backend    │     │
│ │  (Pod x 2)   │      │   (Pod x 3)  │     │
│ └──────────────┘      └──────┬───────┘     │
│                              │              │
│  ┌──────────┬────────────────┴───┬───────┐ │
│  │          │                    │       │ │
│  ▼          ▼                    ▼       ▼ │
│ ┌─────┐  ┌─────────┐  ┌───────┐ ┌─────┐  │
│ │MySQL│  │ MongoDB │  │ Redis │ │ PVC │  │
│ │ Pod │  │   Pod   │  │  Pod  │ │     │  │
│ └─────┘  └─────────┘  └───────┘ └─────┘  │
└─────────────────────────────────────────────┘
```

## 快速開始

### 前置要求

- JDK 17+
- Maven 3.8+
- Node.js 20+
- Docker Desktop (with Kubernetes enabled)
- Git

### 本地開發

#### 1. Clone 專案

```bash
git clone https://github.com/your-org/smart-warehouse-system.git
cd smart-warehouse-system
```

#### 2. 啟動資料庫（Docker Compose）

```bash
# 創建 docker-compose.yml 用於本地開發
docker-compose up -d mysql mongodb redis
```

#### 3. 初始化 MySQL 資料庫

```bash
# 連接 MySQL
mysql -h localhost -u root -p

# 執行 schema.sql
source backend/src/main/resources/schema.sql
```

#### 4. 啟動後端

```bash
cd backend
mvn spring-boot:run
```

後端將在 `http://localhost:8080` 啟動

#### 5. 啟動前端

```bash
cd frontend
npm install
npm run dev
```

前端將在 `http://localhost:5173` 啟動

#### 6. 訪問應用

- 前端: http://localhost:5173
- 後端 API: http://localhost:8080/api
- Swagger UI: http://localhost:8080/swagger-ui.html
- 默認帳號: `admin` / `Admin@123`

## 部署指南

### Docker Desktop Kubernetes 部署

#### 1. 啟用 Kubernetes

在 Docker Desktop 設置中啟用 Kubernetes

#### 2. 安裝 Ingress Nginx

```bash
kubectl apply -f https://raw.githubusercontent.com/kubernetes/ingress-nginx/controller-v1.9.4/deploy/static/provider/cloud/deploy.yaml
```

#### 3. 構建鏡像

```bash
# 構建後端鏡像
cd backend
docker build -t warehouse-backend:latest .

# 構建前端鏡像
cd ../frontend
docker build -t warehouse-frontend:latest .
```

#### 4. 部署到 Kubernetes

```bash
# 應用所有配置
kubectl apply -f k8s/

# 檢查部署狀態
kubectl get all -n warehouse
```

#### 5. 配置 hosts

```bash
# 編輯 /etc/hosts (Linux/Mac) 或 C:\Windows\System32\drivers\etc\hosts (Windows)
127.0.0.1 warehouse.local
```

#### 6. 訪問應用

打開瀏覽器訪問: http://warehouse.local

### Jenkins CI/CD 部署

詳見 [docs/deploy.md](docs/deploy.md) 和 [jenkins/nexus-setup.md](jenkins/nexus-setup.md)

## API 文檔

### Swagger UI

啟動後端後訪問: http://localhost:8080/swagger-ui.html

### 主要 API 端點

#### 認證相關

- `POST /api/auth/login` - 用戶登入
- `POST /api/auth/logout` - 用戶登出
- `POST /api/auth/refresh` - 刷新 Token

#### 倉儲作業

- `POST /api/inbound/scan` - 掃碼入庫
- `POST /api/outbound/scan` - 掃碼出庫
- `POST /api/stocktaking/execute` - 執行盤點
- `PUT /api/stocktaking/{eventId}/review` - 審核盤點

#### 基礎資料

- `GET /api/products` - 查詢商品列表
- `POST /api/products` - 創建商品
- `GET /api/warehouses` - 查詢倉庫列表
- `GET /api/locations` - 查詢庫位列表
- `GET /api/inventory` - 查詢庫存

#### 系統管理

- `GET /api/users` - 查詢用戶列表
- `POST /api/users` - 創建用戶
- `GET /api/roles` - 查詢角色列表
- `GET /api/audit-logs` - 查詢審計日誌

詳細 API 說明請參考 [docs/api.md](docs/api.md)

## 開發指南

### 專案結構

```
smart-warehouse-system/
├── backend/                    # 後端 Spring Boot 專案
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/warehouse/
│   │   │   │   ├── config/           # 配置類別
│   │   │   │   ├── security/         # 安全模組
│   │   │   │   │   ├── filter/       # JWT 過濾器
│   │   │   │   │   ├── provider/     # JWT Provider
│   │   │   │   │   └── service/      # UserDetailsService
│   │   │   │   ├── entity/           # 實體類別
│   │   │   │   │   ├── mysql/        # MySQL 實體
│   │   │   │   │   └── mongo/        # MongoDB 文檔
│   │   │   │   ├── mapper/           # MyBatis Mapper
│   │   │   │   ├── repository/       # MongoDB Repository
│   │   │   │   ├── service/          # 業務邏輯層
│   │   │   │   ├── controller/       # REST 控制器
│   │   │   │   ├── dto/              # 數據傳輸對象
│   │   │   │   ├── exception/        # 異常處理
│   │   │   │   └── util/             # 工具類別
│   │   │   └── resources/
│   │   │       ├── mapper/           # MyBatis XML
│   │   │       ├── application.yml   # 配置文件
│   │   │       └── schema.sql        # MySQL Schema
│   │   └── test/                     # 測試
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                   # 前端 Vue 3 專案
│   ├── src/
│   │   ├── views/              # 頁面組件
│   │   ├── components/         # 通用組件
│   │   ├── stores/             # Pinia 狀態管理
│   │   ├── router/             # 路由配置
│   │   ├── api/                # API 請求
│   │   ├── assets/             # 靜態資源
│   │   │   └── css/            # 樣式文件
│   │   └── utils/              # 工具函數
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── package.json
│   └── vite.config.js
├── k8s/                        # Kubernetes 配置
│   ├── 00-namespace.yaml
│   ├── 01-configmap.yaml
│   ├── 02-secret.yaml
│   ├── 03-mysql-pvc.yaml
│   ├── 04-mysql-deployment.yaml
│   ├── 05-mongodb-pvc.yaml
│   ├── 06-mongodb-deployment.yaml
│   ├── 07-redis-deployment.yaml
│   ├── 08-backend-deployment.yaml
│   ├── 09-frontend-deployment.yaml
│   └── 10-ingress.yaml
├── docs/                       # 文檔
│   ├── architecture.md
│   ├── api.md
│   ├── db.md
│   ├── cross-db.md
│   ├── security.md
│   └── deploy.md
├── jenkins/                    # Jenkins 配置
│   └── nexus-setup.md
├── Jenkinsfile                 # CI/CD 流水線
└── README.md                   # 本文件
```

### 代碼規範

- **Java**: 遵循 Google Java Style Guide
- **Vue**: 遵循 Vue 3 官方風格指南
- **Git Commit**: 使用 Conventional Commits 規範

### 測試

```bash
# 後端測試
cd backend
mvn test

# 前端測試
cd frontend
npm run test
```

## 貢獻指南

歡迎提交 Issue 和 Pull Request！

1. Fork 本專案
2. 創建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交變更 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 開啟 Pull Request

## 授權協議

本專案採用 MIT License - 詳見 [LICENSE](LICENSE) 文件

## 聯絡方式

- 專案維護者: Warehouse Team
- Email: support@warehouse.com
- Issue Tracker: https://github.com/your-org/smart-warehouse-system/issues

## 致謝

感謝所有開源專案和貢獻者的支持！

---

**Made with ❤️ by Warehouse Team**
