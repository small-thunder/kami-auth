import { defineStore } from 'pinia';
const TOKEN_KEY = 'kami_admin_token';
const INFO_KEY = 'kami_admin_info';
export const useAuthStore = defineStore('auth', {
    state: () => ({
        token: localStorage.getItem(TOKEN_KEY) || '',
        info: (() => {
            try {
                return JSON.parse(localStorage.getItem(INFO_KEY) || 'null');
            }
            catch {
                return null;
            }
        })(),
    }),
    getters: {
        isLoggedIn: (s) => !!s.token,
        isSuper: (s) => s.info?.role === 'super',
        isAdmin: (s) => s.info?.role === 'super' || s.info?.role === 'admin',
    },
    actions: {
        setLogin(token, info) {
            this.token = token;
            this.info = info;
            localStorage.setItem(TOKEN_KEY, token);
            localStorage.setItem(INFO_KEY, JSON.stringify(info));
        },
        setInfo(info) {
            this.info = info;
            localStorage.setItem(INFO_KEY, JSON.stringify(info));
        },
        logout() {
            this.token = '';
            this.info = null;
            localStorage.removeItem(TOKEN_KEY);
            localStorage.removeItem(INFO_KEY);
        },
    },
});
