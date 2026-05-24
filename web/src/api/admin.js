import { http } from './http';
export const adminApi = {
    login: (data) => http.post('/admin/auth/login', data),
    logout: () => http.post('/admin/auth/logout'),
    me: () => http.get('/admin/auth/me'),
    changePassword: (oldPassword, newPassword) => http.post('/admin/auth/change-password', { oldPassword, newPassword }),
    list: (params) => http.get('/admin/users', { params }),
    create: (data) => http.post('/admin/users', data),
    update: (id, data) => http.put(`/admin/users/${id}`, data),
    remove: (id) => http.delete(`/admin/users/${id}`),
    resetPassword: (id, newPassword) => http.post(`/admin/users/${id}/reset-password`, { newPassword }),
    toggleStatus: (id, status) => http.put(`/admin/users/${id}/status`, { status }),
    logList: (params) => http.get('/admin/logs', { params }),
};
