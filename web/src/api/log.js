import { http } from './http';
export const heartbeatLogApi = {
    list: (params) => http.get('/admin/heartbeat-logs', { params }),
};
