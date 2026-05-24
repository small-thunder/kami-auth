# kamiauth (Python SDK)

Kami-Auth 客户端 Python SDK，3.8+。实现 [`docs/API.md`](../../docs/API.md) 协议：

- **激活**：RSA(产品公钥) + AES-GCM 混合加密
- **心跳 / 校验 / 解绑**：AES-GCM(sessionKey) + HMAC + JWT Bearer
- **设备指纹**：自动采集 Windows / macOS / Linux 硬件 ID 并 SHA256
- **后台心跳**：可选守护线程

## 安装

```bash
pip install -e .
# 或者打包安装
python -m build && pip install dist/kamiauth-1.0.0-py3-none-any.whl
```

## 快速使用

```python
from kamiauth import Client

client = Client(
    server_url="https://auth.example.com",
    product_key="p_xxxxxxxxxxxxxxxxxxxxxxxx",
    product_pub_key_pem=open("product_pub.pem").read(),
    product_hmac_secret_b64="<base64>",   # 后台「查看产品」时复制
)
session = client.activate(card_no="AAAA-BBBB-CCCC-DDDD")
session.start_heartbeat_loop()             # 后台心跳
print("remainTtl=", session.verify({"action": "open"}).get("remainTtl"))
# 退出时
session.unbind()
```

### 自定义指纹

```python
session = client.activate(card_no="...", fingerprint="sha256:my-custom-fp")
```

容器/无盘场景常用：把首次启动时随机生成的 UUID 写到 `~/.config/myapp/device.id`，下次读出来作为 `fingerprint`。

### 异常

所有错误派生自 `KamiAuthError`，子类对应错误码区间：

| 子类 | 区间 | 含义 |
|------|------|------|
| `AuthError`     | 2xxx | token 无效 / 过期 |
| `CardError`     | 3100-3199 | 卡密禁用/过期/耗尽/设备数上限 |
| `DeviceError`   | 3200-3299 | 设备未绑 / 封禁 / 指纹不一致 |
| `ProtocolError` | 4xxx | 签名 / 重放 / 解密失败 |
| `NetworkError`  | 5xxx | 网络/超时 |

## 测试

```bash
pip install -e .[dev]
pytest                       # 用纯 Python mock 服务跑全协议
```

## 已知限制

- 同步 IO（`requests`）；要异步请用 `aiohttp` 自行包一层（payload 拼接逻辑全在 `kamiauth.crypto` 里复用即可）。
- 单实例假设：sessionKey 存在内存里，多线程读没问题，但跨进程要么各自 activate，要么用同一 fingerprint 共享 device 记录。

## 故障排查

- `4003 时间戳异常`：客户端时间和服务端偏差 > `kami.security.request-ttl-seconds`（默认 300 秒）。强制 NTP。
- `4001 签名无效`：`product_hmac_secret_b64` 配错；或者 sign 拼接顺序与服务端不一致——必须严格 `productKey + ts + nonce + (keyEnvelope||"") + payload`。
- `3106 设备数已达上限`：后台调高 `product.maxDevicePerCard`，或强制解绑旧设备。
