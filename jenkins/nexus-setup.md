# Nexus Repository Manager 設置指南 (Rocky Linux 9.6)

## 一、系統要求

- Rocky Linux 9.6
- Java 8 或更高版本
- 最少 4GB RAM
- 最少 20GB 磁碟空間

## 二、安裝 Nexus

### 1. 安裝 Java

```bash
sudo dnf install -y java-1.8.0-openjdk java-1.8.0-openjdk-devel
java -version
```

### 2. 創建 Nexus 用戶

```bash
sudo useradd -r -m -U -d /opt/nexus -s /bin/bash nexus
```

### 3. 下載並安裝 Nexus

```bash
cd /opt
sudo wget https://download.sonatype.com/nexus/3/latest-unix.tar.gz
sudo tar -xvzf latest-unix.tar.gz
sudo mv nexus-3.* nexus
sudo chown -R nexus:nexus /opt/nexus
sudo chown -R nexus:nexus /opt/sonatype-work
```

### 4. 配置 Nexus 運行用戶

```bash
sudo vi /opt/nexus/bin/nexus.rc
```

添加：
```
run_as_user="nexus"
```

### 5. 配置 JVM 參數

```bash
sudo vi /opt/nexus/bin/nexus.vmoptions
```

建議配置：
```
-Xms1024m
-Xmx2048m
-XX:MaxDirectMemorySize=2048m
-XX:+UnlockDiagnosticVMOptions
-XX:+LogVMOutput
-XX:LogFile=/opt/sonatype-work/nexus3/log/jvm.log
-XX:-OmitStackTraceInFastThrow
-Djava.net.preferIPv4Stack=true
-Dkaraf.home=.
-Dkaraf.base=.
-Dkaraf.etc=etc/karaf
-Djava.util.logging.config.file=etc/karaf/java.util.logging.properties
-Dkaraf.data=/opt/sonatype-work/nexus3
-Dkaraf.log=/opt/sonatype-work/nexus3/log
-Djava.io.tmpdir=/opt/sonatype-work/nexus3/tmp
```

### 6. 創建 Systemd 服務

```bash
sudo vi /etc/systemd/system/nexus.service
```

內容：
```ini
[Unit]
Description=Nexus Repository Manager
After=network.target

[Service]
Type=forking
LimitNOFILE=65536
ExecStart=/opt/nexus/bin/nexus start
ExecStop=/opt/nexus/bin/nexus stop
User=nexus
Restart=on-abort
TimeoutSec=600

[Install]
WantedBy=multi-user.target
```

### 7. 啟動 Nexus

```bash
sudo systemctl daemon-reload
sudo systemctl enable nexus
sudo systemctl start nexus
sudo systemctl status nexus
```

### 8. 檢查日誌

```bash
tail -f /opt/sonatype-work/nexus3/log/nexus.log
```

### 9. 開放防火牆端口

```bash
sudo firewall-cmd --permanent --add-port=8081/tcp
sudo firewall-cmd --permanent --add-port=8083/tcp
sudo firewall-cmd --reload
```

### 10. 訪問 Nexus

- URL: http://your-server-ip:8081
- 默認用戶名: admin
- 默認密碼: 在 `/opt/sonatype-work/nexus3/admin.password` 文件中

```bash
cat /opt/sonatype-work/nexus3/admin.password
```

## 三、配置 Nexus Repository

### 1. 初始設置

1. 登入 Nexus
2. 修改 admin 密碼
3. 配置匿名訪問（根據需求）

### 2. 創建 Blob Stores

前往 **Settings** → **Blob Stores** → **Create blob store**

創建以下 Blob Stores:
- `maven-releases` - Maven 發布版本
- `maven-snapshots` - Maven 快照版本
- `docker-hosted` - Docker 私有鏡像
- `docker-proxy` - Docker Hub 代理
- `npm-hosted` - NPM 私有包

### 3. 創建 Maven Repositories

#### Maven Hosted (Releases)
- Name: `maven-releases`
- Version policy: `Release`
- Blob store: `maven-releases`
- Deployment policy: `Allow redeploy`

#### Maven Hosted (Snapshots)
- Name: `maven-snapshots`
- Version policy: `Snapshot`
- Blob store: `maven-snapshots`
- Deployment policy: `Allow redeploy`

#### Maven Proxy (Central)
- Name: `maven-central`
- Remote storage: `https://repo1.maven.org/maven2/`
- Blob store: 選擇 default

#### Maven Group
- Name: `maven-public`
- Member repositories:
  - maven-releases
  - maven-snapshots
  - maven-central

### 4. 創建 Docker Repositories

#### Docker Hosted
- Name: `docker-hosted`
- HTTP: `8083`
- Enable Docker V1 API: `checked`
- Blob store: `docker-hosted`

#### Docker Proxy (Docker Hub)
- Name: `docker-proxy`
- Remote storage: `https://registry-1.docker.io`
- Docker Index: `Use Docker Hub`
- Blob store: 選擇 default

#### Docker Group
- Name: `docker-group`
- HTTP: `8084`
- Member repositories:
  - docker-hosted
  - docker-proxy

### 5. 創建 NPM Repository

#### NPM Hosted
- Name: `npm-hosted`
- Blob store: `npm-hosted`
- Deployment policy: `Allow redeploy`

#### NPM Proxy
- Name: `npm-proxy`
- Remote storage: `https://registry.npmjs.org`
- Blob store: 選擇 default

## 四、配置 Maven 使用 Nexus

### 1. 配置 Maven settings.xml

在 `~/.m2/settings.xml` 或 `/opt/maven/conf/settings.xml`:

```xml
<?xml version="1.0" encoding="UTF-8"?>
<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.0.0
          http://maven.apache.org/xsd/settings-1.0.0.xsd">

  <servers>
    <server>
      <id>nexus</id>
      <username>admin</username>
      <password>your-password</password>
    </server>
  </servers>

  <mirrors>
    <mirror>
      <id>nexus</id>
      <mirrorOf>*</mirrorOf>
      <url>http://your-nexus-url:8081/repository/maven-public/</url>
    </mirror>
  </mirrors>

  <profiles>
    <profile>
      <id>nexus</id>
      <repositories>
        <repository>
          <id>central</id>
          <url>http://your-nexus-url:8081/repository/maven-public/</url>
          <releases><enabled>true</enabled></releases>
          <snapshots><enabled>true</enabled></snapshots>
        </repository>
      </repositories>
      <pluginRepositories>
        <pluginRepository>
          <id>central</id>
          <url>http://your-nexus-url:8081/repository/maven-public/</url>
          <releases><enabled>true</enabled></releases>
          <snapshots><enabled>true</enabled></snapshots>
        </pluginRepository>
      </pluginRepositories>
    </profile>
  </profiles>

  <activeProfiles>
    <activeProfile>nexus</activeProfile>
  </activeProfiles>
</settings>
```

### 2. 配置項目 pom.xml

```xml
<distributionManagement>
    <repository>
        <id>nexus</id>
        <name>Releases</name>
        <url>http://your-nexus-url:8081/repository/maven-releases/</url>
    </repository>
    <snapshotRepository>
        <id>nexus</id>
        <name>Snapshots</name>
        <url>http://your-nexus-url:8081/repository/maven-snapshots/</url>
    </snapshotRepository>
</distributionManagement>
```

## 五、配置 Docker 使用 Nexus

### 1. 配置 Docker 客戶端

```bash
# 添加 Nexus 為 insecure registry (如果沒有 HTTPS)
sudo vi /etc/docker/daemon.json
```

```json
{
  "insecure-registries": ["your-nexus-url:8083"]
}
```

```bash
sudo systemctl restart docker
```

### 2. 登入 Nexus Docker Registry

```bash
docker login your-nexus-url:8083
Username: admin
Password: your-password
```

### 3. 推送鏡像

```bash
# Tag image
docker tag warehouse-backend:latest your-nexus-url:8083/warehouse-backend:latest

# Push image
docker push your-nexus-url:8083/warehouse-backend:latest
```

### 4. 拉取鏡像

```bash
docker pull your-nexus-url:8083/warehouse-backend:latest
```

## 六、配置 NPM 使用 Nexus

### 1. 配置 .npmrc

```bash
vi ~/.npmrc
```

```
registry=http://your-nexus-url:8081/repository/npm-public/
_auth=YWRtaW46eW91ci1wYXNzd29yZA==
email=admin@example.com
always-auth=true
```

### 2. 發布包

```bash
npm publish --registry=http://your-nexus-url:8081/repository/npm-hosted/
```

## 七、備份與恢復

### 1. 備份

```bash
# 停止 Nexus
sudo systemctl stop nexus

# 備份數據目錄
sudo tar -czf nexus-backup-$(date +%Y%m%d).tar.gz /opt/sonatype-work

# 啟動 Nexus
sudo systemctl start nexus
```

### 2. 恢復

```bash
# 停止 Nexus
sudo systemctl stop nexus

# 清理現有數據
sudo rm -rf /opt/sonatype-work

# 解壓備份
sudo tar -xzf nexus-backup-YYYYMMDD.tar.gz -C /

# 修復權限
sudo chown -R nexus:nexus /opt/sonatype-work

# 啟動 Nexus
sudo systemctl start nexus
```

## 八、監控與維護

### 1. 檢查日誌

```bash
# Nexus 主日誌
tail -f /opt/sonatype-work/nexus3/log/nexus.log

# JVM 日誌
tail -f /opt/sonatype-work/nexus3/log/jvm.log
```

### 2. 磁碟空間管理

前往 **Settings** → **Tasks** → **Create task**

創建 **Cleanup policies** 和 **Compact blob store** 任務

### 3. 健康檢查

```bash
curl http://localhost:8081/service/rest/v1/status
```

## 九、安全加固

### 1. 啟用 HTTPS

配置 Nginx 反向代理:

```nginx
upstream nexus {
    server localhost:8081;
}

server {
    listen 443 ssl;
    server_name nexus.yourdomain.com;

    ssl_certificate /path/to/cert.pem;
    ssl_certificate_key /path/to/key.pem;

    location / {
        proxy_pass http://nexus;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto "https";
    }
}
```

### 2. 啟用匿名訪問控制

前往 **Settings** → **Security** → **Anonymous Access**

根據需求啟用或禁用

### 3. 配置 LDAP/AD 集成

前往 **Settings** → **Security** → **LDAP**

配置企業 LDAP/AD 認證

## 十、故障排除

### 1. Nexus 無法啟動

```bash
# 檢查日誌
tail -100 /opt/sonatype-work/nexus3/log/nexus.log

# 檢查 JVM 配置
cat /opt/nexus/bin/nexus.vmoptions

# 檢查磁碟空間
df -h
```

### 2. 無法推送到 Nexus

- 檢查 Deployment Policy
- 確認用戶權限
- 檢查 Repository 配置

### 3. 性能問題

- 增加 JVM 內存
- 啟用 Cleanup policies
- 定期執行 Compact blob store

## 十一、與 Jenkins 集成

### 1. Jenkins Nexus Plugin

安裝 **Nexus Artifact Uploader** 插件

### 2. 配置 Credentials

在 Jenkins 中添加 Nexus 憑證

### 3. Jenkinsfile 示例

參見項目根目錄的 `Jenkinsfile`
