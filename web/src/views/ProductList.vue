<template>
  <div class="page">
    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索名称 / Key" clearable style="width:240px" @change="reload" />
      <el-button type="primary" @click="openCreate">新建产品</el-button>
      <div class="spacer" />
      <el-button @click="reload">刷新</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" stripe size="default">
      <el-table-column prop="id" label="ID" width="60" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="productKey" label="ProductKey" width="220" show-overflow-tooltip />
      <el-table-column label="状态" width="80">
        <template #default="{ row }">
          <el-tag :type="row.status ? 'success' : 'info'">{{ row.status ? '启用' : '禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="maxDevicePerCard" label="每卡设备数" width="100" align="center" />
      <el-table-column prop="heartbeatInterval" label="心跳间隔(s)" width="100" align="center" />
      <el-table-column prop="offlineTimeout" label="离线阈值(s)" width="100" align="center" />
      <el-table-column prop="createdAt" label="创建时间" width="160">
        <template #default="{ row }">{{ fmtDate(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" type="warning" @click="showSecret(row)">查看密钥</el-button>
          <el-popconfirm title="重置 RSA + HMAC 密钥？已发的客户端将全部失效" @confirm="rotate(row)">
            <template #reference><el-button size="small" type="danger" link>轮转</el-button></template>
          </el-popconfirm>
          <el-popconfirm title="删除产品？卡密/设备等关联数据也将清除" @confirm="remove(row)">
            <template #reference><el-button size="small" type="danger" link>删除</el-button></template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="mt-2"
      v-model:current-page="page.current"
      v-model:page-size="page.size"
      :total="page.total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      @current-change="reload"
      @size-change="reload"
    />

    <!-- 创建/编辑 -->
    <el-dialog v-model="editDlg" :title="editing?.id ? '编辑产品' : '新建产品'" width="560px">
      <el-form :model="editForm" label-width="120px">
        <el-form-item label="名称"><el-input v-model="editForm.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="editForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="每卡最大设备数">
          <el-input-number v-model="editForm.maxDevicePerCard" :min="1" :max="50" />
        </el-form-item>
        <el-form-item label="心跳间隔(秒)">
          <el-input-number v-model="editForm.heartbeatInterval" :min="10" :max="3600" />
        </el-form-item>
        <el-form-item label="离线阈值(秒)">
          <el-input-number v-model="editForm.offlineTimeout" :min="30" :max="86400" />
        </el-form-item>
        <el-form-item label="自动解绑(秒)">
          <el-input-number v-model="editForm.autoUnbindTimeout" :min="0" :max="2592000" />
          <span class="text-secondary text-sm" style="margin-left:8px">0 = 不自动解绑</span>
        </el-form-item>
        <el-form-item label="下行 config JSON">
          <el-input v-model="editForm.configJson" type="textarea" :rows="3" placeholder='{"key": "value"}' />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDlg = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <!-- 密钥查看 -->
    <el-dialog v-model="secretDlg" title="产品密钥（请妥善保管）" width="680px">
      <el-alert type="warning" :closable="false" style="margin-bottom:12px">
        私钥保存在服务端；下面是给客户端 SDK 用的：<b>RSA 公钥</b> + <b>HMAC base64</b>。
      </el-alert>
      <el-descriptions :column="1" border>
        <el-descriptions-item label="ProductKey">
          <el-input :model-value="detail?.productKey" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="HMAC base64">
          <el-input :model-value="detail?.hmacSecretView" readonly />
        </el-descriptions-item>
        <el-descriptions-item label="RSA 公钥 PEM">
          <el-input :model-value="detail?.rsaPubKey" readonly type="textarea" :rows="8" />
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { productApi } from '@/api/product';
import type { Product } from '@/types';
import { fmtDate } from '@/utils/format';

const keyword = ref('');
const page = reactive({ current: 1, size: 10, total: 0 });
const rows = ref<Product[]>([]);
const loading = ref(false);

async function reload() {
  loading.value = true;
  try {
    const r = await productApi.list({ current: page.current, size: page.size, keyword: keyword.value || undefined });
    rows.value = r.records;
    page.total = r.total;
  } finally { loading.value = false; }
}

const editDlg = ref(false);
const editing = ref<Product | null>(null);
const editForm = reactive({
  name: '', description: '',
  maxDevicePerCard: 1, heartbeatInterval: 60,
  offlineTimeout: 180, autoUnbindTimeout: 0,
  configJson: '',
});
const saving = ref(false);

function openCreate() {
  editing.value = null;
  Object.assign(editForm, {
    name: '', description: '',
    maxDevicePerCard: 1, heartbeatInterval: 60,
    offlineTimeout: 180, autoUnbindTimeout: 0, configJson: '',
  });
  editDlg.value = true;
}
function openEdit(row: Product) {
  editing.value = row;
  Object.assign(editForm, {
    name: row.name, description: row.description || '',
    maxDevicePerCard: row.maxDevicePerCard,
    heartbeatInterval: row.heartbeatInterval,
    offlineTimeout: row.offlineTimeout,
    autoUnbindTimeout: row.autoUnbindTimeout,
    configJson: row.configJson || '',
  });
  editDlg.value = true;
}
async function save() {
  saving.value = true;
  try {
    if (editing.value) await productApi.update(editing.value.id, editForm);
    else                await productApi.create(editForm);
    ElMessage.success('已保存');
    editDlg.value = false;
    reload();
  } finally { saving.value = false; }
}

const secretDlg = ref(false);
const detail = ref<Product | null>(null);
async function showSecret(row: Product) {
  detail.value = await productApi.detail(row.id);
  secretDlg.value = true;
}

async function rotate(row: Product) {
  await productApi.rotateKeys(row.id);
  ElMessage.success('已轮转密钥');
  reload();
}
async function remove(row: Product) {
  await productApi.remove(row.id);
  ElMessage.success('已删除');
  reload();
}

onMounted(reload);
</script>
