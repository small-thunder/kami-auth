import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { cardApi } from '@/api/card';
import { productApi } from '@/api/product';
import { fmtDate, fmtDuration, downloadBlob, CARD_STATUS_LABEL, CARD_STATUS_TAG, CARD_TYPE_LABEL, } from '@/utils/format';
const filters = reactive({ productId: undefined,
    status: undefined,
    cardType: undefined,
    batchId: '', keyword: '' });
const page = reactive({ current: 1, size: 20, total: 0 });
const rows = ref([]);
const products = ref([]);
const loading = ref(false);
const selected = ref([]);
async function reload() {
    loading.value = true;
    try {
        const r = await cardApi.list({ current: page.current, size: page.size,
            productId: filters.productId, status: filters.status, cardType: filters.cardType,
            batchId: filters.batchId || undefined, keyword: filters.keyword || undefined });
        rows.value = r.records;
        page.total = r.total;
    }
    finally {
        loading.value = false;
    }
}
async function batch(op, status) {
    if (!selected.value.length)
        return;
    if (op === 'toggle' && status != null) {
        await cardApi.toggle(selected.value, status);
        ElMessage.success('已更新状态');
    }
    else if (op === 'remove') {
        await cardApi.remove(selected.value);
        ElMessage.success('已删除');
    }
    reload();
}
const genDlg = ref(false);
const generating = ref(false);
const genForm = reactive({
    productId: undefined,
    count: 10, cardType: 0,
    duration: 30 * 86400, totalCount: 100,
    prefix: '', remark: '',
});
async function generate() {
    if (!genForm.productId) {
        ElMessage.warning('请选择产品');
        return;
    }
    generating.value = true;
    try {
        const r = await cardApi.batchCreate({ ...genForm, productId: genForm.productId });
        ElMessage.success(`生成成功，批次 ${r.batchId}`);
        const blob = await cardApi.exportCsv(r.batchId);
        downloadBlob(blob, `cards-${r.batchId}.csv`);
        genDlg.value = false;
        reload();
    }
    finally {
        generating.value = false;
    }
}
onMounted(async () => {
    // load all products (small set)
    const p = await productApi.list({ current: 1, size: 100 });
    products.value = p.records;
    reload();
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
__VLS_asFunctionalElement(__VLS_intrinsicElements.div, __VLS_intrinsicElements.div)({
    ...{ class: "toolbar" },
});
const __VLS_0 = {}.ElSelect;
/** @type {[typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, ]} */ ;
// @ts-ignore
const __VLS_1 = __VLS_asFunctionalComponent(__VLS_0, new __VLS_0({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.productId),
    placeholder: "产品",
    clearable: true,
    ...{ style: {} },
}));
const __VLS_2 = __VLS_1({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.productId),
    placeholder: "产品",
    clearable: true,
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_1));
let __VLS_4;
let __VLS_5;
let __VLS_6;
const __VLS_7 = {
    onChange: (__VLS_ctx.reload)
};
__VLS_3.slots.default;
for (const [p] of __VLS_getVForSourceType((__VLS_ctx.products))) {
    const __VLS_8 = {}.ElOption;
    /** @type {[typeof __VLS_components.ElOption, typeof __VLS_components.elOption, ]} */ ;
    // @ts-ignore
    const __VLS_9 = __VLS_asFunctionalComponent(__VLS_8, new __VLS_8({
        key: (p.id),
        label: (p.name),
        value: (p.id),
    }));
    const __VLS_10 = __VLS_9({
        key: (p.id),
        label: (p.name),
        value: (p.id),
    }, ...__VLS_functionalComponentArgsRest(__VLS_9));
}
var __VLS_3;
const __VLS_12 = {}.ElSelect;
/** @type {[typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, ]} */ ;
// @ts-ignore
const __VLS_13 = __VLS_asFunctionalComponent(__VLS_12, new __VLS_12({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.status),
    placeholder: "状态",
    clearable: true,
    ...{ style: {} },
}));
const __VLS_14 = __VLS_13({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.status),
    placeholder: "状态",
    clearable: true,
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_13));
let __VLS_16;
let __VLS_17;
let __VLS_18;
const __VLS_19 = {
    onChange: (__VLS_ctx.reload)
};
__VLS_15.slots.default;
for (const [v, k] of __VLS_getVForSourceType((__VLS_ctx.CARD_STATUS_LABEL))) {
    const __VLS_20 = {}.ElOption;
    /** @type {[typeof __VLS_components.ElOption, typeof __VLS_components.elOption, ]} */ ;
    // @ts-ignore
    const __VLS_21 = __VLS_asFunctionalComponent(__VLS_20, new __VLS_20({
        key: (k),
        label: (v),
        value: (Number(k)),
    }));
    const __VLS_22 = __VLS_21({
        key: (k),
        label: (v),
        value: (Number(k)),
    }, ...__VLS_functionalComponentArgsRest(__VLS_21));
}
var __VLS_15;
const __VLS_24 = {}.ElSelect;
/** @type {[typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, ]} */ ;
// @ts-ignore
const __VLS_25 = __VLS_asFunctionalComponent(__VLS_24, new __VLS_24({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.cardType),
    placeholder: "类型",
    clearable: true,
    ...{ style: {} },
}));
const __VLS_26 = __VLS_25({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.cardType),
    placeholder: "类型",
    clearable: true,
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_25));
let __VLS_28;
let __VLS_29;
let __VLS_30;
const __VLS_31 = {
    onChange: (__VLS_ctx.reload)
};
__VLS_27.slots.default;
for (const [v, k] of __VLS_getVForSourceType((__VLS_ctx.CARD_TYPE_LABEL))) {
    const __VLS_32 = {}.ElOption;
    /** @type {[typeof __VLS_components.ElOption, typeof __VLS_components.elOption, ]} */ ;
    // @ts-ignore
    const __VLS_33 = __VLS_asFunctionalComponent(__VLS_32, new __VLS_32({
        key: (k),
        label: (v),
        value: (Number(k)),
    }));
    const __VLS_34 = __VLS_33({
        key: (k),
        label: (v),
        value: (Number(k)),
    }, ...__VLS_functionalComponentArgsRest(__VLS_33));
}
var __VLS_27;
const __VLS_36 = {}.ElInput;
/** @type {[typeof __VLS_components.ElInput, typeof __VLS_components.elInput, ]} */ ;
// @ts-ignore
const __VLS_37 = __VLS_asFunctionalComponent(__VLS_36, new __VLS_36({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.batchId),
    placeholder: "批次 ID",
    clearable: true,
    ...{ style: {} },
}));
const __VLS_38 = __VLS_37({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.batchId),
    placeholder: "批次 ID",
    clearable: true,
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_37));
let __VLS_40;
let __VLS_41;
let __VLS_42;
const __VLS_43 = {
    onChange: (__VLS_ctx.reload)
};
var __VLS_39;
const __VLS_44 = {}.ElInput;
/** @type {[typeof __VLS_components.ElInput, typeof __VLS_components.elInput, ]} */ ;
// @ts-ignore
const __VLS_45 = __VLS_asFunctionalComponent(__VLS_44, new __VLS_44({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.keyword),
    placeholder: "卡号 / 备注",
    clearable: true,
    ...{ style: {} },
}));
const __VLS_46 = __VLS_45({
    ...{ 'onChange': {} },
    modelValue: (__VLS_ctx.filters.keyword),
    placeholder: "卡号 / 备注",
    clearable: true,
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_45));
let __VLS_48;
let __VLS_49;
let __VLS_50;
const __VLS_51 = {
    onChange: (__VLS_ctx.reload)
};
var __VLS_47;
const __VLS_52 = {}.ElButton;
/** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
// @ts-ignore
const __VLS_53 = __VLS_asFunctionalComponent(__VLS_52, new __VLS_52({
    ...{ 'onClick': {} },
    type: "primary",
}));
const __VLS_54 = __VLS_53({
    ...{ 'onClick': {} },
    type: "primary",
}, ...__VLS_functionalComponentArgsRest(__VLS_53));
let __VLS_56;
let __VLS_57;
let __VLS_58;
const __VLS_59 = {
    onClick: (...[$event]) => {
        __VLS_ctx.genDlg = true;
    }
};
__VLS_55.slots.default;
var __VLS_55;
__VLS_asFunctionalElement(__VLS_intrinsicElements.div)({
    ...{ class: "spacer" },
});
const __VLS_60 = {}.ElButton;
/** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
// @ts-ignore
const __VLS_61 = __VLS_asFunctionalComponent(__VLS_60, new __VLS_60({
    ...{ 'onClick': {} },
    disabled: (!__VLS_ctx.selected.length),
}));
const __VLS_62 = __VLS_61({
    ...{ 'onClick': {} },
    disabled: (!__VLS_ctx.selected.length),
}, ...__VLS_functionalComponentArgsRest(__VLS_61));
let __VLS_64;
let __VLS_65;
let __VLS_66;
const __VLS_67 = {
    onClick: (...[$event]) => {
        __VLS_ctx.batch('toggle', 2);
    }
};
__VLS_63.slots.default;
var __VLS_63;
const __VLS_68 = {}.ElButton;
/** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
// @ts-ignore
const __VLS_69 = __VLS_asFunctionalComponent(__VLS_68, new __VLS_68({
    ...{ 'onClick': {} },
    disabled: (!__VLS_ctx.selected.length),
}));
const __VLS_70 = __VLS_69({
    ...{ 'onClick': {} },
    disabled: (!__VLS_ctx.selected.length),
}, ...__VLS_functionalComponentArgsRest(__VLS_69));
let __VLS_72;
let __VLS_73;
let __VLS_74;
const __VLS_75 = {
    onClick: (...[$event]) => {
        __VLS_ctx.batch('toggle', 1);
    }
};
__VLS_71.slots.default;
var __VLS_71;
const __VLS_76 = {}.ElPopconfirm;
/** @type {[typeof __VLS_components.ElPopconfirm, typeof __VLS_components.elPopconfirm, typeof __VLS_components.ElPopconfirm, typeof __VLS_components.elPopconfirm, ]} */ ;
// @ts-ignore
const __VLS_77 = __VLS_asFunctionalComponent(__VLS_76, new __VLS_76({
    ...{ 'onConfirm': {} },
    title: "确认删除所选卡密？不可恢复",
}));
const __VLS_78 = __VLS_77({
    ...{ 'onConfirm': {} },
    title: "确认删除所选卡密？不可恢复",
}, ...__VLS_functionalComponentArgsRest(__VLS_77));
let __VLS_80;
let __VLS_81;
let __VLS_82;
const __VLS_83 = {
    onConfirm: (...[$event]) => {
        __VLS_ctx.batch('remove');
    }
};
__VLS_79.slots.default;
{
    const { reference: __VLS_thisSlot } = __VLS_79.slots;
    const __VLS_84 = {}.ElButton;
    /** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
    // @ts-ignore
    const __VLS_85 = __VLS_asFunctionalComponent(__VLS_84, new __VLS_84({
        disabled: (!__VLS_ctx.selected.length),
        type: "danger",
    }));
    const __VLS_86 = __VLS_85({
        disabled: (!__VLS_ctx.selected.length),
        type: "danger",
    }, ...__VLS_functionalComponentArgsRest(__VLS_85));
    __VLS_87.slots.default;
    var __VLS_87;
}
var __VLS_79;
const __VLS_88 = {}.ElTable;
/** @type {[typeof __VLS_components.ElTable, typeof __VLS_components.elTable, typeof __VLS_components.ElTable, typeof __VLS_components.elTable, ]} */ ;
// @ts-ignore
const __VLS_89 = __VLS_asFunctionalComponent(__VLS_88, new __VLS_88({
    ...{ 'onSelectionChange': {} },
    data: (__VLS_ctx.rows),
    stripe: true,
    size: "default",
}));
const __VLS_90 = __VLS_89({
    ...{ 'onSelectionChange': {} },
    data: (__VLS_ctx.rows),
    stripe: true,
    size: "default",
}, ...__VLS_functionalComponentArgsRest(__VLS_89));
let __VLS_92;
let __VLS_93;
let __VLS_94;
const __VLS_95 = {
    onSelectionChange: ((v) => __VLS_ctx.selected = v.map(r => r.id))
};
__VLS_asFunctionalDirective(__VLS_directives.vLoading)(null, { ...__VLS_directiveBindingRestFields, value: (__VLS_ctx.loading) }, null, null);
__VLS_91.slots.default;
const __VLS_96 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_97 = __VLS_asFunctionalComponent(__VLS_96, new __VLS_96({
    type: "selection",
    width: "44",
}));
const __VLS_98 = __VLS_97({
    type: "selection",
    width: "44",
}, ...__VLS_functionalComponentArgsRest(__VLS_97));
const __VLS_100 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_101 = __VLS_asFunctionalComponent(__VLS_100, new __VLS_100({
    prop: "id",
    label: "ID",
    width: "64",
}));
const __VLS_102 = __VLS_101({
    prop: "id",
    label: "ID",
    width: "64",
}, ...__VLS_functionalComponentArgsRest(__VLS_101));
const __VLS_104 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_105 = __VLS_asFunctionalComponent(__VLS_104, new __VLS_104({
    prop: "productName",
    label: "产品",
    width: "160",
    showOverflowTooltip: true,
}));
const __VLS_106 = __VLS_105({
    prop: "productName",
    label: "产品",
    width: "160",
    showOverflowTooltip: true,
}, ...__VLS_functionalComponentArgsRest(__VLS_105));
const __VLS_108 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_109 = __VLS_asFunctionalComponent(__VLS_108, new __VLS_108({
    prop: "cardNo",
    label: "卡号",
    width: "260",
}));
const __VLS_110 = __VLS_109({
    prop: "cardNo",
    label: "卡号",
    width: "260",
}, ...__VLS_functionalComponentArgsRest(__VLS_109));
__VLS_111.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_111.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    __VLS_asFunctionalElement(__VLS_intrinsicElements.code, __VLS_intrinsicElements.code)({
        ...{ class: "cardno" },
    });
    (row.cardNo || `*** (id ${row.id})`);
}
var __VLS_111;
const __VLS_112 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_113 = __VLS_asFunctionalComponent(__VLS_112, new __VLS_112({
    label: "类型",
    width: "80",
}));
const __VLS_114 = __VLS_113({
    label: "类型",
    width: "80",
}, ...__VLS_functionalComponentArgsRest(__VLS_113));
__VLS_115.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_115.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    (__VLS_ctx.CARD_TYPE_LABEL[row.cardType]);
}
var __VLS_115;
const __VLS_116 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_117 = __VLS_asFunctionalComponent(__VLS_116, new __VLS_116({
    label: "状态",
    width: "80",
}));
const __VLS_118 = __VLS_117({
    label: "状态",
    width: "80",
}, ...__VLS_functionalComponentArgsRest(__VLS_117));
__VLS_119.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_119.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    const __VLS_120 = {}.ElTag;
    /** @type {[typeof __VLS_components.ElTag, typeof __VLS_components.elTag, typeof __VLS_components.ElTag, typeof __VLS_components.elTag, ]} */ ;
    // @ts-ignore
    const __VLS_121 = __VLS_asFunctionalComponent(__VLS_120, new __VLS_120({
        type: (__VLS_ctx.CARD_STATUS_TAG[row.status]),
    }));
    const __VLS_122 = __VLS_121({
        type: (__VLS_ctx.CARD_STATUS_TAG[row.status]),
    }, ...__VLS_functionalComponentArgsRest(__VLS_121));
    __VLS_123.slots.default;
    (__VLS_ctx.CARD_STATUS_LABEL[row.status]);
    var __VLS_123;
}
var __VLS_119;
const __VLS_124 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_125 = __VLS_asFunctionalComponent(__VLS_124, new __VLS_124({
    label: "额度/剩余",
    width: "120",
    align: "center",
}));
const __VLS_126 = __VLS_125({
    label: "额度/剩余",
    width: "120",
    align: "center",
}, ...__VLS_functionalComponentArgsRest(__VLS_125));
__VLS_127.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_127.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    if (row.cardType === 0) {
        __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
        (__VLS_ctx.fmtDuration(row.duration));
    }
    else if (row.cardType === 1) {
        __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
        (row.usedCount);
        (row.totalCount);
    }
    else {
        __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({});
    }
}
var __VLS_127;
const __VLS_128 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_129 = __VLS_asFunctionalComponent(__VLS_128, new __VLS_128({
    label: "到期",
    width: "160",
}));
const __VLS_130 = __VLS_129({
    label: "到期",
    width: "160",
}, ...__VLS_functionalComponentArgsRest(__VLS_129));
__VLS_131.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_131.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    (__VLS_ctx.fmtDate(row.expireAt));
}
var __VLS_131;
const __VLS_132 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_133 = __VLS_asFunctionalComponent(__VLS_132, new __VLS_132({
    label: "激活时间",
    width: "160",
}));
const __VLS_134 = __VLS_133({
    label: "激活时间",
    width: "160",
}, ...__VLS_functionalComponentArgsRest(__VLS_133));
__VLS_135.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_135.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    (__VLS_ctx.fmtDate(row.activatedAt));
}
var __VLS_135;
const __VLS_136 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_137 = __VLS_asFunctionalComponent(__VLS_136, new __VLS_136({
    prop: "batchId",
    label: "批次",
    width: "100",
    showOverflowTooltip: true,
}));
const __VLS_138 = __VLS_137({
    prop: "batchId",
    label: "批次",
    width: "100",
    showOverflowTooltip: true,
}, ...__VLS_functionalComponentArgsRest(__VLS_137));
const __VLS_140 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_141 = __VLS_asFunctionalComponent(__VLS_140, new __VLS_140({
    prop: "remark",
    label: "备注",
    showOverflowTooltip: true,
}));
const __VLS_142 = __VLS_141({
    prop: "remark",
    label: "备注",
    showOverflowTooltip: true,
}, ...__VLS_functionalComponentArgsRest(__VLS_141));
const __VLS_144 = {}.ElTableColumn;
/** @type {[typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, typeof __VLS_components.ElTableColumn, typeof __VLS_components.elTableColumn, ]} */ ;
// @ts-ignore
const __VLS_145 = __VLS_asFunctionalComponent(__VLS_144, new __VLS_144({
    label: "创建时间",
    width: "160",
}));
const __VLS_146 = __VLS_145({
    label: "创建时间",
    width: "160",
}, ...__VLS_functionalComponentArgsRest(__VLS_145));
__VLS_147.slots.default;
{
    const { default: __VLS_thisSlot } = __VLS_147.slots;
    const [{ row }] = __VLS_getSlotParams(__VLS_thisSlot);
    (__VLS_ctx.fmtDate(row.createdAt));
}
var __VLS_147;
var __VLS_91;
const __VLS_148 = {}.ElPagination;
/** @type {[typeof __VLS_components.ElPagination, typeof __VLS_components.elPagination, ]} */ ;
// @ts-ignore
const __VLS_149 = __VLS_asFunctionalComponent(__VLS_148, new __VLS_148({
    ...{ 'onCurrentChange': {} },
    ...{ 'onSizeChange': {} },
    ...{ class: "mt-2" },
    currentPage: (__VLS_ctx.page.current),
    pageSize: (__VLS_ctx.page.size),
    total: (__VLS_ctx.page.total),
    pageSizes: ([20, 50, 100, 200]),
    layout: "total, sizes, prev, pager, next, jumper",
}));
const __VLS_150 = __VLS_149({
    ...{ 'onCurrentChange': {} },
    ...{ 'onSizeChange': {} },
    ...{ class: "mt-2" },
    currentPage: (__VLS_ctx.page.current),
    pageSize: (__VLS_ctx.page.size),
    total: (__VLS_ctx.page.total),
    pageSizes: ([20, 50, 100, 200]),
    layout: "total, sizes, prev, pager, next, jumper",
}, ...__VLS_functionalComponentArgsRest(__VLS_149));
let __VLS_152;
let __VLS_153;
let __VLS_154;
const __VLS_155 = {
    onCurrentChange: (__VLS_ctx.reload)
};
const __VLS_156 = {
    onSizeChange: (__VLS_ctx.reload)
};
var __VLS_151;
const __VLS_157 = {}.ElDialog;
/** @type {[typeof __VLS_components.ElDialog, typeof __VLS_components.elDialog, typeof __VLS_components.ElDialog, typeof __VLS_components.elDialog, ]} */ ;
// @ts-ignore
const __VLS_158 = __VLS_asFunctionalComponent(__VLS_157, new __VLS_157({
    modelValue: (__VLS_ctx.genDlg),
    title: "批量生成卡密",
    width: "520px",
}));
const __VLS_159 = __VLS_158({
    modelValue: (__VLS_ctx.genDlg),
    title: "批量生成卡密",
    width: "520px",
}, ...__VLS_functionalComponentArgsRest(__VLS_158));
__VLS_160.slots.default;
const __VLS_161 = {}.ElForm;
/** @type {[typeof __VLS_components.ElForm, typeof __VLS_components.elForm, typeof __VLS_components.ElForm, typeof __VLS_components.elForm, ]} */ ;
// @ts-ignore
const __VLS_162 = __VLS_asFunctionalComponent(__VLS_161, new __VLS_161({
    model: (__VLS_ctx.genForm),
    labelWidth: "100px",
}));
const __VLS_163 = __VLS_162({
    model: (__VLS_ctx.genForm),
    labelWidth: "100px",
}, ...__VLS_functionalComponentArgsRest(__VLS_162));
__VLS_164.slots.default;
const __VLS_165 = {}.ElFormItem;
/** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
// @ts-ignore
const __VLS_166 = __VLS_asFunctionalComponent(__VLS_165, new __VLS_165({
    label: "产品",
    required: true,
}));
const __VLS_167 = __VLS_166({
    label: "产品",
    required: true,
}, ...__VLS_functionalComponentArgsRest(__VLS_166));
__VLS_168.slots.default;
const __VLS_169 = {}.ElSelect;
/** @type {[typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, typeof __VLS_components.ElSelect, typeof __VLS_components.elSelect, ]} */ ;
// @ts-ignore
const __VLS_170 = __VLS_asFunctionalComponent(__VLS_169, new __VLS_169({
    modelValue: (__VLS_ctx.genForm.productId),
    placeholder: "选择产品",
    ...{ style: {} },
}));
const __VLS_171 = __VLS_170({
    modelValue: (__VLS_ctx.genForm.productId),
    placeholder: "选择产品",
    ...{ style: {} },
}, ...__VLS_functionalComponentArgsRest(__VLS_170));
__VLS_172.slots.default;
for (const [p] of __VLS_getVForSourceType((__VLS_ctx.products))) {
    const __VLS_173 = {}.ElOption;
    /** @type {[typeof __VLS_components.ElOption, typeof __VLS_components.elOption, ]} */ ;
    // @ts-ignore
    const __VLS_174 = __VLS_asFunctionalComponent(__VLS_173, new __VLS_173({
        key: (p.id),
        label: (p.name),
        value: (p.id),
    }));
    const __VLS_175 = __VLS_174({
        key: (p.id),
        label: (p.name),
        value: (p.id),
    }, ...__VLS_functionalComponentArgsRest(__VLS_174));
}
var __VLS_172;
var __VLS_168;
const __VLS_177 = {}.ElFormItem;
/** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
// @ts-ignore
const __VLS_178 = __VLS_asFunctionalComponent(__VLS_177, new __VLS_177({
    label: "数量",
}));
const __VLS_179 = __VLS_178({
    label: "数量",
}, ...__VLS_functionalComponentArgsRest(__VLS_178));
__VLS_180.slots.default;
const __VLS_181 = {}.ElInputNumber;
/** @type {[typeof __VLS_components.ElInputNumber, typeof __VLS_components.elInputNumber, ]} */ ;
// @ts-ignore
const __VLS_182 = __VLS_asFunctionalComponent(__VLS_181, new __VLS_181({
    modelValue: (__VLS_ctx.genForm.count),
    min: (1),
    max: (10000),
}));
const __VLS_183 = __VLS_182({
    modelValue: (__VLS_ctx.genForm.count),
    min: (1),
    max: (10000),
}, ...__VLS_functionalComponentArgsRest(__VLS_182));
var __VLS_180;
const __VLS_185 = {}.ElFormItem;
/** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
// @ts-ignore
const __VLS_186 = __VLS_asFunctionalComponent(__VLS_185, new __VLS_185({
    label: "类型",
}));
const __VLS_187 = __VLS_186({
    label: "类型",
}, ...__VLS_functionalComponentArgsRest(__VLS_186));
__VLS_188.slots.default;
const __VLS_189 = {}.ElRadioGroup;
/** @type {[typeof __VLS_components.ElRadioGroup, typeof __VLS_components.elRadioGroup, typeof __VLS_components.ElRadioGroup, typeof __VLS_components.elRadioGroup, ]} */ ;
// @ts-ignore
const __VLS_190 = __VLS_asFunctionalComponent(__VLS_189, new __VLS_189({
    modelValue: (__VLS_ctx.genForm.cardType),
}));
const __VLS_191 = __VLS_190({
    modelValue: (__VLS_ctx.genForm.cardType),
}, ...__VLS_functionalComponentArgsRest(__VLS_190));
__VLS_192.slots.default;
const __VLS_193 = {}.ElRadio;
/** @type {[typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, ]} */ ;
// @ts-ignore
const __VLS_194 = __VLS_asFunctionalComponent(__VLS_193, new __VLS_193({
    value: (0),
}));
const __VLS_195 = __VLS_194({
    value: (0),
}, ...__VLS_functionalComponentArgsRest(__VLS_194));
__VLS_196.slots.default;
var __VLS_196;
const __VLS_197 = {}.ElRadio;
/** @type {[typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, ]} */ ;
// @ts-ignore
const __VLS_198 = __VLS_asFunctionalComponent(__VLS_197, new __VLS_197({
    value: (1),
}));
const __VLS_199 = __VLS_198({
    value: (1),
}, ...__VLS_functionalComponentArgsRest(__VLS_198));
__VLS_200.slots.default;
var __VLS_200;
const __VLS_201 = {}.ElRadio;
/** @type {[typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, typeof __VLS_components.ElRadio, typeof __VLS_components.elRadio, ]} */ ;
// @ts-ignore
const __VLS_202 = __VLS_asFunctionalComponent(__VLS_201, new __VLS_201({
    value: (2),
}));
const __VLS_203 = __VLS_202({
    value: (2),
}, ...__VLS_functionalComponentArgsRest(__VLS_202));
__VLS_204.slots.default;
var __VLS_204;
var __VLS_192;
var __VLS_188;
if (__VLS_ctx.genForm.cardType === 0) {
    const __VLS_205 = {}.ElFormItem;
    /** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
    // @ts-ignore
    const __VLS_206 = __VLS_asFunctionalComponent(__VLS_205, new __VLS_205({
        label: "时长(秒)",
    }));
    const __VLS_207 = __VLS_206({
        label: "时长(秒)",
    }, ...__VLS_functionalComponentArgsRest(__VLS_206));
    __VLS_208.slots.default;
    const __VLS_209 = {}.ElInputNumber;
    /** @type {[typeof __VLS_components.ElInputNumber, typeof __VLS_components.elInputNumber, ]} */ ;
    // @ts-ignore
    const __VLS_210 = __VLS_asFunctionalComponent(__VLS_209, new __VLS_209({
        modelValue: (__VLS_ctx.genForm.duration),
        min: (60),
        step: (3600),
    }));
    const __VLS_211 = __VLS_210({
        modelValue: (__VLS_ctx.genForm.duration),
        min: (60),
        step: (3600),
    }, ...__VLS_functionalComponentArgsRest(__VLS_210));
    __VLS_asFunctionalElement(__VLS_intrinsicElements.span, __VLS_intrinsicElements.span)({
        ...{ class: "text-secondary text-sm" },
        ...{ style: {} },
    });
    (__VLS_ctx.fmtDuration(__VLS_ctx.genForm.duration));
    var __VLS_208;
}
if (__VLS_ctx.genForm.cardType === 1) {
    const __VLS_213 = {}.ElFormItem;
    /** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
    // @ts-ignore
    const __VLS_214 = __VLS_asFunctionalComponent(__VLS_213, new __VLS_213({
        label: "总次数",
    }));
    const __VLS_215 = __VLS_214({
        label: "总次数",
    }, ...__VLS_functionalComponentArgsRest(__VLS_214));
    __VLS_216.slots.default;
    const __VLS_217 = {}.ElInputNumber;
    /** @type {[typeof __VLS_components.ElInputNumber, typeof __VLS_components.elInputNumber, ]} */ ;
    // @ts-ignore
    const __VLS_218 = __VLS_asFunctionalComponent(__VLS_217, new __VLS_217({
        modelValue: (__VLS_ctx.genForm.totalCount),
        min: (1),
    }));
    const __VLS_219 = __VLS_218({
        modelValue: (__VLS_ctx.genForm.totalCount),
        min: (1),
    }, ...__VLS_functionalComponentArgsRest(__VLS_218));
    var __VLS_216;
}
const __VLS_221 = {}.ElFormItem;
/** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
// @ts-ignore
const __VLS_222 = __VLS_asFunctionalComponent(__VLS_221, new __VLS_221({
    label: "前缀",
}));
const __VLS_223 = __VLS_222({
    label: "前缀",
}, ...__VLS_functionalComponentArgsRest(__VLS_222));
__VLS_224.slots.default;
const __VLS_225 = {}.ElInput;
/** @type {[typeof __VLS_components.ElInput, typeof __VLS_components.elInput, ]} */ ;
// @ts-ignore
const __VLS_226 = __VLS_asFunctionalComponent(__VLS_225, new __VLS_225({
    modelValue: (__VLS_ctx.genForm.prefix),
    placeholder: "可空，eg VIP",
}));
const __VLS_227 = __VLS_226({
    modelValue: (__VLS_ctx.genForm.prefix),
    placeholder: "可空，eg VIP",
}, ...__VLS_functionalComponentArgsRest(__VLS_226));
var __VLS_224;
const __VLS_229 = {}.ElFormItem;
/** @type {[typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, typeof __VLS_components.ElFormItem, typeof __VLS_components.elFormItem, ]} */ ;
// @ts-ignore
const __VLS_230 = __VLS_asFunctionalComponent(__VLS_229, new __VLS_229({
    label: "备注",
}));
const __VLS_231 = __VLS_230({
    label: "备注",
}, ...__VLS_functionalComponentArgsRest(__VLS_230));
__VLS_232.slots.default;
const __VLS_233 = {}.ElInput;
/** @type {[typeof __VLS_components.ElInput, typeof __VLS_components.elInput, ]} */ ;
// @ts-ignore
const __VLS_234 = __VLS_asFunctionalComponent(__VLS_233, new __VLS_233({
    modelValue: (__VLS_ctx.genForm.remark),
}));
const __VLS_235 = __VLS_234({
    modelValue: (__VLS_ctx.genForm.remark),
}, ...__VLS_functionalComponentArgsRest(__VLS_234));
var __VLS_232;
var __VLS_164;
{
    const { footer: __VLS_thisSlot } = __VLS_160.slots;
    const __VLS_237 = {}.ElButton;
    /** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
    // @ts-ignore
    const __VLS_238 = __VLS_asFunctionalComponent(__VLS_237, new __VLS_237({
        ...{ 'onClick': {} },
    }));
    const __VLS_239 = __VLS_238({
        ...{ 'onClick': {} },
    }, ...__VLS_functionalComponentArgsRest(__VLS_238));
    let __VLS_241;
    let __VLS_242;
    let __VLS_243;
    const __VLS_244 = {
        onClick: (...[$event]) => {
            __VLS_ctx.genDlg = false;
        }
    };
    __VLS_240.slots.default;
    var __VLS_240;
    const __VLS_245 = {}.ElButton;
    /** @type {[typeof __VLS_components.ElButton, typeof __VLS_components.elButton, typeof __VLS_components.ElButton, typeof __VLS_components.elButton, ]} */ ;
    // @ts-ignore
    const __VLS_246 = __VLS_asFunctionalComponent(__VLS_245, new __VLS_245({
        ...{ 'onClick': {} },
        type: "primary",
        loading: (__VLS_ctx.generating),
    }));
    const __VLS_247 = __VLS_246({
        ...{ 'onClick': {} },
        type: "primary",
        loading: (__VLS_ctx.generating),
    }, ...__VLS_functionalComponentArgsRest(__VLS_246));
    let __VLS_249;
    let __VLS_250;
    let __VLS_251;
    const __VLS_252 = {
        onClick: (__VLS_ctx.generate)
    };
    __VLS_248.slots.default;
    var __VLS_248;
}
var __VLS_160;
/** @type {__VLS_StyleScopedClasses['page']} */ ;
/** @type {__VLS_StyleScopedClasses['toolbar']} */ ;
/** @type {__VLS_StyleScopedClasses['spacer']} */ ;
/** @type {__VLS_StyleScopedClasses['cardno']} */ ;
/** @type {__VLS_StyleScopedClasses['mt-2']} */ ;
/** @type {__VLS_StyleScopedClasses['text-secondary']} */ ;
/** @type {__VLS_StyleScopedClasses['text-sm']} */ ;
var __VLS_dollars;
const __VLS_self = (await import('vue')).defineComponent({
    setup() {
        return {
            fmtDate: fmtDate,
            fmtDuration: fmtDuration,
            CARD_STATUS_LABEL: CARD_STATUS_LABEL,
            CARD_STATUS_TAG: CARD_STATUS_TAG,
            CARD_TYPE_LABEL: CARD_TYPE_LABEL,
            filters: filters,
            page: page,
            rows: rows,
            products: products,
            loading: loading,
            selected: selected,
            reload: reload,
            batch: batch,
            genDlg: genDlg,
            generating: generating,
            genForm: genForm,
            generate: generate,
        };
    },
});
export default (await import('vue')).defineComponent({
    setup() {
        return {};
    },
});
; /* PartiallyEnd: #4569/main.vue */
