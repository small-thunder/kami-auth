"""协议端到端测试：纯 Python 一边模拟服务端，一边模拟客户端，验证 SDK 拼出来的信封跟服务端的契约一致。

不需要起后端 / Spring，可在 CI 里直接 ``pytest``。
"""
from __future__ import annotations

import base64
import json
import threading
import http.server
import socketserver
from contextlib import contextmanager
from typing import Optional

import pytest

from kamiauth import Client
from kamiauth import crypto


# ----------------------- 模拟服务端 -----------------------

class _FakeServer:
    """实现一份和 server/src/main/java/com/kami/auth/modules/client/service/ 一样的协议处理逻辑（精简版）。"""

    def __init__(self):
        self.product_key = "p_demo"
        self.product_pub_pem, self.product_priv_pem = crypto.generate_rsa_keypair()
        self.product_hmac = crypto.random_aes_key()
        self.product_hmac_b64 = crypto.b64encode(self.product_hmac)

        # 一个时长卡，10000 秒
        self.card_no = "TEST-AAAA-BBBB-CCCC"
        self.session_key: Optional[bytes] = None
        self.client_pub_pem: Optional[str] = None
        self.token = "fake-jwt-token"
        self.unbound = False
        self.remain_count = None  # 时长卡

    # === activate ===
    def handle_activate(self, env: dict) -> dict:
        # sign
        sign_src = (f"{env['productKey']}{env['ts']}{env['nonce']}"
                    f"{env.get('keyEnvelope', '')}{env['payload']}")
        assert crypto.hmac_sha256_hex(self.product_hmac, sign_src) == env["sign"], "sign mismatch"
        # decrypt
        priv = crypto.load_rsa_private_pem(self.product_priv_pem)
        req_key = crypto.rsa_oaep_decrypt(priv, env["keyEnvelope"])
        plain = crypto.aes_gcm_decrypt(req_key, env["payload"])
        body = json.loads(plain.decode("utf-8"))
        assert body["cardNo"] == self.card_no
        self.client_pub_pem = body["clientPubKey"]

        # respond
        self.session_key = crypto.random_aes_key()
        resp_plain = json.dumps({
            "token": self.token,
            "sessionKey": crypto.b64encode(self.session_key),
            "expireAt": 9999999999999,
            "tokenTtl": 180,
            "heartbeatInterval": 30,
        }).encode("utf-8")
        client_pub = crypto.load_rsa_public_pem(self.client_pub_pem)
        key_envelope = crypto.rsa_oaep_encrypt(client_pub, self.session_key)
        payload = crypto.aes_gcm_encrypt(self.session_key, resp_plain)
        ts, nonce = 1, "n1"
        sign = crypto.hmac_sha256_hex(self.product_hmac,
            f"{self.product_key}{ts}{nonce}{key_envelope}{payload}")
        return {"productKey": self.product_key, "ts": ts, "nonce": nonce,
                "keyEnvelope": key_envelope, "payload": payload, "sign": sign}

    # === heartbeat / verify / unbind ===
    def handle_session_call(self, action: str, env: dict, bearer: Optional[str]) -> dict:
        assert bearer == f"Bearer {self.token}"
        sign_src = (f"{env['productKey']}{env['ts']}{env['nonce']}"
                    f"{env.get('keyEnvelope', '') or ''}{env['payload']}")
        assert crypto.hmac_sha256_hex(self.session_key, sign_src) == env["sign"]
        plain = crypto.aes_gcm_decrypt(self.session_key, env["payload"])
        body = json.loads(plain.decode("utf-8"))
        if action == "unbind":
            self.unbound = True
        resp_obj = {"remainTtl": 9999, "expireAt": 9999999999999, "serverTs": 12345}
        if action == "verify":
            resp_obj["remainCount"] = self.remain_count
        resp_plain = json.dumps(resp_obj).encode("utf-8")
        payload = crypto.aes_gcm_encrypt(self.session_key, resp_plain)
        ts, nonce = 2, "n2"
        sign = crypto.hmac_sha256_hex(self.session_key,
            f"{self.product_key}{ts}{nonce}{payload}")
        return {"productKey": self.product_key, "ts": ts, "nonce": nonce,
                "payload": payload, "sign": sign}


class _Handler(http.server.BaseHTTPRequestHandler):
    server_state: _FakeServer = None  # set on server instance

    def log_message(self, *_args):
        pass  # 静默

    def do_POST(self):
        length = int(self.headers.get("Content-Length", "0"))
        body = self.rfile.read(length).decode("utf-8")
        env = json.loads(body)
        bearer = self.headers.get("Authorization")
        try:
            if self.path == "/api/client/activate":
                resp = self.server.state.handle_activate(env)
            elif self.path.startswith("/api/client/"):
                action = self.path.rsplit("/", 1)[-1]
                resp = self.server.state.handle_session_call(action, env, bearer)
            else:
                self.send_response(404); self.end_headers(); return
            data = json.dumps(resp).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
        except AssertionError as e:
            err = json.dumps({"code": 4001, "message": str(e)}).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(err)))
            self.end_headers()
            self.wfile.write(err)


@contextmanager
def _running_server(state: _FakeServer):
    httpd = socketserver.TCPServer(("127.0.0.1", 0), _Handler)
    httpd.state = state
    t = threading.Thread(target=httpd.serve_forever, daemon=True)
    t.start()
    try:
        port = httpd.server_address[1]
        yield f"http://127.0.0.1:{port}"
    finally:
        httpd.shutdown()
        httpd.server_close()


# ----------------------- 测试 -----------------------

def test_activate_heartbeat_verify_unbind():
    state = _FakeServer()
    with _running_server(state) as url:
        client = Client(
            server_url=url,
            product_key=state.product_key,
            product_pub_key_pem=state.product_pub_pem,
            product_hmac_secret_b64=state.product_hmac_b64,
        )
        sess = client.activate(card_no=state.card_no, fingerprint="sha256:test-fp")
        assert sess.token == state.token
        assert sess.session_key == state.session_key
        assert sess.heartbeat_interval == 30

        hb = sess.heartbeat(metrics={"cpu": 12})
        assert hb["remainTtl"] == 9999

        v = sess.verify(context={"a": 1})
        assert v["remainTtl"] == 9999

        sess.unbind()
        assert state.unbound is True
