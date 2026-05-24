<template>
  <div class="page">
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="用户名 / 真实姓名" clearable style="width:240px" @change="reload" />
      <el-button type="primary" @click="openCreate">新建管理员</el-button>
      <div class="spacer" />
      <el-button @click="reload">刷新</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="64" />
      <el-table-column prop="username" label="用户名" width="160" />
      <el-table-column prop="realName" label="真实姓名" width="140" />
      <el-table-column label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="row.role === 'super' ? 'danger' : (row.role === 'admin' ? 'warning' : 'info')">
            {{ row.role }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1"
                     :disabled="row.id === auth.info?.id"
                     @change="(v: any) => toggle(row, v ? 1 : 0)" />
        </template>
      </el-table-column>
      <el-table-column label="最近登录" width="160">
        <template #default="{ row }">{{ fmtDate(row.lastLoginAt) }}</template>
      </el-table-column>
      <el-table-column prop="lastLoginIp" label="登录 IP" width="140" />
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button size="small" link @click="openReset(row)">重置密码</el-button>
          <el-popconfirm v-if="row.id !== auth.info?.id" title="删除管理员？此操作不可恢复" @confirm="remove(row)">
            <template #reference><el-button size="small" link type="danger">删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination
      class="mt-2"
      v-model:current-page="page.current"
      v-model:page-size="page.size"
      :total="page.total"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="reload"
      @size-change="reload"
    />

    <el-dialog v-model="dlg" title="新建管理员" width="420px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="密码"><el-input v-model="form.password" type="password" show-password /></el-form-item>
        <el-form-item label="真实姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.role">
            <el-option label="admin（管理员）" value="admin" />
            <el-option label="operator（只读运维）" value="operator" />
            <el-option label="super（超管）" value="super" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dlg = false">取消</el-button>
        <el-button type="primary" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetDlg" title="重置密码" width="380px">
      <el-form label-width="80px">
        <el-form-item label="新密码">
          <el-input v-model="newPwd" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetDlg = false">取消</el-button>
        <el-button type="primary" @click="confirmReset">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { adminApi } from '@/api/admin';
import { useAuthStore } from '@/stores/auth';
import type { AdminInfo } from '@/types';
import { fmtDate } from '@/utils/format';

const auth = useAuthStore();
const keyword = ref('');
const page = reactive({ current: 1, size: 20, total: 0 });
const rows = ref<AdminInfo[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const r = await adminApi.list({ current: page.current, size: page.size, keyword: keyword.value || undefined });
    rows.value = r.records; page.total = r.total;
  } finally { loading.value = false; }
}

const dlg = ref(false);
const form = reactive({ username: '', password: '', realName: '', role: 'admin' });
function openCreate() {
  Object.assign(form, { username: '', password: '', realName: '', role: 'admin' });
  dlg.value = true;
}
async function save() {
  await adminApi.create(form);
  ElMessage.success('已创建');
  dlg.value = false;
  reload();
}

const resetDlg = ref(false);
const resetTarget = ref<AdminInfo | null>(null);
const newPwd = ref('');
function openReset(row: AdminInfo) {
  resetTarget.value = row;
  newPwd.value = '';
  resetDlg.value = true;
}
async function confirmReset() {
  if (!resetTarget.value || !newPwd.value) return;
  await adminApi.resetPassword(resetTarget.value.id, newPwd.value);
  ElMessage.success('已重置');
  resetDlg.value = false;
}

async function toggle(row: AdminInfo, status: number) {
  await adminApi.toggleStatus(row.id, status);
  ElMessage.success('已更新');
  reload();
}
async function remove(row: AdminInfo) {
  await adminApi.remove(row.id);
  ElMessage.success('已删除');
  reload();
}

onMounted(reload);
</script>
