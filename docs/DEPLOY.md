# 部署手册

## 0. 部署拓扑

```
┌─────────────────────┐    ┌──────────────────┐
│ Nginx / Caddy (443) │ →  │ kami-auth-app    │
│   TLS 终端 + 反代   │    │  (Spring Boot)   │
└─────────────────────┘    └────────┬─────────┘
                                    │
              ┌─────────────────────┼─────────────────────┐
              ▼                                            ▼
   ┌──────────────────┐                      ┌──────────────────┐
   │  kami-auth-mysql │                      │  kami-auth-redis │
   │   (独立 compose) │                      │   (独立 compose) │
   └──────────────────┘                      └──────────────────┘
```

> **MySQL / Redis 与 app 完全解耦**：可以各放在不同主机，应用通过环境变量 `DB_HOST` / `REDIS_HOST` 指过去。生产强烈建议把 DB 换成云托管 RDS。

## 1. 准备环境变量 `.env`

```env
# DB
DB_HOST=kami-auth-mysql
DB_PORT=3306
DB_NAME=kami_auth
DB_USER=kami
DB_PASSWORD=请改成强密码

# Redis
REDIS_HOST=kami-auth-redis
REDIS_PORT=6379
REDIS_PASSWORD=请改成强密码

# 应用密钥（必须改！）— 后台 JWT 密钥，base64 后 ≥32 字节
KAMI_JWT_ADMIN_SECRET=BASE64_AT_LEAST_32_BYTES_AFTER_DECODE_xxxxxxxxxxxxxxx
# 客户端 JWT 密钥（与 admin 不同，便于隔离）
KAMI_JWT_CLIENT_SECRET=BASE64_AT_LEAST_32_BYTES_AFTER_DECODE_yyyyyyyyyyyyy
# DB 加密 master-key，明文 32 字节 ASCII（AES-256-GCM）
KAMI_DB_AES_KEY=ChangeMeBeforeProduction12345678
```

## 2. 启动独立 MySQL + Redis

```bash
docker compose -f docker-compose.yml up -d
docker compose -f docker-compose.yml ps
# 首次启动会自动执行 server/src/main/resources/db/01_schema.sql + 02_seed.sql
```

## 3. 构建 + 启动 app

```bash
# 镜像内置 JDK17 + Maven + Node20，构建会把 web 子项目嵌入 jar
docker compose -f docker-compose.app.yml --env-file .env up -d --build
docker compose -f docker-compose.app.yml logs -f app
# 健康检查通过后访问：
#   后台 (开发环境)：http://host:9527/doc.html
#   生产关闭：通过 Nginx 反代到 443，仅暴露 / 和 /api
```

## 4. Nginx 示例

```nginx
server {
  listen 443 ssl http2;
  server_name auth.example.com;
  ssl_certificate     /etc/ssl/auth.crt;
  ssl_certificate_key /etc/ssl/auth.key;

  client_max_body_size 4m;

  location / {
    proxy_pass http://127.0.0.1:9527;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_set_header X-Forwarded-Proto $scheme;
  }
}
```

## 5. 升级流程

```bash
git pull
docker compose -f docker-compose.app.yml --env-file .env up -d --build
# DB schema 升级走 Flyway / 手工 SQL（PROGRESS.md 会列出每个版本的 schema diff）
```

## 6. 备份

```bash
# MySQL（每天 02:00 跑一次）
docker exec kami-auth-mysql mysqldump -ukami -p"$DB_PASSWORD" kami_auth \
  | gzip > /backup/kami-$(date +%F).sql.gz

# Redis 持久化文件（AOF 已开启）
cp /path/to/.docker/redis/data/appendonly.aof /backup/
```

## 7. 故障排查

| 现象 | 排查 |
|------|------|
| app 启动失败 | `docker compose logs app`；多半是 DB 未就绪或密钥未配置 |
| 客户端 `4001 签名无效` | 校 HMAC secret、ts 是否毫秒；服务端时间是否同步 |
| 客户端 `4002 重放` | nonce 必须每次唯一 |
| `4003 时间戳异常` | 客户端时间偏差 > 5 分钟，强制 NTP |
| `2006 token 过期` | 心跳间隔 > tokenTtl，需重新 activate |
