import { http } from './http';
export const productApi = {
    list: (params) => http.get('/admin/products', { params }),
    detail: (id) => http.get(`/admin/products/${id}`),
    create: (data) => http.post('/admin/products', data),
    update: (id, data) => http.put(`/admin/products/${id}`, data),
    rotateKeys: (id) => http.post(`/admin/products/${id}/rotate-keys`),
    remove: (id) => http.delete(`/admin/products/${id}`),
};
