"""Kami-Auth Python SDK.

Public API:

    from kamiauth import Client, KamiAuthError

    client = Client(
        server_url="https://auth.example.com",
        product_key="p_xxx",
        product_pub_key_pem=PRODUCT_PUB_KEY_PEM,
        product_hmac_secret_b64=PRODUCT_HMAC_BASE64,
    )
    session = client.activate(card_no="AAAA-BBBB-CCCC")
    session.start_heartbeat_loop()         # background thread
    session.verify(context={"action": "x"})
    session.unbind()
"""
from .client import Client, Session
from .errors import (
    KamiAuthError, AuthError, CardError, DeviceError, NetworkError, ProtocolError,
)
from .fingerprint import device_fingerprint

__all__ = [
    "Client",
    "Session",
    "KamiAuthError",
    "AuthError",
    "CardError",
    "DeviceError",
    "NetworkError",
    "ProtocolError",
    "device_fingerprint",
]
