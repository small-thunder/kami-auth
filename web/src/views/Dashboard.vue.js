import { onMounted, ref, watch, nextTick } from 'vue';
import * as echarts from 'echarts';
import { dashboardApi } from '@/api/dashboard';
const stats = ref(null);
const chartEl = ref(null);
let chart = null;
const metrics = [
    { key: 'productCount', label: '产品数', icon: 'Box', color: '#409eff' },
    { key: 'cardTotal', label: '卡密总数', icon: 'Postcard', color: '#67c23a' },
    { key: 'cardActive', label: '活跃卡密', icon: 'CircleCheck', color: '#67c23a' },
    { key: 'deviceOnline', label: '在线设备', icon: 'Connection', color: '#e6a23c' },
    { key: 'deviceBound', label: '绑定设备总数', icon: 'Monitor', color: '#67c23a' },
    { key: 'heartbeatLast24h', label: '24h 心跳数', icon: 'PieChart', color: '#909399' },
    { key: 'activationLast24h', label: '24h 激活数', icon: 'TrendCharts', color: '#f56c6c' },
];
async function load() {
    stats.value = await dashboardApi.stats();
}
watch(() => stats.value?.heartbeatTrend, async (v) => {
    if (!v || !chartEl.value)
        return;
    await nextTick();
    if (!chart)
        chart = echarts.init(chartEl.value);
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
debugger; /* PartiallyEnd: #3632/scriptSetup.vue */
const __VLS_ctx = {};
let __VLS_components;
let __VLS_directives;
// CSS variable injection 
// CSS variable injection end 
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "page" },
});
const __VLS_0 = {}.ElRow;
/** @type {[typeof __VLS_components.ElRow, typeof __VLS_components.elRow, typeof __VLS_components.ElRow, typeof __VLS_components.elRow, ]} */ ;
// @ts-ignore
const __VLS_1 = __VLS_asFunctionalComponent(__VLS_0, new __VLS_0({
    gutter: (12),
}));
const __VLS_2 = __VLS_1({
    gutter: (12),
}, ...__VLS_functionalComponentArgsRest(__VLS_1));
__VLS_3.slots.default;
for (const [m] of __VLS_getVForSourceType((__VLS_ctx.metrics))) {
    const __VLS_4 = {}.ElCol;
    /** @type {[typeof __VLS_components.ElCol, typeof __VLS_components.elCol, typeof __VLS_components.ElCol, typeof __VLS_components.elCol, ]} */ ;
    // @ts-ignore
    const __VLS_5 = __VLS_asFunctionalComponent(__VLS_4, new __VLS_4({
        key: (m.label),
        xs: (12),
        sm: (8),
        md: (6),
    }));
    const __VLS_6 = __VLS_5({
        key: (m.label),
        xs: (12),
        sm: (8),
        md: (6),
    }, ...__VLS_functionalComponentArgsRest(__VLS_5));
    __VLS_7.slots.default;
    const __VLS_8 = {}.ElCard;
    /** @type {[typeof __VLS_components.ElCard, typeof __VLS_components.elCard, typeof __VLS_components.ElCard, typeof __VLS_components.elCard, ]} */ ;
    // @ts-ignore
    const __VLS_9 = __VLS_asFunctionalComponent(__VLS_8, new __VLS_8({
        ...{ class: "metric" },
        shadow: "hover",
    }));
    const __VLS_10 = __VLS_9({
        ...{ class: "metric" },
        shadow: "hover",
    }, ...__VLS_functionalComponentArgsRest(__VLS_9));
    __VLS_11.slots.default;
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "row" },
    });
    const __VLS_12 = {}.ElIcon;
    /** @type {[typeof __VLS_components.ElIcon, typeof __VLS_components.elIcon, typeof __VLS_components.ElIcon, typeof __VLS_components.elIcon, ]} */ ;
    // @ts-ignore
    const __VLS_13 = __VLS_asFunctionalComponent(__VLS_12, new __VLS_12({
        ...{ class: "ic" },
        ...{ style: ({ color: m.color }) },
    }));
    const __VLS_14 = __VLS_13({
        ...{ class: "ic" },
        ...{ style: ({ color: m.color }) },
    }, ...__VLS_functionalComponentArgsRest(__VLS_13));
    __VLS_15.slots.default;
    const __VLS_16 = ((m.icon));
    // @ts-ignore
    const __VLS_17 = __VLS_asFunctionalComponent(__VLS_16, new __VLS_16({}));
    const __VLS_18 = __VLS_17({}, ...__VLS_functionalComponentArgsRest(__VLS_17));
    var __VLS_15;
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({});
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "num" },
    });
    (__VLS_ctx.stats?.[m.key] ?? '-');
    __VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
        ...{ class: "lbl" },
    });
    (m.label);
    var __VLS_11;
    var __VLS_7;
}
var __VLS_3;
const __VLS_20 = {}.ElCard;
/** @type {[typeof __VLS_components.ElCard, typeof __VLS_components.elCard, typeof __VLS_components.ElCard, typeof __VLS_components.elCard, ]} */ ;
// @ts-ignore
const __VLS_21 = __VLS_asFunctionalComponent(__VLS_20, new __VLS_20({
    ...{ class: "mt-2" },
    header: "近 24 小时心跳趋势",
}));
const __VLS_22 = __VLS_21({
    ...{ class: "mt-2" },
    header: "近 24 小时心跳趋势",
}, ...__VLS_functionalComponentArgsRest(__VLS_21));
__VLS_23.slots.default;
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ref: "chartEl",
    ...{ style: {} },
});
/** @type {typeof __VLS_ctx.chartEl} */ ;
var __VLS_23;
/** @type {__VLS_StyleScopedClasses['page']} */ ;
/** @type {__VLS_StyleScopedClasses['metric']} */ ;
/** @type {__VLS_StyleScopedClasses['row']} */ ;
/** @type {__VLS_StyleScopedClasses['ic']} */ ;
/** @type {__VLS_StyleScopedClasses['num']} */ ;
/** @type {__VLS_StyleScopedClasses['lbl']} */ ;
/** @type {__VLS_StyleScopedClasses['mt-2']} */ ;
var __VLS_dollars;
const __VLS_self = (await import('vue')).defineComponent({
    setup() {
        return {
            stats: stats,
            chartEl: chartEl,
            metrics: metrics,
        };
    },
});
export default (await import('vue')).defineComponent({
    setup() {
        return {};
    },
});
; /* PartiallyEnd: #4569/main.vue */
