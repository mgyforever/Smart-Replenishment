<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { EChartsOption } from 'echarts'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import BaseChart from '@/components/BaseChart.vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { listParams, updateParam } from '@/api/replenishment'
import type { ParamItem } from '@/types/replenishment'

const app = useAppStore()
const auth = useAuthStore()
const router = useRouter()

function fmtDate(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
const today = ref<string>(fmtDate(new Date()))

const loading = ref(false)
const saving = ref(false)
const params = ref<ParamItem[]>([])
const selectedSkuId = ref<number | null>(null)

const canEdit = computed(() => ['ADMIN', 'PLANNER'].includes(auth.user?.role ?? ''))

interface SkuGroup {
  skuId: number
  skuName: string
  baseUnit: string
  versions: ParamItem[]
  current: ParamItem | null
  pending: ParamItem | null
}

const groups = computed<SkuGroup[]>(() => {
  const map = new Map<number, ParamItem[]>()
  for (const p of params.value) {
    const arr = map.get(p.skuId) ?? []
    arr.push(p)
    map.set(p.skuId, arr)
  }
  const out: SkuGroup[] = []
  for (const [skuId, list] of map) {
    const versions = [...list].sort((a, b) => (a.effectiveDate < b.effectiveDate ? 1 : a.effectiveDate > b.effectiveDate ? -1 : b.paramId - a.paramId))
    const cur = versions.find((v) => v.effectiveDate <= today.value) ?? null
    const pend = versions.filter((v) => v.effectiveDate > today.value).sort((a, b) => (a.effectiveDate < b.effectiveDate ? -1 : 1))[0] ?? null
    const first = versions[0]
    out.push({
      skuId,
      skuName: first?.skuName ?? `SKU ${skuId}`,
      baseUnit: first?.baseUnit ?? '',
      versions,
      current: cur,
      pending: pend,
    })
  }
  return out.sort((a, b) => a.skuId - b.skuId)
})

/** 表格行：每个 SKU 的当前生效行 + 待生效行（若有） */
interface Row {
  key: string
  group: SkuGroup
  p: ParamItem
  status: '生效' | '待生效'
}
const rows = computed<Row[]>(() => {
  const out: Row[] = []
  for (const g of groups.value) {
    if (g.current) out.push({ key: `c-${g.skuId}-${g.current.paramId}`, group: g, p: g.current, status: '生效' })
    if (g.pending) out.push({ key: `p-${g.skuId}-${g.pending.paramId}`, group: g, p: g.pending, status: '待生效' })
  }
  return out
})

const selectedGroup = computed<SkuGroup | null>(
  () => groups.value.find((g) => g.skuId === selectedSkuId.value) ?? groups.value[0] ?? null,
)
const baseParam = computed<ParamItem | null>(() => selectedGroup.value?.current ?? selectedGroup.value?.pending ?? null)

// ---------------------------------------------------------------- 编辑表单
const form = reactive({
  slPct: 95,
  lead: 1,
  moq: 10,
  carton: 2,
  win: 28,
  eff: today.value,
})

function syncForm() {
  const p = baseParam.value
  if (!p) return
  form.slPct = Math.round(Number(p.serviceLevel) * 1000) / 10
  form.lead = Number(p.leadTimeDays)
  form.moq = Number(p.moq)
  form.carton = Number(p.cartonQty)
  form.win = Number(p.avgWindowDays)
  form.eff = today.value
}

watch(selectedSkuId, () => syncForm())

const slOk = computed(() => form.slPct >= 80 && form.slPct <= 99)
const leadOk = computed(() => Number.isInteger(Number(form.lead)) && form.lead >= 1 && form.lead <= 7)
const qtyOk = computed(() => form.moq > 0 && form.carton > 0)
const moqDiv = computed(() => (form.carton > 0 ? Math.round((form.moq / form.carton) * 1000) / 1000 : NaN))
const moqOk = computed(() => qtyOk.value && Math.abs(form.moq / form.carton - Math.round(form.moq / form.carton)) < 1e-9)
const winOk = computed(() => Number.isInteger(Number(form.win)) && form.win >= 7 && form.win <= 56)
const effOk = computed(() => form.eff >= today.value)
const allOk = computed(() => slOk.value && leadOk.value && qtyOk.value && moqOk.value && winOk.value && effOk.value)

/** 标准正态分位 z 的近似（Acklam） */
function invNorm(p: number): number {
  const a1 = -3.969683028665376e1, a2 = 2.209460984245205e2, a3 = -2.759285104469687e2
  const a4 = 1.383577518672690e2, a5 = -3.066479806614716e1, a6 = 2.506628277459239e0
  const b1 = -5.447609879822406e1, b2 = 1.615858368580409e2, b3 = -1.556989798598866e2
  const b4 = 6.680131188771972e1, b5 = -1.328068155288572e1
  const c1 = -7.784894002430293e-3, c2 = -3.223964580411365e-1, c3 = -2.400758277161838e0
  const c4 = -2.549732539343734e0, c5 = 4.374664141464968e0, c6 = 2.938163982698783e0
  const d1 = 7.784695709041462e-3, d2 = 3.224671290700398e-1, d3 = 2.445134137142996e0, d4 = 3.754408661907416e0
  const pl = 0.02425
  if (p < pl) {
    const q = Math.sqrt(-2 * Math.log(p))
    return (((((c1 * q + c2) * q + c3) * q + c4) * q + c5) * q + c6) / ((((d1 * q + d2) * q + d3) * q + d4) * q + 1)
  }
  if (p > 1 - pl) {
    const q = Math.sqrt(-2 * Math.log(1 - p))
    return -(((((c1 * q + c2) * q + c3) * q + c4) * q + c5) * q + c6) / ((((d1 * q + d2) * q + d3) * q + d4) * q + 1)
  }
  const q = p - 0.5
  const r = q * q
  return (((((a1 * r + a2) * r + a3) * r + a4) * r + a5) * r + a6) * q / (((((b1 * r + b2) * r + b3) * r + b4) * r + b5) * r + 1)
}
const zNow = computed(() => {
  if (Math.abs(form.slPct - 85) < 1e-6) return '1.036'
  if (Math.abs(form.slPct - 90) < 1e-6) return '1.282'
  if (Math.abs(form.slPct - 95) < 1e-6) return '1.645'
  if (Math.abs(form.slPct - 97.5) < 1e-6) return '1.96'
  if (Math.abs(form.slPct - 99) < 1e-6) return '2.33'
  if (form.slPct <= 0 || form.slPct >= 100) return '—'
  return invNorm(form.slPct / 100).toFixed(3)
})

async function loadParams() {
  loading.value = true
  try {
    params.value = await listParams(app.currentStoreId)
    if (!selectedSkuId.value || !groups.value.some((g) => g.skuId === selectedSkuId.value)) {
      selectedSkuId.value = groups.value[0]?.skuId ?? null
    }
    syncForm()
  } catch {
    params.value = []
  } finally {
    loading.value = false
  }
}

async function onSave() {
  if (!canEdit.value) {
    ElMessage.warning('仅总部计划员 / 管理员可修改补货参数')
    return
  }
  const p = baseParam.value
  if (!p) return
  if (!allOk.value) {
    const msgs: string[] = []
    if (!slOk.value) msgs.push('服务水平须在 80%–99%')
    if (!leadOk.value) msgs.push('提前期须在 1–7 天')
    if (!qtyOk.value) msgs.push('MOQ 与箱规必须大于 0')
    if (!moqOk.value) msgs.push('MOQ 必须为箱规的整数倍')
    if (!winOk.value) msgs.push('预测窗口须在 7–56 天')
    if (!effOk.value) msgs.push('生效日期不得早于今天')
    ElMessage.warning(msgs.join('；'))
    return
  }
  saving.value = true
  try {
    const res = await updateParam(p.paramId, {
      serviceLevel: Math.round(form.slPct * 10) / 1000,
      leadTimeDays: Number(form.lead),
      moq: Number(form.moq),
      cartonQty: Number(form.carton),
      avgWindowDays: Number(form.win),
      effectiveDate: form.eff,
    })
    ElMessage.success(`已保存为新版本（${res.versionOf === p.paramId ? `由 #${p.paramId} 派生` : '新版本'}），${res.effectiveDate} 起生效`)
    await loadParams()
  } catch {
    // 错误提示由 request 拦截器统一弹出
  } finally {
    saving.value = false
  }
}

function onCancel() {
  syncForm()
}

// ---------------------------------------------------------------- KPI / 图表
const distinctCount = computed(() => groups.value.length)
const configuredCount = computed(() => groups.value.filter((g) => g.current !== null).length)
const avgSl = computed(() => {
  const list = groups.value.map((g) => g.current?.serviceLevel).filter((v): v is number => v !== null && v !== undefined)
  if (!list.length) return '—'
  return (list.reduce((s, v) => s + Number(v), 0) / list.length * 100).toFixed(1)
})
const pendingGroups = computed(() => groups.value.filter((g) => g.pending !== null))
const pendingNote = computed(() => {
  if (!pendingGroups.value.length) return '无待生效版本'
  return pendingGroups.value.slice(0, 2).map((g) => `${g.skuName} · ${g.pending?.effectiveDate.slice(5)}`).join('、')
})
const latestEffective = computed(() => {
  const dates = groups.value.map((g) => g.current?.effectiveDate ?? '').filter(Boolean).sort()
  return dates.length ? dates[dates.length - 1]?.slice(5) ?? '—' : '—'
})

const barOption = computed<EChartsOption>(() => {
  const gs = [...groups.value].reverse()
  const data = gs.map((g) => {
    const v = Number(g.current?.serviceLevel ?? 0) * 100
    return {
      value: Math.round(v * 10) / 10,
      itemStyle: { color: g.skuId === selectedGroup.value?.skuId ? '#1e7a59' : '#8fbca9' },
    }
  })
  return {
    animationDuration: 200,
    grid: { left: 58, right: 44, top: 6, bottom: 18 },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, confine: true, textStyle: { fontSize: 11 } },
    xAxis: {
      type: 'value', min: 80, max: 100, interval: 5,
      axisLabel: { color: '#8b9a93', fontSize: 9, formatter: '{value}%' },
      splitLine: { lineStyle: { color: '#eef2ee' } },
    },
    yAxis: {
      type: 'category',
      data: gs.map((g) => g.skuName),
      axisTick: { show: false },
      axisLine: { show: false },
      axisLabel: { color: '#41524b', fontSize: 11 },
    },
    series: [{
      type: 'bar',
      barWidth: 10,
      data,
      itemStyle: { borderRadius: [0, 2, 2, 0] },
      label: { show: true, position: 'right', color: '#41524b', fontSize: 10, fontFamily: 'Bahnschrift', formatter: '{c}%' },
    }],
  } as EChartsOption
})

onMounted(() => {
  today.value = fmtDate(new Date())
  void loadParams()
})
</script>

<template>
  <div class="page">
    <PageHeader title="补货参数" subtitle="按门店 × SKU × 生效日期版本化 · 保存只新建版本，不追溯已生成的建议">
      <template #actions>
        <button class="btn" type="button" @click="router.push('/replenishment/suggestions')">补货建议</button>
        <button class="btn" type="button" @click="loadParams">刷新</button>
      </template>
    </PageHeader>

    <div class="kpis">
      <StatCard label="在售 SKU" :value="distinctCount" unit="个" :note="`已配置参数 ${configuredCount} / ${distinctCount}`" />
      <StatCard label="平均服务水平" :value="avgSl" unit="%" note="按各 SKU 当前生效版本平均" />
      <StatCard label="待生效版本" :value="pendingGroups.length" unit="个" :note="pendingNote" :tone="pendingGroups.length ? 'warn' : 'default'" />
      <StatCard label="当前参数版本" :value="latestEffective" note="各 SKU 生效日期最新值（月-日）" />
    </div>

    <div v-if="loading && !groups.length" class="empty card"><p>加载中…</p></div>
    <div v-else-if="!groups.length" class="empty card">
      <p class="et">{{ app.currentStoreName }} 暂无补货参数</p>
      <p class="es">请在数据库中执行 sql/f2_seed.sql，或由计划员新增参数后再查看。</p>
    </div>

    <div v-else class="grid">
      <div class="col">
        <section class="card tablecard">
          <div class="chead">
            <b>生效参数</b>
            <span class="tag">当前版本 {{ latestEffective }}</span>
            <span class="hint">点行切换右侧编辑对象</span>
          </div>
          <table>
            <colgroup>
              <col><col style="width: 74px"><col style="width: 58px"><col style="width: 70px">
              <col style="width: 58px"><col style="width: 66px"><col style="width: 70px">
            </colgroup>
            <thead>
              <tr><th>商品</th><th>服务水平</th><th>提前期</th><th>MOQ</th><th>箱规</th><th>生效日期</th><th>状态</th></tr>
            </thead>
            <tbody>
              <tr v-for="r in rows" :key="r.key" :class="{ sel: r.group.skuId === selectedGroup?.skuId }" @click="selectedSkuId = r.group.skuId">
                <td class="item">
                  <span class="nm">{{ r.group.skuName }}</span>
                  <span class="code">{{ r.group.baseUnit }}　{{ r.group.skuId }}</span>
                </td>
                <td>{{ Math.round(Number(r.p.serviceLevel) * 1000) / 10 }}%</td>
                <td>{{ r.p.leadTimeDays }} 天</td>
                <td>{{ r.p.moq }} {{ r.group.baseUnit }}</td>
                <td>{{ r.p.cartonQty }} {{ r.group.baseUnit }}</td>
                <td>{{ r.p.effectiveDate.slice(5) }}</td>
                <td>
                  <span class="sr-tag" :class="r.status === '生效' ? 'success' : 'warning'">{{ r.status }}</span>
                </td>
              </tr>
            </tbody>
          </table>
        </section>

        <section class="card chartcard">
          <div class="ch"><b>各 SKU 服务水平</b><span>刻度 80–100%　按 A/B/C 分层默认 95 / 90 / 85</span></div>
          <BaseChart :option="barOption" height="190px" />
        </section>
      </div>

      <aside class="card edit">
        <template v-if="selectedGroup && baseParam">
          <div class="ehead">
            <div>
              <h3>{{ selectedGroup.skuName }}</h3>
              <div class="em">SKU {{ selectedGroup.skuId }}　{{ selectedGroup.baseUnit }}　当前生效 {{ selectedGroup.current?.effectiveDate.slice(5) ?? '—' }}</div>
            </div>
            <span class="sr-tag" :class="selectedGroup.pending ? 'warning' : 'success'">
              {{ selectedGroup.pending ? `待生效 ${selectedGroup.pending.effectiveDate.slice(5)}` : `生效中 #${baseParam.paramId}` }}
            </span>
          </div>

          <div class="form">
            <div class="row">
              <div class="f">
                <label for="in-sl">服务水平</label>
                <div class="box">
                  <input id="in-sl" v-model.number="form.slPct" type="number" step="0.1" :disabled="!canEdit" />
                  <span class="unit">%</span><span class="z">z {{ zNow }}</span>
                </div>
              </div>
              <div class="f">
                <label for="in-l">提前期 L</label>
                <div class="box"><input id="in-l" v-model.number="form.lead" type="number" :disabled="!canEdit" /><span class="unit">天</span></div>
              </div>
            </div>
            <div class="row">
              <div class="f">
                <label for="in-moq">最小起订量 MOQ</label>
                <div class="box"><input id="in-moq" v-model.number="form.moq" type="number" step="0.001" :disabled="!canEdit" /><span class="unit">{{ selectedGroup.baseUnit }}</span></div>
              </div>
              <div class="f">
                <label for="in-ct">箱规</label>
                <div class="box"><input id="in-ct" v-model.number="form.carton" type="number" step="0.001" :disabled="!canEdit" /><span class="unit">{{ selectedGroup.baseUnit }} / 箱</span></div>
              </div>
            </div>
            <div class="row">
              <div class="f">
                <label for="in-win">预测窗口</label>
                <div class="box"><input id="in-win" v-model.number="form.win" type="number" :disabled="!canEdit" /><span class="unit">天</span></div>
              </div>
              <div class="f">
                <label for="in-eff">生效日期</label>
                <div class="box"><input id="in-eff" v-model="form.eff" type="date" :min="today" :disabled="!canEdit" /></div>
              </div>
            </div>
            <div class="zref">z = Φ⁻¹(服务水平)　90% 1.28　95% 1.65　97.5% 1.96　99% 2.33</div>
          </div>

          <div class="checks">
            <div :class="{ bad: !moqOk }"><b>{{ moqOk ? '✓' : '✗' }}</b>MOQ 为箱规整数倍：<span>{{ Number.isFinite(moqDiv) ? `${form.moq} ÷ ${form.carton} = ${moqDiv}` : '—' }}</span></div>
            <div :class="{ bad: !(slOk && leadOk) }"><b>{{ slOk && leadOk ? '✓' : '✗' }}</b>服务水平 80%–99%，提前期 1–7 天</div>
            <div :class="{ bad: !(winOk && effOk) }"><b>{{ winOk && effOk ? '✓' : '✗' }}</b>预测窗口 7–56 天，生效日期不早于今天（{{ today.slice(5) }}）</div>
          </div>
          <p class="hint">
            保存只新建一个版本，不追溯修改已生成的建议。当天就要用新参数时，到「补货建议」页点「手动重算」。
          </p>

          <div class="acts">
            <button class="btn primary" type="button" :disabled="saving || !canEdit" @click="onSave">
              {{ saving ? '保存中…' : '保存为新版本' }}
            </button>
            <button class="btn ghost" type="button" :disabled="!canEdit" @click="onCancel">还原</button>
          </div>
          <div v-if="!canEdit" class="emeta">当前角色只读：仅总部计划员 / 管理员可修改补货参数</div>
          <div class="emeta">
            被修改版本 #{{ baseParam.paramId }}　已保存 {{ selectedGroup.versions.length }} 个版本　{{ selectedGroup.pending ? `下次生效 ${selectedGroup.pending.effectiveDate}` : '无待生效版本' }}
          </div>
        </template>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; height: 100%; min-height: 0; }
.btn {
  font-family: var(--font-sans); font-size: 12.5px; height: 30px; padding: 0 13px; border-radius: var(--r-ctl);
  border: 1px solid var(--c-line); background: #fff; color: var(--c-text-2); cursor: pointer; white-space: nowrap;
  display: inline-flex; align-items: center; justify-content: center; gap: 5px;
}
.btn:hover { border-color: #c5d2c9; color: var(--c-text); }
.btn.primary { background: var(--c-pri); border-color: var(--c-pri); color: #fff; font-weight: 600; }
.btn.primary:hover { background: var(--c-pri-d); }
.btn.ghost { border-color: transparent; background: transparent; color: var(--c-pri); }
.btn:disabled { opacity: 0.55; cursor: default; }
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-top: 12px; flex: none; }
.grid { flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 12px; margin-top: 12px; }
.col { display: flex; flex-direction: column; gap: 12px; min-height: 0; overflow: auto; }
.card { background: var(--c-surface); border: 1px solid var(--c-line); border-radius: var(--r-card); min-height: 0; }
.empty { margin-top: 12px; padding: 40px 36px; text-align: center; }
.empty .et { font-size: 14px; font-weight: 600; }
.empty .es { margin-top: 8px; font-size: 12px; color: var(--c-muted); }
.tablecard { display: flex; flex-direction: column; overflow: hidden; flex: none; }
.chead { display: flex; align-items: center; gap: 8px; padding: 11px 14px 10px; border-bottom: 1px solid var(--c-line-soft); }
.chead b { font-size: 13.5px; font-weight: 600; }
.tag { font-size: 11px; color: var(--c-pri); background: var(--c-pri-soft); border-radius: 3px; padding: 1.5px 6px; line-height: 1.4; }
.chead .hint { margin-left: auto; font-size: 11px; color: var(--c-muted); }
table { width: 100%; border-collapse: collapse; table-layout: fixed; }
thead th { font-weight: 400; font-size: 11.5px; color: var(--c-muted); text-align: right; padding: 7px 4px 7px 0; border-bottom: 1px solid var(--c-line-soft); white-space: nowrap; }
thead th:first-child { text-align: left; padding-left: 15px; }
tbody td { text-align: right; padding: 0 4px 0 0; height: 44px; border-bottom: 1px solid var(--c-line-soft); vertical-align: middle; font-family: var(--font-num); font-size: 12.5px; color: var(--c-text-2); white-space: nowrap; font-variant-numeric: tabular-nums; }
tbody td:first-child { text-align: left; font-family: var(--font-sans); padding-left: 15px; }
tbody td:last-child { padding-right: 12px; }
tbody tr { cursor: pointer; }
tbody tr:hover td { background: #f7faf8; }
tbody tr.sel td { background: #eff6f2; }
tbody tr.sel td:first-child { box-shadow: inset 3px 0 0 var(--c-pri); }
td.item .nm { display: flex; align-items: center; gap: 5px; font-size: 13px; font-weight: 600; color: var(--c-text); }
td.item .code { display: block; font-family: var(--font-num); font-size: 10.5px; color: var(--c-muted); }
.chartcard { padding: 10px 14px 6px; flex: 1; display: flex; flex-direction: column; min-height: 240px; }
.ch { display: flex; align-items: baseline; gap: 10px; }
.ch b { font-size: 13.5px; font-weight: 600; }
.ch span { font-size: 11px; color: var(--c-muted); }

.edit { padding: 13px 15px 12px; display: flex; flex-direction: column; overflow-y: auto; overflow-x: hidden; }
.ehead { display: flex; align-items: flex-start; gap: 8px; }
.ehead h3 { font-size: 16px; font-weight: 600; margin: 0; line-height: 1.3; }
.ehead .em { font-size: 11px; color: var(--c-muted); margin-top: 3px; }
.ehead .sr-tag { margin-left: auto; flex: none; margin-top: 2px; }
.form { margin-top: 12px; }
.row { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 10px; margin-bottom: 10px; }
.f { min-width: 0; }
.f label { display: block; font-size: 11px; color: var(--c-muted); margin-bottom: 4px; }
.box { display: flex; align-items: center; border: 1px solid var(--c-line); border-radius: var(--r-ctl); background: #fff; padding: 0 8px; height: 32px; gap: 4px; min-width: 0; }
.box:focus-within { border-color: var(--c-pri); }
.box input { flex: 1; width: 100%; min-width: 0; border: 0; outline: none; font: inherit; font-size: 13px; font-family: var(--font-num); color: var(--c-text); background: transparent; }
.box input:disabled { color: var(--c-muted); }
.box input[type='date'] { font-family: var(--font-num); font-size: 11.5px; padding: 0; }
.box .unit { font-size: 11px; color: var(--c-muted); white-space: nowrap; }
.box .z { font-size: 10.5px; color: var(--c-pri); background: var(--c-pri-soft); border-radius: 3px; padding: 0 4px; white-space: nowrap; font-family: var(--font-num); }
.zref { font-size: 10.5px; color: var(--c-muted); margin-top: 2px; }
.checks { margin-top: 10px; border-top: 1px dashed var(--c-line); padding-top: 8px; font-size: 11.5px; color: var(--c-text-2); line-height: 1.8; }
.checks b { color: var(--c-pri); margin-right: 5px; }
.checks .bad { color: var(--c-red); }
.checks .bad b { color: var(--c-red); }
.hint { margin: 8px 0 0; font-size: 10.5px; color: var(--c-muted); line-height: 1.6; background: var(--c-bg); border-radius: 4px; padding: 6px 8px; }
.acts { display: flex; gap: 8px; margin-top: 12px; }
.acts .btn.primary { flex: 1; }
.emeta { margin-top: 7px; font-size: 10px; color: #94a29b; line-height: 1.5; }
</style>
