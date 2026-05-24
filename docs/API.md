# 客户端 API 协议

> Base URL: `https://your-domain/api/client`
> 所有请求 Content-Type 固定 `application/json; charset=utf-8`

## 通用约定

每个客户端请求体 = 信封：

```jsonc
{
  "productKey":  "p_xxx",        // 产品标识（明文）
  "ts":          1716528000000,   // 客户端毫秒时间戳，与服务端时间偏差 ≤ 5 分钟
  "nonce":       "uuid-v4",       // 单次随机串，服务端 5 分钟内不允许重复
  "payload":     "<base64>",      // 加密后的实际业务参数
  "sign":        "<hex>",         // HMAC-SHA256(secret, productKey + ts + nonce + [keyEnvelope] + payload)
  "keyEnvelope": "<base64>"       // 仅 activate 响应出现：RSA(clientPubKey, sessionKey)
}
```

| 阶段 / 方向 | payload 加密 | keyEnvelope | sign 用的 secret |
|--|--|--|--|
| activate 请求 | AES-256-GCM(reqAesKey) | RSA-OAEP-SHA256(产品公钥, reqAesKey) | 产品 `hmac_secret` |
| activate 响应 | AES-256-GCM(sessionKey) | RSA-OAEP-SHA256(clientPubKey, sessionKey) | 产品 `hmac_secret` |
| heartbeat/verify/unbind 请求 + 响应 | AES-256-GCM(sessionKey) | 空 | `sessionKey` |

> **为什么用混合加密？** RSA-OAEP-SHA256 单块仅 190 字节，装不下 JWT(~250B) + clientPubKey PEM(~450B)。所以两个方向都用 RSA 加密一个一次性 AES key，再用该 AES key 加密真正的 payload。客户端解密顺序：① RSA 私钥解 `keyEnvelope` → AES key；② AES-GCM(AES key) 解 `payload` → 业务 JSON。

> **sign 通用公式**：`HMAC(secret, productKey + ts + nonce + (keyEnvelope || "") + payload)`。heartbeat 阶段 keyEnvelope 段就是空字符串。

AES-GCM 二进制布局：`iv(12B) || ciphertext || tag(16B)`，整体 base64。

---

## 1. 激活 `POST /api/client/activate`

明文 payload：

```jsonc
{
  "cardNo":           "AAAA-BBBB-CCCC",
  "deviceFingerprint":"sha256:...",
  "deviceName":       "PC-001",
  "deviceInfo":       { "os":"win10", "cpu":"...", "mac":"..." },
  "clientPubKey":     "-----BEGIN PUBLIC KEY-----\n...\n-----END PUBLIC KEY-----"
}
```

明文响应 payload（实际再被 `clientPubKey` 加密）：

```jsonc
{
  "token":      "<jwt>",
  "sessionKey": "<base64 32 bytes>",
  "expireAt":   1719120000000,    // 卡密到期或次数耗尽时刻
  "tokenTtl":   180,               // 秒
  "config":     { /* 产品下行配置，按需 */ }
}
```

错误码（节选）：`3101 卡密不存在 / 3102 卡密已禁用 / 3103 已过期 / 3104 次数耗尽 / 3106 设备数已达上限 / 4001 签名无效 / 4002 重放 / 4003 时间戳异常`。

## 2. 心跳 `POST /api/client/heartbeat`

请求 Header：`Authorization: Bearer <token>`
明文 payload：

```jsonc
{ "deviceFingerprint": "sha256:...", "metrics": { "cpu":12, "mem":34 } }
```

响应 payload：

```jsonc
{
  "ok":        true,
  "remainTtl": 86400,    // 加密下发，绝不下发明文 bool 授权
  "expireAt":  1719120000000,
  "config":    { /* 可选下行 */ }
}
```

## 3. 业务校验 `POST /api/client/verify`

业务侧调用 SDK 的关键判定接口，强制同时携带 nonce + 业务参数；服务端返回剩余有效次数 / 时长，客户端必须解密才能用。

## 4. 解绑 `POST /api/client/unbind`

主动解绑。需 token + 同 fingerprint。服务端置 `device.status=0`、清空 sessionKey hash，下次须重新 activate。

---

## 后台 API

`/api/admin/**` 全部走 JWT（`POST /api/admin/auth/login` 拿 token）。详情见 Knife4j：`http://host:9527/doc.html`。
