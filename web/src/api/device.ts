import { http } from './http';
import type { Device, PageResp } from '@/types';

export const deviceApi = {
  list: (params: { current: number; size: number; productId?: number;
                   status?: number; onlineStatus?: number; keyword?: string }) =>
    http.get<any, PageResp<Device>>('/admin/devices', { params }),
  unbind: (id: number, reason?: string) =>
    http.post(`/admin/devices/${id}/unbind`, { reason }),
  ban: (id: number, reason?: string) =>
    http.post(`/admin/devices/${id}/ban`, { reason }),
  unban: (id: number) => http.post(`/admin/devices/${id}/unban`),
};
