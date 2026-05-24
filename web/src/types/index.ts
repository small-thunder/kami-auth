export interface ApiResult<T> {
  code: number;
  message: string;
  data: T;
  timestamp: number;
}

export interface PageResp<T> {
  records: T[];
  total: number;
  size: number;
  current: number;
}

export interface AdminInfo {
  id: number;
  username: string;
  realName?: string;
  role: 'super' | 'admin' | 'operator';
  status: number;
  lastLoginAt?: string;
  lastLoginIp?: string;
}

export interface Product {
  id: number;
  productKey: string;
  name: string;
  description?: string;
  rsaPubKey: string;
  hmacSecretView?: string;            // 仅 detail 返回（解密后的 base64）
  status: number;
  maxDevicePerCard: number;
  heartbeatInterval: number;
  offlineTimeout: number;
  autoUnbindTimeout: number;
  configJson?: string;
  createdAt: string;
  updatedAt: string;
}

export interface Card {
  id: number;
  productId: number;
  productName?: string;
  cardNo?: string;                    // 仅生成 / 导出时返回明文
  cardType: 0 | 1 | 2;                // 0=时长 1=次数 2=不限
  duration?: number;
  totalCount?: number;
  usedCount?: number;
  expireAt?: string;
  activatedAt?: string;
  status: number;                     // 0=未激活 1=活跃 2=禁用 3=过期 4=耗尽
  remark?: string;
  batchId?: string;
  createdAt: string;
}

export interface Device {
  id: number;
  productId: number;
  productName?: string;
  cardId: number;
  cardMasked?: string;
  deviceFingerprint: string;
  deviceName?: string;
  deviceInfo?: string;
  lastIp?: string;
  lastHeartbeatAt?: string;
  bindAt?: string;
  unbindAt?: string;
  status: number;                     // 0=normal 1=unbound 2=banned
  onlineStatus: number;               // 0=offline 1=online
  unbindReason?: string;
}

export interface HeartbeatLog {
  id: number;
  productId: number;
  productName?: string;
  cardId?: number;
  deviceId?: number;
  fingerprint?: string;
  ip?: string;
  action: string;
  result: number;
  code?: string;
  message?: string;
  latencyMs?: number;
  createdAt: string;
}

export interface AdminLog {
  id: number;
  adminId: number;
  adminUsername?: string;
  action: string;
  targetType?: string;
  targetId?: string;
  params?: string;
  ip?: string;
  result: number;
  errorMessage?: string;
  createdAt: string;
}

export interface DashboardStats {
  productCount: number;
  cardTotal: number;
  cardActive: number;
  deviceOnline: number;
  deviceBound: number;
  heartbeatLast24h: number;
  activationLast24h: number;
  heartbeatTrend: Array<{ hour: string; ok: number; fail: number }>;
}
