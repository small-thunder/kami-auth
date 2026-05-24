import { http } from './http';
export const dashboardApi = {
    stats: () => http.get('/admin/dashboard/stats'),
};
