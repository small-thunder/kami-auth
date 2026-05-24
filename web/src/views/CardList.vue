<template>
  <div class="page">
    <div class="toolbar">
      <el-select v-model="filters.productId" placeholder="产品" clearable style="width:200px" @change="reload">
        <el-option v-for="p in products" :key="p.id" :label="p.name" :value="p.id" />
      </el-select>
      <el-select v-model="filters.status" placeholder="状态" clearable style="width:120px" @change="reload">
        <el-option v-for="(v, k) in CARD_STATUS_LABEL" :key="k" :label="v" :value="Number(k)" />
      </el-select>
      <el-select v-model="filters.cardType" placeholder="类型" clearable style="width:100px" @change="reload">
        <el-option v-for="(v, k) in CARD_TYPE_LABEL" :key="k" :label="v" :value="Number(k)" />
      </el-select>
      <el-input v-model="filters.batchId" placeholder="批次 ID" clearable style="width:180px" @change="reload" />
      <el-input v-model="filters.keyword" placeholder="卡号 / 备注" clearable style="width:200px" @change="reload" />
      <el-button type="primary" @click="genDlg = true">批量生成</el-button>
      <div class="spacer" />
      <el-button :disabled="!selected.length" @click="batch('toggle', 2)">禁用所选</el-button>
      <el-button :disabled="!selected.length" @click="batch('toggle', 1)">启用所选</el-button>
      <el-popconfirm title="确认删除所选卡密？不可恢复" @confirm="batch('remove')">
        <template #reference>
          <el-button :disabled="!selected.length" type="danger">删除所选</el-button>
        </template>
      </el-popconfirm>
    </div>

    <el-table :data="rows" v-loading="loading" stripe size="default"
              @selection-change="(v: any[]) => selected = v.map(r => r.id)">
      <el-table-column type="selection" width="44" />
      <el-table-column prop="id" label="ID" width="64" />
      <el-table-column prop="productName" label="产品" width="160" show-overflow-tooltip />
      <el-table-column prop="cardNo" label="卡号" width="260">
        <template #default="{ row }">
          <code class="cardno">{{ row.cardNo || `*** (id ${row.id})` }}</code>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="80">
        <template #default="{ row }">{{ CARD_TYPE_LABEL[row.cardType] }}</template>
      </el-table-column>
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="CARD_STATUS_TAG[row.status]">{{ CARD_STATUS_LABEL[row.status] }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="额度/剩余" width="120" align="center">
        <template #default="{ row }">
          <span v-if="row.cardType === 0">{{ fmtDuration(row.duration) }}</span>
          <span v-else-if="row.cardType === 1">{{ row.usedCount }}/{{ row.totalCount }}</span>
          <span v-else>不限</span>
        </template>
      </el-table-column>
      <el-table-column label="到期" width="160">
        <template #default="{ row }">{{ fmtDate(row.expireAt) }}</template>
      </el-table-column>
      <el-table-column label="激活时间" width="160">
        <template #default="{ row }">{{ fmtDate(row.activatedAt) }}</template>
      </el-table-column>
      <el-table-column prop="batchId" label="批次" width="100" show-overflow-tooltip />
      <el-table-column prop="remark" label="备注" show-overflow-tooltip />
      <el-table-column label="创建时间" width="160">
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

    <!-- 批量生成 -->
    <el-dialog v-model="genDlg" title="批量生成卡密" width="520px">
      <el-form :model="genForm" label-width="100px">
        <el-form-item label="产品" required>
          <el-select v-model="genForm.productId" placeholder="选择产品" style="width:100%">
            <el-option v-for="p in products" :key="p.id" :label="p.name" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="数量">
          <el-input-number v-model="genForm.count" :min="1" :max="10000" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="genForm.cardType">
            <el-radio :value="0">时长</el-radio>
            <el-radio :value="1">次数</el-radio>
            <el-radio :value="2">不限</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="genForm.cardType === 0" label="时长(秒)">
          <el-input-number v-model="genForm.duration" :min="60" :step="3600" />
          <span class="text-secondary text-sm" style="margin-left:8px">
            {{ fmtDuration(genForm.duration) }}
          </span>
        </el-form-item>
        <el-form-item v-if="genForm.cardType === 1" label="总次数">
          <el-input-number v-model="genForm.totalCount" :min="1" />
        </el-form-item>
        <el-form-item label="前缀">
          <el-input v-model="genForm.prefix" placeholder="可空，eg VIP" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="genForm.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="genDlg = false">取消</el-button>
        <el-button type="primary" :loading="generating" @click="generate">生成并导出 CSV</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { cardApi } from '@/api/card';
import { productApi } from '@/api/product';
import type { Card, Product } from '@/types';
import {
  fmtDate, fmtDuration, downloadBlob,
  CARD_STATUS_LABEL, CARD_STATUS_TAG, CARD_TYPE_LABEL,
} from '@/utils/format';

const filters = reactive({ productId: undefined as number | undefined,
                           status: undefined as number | undefined,
                           cardType: undefined as number | undefined,
                           batchId: '', keyword: '' });
const page = reactive({ current: 1, size: 20, total: 0 });
const rows = ref<Card[]>([]);
const products = ref<Product[]>([]);
const loading = ref(false);
const selected = ref<number[]>([]);

async function reload() {
  loading.value = true;
  try {
    const r = await cardApi.list({ current: page.current, size: page.size,
      productId: filters.productId, status: filters.status, cardType: filters.cardType,
      batchId: filters.batchId || undefined, keyword: filters.keyword || undefined });
    rows.value = r.records; page.total = r.total;
  } finally { loading.value = false; }
}

async function batch(op: 'toggle' | 'remove', status?: number) {
  if (!selected.value.length) return;
  if (op === 'toggle' && status != null) {
    await cardApi.toggle(selected.value, status);
    ElMessage.success('已更新状态');
  } else if (op === 'remove') {
    await cardApi.remove(selected.value);
    ElMessage.success('已删除');
  }
  reload();
}

const genDlg = ref(false);
const generating = ref(false);
const genForm = reactive({
  productId: undefined as number | undefined,
  count: 10, cardType: 0 as 0 | 1 | 2,
  duration: 30 * 86400, totalCount: 100,
  prefix: '', remark: '',
});
async function generate() {
  if (!genForm.productId) { ElMessage.warning('请选择产品'); return; }
  generating.value = true;
  try {
    const r = await cardApi.batchCreate({ ...genForm, productId: genForm.productId! });
    ElMessage.success(`生成成功，批次 ${r.batchId}`);
    const blob = await cardApi.exportCsv(r.batchId) as unknown as Blob;
    downloadBlob(blob, `cards-${r.batchId}.csv`);
    genDlg.value = false;
    reload();
  } finally { generating.value = false; }
}

onMounted(async () => {
  // load all products (small set)
  const p = await productApi.list({ current: 1, size: 100 });
  products.value = p.records;
  reload();
});
</script>

<style scoped>
.cardno { font-family: 'JetBrains Mono', Consolas, monospace; font-size: 12px; }
</style>
