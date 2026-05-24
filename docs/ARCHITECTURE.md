# 架构总览

## 角色与边界

```
┌────────────┐   HTTPS+AES   ┌──────────────────┐   JDBC   ┌────────┐
│ 客户端 SDK │ ◄──────────► │ Spring Boot 后端 │ ◄─────► │ MySQL  │
└────────────┘                │   /api/client/* │           └────────┘
                              │   /api/admin/*  │   Redis
┌────────────┐   HTTPS+JWT   │                  │ ◄─────► nonce/限流
│  Vue 后台  │ ◄──────────► │                  │
└────────────┘               └──────────────────┘
```

- **客户端 SDK**：嵌入用户的脚本/桌面软件，负责采集设备指纹、激活、心跳、业务接口签名
- **后端**：业务核心，对外暴露两套 API：
  - `/api/client/**` 给 SDK 调用（RSA + AES 加密）
  - `/api/admin/**` 给后台调用（JWT 鉴权）
- **MySQL**：业务持久化
- **Redis**：nonce 防重放缓存、登录失败计数、限流计数（可选，默认走 Caffeine 本地）

## 客户端授权时序

```
SDK                                                 Server
 │  ① POST /api/client/activate                       │
 │     body = RSA_PUB(productKey, cardNo,             │
 │              deviceFp, deviceInfo, ts, nonce)      │
 │     sign = HMAC(productHmacSecret, body+ts+nonce)  │
 ├──────────────────────────────────────────────────►│
 │                                                    │ 校验签名/nonce/timestamp
 │                                                    │ RSA 解密 → 验卡密 → 绑设备
 │                                                    │ 生成 sessionKey + token
 │     ② resp = AES_GCM(RSA_PUB(sessionKey),          │
 │              token, expireAt, productConf)         │
 │◄──────────────────────────────────────────────────┤
 │                                                    │
 │  ③ POST /api/client/heartbeat                      │
 │     header  Authorization: Bearer <token>          │
 │     body = AES_GCM(sessionKey, {action,ts,nonce})  │
 │     sign = HMAC(sessionKey, body)                  │
 ├──────────────────────────────────────────────────►│
 │     ④ resp = AES_GCM(sessionKey, {ok, expireAt})   │
 │◄──────────────────────────────────────────────────┤
```

- 第①步用 RSA 防止客户端从未验证的网络环境暴露卡密
- 第②步起所有业务请求都走 AES + HMAC，比纯 JWT 多一层加密层防中间人/抓包
- token TTL 取产品配置 `heartbeat_interval * 3`，心跳同时刷新 token

## 数据模型概览

| 表 | 用途 |
|---|---|
| `admin_user` | 后台账号 |
| `admin_log` | 后台操作审计 |
| `product` | 软件产品（多产品隔离，每个产品独立的 RSA/HMAC 密钥） |
| `card_key` | 卡密 |
| `device` | 已绑定设备 |
| `heartbeat_log` | 客户端请求日志 |

详细 DDL 见 `server/src/main/resources/db/01_schema.sql`

## 反破解要点

1. **服务端不返回布尔授权状态**：心跳/校验响应是加密的剩余时长，客户端必须解密才能用，避免被 Patch 跳过
2. **关键业务下行**：用户产品的核心配置/指令通过授权通道下发，被破解者无法绕过授权得到指令
3. **多设备校验**：同一卡密的不同设备指纹会被服务端记录，超过阈值触发风控
4. **行为风控**：异常 IP、心跳频率突变写入日志，可对接告警
5. **JVM 服务端**：服务端 jar 用 ProGuard + ClassFinal 混淆加密，反编译成本高于 Node.js

更多见 `docs/SECURITY.md`
