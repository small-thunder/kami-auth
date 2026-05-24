<template>
  <div class="page">
    <div class="toolbar">
      <el-select v-model="filters.productId" placeholder="产品" clearable style="width:200px" @change="reload">
        <el-option v-for="p in products" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-select v-model="filters.status" placeholder="设备状态" clearable style="width:140px" @change="reload">
        <el-option v-for="(v, k) in DEV_STATUS_LABEL" :key="k" :label="v" :value="Number(k)" />
      </el-select>
      <el-select v-model="filters.onlineStatus" placeholder="在线" clearable style="width:120px" @change="reload">
        <el-option label="在线" :value="1" /><el-option label="离线" :value="0" />
      </el-select>
      <el-input v-model="filters.keyword" placeholder="指纹 / 名称 / IP" clearable style="width:240px" @change="reload" />
      <div class="spacer" />
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" stripe size="default">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="productName" label="产品" width="140" show-overflow-tooltip />
      <el-table-column prop="cardMasked" label="卡密(掩码)" width="200">
        <template #default="{ row }"><code class="m">{{ row.cardMasked || '-' }}</code></template>
      </el-table-column>
      <el-table-column prop="deviceFingerprint" label="设备指纹" width="200" show-overflow-tooltip>
        <template #default="{ row }"><code class="m">{{ row.deviceFingerprint }}</code></template>
      </el-table-column>
      <el-table-column prop="deviceName" label="设备名" width="160" show-overflow-tooltip />
      <el-table-column label="在线" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="row.onlineStatus ? 'success' : 'info'" effect="plain" size="small">
            {{ row.onlineStatus ? '在线' : '离线' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="80" align="center">
        <template #default="{ row }">
          <el-tag :type="DEV_STATUS_TAG[row.status]" size="small">{{ DEV_STATUS_LABEL[row.status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastIp" label="最近 IP" width="130" />
      <el-table-column label="最近心跳" width="160">
        <template #default="{ row }">{{ fmtDate(row.lastHeartbeatAt) }}</template>
      </el-table-column>
      <el-table-column label="绑定时间" width="160">
        <template #default="{ row }">{{ fmtDate(row.bindAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-popconfirm v-if="row.status === 0" title="强制解绑设备？" @confirm="action('unbind', row)">
            <template #reference><el-button size="small" link type="warning">解绑</el-button></template>
          </el-popconfirm>
          <el-popconfirm v-if="row.status !== 2" title="封禁设备？同一指纹将无法激活" @confirm="action('ban', row)">
            <template #reference><el-button size="small" link type="danger">封禁</el-button></template>
          </el-popconfirm>
          <el-button v-if="row.status === 2" size="small" link type="success" @click="action('unban', row)">解封</el-button>
        </template>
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
import { ElMessage } from 'element-plus';
import { deviceApi } from '@/api/device';
import { productApi } from '@/api/product';
import type { Device, Product } from '@/types';
import { fmtDate, DEV_STATUS_LABEL, DEV_STATUS_TAG } from '@/utils/format';

const filters = reactive({ productId: undefined as number | undefined,
                           status: undefined as number | undefined,
                           onlineStatus: undefined as number | undefined, keyword: '' });
const page = reactive({ current: 1, size: 20, total: 0 });
const rows = ref<Device[]>([]);
const products = ref<Product[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const r = await deviceApi.list({ current: page.current, size: page.size,
      productId: filters.productId, status: filters.status,
      onlineStatus: filters.onlineStatus, keyword: filters.keyword || undefined });
    rows.value = r.records; page.total = r.total;
  } finally { loading.value = false; }
}

async function action(op: 'unbind' | 'ban' | 'unban', row: Device) {
  if (op === 'unbind') await deviceApi.unbind(row.id, 'admin');
  else if (op === 'ban') await deviceApi.ban(row.id, 'admin');
  else                   await deviceApi.unban(row.id);
  ElMessage.success('操作成功');
  reload();
}

onMounted(async () => {
  products.value = (await productApi.list({ current: 1, size: 100 })).records;
  reload();
});
</script>

<style scoped>
.m { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; }
</style>
