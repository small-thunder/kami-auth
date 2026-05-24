import { http } from './http';
import type { PageResp, Product } from '@/types';

export interface ProductCreatePayload {
  name: string; description?: string;
  maxDevicePerCard?: number; heartbeatInterval?: number;
  offlineTimeout?: number; autoUnbindTimeout?: number;
  configJson?: string;
}

export const productApi = {
  list: (params: { current: number; size: number; keyword?: string }) =>
    http.get<any, PageResp<Product>>('/admin/products', { params }),
  detail: (id: number) => http.get<any, Product>(`/admin/products/${id}`),
  create: (data: ProductCreatePayload) => http.post<any, Product>('/admin/products', data),
  update: (id: number, data: Partial<ProductCreatePayload> & { status?: number }) =>
    http.put<any, Product>(`/admin/products/${id}`, data),
  rotateKeys: (id: number) => http.post<any, Product>(`/admin/products/${id}/rotate-keys`),
  remove: (id: number) => http.delete(`/admin/products/${id}`),
};
