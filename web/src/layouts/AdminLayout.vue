<template>
  <el-container class="layout">
    <el-aside :width="collapsed ? '64px' : '210px'" class="aside">
      <div class="logo">
        <el-icon><Lock /></el-icon>
        <span v-show="!collapsed">Kami-Auth</span>
      </div>
      <el-menu
        :default-active="$route.name as string"
        :collapse="collapsed"
        router
        background-color="#001529"
        text-color="#fff"
        active-text-color="#409eff"
      >
        <el-menu-item
          v-for="r in menuRoutes"
          :key="r.name as string"
          :index="r.name as string"
          :route="{ name: r.name }"
        >
          <el-icon><component :is="r.meta?.icon as any" /></el-icon>
          <template #title>{{ r.meta?.title }}</template>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <el-icon class="toggle" @click="collapsed = !collapsed">
          <Fold v-if="!collapsed" /><Expand v-else />
        </el-icon>
        <span class="title">{{ $route.meta?.title || '' }}</span>
        <div class="spacer" />
        <el-dropdown @command="onCmd">
          <span class="user">
            <el-icon><Avatar /></el-icon>
            {{ auth.info?.realName || auth.info?.username }}
            <el-tag v-if="auth.isSuper" size="small" type="danger" effect="dark">super</el-tag>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="main">
        <router-view v-slot="{ Component }">
          <component :is="Component" />
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRouter } from 'vue-router';
import { useAuthStore } from '@/stores/auth';
import { adminApi } from '@/api/admin';
import { ElMessage } from 'element-plus';

const auth = useAuthStore();
const router = useRouter();
const collapsed = ref(false);

const menuRoutes = computed(() => {
  const root = router.options.routes.find((r) => r.path === '/');
  return (root?.children || []).filter((c) => !c.meta?.hideInMenu
      && (!c.meta?.superOnly || auth.isSuper));
});

async function onCmd(cmd: string) {
  if (cmd === 'profile') { router.push({ name: 'profile' }); return; }
  if (cmd === 'logout') {
    try { await adminApi.logout(); } catch { /* 即便失败也清本地 */ }
    auth.logout();
    ElMessage.success('已退出登录');
    router.replace('/login');
  }
}
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #001529; transition: width .2s; overflow: hidden; }
.logo {
  height: 56px; display: flex; align-items: center; justify-content: center;
  gap: 8px; color: #fff; font-weight: 600; font-size: 16px;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}
.header {
  background: #fff; border-bottom: 1px solid var(--el-border-color-light);
  display: flex; align-items: center; gap: 12px;
}
.toggle { font-size: 20px; cursor: pointer; }
.title { font-weight: 600; font-size: 15px; }
.user { display: inline-flex; align-items: center; gap: 6px; cursor: pointer; }
.main { background: #f5f7fa; padding: 0; }
.spacer { flex: 1; }
:deep(.el-menu) { border-right: none; }
</style>
