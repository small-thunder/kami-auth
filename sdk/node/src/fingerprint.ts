/**
 * 设备指纹：与 Python SDK 对齐策略，跨平台采集稳定的硬件 ID。
 */
import { execSync } from 'node:child_process';
import { readFileSync } from 'node:fs';
import { networkInterfaces, platform, release, arch, hostname, machine, totalmem } from 'node:os';
import { createHash } from 'node:crypto';

function safeRun(cmd: string): string {
  try {
    return execSync(cmd, { encoding: 'utf-8', timeout: 3000, stdio: ['ignore', 'pipe', 'ignore'] }).trim();
  } catch { return ''; }
}

function safeRead(path: string): string {
  try { return readFileSync(path, 'utf-8').trim(); } catch { return ''; }
}

function macAddress(): string {
  const ifs = networkInterfaces();
  for (const list of Object.values(ifs)) {
    if (!list) continue;
    for (const it of list) {
      if (!it.mac || it.mac === '00:00:00:00:00:00') continue;
      if (it.internal) continue;
      // skip locally administered (random Docker MACs)
      const firstByte = parseInt(it.mac.slice(0, 2), 16);
      if ((firstByte >> 1) & 1) continue;
      return it.mac.replace(/:/g, '').toLowerCase();
    }
  }
  return '';
}

function windowsIds(): string[] {
  const parts: string[] = [];
  const mb = safeRun('wmic csproduct get uuid');
  const mbLine = mb.split(/\r?\n/).map(s => s.trim()).find(l => l && !/uuid/i.test(l));
  if (mbLine) parts.push(`mb=${mbLine}`);
  const cpu = safeRun('wmic cpu get ProcessorId');
  const cpuLine = cpu.split(/\r?\n/).map(s => s.trim()).find(l => l && !/processorid/i.test(l));
  if (cpuLine) parts.push(`cpu=${cpuLine}`);
  const disk = safeRun('wmic diskdrive get SerialNumber');
  const diskLine = disk.split(/\r?\n/).map(s => s.trim()).find(l => l && !/serialnumber/i.test(l));
  if (diskLine) parts.push(`disk=${diskLine}`);
  return parts;
}

function macosIds(): string[] {
  const out = safeRun('ioreg -rd1 -c IOPlatformExpertDevice');
  const parts: string[] = [];
  const m1 = out.match(/"IOPlatformUUID"\s*=\s*"([^"]+)"/);
  if (m1) parts.push(`plat=${m1[1]}`);
  const m2 = out.match(/"IOPlatformSerialNumber"\s*=\s*"([^"]+)"/);
  if (m2) parts.push(`serial=${m2[1]}`);
  return parts;
}

function linuxIds(): string[] {
  const parts: string[] = [];
  const mid = safeRead('/etc/machine-id') || safeRead('/var/lib/dbus/machine-id');
  if (mid) parts.push(`mid=${mid}`);
  const pu = safeRead('/sys/class/dmi/id/product_uuid');
  if (pu) parts.push(`prod=${pu}`);
  return parts;
}

export function deviceFingerprint(extra?: string): string {
  const sys = platform();
  let parts: string[];
  if (sys === 'win32')      parts = windowsIds();
  else if (sys === 'darwin') parts = macosIds();
  else                       parts = linuxIds();

  const mac = macAddress();
  if (mac) parts.push(`mac=${mac}`);
  if (extra) parts.push(`x=${extra}`);
  if (parts.length === 0) parts = [`host=${hostname()}`, `hw=${totalmem()}`];

  return 'sha256:' + createHash('sha256').update(parts.join('|'), 'utf8').digest('hex');
}

export function deviceInfo(): Record<string, unknown> {
  return {
    os: platform(),
    osVersion: release(),
    arch: arch(),
    hostname: hostname(),
    nodeVersion: process.version,
  };
}
