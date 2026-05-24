export function fmtDate(s?: string | number | null): string {
  if (!s) return '-';
  const d = new Date(s);
  if (Number.isNaN(d.getTime())) return String(s);
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
}

export function fmtDuration(seconds?: number | null): string {
  if (seconds == null) return '-';
  if (seconds < 0) return '不限';
  const d = Math.floor(seconds / 86400);
  const h = Math.floor((seconds % 86400) / 3600);
  const m = Math.floor((seconds % 3600) / 60);
  const s = seconds % 60;
  const parts: string[] = [];
  if (d) parts.push(`${d}天`);
  if (h) parts.push(`${h}小时`);
  if (m) parts.push(`${m}分`);
  if (!parts.length || s) parts.push(`${s}秒`);
  return parts.join('');
}

export function downloadBlob(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url; a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

export const CARD_STATUS_LABEL: Record<number, string> = {
  0: '未激活', 1: '激活', 2: '禁用', 3: '过期', 4: '耗尽',
};
export type ElTagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';
export const CARD_STATUS_TAG: Record<number, ElTagType> = {
  0: 'info', 1: 'success', 2: 'danger', 3: 'warning', 4: 'warning',
};
export const CARD_TYPE_LABEL: Record<number, string> = { 0: '时长', 1: '次数', 2: '不限' };

export const DEV_STATUS_LABEL: Record<number, string> = { 0: '正常', 1: '已解绑', 2: '已封禁' };
export const DEV_STATUS_TAG: Record<number, ElTagType> = {
  0: 'success', 1: 'info', 2: 'danger',
};
