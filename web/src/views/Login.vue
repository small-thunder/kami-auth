<template>
  <div class="login-bg">
    <el-card class="login-card">
      <h2 class="title">
        <el-icon><Lock /></el-icon>
        Kami-Auth 控制台
      </h2>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" autofocus prefix-icon="User" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password prefix-icon="Lock" @keyup.enter="submit" />
        </el-form-item>
        <el-button type="primary" class="w-full" :loading="loading" @click="submit">登录</el-button>
      </el-form>
      <p class="hint">默认 admin / admin123（强烈建议首次登录后修改）</p>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { ElMessage, FormInstance, FormRules } from 'element-plus';
import { adminApi } from '@/api/admin';
import { useAuthStore } from '@/stores/auth';

const form = reactive({ username: '', password: '' });
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
};
const formRef = ref<FormInstance>();
const loading = ref(false);
const router = useRouter();
const route = useRoute();
const auth = useAuthStore();

async function submit() {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;
  loading.value = true;
  try {
    const r = await adminApi.login(form);
    auth.setLogin(r.token, r.admin);
    ElMessage.success('登录成功');
    const redirect = (route.query.redirect as string) || '/dashboard';
    router.replace(redirect);
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-bg {
  height: 100vh; display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #1f6feb 0%, #001529 100%);
}
.login-card { width: 380px; padding: 16px 8px; }
.title { display: flex; align-items: center; gap: 8px; font-size: 18px; margin: 0 0 16px; }
.w-full { width: 100%; }
.hint { font-size: 12px; color: var(--el-text-color-secondary); text-align: center; margin: 12px 0 0; }
</style>
