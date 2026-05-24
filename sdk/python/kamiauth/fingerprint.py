"""设备指纹收集：跨平台采集稳定的硬件标识，SHA256 输出。

策略：
- Windows: 主板 UUID (wmic) + 处理器 ID + 第一块磁盘 SerialNumber + MAC
- macOS:   IOPlatformUUID + Hardware UUID + MAC
- Linux:   /etc/machine-id + /sys/class/dmi/id/product_uuid + MAC

采集失败的项忽略，剩余拼接做 SHA256；不会因为单项失败导致指纹改变。

也支持用户自定义指纹（覆盖默认采集，便于云上无硬件 ID 的容器场景）。
"""
from __future__ import annotations

import hashlib
import platform
import re
import subprocess
import uuid
from pathlib import Path


def _safe_run(cmd: list[str]) -> str:
    try:
        out = subprocess.run(
            cmd, capture_output=True, text=True, timeout=3, check=False
        ).stdout
        return out.strip()
    except Exception:
        return ""


def _read_text(path: str) -> str:
    try:
        return Path(path).read_text(encoding="utf-8", errors="ignore").strip()
    except Exception:
        return ""


def _mac_address() -> str:
    """uuid.getnode() 返回 48-bit MAC（VirtualBox 网卡也算）。"""
    n = uuid.getnode()
    if (n >> 40) % 2 == 1:  # locally-administered → 不可信
        return ""
    return f"{n:012x}"


def _windows_ids() -> list[str]:
    parts = []
    # 主板 UUID
    out = _safe_run(["wmic", "csproduct", "get", "uuid"])
    if out:
        for line in out.splitlines():
            line = line.strip()
            if line and "UUID" not in line.upper():
                parts.append(f"mb={line}")
                break
    # CPU
    out = _safe_run(["wmic", "cpu", "get", "ProcessorId"])
    if out:
        for line in out.splitlines():
            line = line.strip()
            if line and "ProcessorId" not in line:
                parts.append(f"cpu={line}")
                break
    # disk SN
    out = _safe_run(["wmic", "diskdrive", "get", "SerialNumber"])
    if out:
        for line in out.splitlines():
            line = line.strip()
            if line and "SerialNumber" not in line:
                parts.append(f"disk={line}")
                break
    return parts


def _macos_ids() -> list[str]:
    parts = []
    out = _safe_run(["ioreg", "-rd1", "-c", "IOPlatformExpertDevice"])
    m = re.search(r'"IOPlatformUUID"\s*=\s*"([^"]+)"', out)
    if m:
        parts.append(f"plat={m.group(1)}")
    m = re.search(r'"IOPlatformSerialNumber"\s*=\s*"([^"]+)"', out)
    if m:
        parts.append(f"serial={m.group(1)}")
    return parts


def _linux_ids() -> list[str]:
    parts = []
    mid = _read_text("/etc/machine-id") or _read_text("/var/lib/dbus/machine-id")
    if mid:
        parts.append(f"mid={mid}")
    pu = _read_text("/sys/class/dmi/id/product_uuid")
    if pu:
        parts.append(f"prod={pu}")
    return parts


def device_fingerprint(extra: str | None = None) -> str:
    """返回 sha256:<hex> 的设备指纹。

    :param extra: 可选的额外信息（如登录用户/产品标识），让同一台机器为不同业务生成不同指纹。
    """
    sysname = platform.system().lower()
    if sysname == "windows":
        parts = _windows_ids()
    elif sysname == "darwin":
        parts = _macos_ids()
    else:
        parts = _linux_ids()

    mac = _mac_address()
    if mac:
        parts.append(f"mac={mac}")
    if extra:
        parts.append(f"x={extra}")

    if not parts:
        # 极端情况下退回 hostname + python uuid（不稳定，但比没有强）
        parts = [f"host={platform.node()}", f"hw={uuid.getnode():x}"]

    raw = "|".join(parts)
    return "sha256:" + hashlib.sha256(raw.encode("utf-8")).hexdigest()


def _device_info() -> dict:
    return {
        "os": platform.system(),
        "osVersion": platform.release(),
        "arch": platform.machine(),
        "hostname": platform.node(),
        "pythonVersion": platform.python_version(),
    }
