<template>
  <div class="page">
    <el-row :gutter="12">
      <el-col v-for="m in metrics" :key="m.label" :xs="12" :sm="8" :md="6">
        <el-card class="metric" shadow="hover">
          <div class="row">
            <el-icon class="ic" :style="{ color: m.color }"><component :is="m.icon" /></el-icon>
            <div>
              <div class="num">{{ stats?.[m.key] ?? '-' }}</div>
              <div class="lbl">{{ m.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt-2" header="近 24 小时心跳趋势">
      <div ref="chartEl" style="width:100%;height:300px"></div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, watch, nextTick } from 'vue';
import * as echarts from 'echarts';
import { dashboardApi } from '@/api/dashboard';
import type { DashboardStats } from '@/types';

const stats = ref<DashboardStats | null>(null);
const chartEl = ref<HTMLDivElement | null>(null);
let chart: echarts.ECharts | null = null;

const metrics: { key: keyof DashboardStats; label: string; icon: string; color: string }[] = [
  { key: 'productCount',       label: '产品数',         icon: 'Box',        color: '#409eff' },
  { key: 'cardTotal',          label: '卡密总数',       icon: 'Postcard',   color: '#67c23a' },
  { key: 'cardActive',         label: '活跃卡密',       icon: 'CircleCheck',color: '#67c23a' },
  { key: 'deviceOnline',       label: '在线设备',       icon: 'Connection', color: '#e6a23c' },
  { key: 'deviceBound',        label: '绑定设备总数',   icon: 'Monitor',    color: '#67c23a' },
  { key: 'heartbeatLast24h',   label: '24h 心跳数',     icon: 'PieChart',   color: '#909399' },
  { key: 'activationLast24h',  label: '24h 激活数',     icon: 'TrendCharts',color: '#f56c6c' },
];

async function load() {
  stats.value = await dashboardApi.stats();
}

watch(() => stats.value?.heartbeatTrend, async (v) => {
  if (!v || !chartEl.value) return;
  await nextTick();
  if (!chart) chart = echarts.init(chartEl.value);
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['成功', '失败'], top: 0, right: 10 },
    grid: { left: 40, right: 16, top: 30, bottom: 30 },
    xAxis: { type: 'category', data: v.map((p) => p.hour) },
    yAxis: { type: 'value' },
    series: [
      { name: '成功', type: 'line', smooth: true, areaStyle: {}, color: '#67c23a',
        data: v.map((p) => p.ok) },
      { name: '失败', type: 'line', smooth: true, color: '#f56c6c',
        data: v.map((p) => p.fail) },
    ],
  });
});

onMounted(() => {
  load();
  window.addEventListener('resize', () => chart?.resize());
});
</script>

<style scoped>
.page { padding: 16px; }
.metric { margin-bottom: 12px; }
.row { display:flex; align-items:center; gap: 12px; }
.ic { font-size: 32px; }
.num { font-size: 22px; font-weight: 600; }
.lbl { color: var(--el-text-color-secondary); font-size: 12px; }
.mt-2 { margin-top: 8px; }
</style>
