import axios, { AxiosError, AxiosResponse } from 'axios';
import { ElMessage } from 'element-plus';
import { useAuthStore } from '@/stores/auth';
import router from '@/router';
import type { ApiResult } from '@/types';

export const http = axios.create({
  baseURL: '/api',
  timeout: 15000,
});

http.interceptors.request.use((config) => {
  const auth = useAuthStore();
  if (auth.token) config.headers.Authorization = `Bearer ${auth.token}`;
  return config;
});

http.interceptors.response.use(
  (resp: AxiosResponse<ApiResult<any>>) => {
    const body = resp.data;
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 0) return body.data as any;
      ElMessage.error(`[${body.code}] ${body.message}`);
      // 鉴权失败：清登录态，跳到登录页
      if (body.code === 2001 || body.code === 2002 || body.code === 401) {
        const auth = useAuthStore();
        auth.logout();
        router.replace('/login');
      }
      return Promise.reject(body);
    }
    return body as any;
  },
  (err: AxiosError<any>) => {
    const msg = err.response?.data?.message || err.message || '网络错误';
    ElMessage.error(msg);
    if (err.response?.status === 401) {
      const auth = useAuthStore();
      auth.logout();
      router.replace('/login');
    }
    return Promise.reject(err);
  },
);
