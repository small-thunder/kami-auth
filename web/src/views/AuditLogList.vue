<template>
  <div class="page">
    <div class="toolbar">
      <el-input v-model="filters.action" placeholder="动作" clearable style="width:180px" @change="reload" />
      <div class="spacer" />
      <el-button @click="reload">刷新</el-button>
    </div>
    <el-table :data="rows" v-loading="loading" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="adminUsername" label="管理员" width="140" />
      <el-table-column prop="action" label="动作" width="200" />
      <el-table-column prop="targetType" label="目标类型" width="120" />
      <el-table-column prop="targetId" label="目标 ID" width="100" />
      <el-table-column prop="ip" label="IP" width="140" />
      <el-table-column label="结果" width="80">
        <template #default="{ row }">
          <el-tag :type="row.result ? 'success' : 'danger'" size="small">
            {{ row.result ? 'ok' : 'fail' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="errorMessage" label="错误" show-overflow-tooltip />
      <el-table-column prop="params" label="参数" show-overflow-tooltip>
        <template #default="{ row }">
          <code class="m">{{ row.params }}</code>
        </template>
      </el-table-column>
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination
      class="mt-2"
      v-model:current-page="page.current"
      v-model:page-size="page.size"
      :total="page.total"
      :page-sizes="[20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="reload"
      @size-change="reload"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { adminApi } from '@/api/admin';
import type { AdminLog } from '@/types';
import { fmtDate } from '@/utils/format';

const filters = reactive({ action: '' });
const page = reactive({ current: 1, size: 50, total: 0 });
const rows = ref<AdminLog[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const r = await adminApi.logList({ current: page.current, size: page.size,
                                       action: filters.action || undefined });
    rows.value = r.records; page.total = r.total;
  } finally { loading.value = false; }
}

onMounted(reload);
</script>

<style scoped>
.m { font-family: Consolas, monospace; font-size: 12px; }
</style>
