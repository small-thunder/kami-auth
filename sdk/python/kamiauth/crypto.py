"""加密原语：与服务端 CryptoUtils.java 一一对应。

- AES-256-GCM   业务通道
- RSA-2048-OAEP-SHA256  非对称加密 sessionKey
- HMAC-SHA256   信封签名
- SHA-256       卡号哈希 / token 哈希

使用 ``cryptography`` 库 (PyCA)。
"""
from __future__ import annotations

import base64
import hmac
import hashlib
import os
from typing import Tuple

from cryptography.hazmat.primitives.asymmetric import padding, rsa
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.ciphers.aead import AESGCM


GCM_IV_LEN = 12      # 与 server 一致
RSA_KEY_BITS = 2048


# ============================== AES-GCM ==============================

def aes_gcm_encrypt(key: bytes, plain: bytes) -> str:
    """返回 base64( iv(12) || cipher || tag(16) )。"""
    if len(key) != 32:
        raise ValueError(f"AES-256 key must be 32 bytes, got {len(key)}")
    iv = os.urandom(GCM_IV_LEN)
    cipher = AESGCM(key).encrypt(iv, plain, None)  # cipher 末尾包含 16B tag
    return base64.b64encode(iv + cipher).decode("ascii")


def aes_gcm_decrypt(key: bytes, b64: str) -> bytes:
    raw = base64.b64decode(b64)
    if len(raw) < GCM_IV_LEN + 16:
        raise ValueError("ciphertext too short")
    iv, body = raw[:GCM_IV_LEN], raw[GCM_IV_LEN:]
    return AESGCM(key).decrypt(iv, body, None)


def random_aes_key() -> bytes:
    return os.urandom(32)


# ============================== RSA ==============================

def generate_rsa_keypair(bits: int = RSA_KEY_BITS) -> Tuple[str, str]:
    """生成 RSA 密钥对，返回 (public_pem, private_pem)。"""
    key = rsa.generate_private_key(public_exponent=65537, key_size=bits)
    priv_pem = key.private_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PrivateFormat.PKCS8,
        encryption_algorithm=serialization.NoEncryption(),
    ).decode("ascii")
    pub_pem = key.public_key().public_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PublicFormat.SubjectPublicKeyInfo,
    ).decode("ascii")
    return pub_pem, priv_pem


def load_rsa_public_pem(pem: str):
    return serialization.load_pem_public_key(pem.encode("ascii"))


def load_rsa_private_pem(pem: str):
    return serialization.load_pem_private_key(pem.encode("ascii"), password=None)


def _oaep_sha256() -> padding.OAEP:
    return padding.OAEP(
        mgf=padding.MGF1(algorithm=hashes.SHA256()),
        algorithm=hashes.SHA256(),
        label=None,
    )


def rsa_oaep_encrypt(pub_key, plain: bytes) -> str:
    return base64.b64encode(pub_key.encrypt(plain, _oaep_sha256())).decode("ascii")


def rsa_oaep_decrypt(priv_key, b64: str) -> bytes:
    return priv_key.decrypt(base64.b64decode(b64), _oaep_sha256())


# ============================== HMAC / Hash ==============================

def hmac_sha256_hex(secret: bytes, data: str) -> str:
    return hmac.new(secret, data.encode("utf-8"), hashlib.sha256).hexdigest()


def constant_time_eq(a: str, b: str) -> bool:
    if a is None or b is None:
        return False
    return hmac.compare_digest(a, b)


def sha256_hex(s: str) -> str:
    return hashlib.sha256(s.encode("utf-8")).hexdigest()


def b64decode(s: str) -> bytes:
    return base64.b64decode(s)


def b64encode(b: bytes) -> str:
    return base64.b64encode(b).decode("ascii")
