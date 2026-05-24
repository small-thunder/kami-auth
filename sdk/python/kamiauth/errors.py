"""SDK 异常类型。错误码与服务端 ErrorCode.java 一致。"""


class KamiAuthError(Exception):
    """所有 SDK 错误的基类。"""

    def __init__(self, code: int, message: str):
        super().__init__(f"[{code}] {message}")
        self.code = code
        self.message = message


class NetworkError(KamiAuthError):
    """连不上服务端 / 超时 / 5xx 等传输层故障。"""


class ProtocolError(KamiAuthError):
    """信封损坏 / 签名不匹配 / 解密失败等协议层故障。"""


class AuthError(KamiAuthError):
    """token 无效、过期、未授权。code 区间 2xxx。"""


class CardError(KamiAuthError):
    """卡密相关：禁用 / 过期 / 次数耗尽 / 设备数已达上限 / 不存在。code 区间 31xx-32xx。"""


class DeviceError(KamiAuthError):
    """设备相关：未绑定 / 已封禁 / 指纹不一致。code 区间 32xx。"""


def from_server_code(code: int, message: str) -> KamiAuthError:
    """根据服务端错误码挑合适的子类。"""
    if 2000 <= code < 3000:
        return AuthError(code, message)
    if 3100 <= code < 3200:
        return CardError(code, message)
    if 3200 <= code < 3300:
        return DeviceError(code, message)
    if 4000 <= code < 5000:
        return ProtocolError(code, message)
    return KamiAuthError(code, message)
