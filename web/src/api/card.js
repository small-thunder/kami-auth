import { http } from './http';
export const cardApi = {
    list: (params) => http.get('/admin/cards', { params }),
    batchCreate: (data) => http.post('/admin/cards/batch', data),
    exportCsv: (batchId) => http.get(`/admin/cards/export?batchId=${encodeURIComponent(batchId)}`, { responseType: 'blob' }),
    toggle: (ids, status) => http.put('/admin/cards/batch-status', { ids, status }),
    extend: (ids, seconds) => http.put('/admin/cards/batch-extend', { ids, seconds }),
    remove: (ids) => http.post('/admin/cards/batch-delete', { ids }),
};
