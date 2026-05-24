# Kami-Auth 开发进度

> 本文档随每个阶段提交持续更新。每完成一个 checkbox 立刻打勾，并在「最近变更」记录一行。

## 路线图

### Phase 0 · 仓库 & 基建 ✅
- [x] Spring Boot 骨架（pom + common + CryptoUtils + DB schema）
- [x] `docker-compose.yml`：独立 MySQL 8.0 + Redis 7（数据卷在 `.docker/`）
- [x] `Dockerfile`：多阶段（builder = `eclipse-temurin:17-jdk` + Maven + Node20，runtime = `eclipse-temurin:17-jre`）
- [x] `docker-compose.app.yml`：仅编排应用容器，外接已部署的 mysql/redis
- [x] `PROGRESS.md` 路线图
- [x] `docs/API.md` / `docs/SECURITY.md` / `docs/DEPLOY.md` 骨架
- [x] `git init` 完成；远程已添加 `https://github.com/small-thunder/kami-auth`，**等用户执行 `git push -u origin main`**
- [x] GitHub Actions：`ci.yml`（mvn verify + web build + python/node SDK test）+ `release.yml`（GHCR 多架构镜像）

### Phase 1 · 后端管理域 ✅
- [x] `modules/admin`：登录(JWT)、个人信息、改密、登出（审计）；登录失败计数（Caffeine + Redis）
- [x] `modules/product`：CRUD + 自动生成 RSA-2048/HMAC + 密钥轮换 + master-key AES 加密落库
- [x] `modules/card`：批量生成、分页查询、批量启停/续期、CSV 导出、删除（卡号生成去除易混字符）
- [x] `modules/device`：列表、强制解绑、封禁
- [x] `modules/log`：心跳日志查询（admin 侧）
- [x] `modules/admin/DashboardController`：仪表盘汇总指标
- [x] `security`：`JwtService`(admin/client 双 secret) + `JwtAuthFilter` + `SecurityConfig`(BCrypt)
- [x] `aspect/AuditLog` + `AdminLogAspect`：注解化 AOP 异步写 `admin_log`（含 SpEL targetId）
- [x] `actuator/health` 暴露给 docker healthcheck
- [x] `mvn -DskipTests compile` 通过（JDK 17 + Maven 3.6.3 + aliyun 镜像）
- [ ] 单元测试：crypto / card 状态机 / activate flow（推迟到 P2 一并补，因为 activate 在 P2）

### Phase 2 · 客户端加密协议 ✅
- [x] `/api/client/activate`：**混合加密**（RSA(reqAesKey) + AES(payload)）→ 校 HMAC/nonce/ts → 验卡密 → 绑设备 → 下发 sessionKey + JWT
- [x] `/api/client/heartbeat`：JWT + AES-GCM(sessionKey) + HMAC，刷新 expireAt / online_status
- [x] `/api/client/verify`：业务深度校验（次数卡在此处扣 1，剩余值加密下发）
- [x] `/api/client/unbind`：客户端主动解绑（清 sessionKey）
- [x] `NonceStore`：Redis `SETNX EX` 优先，Caffeine fallback；ts 窗口可配
- [x] `DeviceScanScheduler`：每分钟离线扫描 + 自动解绑 + 时长卡过期回收
- [x] 信封增加 `keyEnvelope` 字段；sign 通用公式 `HMAC(secret, productKey+ts+nonce+(keyEnvelope||"")+payload)`
- [x] **`CryptoUtilsTest` 7 个用例全部通过**（含完整的 activate / heartbeat 协议端到端模拟，为 SDK 提供权威参考）

### Phase 3 · Vue 3 后台 ✅
- [x] `web/` 项目（Vite 5 + Vue 3 + TS + Element Plus 2 + Pinia + ECharts）
- [x] axios 拦截器统一拆 `Result` 信封 + 401/2001 自动跳登录
- [x] 登录页（默认 admin/admin123 提示）+ Pinia 持久化 token/info
- [x] 路由级权限：`super` 才能进 `/admin`；`hideInMenu` 控制隐藏路由
- [x] AdminLayout：可折叠侧栏 + 头部用户菜单
- [x] **仪表盘**：7 大指标卡 + 24h 心跳趋势 ECharts 折线
- [x] **产品管理**：列表 / 新建 / 编辑 / 查看密钥（HMAC + RSA 公钥）/ 一键轮转 / 删除
- [x] **卡密管理**：批量生成对话框（时长/次数/不限 + 前缀 + 备注）+ 自动 CSV 下载 + 批量启停删
- [x] **设备管理**：在线 / 状态 / 卡密 / 指纹 / 强制解绑 / 封禁 / 解封
- [x] **心跳日志** + **审计日志**：分页 + 过滤 + 错误码展示
- [x] **管理员管理**（super 才可见）：增删改 / 重置密码 / 启停
- [x] **个人中心**：基本信息 + 修改密码（含确认密码校验）
- [x] `npm run build` 全 TS 类型检查通过；产物 30 chunks，gzip ~430KB
- [x] Dockerfile 在 builder 阶段自适应（pnpm/npm）打包 web 并嵌入 jar `static/`

### Phase 4 · 客户端 SDK ✅
- [x] **Python SDK** (`sdk/python/`)：`kamiauth` 包，纯 `cryptography` + `requests`；支持自定义指纹 / 后台守护心跳线程 / typed errors；`tests/test_protocol.py` 端到端通过
- [x] **Node SDK** (`sdk/node/`)：TS + ESM，零运行时依赖（内置 `node:crypto` + `fetch`）；`tsc --noEmit` 通过；`node --test` 端到端测试通过
- [x] 跨平台硬件指纹采集（Windows wmic / macOS ioreg / Linux machine-id + MAC）
- [x] 协议字段顺序、签名公式与 server / Java 测试**完全一致**

### Phase 5 · 加固
- [x] 全局限流：自研 `TokenBucket`（CAS 无锁 + nanosPerToken 抗整除溢出）+ `RateLimitFilter`（`OncePerRequestFilter`，Caffeine 5w IP / 30min 过期）；3 个独立桶（activate/heartbeat/admin-login）；`429 + Retry-After + RATE_LIMIT(4005)`；`TokenBucketTest` 3 用例（突发、低速率、并发）通过
- [x] GitHub Actions：`ci.yml`（mvn verify + web build + sdk-python/node test）+ `release.yml`（QEMU 多架构 amd64+arm64 → GHCR，metadata-action 自动打 `latest` / `vMAJOR.MINOR` / `sha-xxxxxxx` 标签，BuildKit gha cache）
- [x] 根 `README.md` 重写：徽章 / 快速开始（GHCR vs 源码）/ Python+Node 一分钟集成示例 / 安全清单 / 目录树
- [x] `docs/DEPLOY.md` 加 GHCR 拉镜像、限流调优表；`docker-compose.app.yml` 支持 `KAMI_IMAGE` 注入预构建镜像
- [ ] 风控：异常 IP / 心跳频率突变 → 告警 webhook（留待生产观测后再上）
- [ ] ProGuard / ClassFinal 混淆服务端 jar（按客户需求按需启用）
- [ ] 部署演练：阿里云 ECS / 自托管 docker swarm（用户侧）

---

## 最近变更

| 日期 | 阶段 | 摘要 |
|------|------|------|
| 2026-05-24 | P0 | 项目骨架（pom / common / CryptoUtils / schema） |
| 2026-05-24 | P0 | docker-compose 独立 mysql/redis、Dockerfile 多阶段、compose.app、四份核心文档骨架 |
| 2026-05-24 | P1 | 完成 admin/product/card/device/log/dashboard 全部 controller·service·mapper·entity·dto；JwtService(admin+client) + SecurityConfig + AuditLog AOP；env 命名统一为 `KAMI_*`；actuator 暴露 health；`mvn compile` 通过 |
| 2026-05-24 | P2 | 客户端协议（activate/heartbeat/verify/unbind）+ NonceStore + DeviceScanScheduler；信封改为混合加密（双向 RSA(AESKey)+AES(payload)）；CryptoUtilsTest 7 用例全部通过 |
| 2026-05-24 | P4 | Python SDK + Node SDK 双实现；两边都自带端到端协议测试（mock 服务）；零运行时依赖（Node）/ 仅 cryptography+requests（Python） |
| 2026-05-24 | P3 | Vue 3 后台 9 个页面全量交付；Vite + TS + Element Plus + ECharts；npm run build 通过；Dockerfile 已自适应 npm/pnpm 把 web 嵌入 jar |
| 2026-05-24 | P5 | TokenBucket + RateLimitFilter + 3 单测；CI/Release Actions（多架构 GHCR）；README 重写；DEPLOY 加 GHCR 拉镜像 + 限流调优；compose.app 支持 KAMI_IMAGE 注入；application.yml 改用嵌套 `rate-limit` 段对齐 KamiProperties |

---

## 设计决策记录

- **数据库与缓存独立部署**：`docker-compose.yml` 只编排 MySQL + Redis，应用走 `docker-compose.app.yml`，便于把 DB 部署到托管实例（RDS/云数据库）而 app 横向扩展。
- **应用镜像多阶段**：构建期需要 JDK17 + Maven + Node20（Web 子项目编译后嵌入 jar 的 `static/`），运行期只保留 JRE17 + jar，镜像最终大小约 220MB。
- **产品级密钥隔离**：每个 product 生成独立 RSA 2048 + HMAC，私钥/HMAC 用全局 `app.crypto.master-key`(AES) 加密后落库，泄露 DB 也拿不到明文。
- **心跳响应不返回布尔**：返回剩余 ttl + 加密的产品配置，破解者无法 patch 一个 `if(authed)` 跳过。
- **nonce 防重放**：Redis 优先（`SET key 1 EX 600 NX`），未配置 Redis 则 Caffeine（仅单实例可用）。
- **混合加密**：RSA-OAEP-SHA256 单块 190B，装不下 JWT(~250B) + clientPubKey PEM(~450B)，所以 activate 双向都走 `RSA(临时AES key) + AES-GCM(payload)`，并在信封增加 `keyEnvelope` 字段；heartbeat 阶段已有 sessionKey，无需再走 RSA。
- **限流自研而非 Bucket4j**：单进程足够（Spring 本就是单 JVM），自研 `TokenBucket` 仅 `AtomicLong` + CAS，不引入 Bucket4j 30+ 类；Caffeine 5w IP / 30min 过期足够覆盖任何 SaaS 规模；多实例横向扩展时再切 Redis 版本。
- **限流分桶**：activate（带签名验证 + DB IO，重）/ heartbeat（频率高，但只查 Redis + JWT 解析，轻）/ admin-login（防爆破）三档独立配置，避免一个高频接口把另一个挤爆。
