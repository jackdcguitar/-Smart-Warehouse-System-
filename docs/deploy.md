# 部署指南

## 一、環境準備

### Rocky Linux 9.6

```bash
# 更新系統
sudo dnf update -y

# 安裝 Docker
sudo dnf install -y docker
sudo systemctl enable --now docker

# 安裝 kubectl
curl -LO "https://dl.k8s.io/release/$(curl -L -s https://dl.k8s.io/release/stable.txt)/bin/linux/amd64/kubectl"
sudo install -o root -g root -m 0755 kubectl /usr/local/bin/kubectl
```

### Docker Desktop Kubernetes

1. 安裝 Docker Desktop
2. 啟用 Kubernetes
3. 等待 Kubernetes 啟動完成

## 二、部署步驟

### 1. 構建鏡像

```bash
# 後端
cd backend
docker build -t warehouse-backend:latest .

# 前端
cd ../frontend
docker build -t warehouse-frontend:latest .
```

### 2. 推送到 Nexus

```bash
docker login your-nexus:8083
docker tag warehouse-backend:latest your-nexus:8083/warehouse-backend:latest
docker push your-nexus:8083/warehouse-backend:latest
```

### 3. 部署到 Kubernetes

```bash
kubectl apply -f k8s/
```

### 4. 驗證部署

```bash
kubectl get all -n warehouse
```

## 三、監控與維護

### 查看日誌

```bash
kubectl logs -f deployment/backend -n warehouse
```

### 滾動更新

```bash
kubectl rollout restart deployment/backend -n warehouse
```

### 回滾

```bash
kubectl rollout undo deployment/backend -n warehouse
```
