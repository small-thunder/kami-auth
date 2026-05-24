import { createRouter, createWebHashHistory } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
const routes = [
    { path: '/login', name: 'login', component: () => import('@/views/Login.vue'), meta: { skipAuth: true } },
    {
        path: '/',
        component: () => import('@/layouts/AdminLayout.vue'),
        redirect: '/dashboard',
        children: [
            { path: 'dashboard', name: 'dashboard', component: () => import('@/views/Dashboard.vue'), meta: { title: '仪表盘', icon: 'Odometer' } },
            { path: 'product', name: 'product', component: () => import('@/views/ProductList.vue'), meta: { title: '产品管理', icon: 'Box' } },
            { path: 'card', name: 'card', component: () => import('@/views/CardList.vue'), meta: { title: '卡密管理', icon: 'Postcard' } },
            { path: 'device', name: 'device', component: () => import('@/views/DeviceList.vue'), meta: { title: '设备管理', icon: 'Monitor' } },
            { path: 'heartbeat', name: 'heartbeat', component: () => import('@/views/HeartbeatLogList.vue'), meta: { title: '心跳日志', icon: 'Connection' } },
            { path: 'audit', name: 'audit', component: () => import('@/views/AuditLogList.vue'), meta: { title: '审计日志', icon: 'Document' } },
            { path: 'admin', name: 'admin', component: () => import('@/views/AdminList.vue'), meta: { title: '管理员', icon: 'UserFilled', superOnly: true } },
            { path: 'profile', name: 'profile', component: () => import('@/views/Profile.vue'), meta: { title: '个人中心', icon: 'User', hideInMenu: true } },
        ],
    },
    { path: '/:pathMatch(.*)*', redirect: '/dashboard' },
];
const router = createRouter({
    history: createWebHashHistory(),
    routes,
});
router.beforeEach((to, _from, next) => {
    const auth = useAuthStore();
    if (to.meta.skipAuth) {
        next();
        return;
    }
    if (!auth.isLoggedIn) {
        next({ name: 'login', query: { redirect: to.fullPath } });
        return;
    }
    if (to.meta.superOnly && !auth.isSuper) {
        next({ name: 'dashboard' });
        return;
    }
    next();
});
export default router;
