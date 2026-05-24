import { http } from './http';
export const deviceApi = {
    list: (params) => http.get('/admin/devices', { params }),
    unbind: (id, reason) => http.post(`/admin/devices/${id}/unbind`, { reason }),
    ban: (id, reason) => http.post(`/admin/devices/${id}/ban`, { reason }),
    unban: (id) => http.post(`/admin/devices/${id}/unban`),
};
