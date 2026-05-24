import { http } from './http';
import type { DashboardStats } from '@/types';

export const dashboardApi = {
  stats: () => http.get<any, DashboardStats>('/admin/dashboard/stats'),
};
