# 安全设计与威胁模型

## 密钥分级

| 密钥 | 长度 | 存放 | 用途 |
|------|------|------|------|
| `kami.crypto.db-aes-key` | 32B（ASCII） | 环境变量 `KAMI_DB_AES_KEY` | AES 加密落库的产品 RSA 私钥 / HMAC secret |
| `kami.jwt.admin-secret` | base64 后 ≥32B | 环境变量 `KAMI_JWT_ADMIN_SECRET` | 后台 JWT 签名 |
| `kami.jwt.client-secret` | base64 后 ≥32B | 环境变量 `KAMI_JWT_CLIENT_SECRET` | 客户端 JWT 签名（与 admin 隔离） |
| 产品 RSA 私钥 | 2048b | DB（master-key AES 加密） | 解密客户端 activate payload |
| 产品 HMAC secret | 32B | DB（master-key AES 加密） | activate 阶段签名校验 |
| sessionKey | 32B（AES-256） | 仅内存 / `device.session_key_enc`（产品公钥加密） | AES-GCM 业务通道 |

## 通信安全

- TLS 终端在 Nginx/Caddy 反代，强制 HTTPS、TLS1.2+
- 应用层 = 双层加密（TLS + AES-GCM/RSA-OAEP），即使 TLS 被中间人 cert 劫持也拿不到 payload
- nonce + ts 双因子防重放：5 分钟窗口；nonce 写 Redis SETNX TTL 600s

## 反破解

- **不返回布尔授权**：业务关键判定永远走 `/verify`，返回剩余 ttl/次数加密下发
- **下行业务指令**：用户产品的核心配置/算法参数通过授权通道下发，破解者无法伪造响应
- **设备指纹绑定**：CPU + 主板 + 磁盘序列号 + MAC 多源 SHA256；超过 `max_device_per_card` 风控
- **JVM 加固**：jar 经 ProGuard 混淆 + ClassFinal 加密（Phase 5）
- **行为风控**：异常 IP 段、心跳频率突变写日志，可对接告警

## 威胁模型

| 威胁 | 缓解 |
|------|------|
| 抓包重放 | nonce + ts + HMAC，5 分钟窗口 |
| 中间人替换 | RSA 加密 activate payload + 客户端校验 RSA 公钥指纹 |
| DB 泄露 | master-key 在容器环境变量，DB 拿到的是 AES 密文 |
| 卡密暴力枚举 | 限流 + 登录失败计数 + 卡密 hash 索引而非明文匹配 |
| 客户端逆向 patch | 不返回 bool；业务依赖加密下发的产品配置 |
| 服务端逆向 | ProGuard + ClassFinal（Phase 5），关键校验放服务端 |
| Token 盗用 | token TTL 短（≈ 3 倍心跳间隔），心跳刷新；session_token_hash 与设备绑定校验 |

## 上线 checklist

- [ ] 改 `KAMI_JWT_ADMIN_SECRET` / `KAMI_JWT_CLIENT_SECRET` / `KAMI_DB_AES_KEY` / 默认管理员密码 / MySQL/Redis 密码
- [ ] 关闭 OpenAPI：`springdoc.api-docs.enabled=false`、`knife4j.production=true`
- [ ] MySQL/Redis 端口仅 `127.0.0.1:` bind 或 docker 内网
- [ ] Nginx 反代仅暴露 9527 → 443
- [ ] 服务端 jar 混淆（Phase 5）
- [ ] 备份：MySQL 每日 dump + Redis AOF；密钥用 KMS 单独备份
