<template>
  <div class="page">
    <div class="toolbar">
      <el-select v-model="filters.productId" placeholder="产品" clearable style="width:180px" @change="reload">
        <el-option v-for="p in products" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-select v-model="filters.action" placeholder="动作" clearable style="width:140px" @change="reload">
        <el-option label="activate"  value="activate" />
        <el-option label="heartbeat" value="heartbeat" />
        <el-option label="verify"    value="verify" />
        <el-option label="unbind"    value="unbind" />
      </el-select>
      <el-select v-model="filters.result" placeholder="结果" clearable style="width:120px" @change="reload">
        <el-option label="成功" :value="1" /><el-option label="失败" :value="0" />
      </el-select>
      <el-input v-model="filters.keyword" placeholder="IP / 指纹" clearable style="width:200px" @change="reload" />
      <div class="spacer" />
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" stripe size="default">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="productName" label="产品" width="140" show-overflow-tooltip />
      <el-table-column prop="action" label="动作" width="100" />
      <el-table-column label="结果" width="80">
        <template #default="{ row }">
          <el-tag :type="row.result ? 'success' : 'danger'" size="small">
            {{ row.result ? 'ok' : 'fail' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="code" label="错误码" width="100" />
      <el-table-column prop="message" label="信息" show-overflow-tooltip />
      <el-table-column prop="ip" label="IP" width="130" />
      <el-table-column prop="fingerprint" label="设备指纹" width="200" show-overflow-tooltip>
        <template #default="{ row }"><code class="m">{{ row.fingerprint }}</code></template>
      </el-table-column>
      <el-table-column prop="latencyMs" label="耗时(ms)" width="90" align="right" />
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="mt-2"
      v-model:current-page="page.current"
      v-model:page-size="page.size"
      :total="page.total"
      :page-sizes="[20, 50, 100, 200]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="reload"
      @size-change="reload"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { heartbeatLogApi } from '@/api/log';
import { productApi } from '@/api/product';
import type { HeartbeatLog, Product } from '@/types';
import { fmtDate } from '@/utils/format';

const filters = reactive({ productId: undefined as number | undefined,
                           action: '', result: undefined as number | undefined, keyword: '' });
const page = reactive({ current: 1, size: 50, total: 0 });
const rows = ref<HeartbeatLog[]>([]);
const products = ref<Product[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const r = await heartbeatLogApi.list({
      current: page.current, size: page.size,
      productId: filters.productId,
      action: filters.action || undefined,
      result: filters.result,
      keyword: filters.keyword || undefined,
    });
    rows.value = r.records; page.total = r.total;
  } finally { loading.value = false; }
}

onMounted(async () => {
  products.value = (await productApi.list({ current: 1, size: 100 })).records;
  reload();
});
</script>
<style scoped>
.m { font-family: Consolas, monospace; font-size: 12px; }
</style>
