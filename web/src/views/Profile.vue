<template>
  <div class="page">
    <el-card header="个人资料">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="用户名">{{ auth.info?.username }}</el-descriptions-item>
        <el-descriptions-item label="真实姓名">{{ auth.info?.realName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="角色">
          <el-tag :type="auth.isSuper ? 'danger' : 'warning'">{{ auth.info?.role }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="最近登录">{{ fmtDate(auth.info?.lastLoginAt) }}</el-descriptions-item>
        <el-descriptions-item label="登录 IP">{{ auth.info?.lastLoginIp || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card header="修改密码" class="mt-2">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" style="max-width:520px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="form.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="form.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirm">
          <el-input v-model="form.confirm" type="password" show-password />
        </el-form-item>
        <el-button type="primary" @click="change">提交</el-button>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue';
import { ElMessage, FormInstance, FormRules } from 'element-plus';
import { useAuthStore } from '@/stores/auth';
import { adminApi } from '@/api/admin';
import { fmtDate } from '@/utils/format';

const auth = useAuthStore();
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' });
const rules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, min: 6, message: '至少 6 位', trigger: 'blur' }],
  confirm: [{
    required: true, trigger: 'blur',
    validator: (_r, v, cb) => v === form.newPassword ? cb() : cb(new Error('两次密码不一致')),
  }],
};
const formRef = ref<FormInstance>();

async function change() {
  const ok = await formRef.value?.validate().catch(() => false);
  if (!ok) return;
  await adminApi.changePassword(form.oldPassword, form.newPassword);
  ElMessage.success('密码已修改');
  form.oldPassword = ''; form.newPassword = ''; form.confirm = '';
}
</script>

<style scoped>
.mt-2 { margin-top: 12px; }
</style>
