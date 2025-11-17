# API 文檔

## 基礎資訊

- **Base URL**: `/api`
- **認證方式**: Bearer Token (JWT)
- **Content-Type**: `application/json`

## 認證相關

### 登入

**Endpoint**: `POST /auth/login`

**Request**:
```json
{
  "username": "admin",
  "password": "Admin@123"
}
```

**Response**:
```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "expiresIn": 3600000
}
```

## 倉儲作業

### 掃碼入庫

**Endpoint**: `POST /inbound/scan`

**Headers**:
```
Authorization: Bearer {accessToken}
```

**Request**:
```json
{
  "productCode": "PROD-001",
  "locationCode": "WH001-A-01-02-03",
  "quantity": 100,
  "batchNumber": "BATCH-2025-001",
  "manufactureDate": "2025-01-01",
  "expiryDate": "2027-01-01"
}
```

**Response**:
```json
{
  "eventId": "INB-12345678",
  "success": true,
  "message": "Inbound completed successfully"
}
```

更多 API 詳見 Swagger UI
