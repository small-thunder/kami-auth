# Kami-Auth · 卡密授权系统

一套面向脚本/桌面/小程序软件作者的卡密授权后台。提供完整的 **卡密管理 + 设备绑定 + 心跳保活 + 反破解通信** 能力。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2 · JDK 17 · MyBatis-Plus · JJWT · BouncyCastle |
| 数据库 | MySQL 8.0（Docker） · Redis 7（Docker，可选，用于 nonce/限流） |
| 后台 | Vue 3 · TypeScript · Element Plus · Pinia · Vue Router · Vite |
| 客户端 SDK | Python 3.8+ / Node.js 18+ |

## 核心特性

### 卡密
- 时长卡 / 次数卡 / 不限时
- 单卡密批量生成、批次管理、CSV 导出
- 状态机：未激活 / 已激活 / 已禁用 / 已过期
- 批量禁用、续期、重置设备绑定

### 设备绑定
- 设备指纹 = 多硬件 ID 组合 SHA-256
- 单卡密最大绑定设备数可配（产品级配置）
- 强制解绑、自动 TTL 解绑（长时间未心跳）

### 反破解通信协议
- **激活阶段**：客户端 → 服务端 = RSA-2048 公钥加密（防中间人）
- **会话阶段**：服务端下发 AES-256 sessionKey + JWT，业务请求全 AES-GCM 加密
- **完整性**：每次请求 HMAC-SHA256 签名 + timestamp + nonce 防重放（5 分钟窗口）
- **服务端校验**：设备指纹 + 卡密绑定一致性 + IP 异常告警
- **JVM 保护**：服务端运行在 JVM 上，可叠加 ProGuard/Allatori 混淆 + ClassFinal 加密

### 后台
- 仪表盘（在线设备、心跳量、激活趋势）
- 卡密 CRUD + 批量生成 + 导出
- 产品（多软件隔离）
- 设备查看 / 解绑
- 心跳与操作日志
- 管理员登录 + 操作审计

## 目录结构

```
kami-auth/
├── docker-compose.yml         # MySQL + Redis 一键启动
├── server/                    # Spring Boot 后端
├── web/                       # Vue 3 后台
├── sdk/
│   ├── python/                # Python SDK
│   └── node/                  # Node.js SDK
└── docs/
    ├── ARCHITECTURE.md        # 架构与时序图
    ├── API.md                 # 客户端 API 协议
    ├── SECURITY.md            # 加密设计与威胁模型
    └── DEPLOY.md              # 部署/上线手册
```

## 快速开始

### 1. 启动 MySQL / Redis
```bash
docker compose up -d
```

### 2. 启动后端
```bash
cd server
./mvnw spring-boot:run
# 默认端口 9527，OpenAPI 文档：http://localhost:9527/doc.html
```

### 3. 启动前端
```bash
cd web
pnpm install
pnpm dev
# 默认 http://localhost:5173
# 默认管理员：admin / admin123（首次登录强制改密）
```

### 4. 客户端集成
- Python：`pip install -e ./sdk/python` 后参考 `sdk/python/examples/`
- Node：`cd sdk/node && npm install` 后参考 `sdk/node/examples/`

## 安全清单（生产部署前必看）

参考 [docs/SECURITY.md](docs/SECURITY.md)，至少完成：

- [ ] 改默认管理员密码 + JWT secret + HMAC secret
- [ ] 配置 HTTPS（Nginx/Caddy 反代）
- [ ] 关闭 OpenAPI（`springdoc.api-docs.enabled=false`）
- [ ] 服务端 jar 混淆（ProGuard 或 ClassFinal）
- [ ] MySQL/Redis 不暴露公网，docker-compose 端口仅 bind 127.0.0.1
- [ ] 业务侧关键校验全部走 SDK 加密通道，绝不暴露明文授权状态

## License

私有项目，禁止外传。
