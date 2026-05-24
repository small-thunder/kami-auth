import { http } from './http';
import type { AdminInfo, AdminLog, PageResp } from '@/types';

export interface LoginPayload { username: string; password: string }
export interface LoginResult { token: string; expiresIn: number; admin: AdminInfo }

export const adminApi = {
  login: (data: LoginPayload) => http.post<any, LoginResult>('/admin/auth/login', data),
  logout: () => http.post('/admin/auth/logout'),
  me: () => http.get<any, AdminInfo>('/admin/auth/me'),
  changePassword: (oldPassword: string, newPassword: string) =>
    http.post('/admin/auth/change-password', { oldPassword, newPassword }),
  list: (params: { current: number; size: number; keyword?: string }) =>
    http.get<any, PageResp<AdminInfo>>('/admin/users', { params }),
  create: (data: { username: string; password: string; realName?: string; role?: string }) =>
    http.post('/admin/users', data),
  update: (id: number, data: any) => http.put(`/admin/users/${id}`, data),
  remove: (id: number) => http.delete(`/admin/users/${id}`),
  resetPassword: (id: number, newPassword: string) =>
    http.post(`/admin/users/${id}/reset-password`, { newPassword }),
  toggleStatus: (id: number, status: number) =>
    http.put(`/admin/users/${id}/status`, { status }),
  logList: (params: { current: number; size: number; adminId?: number; action?: string }) =>
    http.get<any, PageResp<AdminLog>>('/admin/logs', { params }),
};
