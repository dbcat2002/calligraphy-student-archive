# 学员档案系统 部署文档

## 目录结构

```
deploy/
  docker-compose.yml       # Docker 编排（4 个服务）
  .env.example             # 环境变量模板
  build.sh                 # 本地构建脚本
  start.sh                 # 服务器启动脚本
  backend/
    Dockerfile             # 后端镜像
    build/calligraphy-backend.jar   # 预构建 JAR
  frontend/
    Dockerfile             # 前端镜像（含 nginx）
    nginx.conf             # 容器内 nginx 配置
    build/dist/            # 预构建前端静态文件
  sql/                     # 数据库初始化脚本（V1-V6）
  nginx/
    default.conf           # 宝塔面板 nginx 配置参考
```

## 方式一：Docker 全容器部署（推荐）

### 前提条件

- 服务器已安装 Docker 和 Docker Compose
- 开放端口：80（或自定义 APP_PORT）

### 步骤

#### 1. 本地构建（开发机）

```bash
cd deploy
bash build.sh
```

构建完成后，`backend/build/` 下会有 JAR 文件，`frontend/build/dist/` 下会有前端静态文件。

> 如果已有预构建产物，可跳过此步。

#### 2. 上传到服务器

```bash
# 整个 deploy/ 目录上传
scp -r deploy/ user@server:/opt/calligraphy/
```

#### 3. 配置环境变量

```bash
cd /opt/calligraphy
cp .env.example .env
vim .env
```

修改以下内容：

```env
MYSQL_ROOT_PASSWORD=你的MySQL强密码
MYSQL_DATABASE=calligraphy
REDIS_PASSWORD=你的Redis强密码
APP_PORT=80
```

#### 4. 启动服务

```bash
bash start.sh
```

或手动执行：

```bash
docker compose --env-file .env up -d --build
```

#### 5. 验证

- 访问 `http://服务器IP` 应看到登录页
- 默认管理员账号：`admin` / `123456`

### 常用运维命令

```bash
docker compose logs -f              # 查看日志
docker compose logs -f backend      # 查看后端日志
docker compose restart backend      # 重启后端
docker compose down                 # 停止所有服务
docker compose down -v              # 停止并删除数据卷（慎用！会清库）
```

### 更新部署

```bash
# 1. 开发机重新构建
bash build.sh

# 2. 重新上传 deploy/ 到服务器

# 3. 服务器上重建并重启
docker compose --env-file .env up -d --build
```

---

## 方式二：宝塔面板部署

适用于已安装宝塔面板的服务器，MySQL/Redis 由宝塔管理，不用 Docker。

### 前提条件

- 宝塔面板已安装
- 已安装：Nginx、MySQL 8.0、Redis、Java 17

### 步骤

#### 1. 创建数据库

宝塔面板 → 数据库 → 添加数据库：

- 数据库名：`calligraphy`
- 字符集：`utf8mb4`

#### 2. 导入初始数据

```bash
mysql -u root -p calligraphy < sql/V1__init.sql
mysql -u root -p calligraphy < sql/V2__seed.sql
mysql -u root -p calligraphy < sql/V3__org_permissions.sql
mysql -u root -p calligraphy < sql/V4__student_seed.sql
mysql -u root -p calligraphy < sql/V5__chat_ngram_index.sql
mysql -u root -p calligraphy < sql/V6__supervisor_log_self_perm.sql
```

#### 3. 部署后端

```bash
# 创建目录
mkdir -p /opt/calligraphy/uploads

# 上传 backend/build/calligraphy-backend.jar 到 /opt/calligraphy/

# 创建配置文件
cat > /opt/calligraphy/application-prod.yml << 'EOF'
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/calligraphy?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=utf8&sessionVariables=character_set_client=utf8mb4,character_set_connection=utf8mb4,character_set_results=utf8mb4
    username: calligraphy
    password: 你的数据库密码
  data:
    redis:
      host: 127.0.0.1
      port: 6379
      password: 你的Redis密码

app:
  upload:
    dir: /opt/calligraphy/uploads

mybatis-plus:
  configuration:
    log-impl: org.apache.ibatis.logging.nologging.NoLoggingImpl

knife4j:
  enable: false

logging:
  level:
    com.calligraphy: info
EOF

# 启动后端
nohup java -Xms256m -Xmx512m \
  -jar /opt/calligraphy/calligraphy-backend.jar \
  --spring.profiles.active=prod \
  --spring.config.additional-location=/opt/calligraphy/ \
  > /opt/calligraphy/app.log 2>&1 &
```

#### 4. 配置 systemd（推荐，开机自启）

```bash
cat > /etc/systemd/system/calligraphy.service << 'EOF'
[Unit]
Description=Calligraphy Backend
After=network.target mysql.service redis.service

[Service]
Type=simple
User=root
WorkingDirectory=/opt/calligraphy
ExecStart=/usr/bin/java -Xms256m -Xmx512m -jar /opt/calligraphy/calligraphy-backend.jar --spring.profiles.active=prod --spring.config.additional-location=/opt/calligraphy/
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
EOF

systemctl daemon-reload
systemctl enable calligraphy
systemctl start calligraphy
```

#### 5. 部署前端

宝塔面板 → 网站 → 添加站点：

- 域名：你的域名
- 根目录：`/www/wwwroot/calligraphy`
- PHP版本：纯静态

上传 `frontend/build/dist/` 内容到 `/www/wwwroot/calligraphy/`。

#### 6. 配置 Nginx

宝塔面板 → 网站 → 伪静态，填入：

```nginx
# SSL 证书验证（必须在 location / 之前，否则 try_files 会拦截）
location ^~ /.well-known/acme-challenge/ {
    default_type "text/plain";
}
location / {
    try_files $uri $uri/ /index.html;
}
```

宝塔面板 → 网站 → 反向代理，添加：

- 代理名称：`calligraphy-api`
- 目标URL：`http://127.0.0.1:8082`
- 代理目录：`/api`

> 如宝塔反向代理不方便，可参考 `nginx/default.conf` 手动编辑 Nginx 配置。

#### 7. SSL 证书

宝塔面板 → 网站 → SSL → Let's Encrypt → 申请并开启强制 HTTPS。

---

## 方式三：混合部署（前端 Nginx + 后端 Docker）

前端由宝塔 Nginx 管理静态文件和反代，后端/MySQL/Redis 跑 Docker。适合需要宝塔管理数据库但后端想用容器隔离的场景。

### 初始部署

#### 1. 启动 Docker 服务（MySQL + Redis + 后端）

```bash
cd /opt/calligraphy
cp .env.example .env
vim .env   # 修改密码

# 只启动 mysql + redis + backend（不启动 frontend 容器）
docker compose --env-file .env up -d --build mysql redis backend
```

#### 2. 部署前端到 Nginx

```bash
# 上传前端静态文件
rm -rf /www/wwwroot/calligraphy/*
cp -r frontend/build/dist/* /www/wwwroot/calligraphy/
```

#### 3. 配置 Nginx

与方式二第 6 步相同：伪静态 + 反向代理 `/api` → `http://127.0.0.1:8082`。

#### 4. SSL 证书

与方式二第 7 步相同。

### 更新部署（混合模式）

```bash
# === 在开发机上 ===
cd deploy
bash build.sh                          # 重新构建 JAR + dist
scp -r deploy/ user@server:/opt/calligraphy/  #上传到服务器

# === 在服务器上 ===
cd /opt/calligraphy

# 1. 更新后端容器
docker compose --env-file .env up -d --build backend

# 2. 更新前端静态文件
rm -rf /www/wwwroot/calligraphy/*
cp -r frontend/build/dist/* /www/wwwroot/calligraphy/

# 3. 修复数据库密码 hash（仅首次部署或数据库重置后需要）
docker exec $(docker ps --filter "name=mysql" -q | head -1) \
  mysql -uroot -p'你的MySQL密码' calligraphy \
  -e "UPDATE sys_employee SET password='\$2a\$10\$rXcOvpaoEvD7KvObY7.rtuMnedtvCsxNSUNHkQQIH40RrPRdQtOvK' WHERE deleted=0"
```

> **密码修复说明**：早期版本的种子 SQL 中 BCrypt hash 损坏，无法匹配 `123456`。新版 SQL 已修正。如果是全新部署（空数据库），只需执行初始化 SQL 即可，无需额外修复。如果是从旧版本升级，必须执行上面的密码修复 SQL。

---

## 环境变量说明

| 变量 | 说明 | 默认值 |
|------|------|--------|
| `MYSQL_ROOT_PASSWORD` | MySQL root 密码 | 必填 |
| `MYSQL_DATABASE` | 数据库名 | `calligraphy` |
| `REDIS_PASSWORD` | Redis 密码 | 必填 |
| `APP_PORT` | 前端对外端口 | `80` |

## 默认账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 超级管理员 | admin | 123456 |
| 训练营主管 | sup_tc | 123456 |
| 陪伴营主管 | sup_cc | 123456 |
| 会员服务主管 | sup_ms | 123456 |
| 训练营班主任 | teacher_a ~ teacher_c | 123456 |
| 陪伴营班主任 | teacher_b ~ teacher_e | 123456 |
| 会员服务班主任 | teacher_f ~ teacher_g | 123456 |

> **上线后请立即修改默认密码**

## 端口说明

| 服务 | Docker 模式 | 宝塔模式 | 混合模式 |
|------|-------------|----------|----------|
| 前端 | 80（容器对外） | 80/443（Nginx） | 80/443（Nginx） |
| 后端 | 8082（容器内部） | 8082（直接运行） | 8082（Docker 容器） |
| MySQL | 3306（容器内部） | 3306（宝塔管理） | 3306（Docker 容器） |
| Redis | 6379（容器内部） | 6379（宝塔管理） | 6379（Docker 容器） |

## 已知问题修复记录

| 问题 | 原因 | 修复方式 |
|------|------|----------|
| 登录后提示"未登录或会话过期" | 种子 SQL 中 BCrypt hash 损坏，密码 `123456` 无法匹配 | 更新 SQL 中的 hash，或执行密码修复 SQL |
| 分配主管提示"主管不存在" | 雪花 ID 超过 JS `Number.MAX_SAFE_INTEGER`，前端传回后端精度丢失 | 前端 `request.ts` 中 `transformResponse` 自动将 16 位以上数字 ID 转为字符串 |
| 下载模板失败 | 后端返回 JSON 错误时 `responseType: 'blob'` 拦截器未检测 Content-Type | 前端拦截器增加 blob.type 为 `application/json` 时的错误解析 |
| 会话过期不跳登录页 | 后端未登录返回 HTTP 200 + `code:4031`，前端只检查了 HTTP 401 | 前端拦截器增加 `code === 4031` 时自动跳转登录页 |
| SSL 证书验证失败 | Nginx `try_files` 拦截了 `/.well-known/acme-challenge/` 请求 | Nginx 配置中 `location /` 之前加 `location ^~ /.well-known/acme-challenge/` |
