# kamiauth (Node.js SDK)

Node.js ≥ 18.17 客户端 SDK，纯 TS / ESM，**零运行时依赖**（用内置 `node:crypto` + `fetch`）。

## 安装

```bash
npm install kamiauth     # 发布后
# 当前是本地开发：
cd sdk/node && npm install && npm run build
```

## 快速使用

```ts
import { Client } from 'kamiauth';

const client = new Client({
  serverUrl: 'https://auth.example.com',
  productKey: 'p_xxxxxxxxxxxxxxxx',
  productPubKeyPem: process.env.PRODUCT_PUB_PEM!,
  productHmacSecretB64: process.env.PRODUCT_HMAC_B64!,
});

const session = await client.activate({ cardNo: 'AAAA-BBBB-CCCC-DDDD' });
session.startHeartbeatLoop();           // 自动后台心跳
const v = await session.verify({ action: 'open' });
console.log('剩余', v.remainTtl, '秒');
await session.unbind();
```

### 自定义指纹

```ts
await client.activate({ cardNo, fingerprint: 'sha256:my-custom-fp' });
```

## 错误处理

```ts
import { CardError, AuthError, NetworkError } from 'kamiauth';
try { ... }
catch (e) {
  if (e instanceof CardError)      console.log('卡密问题', e.code);
  else if (e instanceof NetworkError) console.log('网络问题');
  else throw e;
}
```

## 测试

```bash
npm test     # node:test + 本地 mock 服务，完整跑 activate/heartbeat/verify/unbind 协议
```

## 跨平台指纹

| 平台 | 优先字段 |
|------|---------|
| Windows | `wmic csproduct` UUID + ProcessorId + 第一块磁盘 SN + MAC |
| macOS   | `ioreg` IOPlatformUUID + SerialNumber + MAC |
| Linux   | `/etc/machine-id` + `/sys/class/dmi/id/product_uuid` + MAC |

所有项做 SHA256，单项缺失自动跳过，但**总有部分一致**才能保证指纹稳定。
