import { http } from './http';
import type { HeartbeatLog, PageResp } from '@/types';

export const heartbeatLogApi = {
  list: (params: { current: number; size: number; productId?: number;
                   action?: string; result?: number; keyword?: string;
                   startAt?: string; endAt?: string }) =>
    http.get<any, PageResp<HeartbeatLog>>('/admin/heartbeat-logs', { params }),
};
