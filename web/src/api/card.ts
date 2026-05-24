import { http } from './http';
import type { Card, PageResp } from '@/types';

export interface CardBatchCreatePayload {
  productId: number;
  count: number;                 // 1-10000
  cardType: 0 | 1 | 2;
  duration?: number;             // 秒，类型 0 必填
  totalCount?: number;           // 次数，类型 1 必填
  remark?: string;
  prefix?: string;
  expireAt?: string;             // 后台过期（与卡密 type 0 不同；这里是销售有效期）
}

export const cardApi = {
  list: (params: { current: number; size: number; productId?: number;
                   status?: number; cardType?: number; keyword?: string; batchId?: string }) =>
    http.get<any, PageResp<Card>>('/admin/cards', { params }),
  batchCreate: (data: CardBatchCreatePayload) =>
    http.post<any, { batchId: string; cards: Card[] }>('/admin/cards/batch', data),
  exportCsv: (batchId: string) =>
    http.get(`/admin/cards/export?batchId=${encodeURIComponent(batchId)}`, { responseType: 'blob' }),
  toggle: (ids: number[], status: number) =>
    http.put('/admin/cards/batch-status', { ids, status }),
  extend: (ids: number[], seconds: number) =>
    http.put('/admin/cards/batch-extend', { ids, seconds }),
  remove: (ids: number[]) => http.post('/admin/cards/batch-delete', { ids }),
};
