# Kami-Auth · 卡密授权系统

一套面向脚本 / 桌面 / 小程序软件作者的**端到端卡密授权后台**：服务端 + 后台 + Python/Node SDK + 完整通信加密协议。

[![CI](https://github.com/small-thunder/kami-auth/actions/workflows/ci.yml/badge.svg)](https://github.com/small-thunder/kami-auth/actions/workflows/ci.yml)
[![Release Image](https://github.com/small-thunder/kami-auth/actions/workflows/release.yml/badge.svg)](https://github.com/small-thunder/kami-auth/actions/workflows/release.yml)

> ⚠️ 反破解只能提高门槛，不能保证绝对安全。本项目尽量减少"客户端可被 patch 的二元判断"，把关键校验放在服务端。

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2 · JDK 17 · MyBatis-Plus 3.5 · JJWT · BouncyCastle |
| 数据库 | MySQL 8.0（独立 docker-compose） · Redis 7（nonce / 限流，可选） |
| 后台 | Vue 3 · TypeScript · Element Plus · Pinia · ECharts · Vite |
| 客户端 SDK | **Python 3.8+**（cryptography + requests）· **Node.js 18+**（零运行时依赖） |

## 核心特性

### 卡密
- 时长卡 / 次数卡 / 不限时
- 批量生成、批次管理、CSV 导出（卡号生成自动剔除易混字符）
- 状态机：未激活 / 已激活 / 已禁用 / 已过期，批量启停 / 续期 / 删除

### 设备绑定
- 设备指纹 = 多硬件 ID（Windows wmic / macOS ioreg / Linux machine-id + MAC）SHA-256
- 单卡密最大绑定设备数 / 心跳间隔均按 product 配置
- 强制解绑、长时间未心跳自动 TTL 解绑、次数卡过期回收

### 反破解通信协议（v1）
- **激活阶段**：`RSA-2048-OAEP-SHA256(临时 AES key)` + `AES-256-GCM(payload)`，**双向都是混合加密**
- **会话阶段**：`AES-256-GCM(sessionKey, payload)` + JWT(client) bearer
- **完整性**：`HMAC-SHA256(productHmacSecret, productKey + ts + nonce + keyEnvelope + payload)`
- **重放**：服务端 `Redis SETNX EX` 防 nonce 重放；ts ±5 分钟窗口（可配）
- **次数卡**：在服务端 `verify` 接口扣减并加密回传剩余次数，客户端无法伪造
- **限流**：令牌桶 per-IP（activate / heartbeat / admin-login 各自独立），命中返回 `429 + RATE_LIMIT(4005)`

详细协议见 [`docs/API.md`](docs/API.md)、安全设计见 [`docs/SECURITY.md`](docs/SECURITY.md)。

### 后台（9 个页面）
仪表盘 · 产品 · 卡密（批量生成/导出）· 设备 · 心跳日志 · 审计日志 · 管理员（super 可见）· 个人中心 · 登录

## 快速开始

### 方案 A：拉 GHCR 镜像直接跑（推荐）

镜像由 [Release workflow](.github/workflows/release.yml) 在每次 main / tag 推送后构建：

```bash
# 1. 起独立 MySQL + Redis（首次会自动 init schema 和 seed 数据）
docker compose -f docker-compose.yml up -d

# 2. 准备 .env（参考 docs/DEPLOY.md，至少改 KAMI_JWT_*_SECRET / KAMI_DB_AES_KEY）
cp .env.example .env && $EDITOR .env

# 3. 拉镜像（替换 small-thunder 为你 fork 的 owner）+ 起 app
docker pull ghcr.io/small-thunder/kami-auth:latest
docker compose -f docker-compose.app.yml --env-file .env up -d
docker compose -f docker-compose.app.yml logs -f app
```

后台默认地址 `http://<host>:9527/`，初始账户 `admin / admin123`（首次登录请立即改密）。

### 方案 B：从源码构建

```bash
# 后端
cd server && ./mvnw -s ../.mvn-settings.xml spring-boot:run
# 前端
cd web    && npm install && npm run dev      # http://localhost:5173

# Python SDK 集成
pip install -e ./sdk/python
python sdk/python/examples/basic_usage.py

# Node SDK 集成
cd sdk/node && npm install && npm test
```

## 客户端 SDK 一分钟集成

### Python

```python
from kamiauth import KamiClient

cli = KamiClient(
    server="https://auth.example.com",
    product_key="prod_xxx",
    product_pub_key=open("product.pub.pem").read(),
    hmac_secret=b"<from-admin-console>",
)
sess = cli.activate(card_no="ABCD-1234-EFGH-5678")
sess.start_heartbeat()       # 后台守护线程，按产品 heartbeatInterval 心跳
if sess.verify():            # 业务关键节点调一次 verify（次数卡会扣 1）
    do_business()
```

### Node

```ts
import { KamiClient } from "kamiauth";

const cli = new KamiClient({
  server:        "https://auth.example.com",
  productKey:    "prod_xxx",
  productPubKey: PRODUCT_RSA_PUB_PEM,
  hmacSecret:    Buffer.from(HMAC_SECRET_HEX, "hex"),
});
const sess = await cli.activate({ cardNo: "ABCD-1234-EFGH-5678" });
sess.startHeartbeat();       // 内置 setInterval
if (await sess.verify()) {   // 业务关键节点
  doBusiness();
}
```

完整示例见 [`sdk/python/examples/`](sdk/python/examples) 和 [`sdk/node/examples/`](sdk/node/examples)。

## 目录结构

```
kami-auth/
├── .github/workflows/      # CI（mvn verify + web build + sdk test）+ Release（GHCR 多架构）
├── server/                 # Spring Boot 后端（含 RSA/AES/HMAC、限流、审计）
├── web/                    # Vue 3 后台（9 个页面，构建产物嵌入 jar 的 static/）
├── sdk/
│   ├── python/             # Python SDK + pytest 端到端协议测试
│   └── node/               # Node SDK（TS / ESM / 零依赖）+ node:test
├── docs/
│   ├── API.md              # 客户端协议（envelope / 字段 / 错误码）
│   ├── SECURITY.md         # 加密设计、密钥层级、威胁模型
│   └── DEPLOY.md           # 部署手册 + Nginx 反代 + 升级 / 备份
├── docker-compose.yml      # MySQL 8.0 + Redis 7（独立编排，便于换 RDS）
├── docker-compose.app.yml  # 仅 app 容器，外接 mysql/redis
├── Dockerfile              # 多阶段 builder(JDK17+Maven+Node20) → runtime(JRE17)
└── PROGRESS.md             # 持续更新的开发进度（每阶段 checkbox）
```

## 安全清单（生产部署前必看）

参见 [`docs/SECURITY.md`](docs/SECURITY.md)。最小可用要求：

- [ ] 改默认管理员密码 + `KAMI_JWT_ADMIN_SECRET` + `KAMI_JWT_CLIENT_SECRET` + `KAMI_DB_AES_KEY`
- [ ] HTTPS（Nginx / Caddy 反代）
- [ ] 关闭 OpenAPI（`springdoc.api-docs.enabled=false`）— 已在 `application-prod.yml` 默认关闭
- [ ] 服务端 jar 混淆（ProGuard / ClassFinal）
- [ ] MySQL / Redis 不暴露公网，docker-compose 端口仅 bind 127.0.0.1
- [ ] 业务侧关键校验全部走 SDK 加密通道，绝不暴露明文授权状态（如 `bool authed`）
- [ ] 限流参数按真实 QPS 调整：`kami.security.rate-limit.*`

## 开发进度

请看 [`PROGRESS.md`](PROGRESS.md)，包含每个阶段的 checkbox + 设计决策记录 + 最近变更日志。

当前状态：**Phase 0~5 全部完成**（限流 / CI / 镜像推送已落地）。

## License

私有项目。未经书面授权禁止外传或商用。
