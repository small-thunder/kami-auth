"""Kami-Auth Client / Session — 实现 docs/API.md 协议。"""
from __future__ import annotations

import json
import logging
import threading
import time
import uuid
from dataclasses import dataclass, field
from typing import Any, Optional

import requests

from . import crypto
from .errors import KamiAuthError, NetworkError, ProtocolError, from_server_code
from .fingerprint import _device_info, device_fingerprint

log = logging.getLogger(__name__)


def _now_ms() -> int:
    return int(time.time() * 1000)


def _new_nonce() -> str:
    return str(uuid.uuid4())


@dataclass
class Client:
    """客户端配置 — 持有产品级密钥（HMAC + RSA pub）+ 服务端 URL。

    :param product_hmac_secret_b64: server 下发的 HMAC base64（与 DB 里 ``hmac_secret`` 解密后一致）
    :param product_pub_key_pem: 产品 RSA 公钥（PEM）
    """
    server_url: str
    product_key: str
    product_pub_key_pem: str
    product_hmac_secret_b64: str
    timeout: float = 8.0
    user_agent: str = "kamiauth-py/1.0.0"

    _hmac_bytes: bytes = field(init=False, repr=False)

    def __post_init__(self):
        self.server_url = self.server_url.rstrip("/")
        self._hmac_bytes = crypto.b64decode(self.product_hmac_secret_b64)
        self._product_pub = crypto.load_rsa_public_pem(self.product_pub_key_pem)

    # ------------------------ activate ------------------------

    def activate(self, card_no: str, fingerprint: Optional[str] = None,
                 device_name: Optional[str] = None,
                 device_info: Optional[dict] = None) -> "Session":
        """完成激活 → 返回可用的 Session。

        :param fingerprint: 自定义设备指纹，None 则自动采集硬件指纹。
        """
        if not fingerprint:
            fingerprint = device_fingerprint()
        if device_info is None:
            device_info = _device_info()

        # 客户端临时 RSA pair（仅本次会话）
        client_pub_pem, client_priv_pem = crypto.generate_rsa_keypair()
        client_priv = crypto.load_rsa_private_pem(client_priv_pem)

        plain = {
            "cardNo": card_no,
            "deviceFingerprint": fingerprint,
            "deviceName": device_name,
            "deviceInfo": device_info,
            "clientPubKey": client_pub_pem,
        }
        plain_bytes = json.dumps(plain, ensure_ascii=False).encode("utf-8")

        # 混合加密：req_aes_key + RSA(产品公钥) + AES(payload)
        req_aes = crypto.random_aes_key()
        key_envelope = crypto.rsa_oaep_encrypt(self._product_pub, req_aes)
        payload = crypto.aes_gcm_encrypt(req_aes, plain_bytes)

        ts, nonce = _now_ms(), _new_nonce()
        sign_src = f"{self.product_key}{ts}{nonce}{key_envelope}{payload}"
        envelope = {
            "productKey": self.product_key,
            "ts": ts,
            "nonce": nonce,
            "keyEnvelope": key_envelope,
            "payload": payload,
            "sign": crypto.hmac_sha256_hex(self._hmac_bytes, sign_src),
        }

        resp = self._post("/api/client/activate", envelope)

        # ---- 校验响应签名 ----
        resp_sign_src = (f"{resp['productKey']}{resp['ts']}{resp['nonce']}"
                         f"{resp.get('keyEnvelope') or ''}{resp['payload']}")
        if not crypto.constant_time_eq(
            crypto.hmac_sha256_hex(self._hmac_bytes, resp_sign_src), resp["sign"]
        ):
            raise ProtocolError(4001, "activate 响应 sign 校验失败")

        # ---- 解 sessionKey + payload ----
        session_key = crypto.rsa_oaep_decrypt(client_priv, resp["keyEnvelope"])
        body_bytes = crypto.aes_gcm_decrypt(session_key, resp["payload"])
        body = json.loads(body_bytes.decode("utf-8"))

        return Session(
            client=self,
            token=body["token"],
            session_key=session_key,
            fingerprint=fingerprint,
            expire_at=body.get("expireAt"),
            remain_count=body.get("remainCount"),
            token_ttl=body.get("tokenTtl") or 180,
            heartbeat_interval=body.get("heartbeatInterval") or 60,
            config=body.get("config") or {},
        )

    # ------------------------ low-level HTTP ------------------------

    def _post(self, path: str, payload: dict, *, bearer: Optional[str] = None) -> dict:
        url = self.server_url + path
        headers = {
            "Content-Type": "application/json; charset=utf-8",
            "User-Agent": self.user_agent,
        }
        if bearer:
            headers["Authorization"] = f"Bearer {bearer}"
        try:
            r = requests.post(url, json=payload, headers=headers, timeout=self.timeout)
        except requests.RequestException as e:
            raise NetworkError(5000, f"网络异常: {e}") from e

        # 服务端 4xx/5xx 一般是 Result 信封；先尝试解析 JSON
        try:
            data = r.json()
        except ValueError as e:
            raise NetworkError(r.status_code, f"非 JSON 响应: {r.text[:200]}") from e

        # 业务错误（Result.fail）：{ code, message, data, timestamp }
        if isinstance(data, dict) and "code" in data and data["code"] != 0 and "payload" not in data:
            raise from_server_code(int(data.get("code", 5000)),
                                   str(data.get("message", "unknown")))
        if r.status_code >= 400:
            raise NetworkError(r.status_code, f"HTTP {r.status_code}: {r.text[:200]}")
        return data


@dataclass
class Session:
    """激活后的会话。封装了 sessionKey + JWT，提供 heartbeat / verify / unbind。"""
    client: Client
    token: str
    session_key: bytes
    fingerprint: str
    expire_at: Optional[int] = None
    remain_count: Optional[int] = None
    token_ttl: int = 180
    heartbeat_interval: int = 60
    config: dict = field(default_factory=dict)

    _heartbeat_thread: Optional[threading.Thread] = field(default=None, init=False, repr=False)
    _heartbeat_stop: threading.Event = field(default_factory=threading.Event, init=False, repr=False)

    # ------------------------ business calls ------------------------

    def heartbeat(self, metrics: Optional[dict] = None) -> dict:
        return self._call("/api/client/heartbeat",
                          {"deviceFingerprint": self.fingerprint, "metrics": metrics or {}})

    def verify(self, context: Optional[dict] = None) -> dict:
        body = self._call("/api/client/verify",
                          {"deviceFingerprint": self.fingerprint, "context": context or {}})
        if body.get("remainCount") is not None:
            self.remain_count = body["remainCount"]
        if body.get("expireAt") is not None:
            self.expire_at = body["expireAt"]
        return body

    def unbind(self) -> None:
        self._call("/api/client/unbind", {"deviceFingerprint": self.fingerprint})
        self.stop_heartbeat_loop()
        self.token = ""
        self.session_key = b""

    # ------------------------ heartbeat loop ------------------------

    def start_heartbeat_loop(self, interval: Optional[int] = None,
                             on_error: Optional[callable] = None) -> None:
        """启动后台心跳线程。``on_error(e)`` 在异常时被调用，默认仅记录日志。"""
        if self._heartbeat_thread and self._heartbeat_thread.is_alive():
            return
        self._heartbeat_stop.clear()
        delay = interval or self.heartbeat_interval

        def loop():
            while not self._heartbeat_stop.is_set():
                try:
                    self.heartbeat()
                except KamiAuthError as e:
                    log.warning("heartbeat error: %s", e)
                    if on_error:
                        try: on_error(e)
                        except Exception: pass
                self._heartbeat_stop.wait(delay)

        t = threading.Thread(target=loop, name="kamiauth-heartbeat", daemon=True)
        t.start()
        self._heartbeat_thread = t

    def stop_heartbeat_loop(self) -> None:
        self._heartbeat_stop.set()

    # ------------------------ low-level ------------------------

    def _call(self, path: str, plain_obj: dict) -> dict:
        plain_bytes = json.dumps(plain_obj, ensure_ascii=False).encode("utf-8")
        payload = crypto.aes_gcm_encrypt(self.session_key, plain_bytes)
        ts, nonce = _now_ms(), _new_nonce()
        sign_src = f"{self.client.product_key}{ts}{nonce}{payload}"
        envelope = {
            "productKey": self.client.product_key,
            "ts": ts,
            "nonce": nonce,
            "payload": payload,
            "sign": crypto.hmac_sha256_hex(self.session_key, sign_src),
        }
        resp = self.client._post(path, envelope, bearer=self.token)

        # 校验响应签名
        rs = (f"{resp['productKey']}{resp['ts']}{resp['nonce']}"
              f"{resp.get('keyEnvelope') or ''}{resp['payload']}")
        if not crypto.constant_time_eq(
            crypto.hmac_sha256_hex(self.session_key, rs), resp["sign"]
        ):
            raise ProtocolError(4001, "响应 sign 校验失败")

        body_bytes = crypto.aes_gcm_decrypt(self.session_key, resp["payload"])
        return json.loads(body_bytes.decode("utf-8"))
