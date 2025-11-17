# 安全設計文件

## 一、認證機制

### JWT + Refresh Token

- **Access Token**: 1 小時有效期
- **Refresh Token**: 7 天有效期
- **Token 黑名單**: Redis 儲存已撤銷的 Token

### 登入流程

1. 用戶提交用戶名密碼
2. 驗證憑證
3. 生成 Access Token 和 Refresh Token
4. 返回給客戶端
5. 客戶端存儲 Token（localStorage）
6. 後續請求攜帶 Token

## 二、授權機制（RBAC）

### 三層權限模型

- **用戶（User）**: 系統用戶
- **角色（Role）**: 權限集合
- **權限（Permission）**: 具體操作權限

### 權限檢查

```java
@PreAuthorize("hasAuthority('INBOUND_EXECUTE')")
public InboundResponse processInbound(InboundRequest request) {
    // ...
}
```

## 三、數據安全

### 密碼加密

- 使用 BCrypt 加密
- 自動加鹽
- 不可逆

### 敏感數據

- Token 在 Redis 中加密存儲
- 密碼不返回給前端
- 日誌中不記錄敏感信息

## 四、網絡安全

### CORS 配置

只允許特定域名訪問

### HTTPS

生產環境強制使用 HTTPS

### 請求限流

防止 API 濫用
