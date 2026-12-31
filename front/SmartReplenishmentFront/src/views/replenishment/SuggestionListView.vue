<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import type { EChartsOption } from 'echarts'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import BaseChart from '@/components/BaseChart.vue'
import { useAppStore } from '@/stores/app'
import { useAuthStore } from '@/stores/auth'
import { getSuggestions, listSalesDaily, recalculate } from '@/api/replenishment'
import type { SalesDaily, SuggestionCard, SuggestionItem } from '@/types/replenishment'

const app = useAppStore()
const auth = useAuthStore()

// ---------------------------------------------------------------- 日期工具
function fmtDate(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function todayShift(days: number): string {
  const d = new Date()
  d.setDate(d.getDate() + days)
  return fmtDate(d)
}
function shift(dateStr: string, days: number): string {
  const [y, m, d] = dateStr.split('-').map(Number)
  const dt = new Date(y ?? 2000, (m ?? 1) - 1, d ?? 1)
  dt.setDate(dt.getDate() + days)
  return fmtDate(dt)
}
function tick(d = new Date()): string {
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}:${String(d.getSeconds()).padStart(2, '0')}`
}

// ---------------------------------------------------------------- 状态
const sugDate = ref<string>(todayShift(1))
const loading = ref(false)
const recalculating = ref(false)
const loadError = ref('')
const card = ref<SuggestionCard | null>(null)
const selectedSkuId = ref<number | null>(null)
const history = ref<SalesDaily[]>([])
const yTotal = ref<number | null>(null)
const now = ref<Date>(new Date())
let timer: number | undefined

const items = computed<SuggestionItem[]>(() => card.value?.items ?? [])
const selected = computed<SuggestionItem | null>(
  () => items.value.find((i) => i.skuId === selectedSkuId.value) ?? items.value[0] ?? null,
)
const canRecalc = computed(() => ['ADMIN', 'PLANNER', 'SUPERVISOR', 'MANAGER'].includes(auth.user?.role ?? ''))
const storeName = computed(() => app.currentStoreName)

// ---------------------------------------------------------------- 数据加载
async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const res = await getSuggestions(app.currentStoreId, sugDate.value)
    card.value = res.suggestions[0] ?? null
    if (!card.value) {
      loadError.value = ''
    }
  } catch (e) {
    card.value = null
    const err = e as { response?: { status?: number; data?: { message?: string } } }
    const status = err?.response?.status
    if (status === 404) {
      loadError.value = ''
    } else {
      loadError.value = err?.response?.data?.message || '加载失败，请稍后重试'
      ElMessage.error(loadError.value)
    }
  } finally {
    loading.value = false
  }
  if (!selectedSkuId.value || !items.value.some((i) => i.skuId === selectedSkuId.value)) {
    selectedSkuId.value = items.value[0]?.skuId ?? null
  }
  await loadHistory()
  void loadYesterday()
}

async function loadHistory() {
  const it = selected.value
  if (!it) {
    history.value = []
    return
  }
  const from = shift(sugDate.value, -14)
  const to = shift(sugDate.value, -1)
  try {
    history.value = await listSalesDaily(app.currentStoreId, it.skuId, from, to)
  } catch {
    history.value = []
  }
}

async function loadYesterday() {
  const prev = shift(sugDate.value, -1)
  try {
    const res = await getSuggestions(app.currentStoreId, prev)
    const c = res.suggestions[0]
    yTotal.value = c ? c.items.reduce((s, i) => s + Number(i.suggestQty), 0) : null
  } catch {
    yTotal.value = null
  }
}

watch([() => app.currentStoreId, sugDate], () => {
  void load()
})
watch(selected, () => {
  void loadHistory()
})

onMounted(() => {
  void load()
  timer = window.setInterval(() => {
    now.value = new Date()
  }, 30000)
})
onBeforeUnmount(() => {
  if (timer) window.clearInterval(timer)
})

// ---------------------------------------------------------------- 操作
async function onRecalc() {
  if (recalculating.value || !canRecalc.value) return
  recalculating.value = true
  try {
    const r = await recalculate({ storeId: app.currentStoreId, sugDate: sugDate.value })
    ElMessage.success(`已生成 v${r.versionNo}（${r.itemCount} 条）`)
    await load()
  } catch {
    // 错误提示由 request 拦截器统一弹出
  } finally {
    recalculating.value = false
  }
}

function onAdopt(kind: string) {
  ElMessage.info(`「${kind}」需要订货单模块（F3）的接口，F3 接入后开放`)
}

function onExport() {
  if (!items.value.length) {
    ElMessage.info('当前没有可导出的建议')
    return
  }
  const header = ['SKU ID', '商品', '建议量', '单位', '预测量', '安全库存', '现有', '在途', '目标库存', '净需求', '建议区间', '置信度', '方法', '约束说明']
  const rows = items.value.map((i) => [
    i.skuId, i.skuName, i.suggestQty, i.baseUnit, i.forecastQty, i.safetyStock, i.availableQty, i.inTransitQty,
    i.targetStock, i.netDemand, `${i.suggestMin ?? 0}-${i.suggestMax ?? 0}`, i.confidence ?? '',
    i.forecastMethod ?? '', (i.constraintNote ?? '').replace(/[,\n]/g, ' '),
  ])
  const csv = '\ufeff' + [header, ...rows].map((r) => r.map((v) => `"${String(v).replace(/"/g, '""')}"`).join(',')).join('\r\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8' })
  const a = document.createElement('a')
  a.href = URL.createObjectURL(blob)
  a.download = `补货建议_${app.currentStoreId}_${sugDate.value}.csv`
  a.click()
  URL.revokeObjectURL(a.href)
}

// ---------------------------------------------------------------- 展示计算
const subtotal = computed(() => items.value.reduce((s, i) => s + Number(i.suggestQty), 0))
const diffText = computed(() => {
  if (yTotal.value === null) return '昨日暂无建议'
  const diff = subtotal.value - yTotal.value
  const sign = diff > 0 ? '+' : diff < 0 ? '−' : '±'
  return `较昨日 ${sign}${fmtNum(Math.abs(diff), 1)}`
})
const watchItems = computed(() => items.value.filter((i) => i.confidence !== '高' || i.algoDegraded))
const watchNote = computed(() => {
  if (!watchItems.value.length) return '全部高置信'
  return watchItems.value
    .slice(0, 2)
    .map((i) => `${i.skuName}·${i.algoDegraded ? '已降级' : i.forecastMethod === 'COLD_START' ? '冷启动' : i.confidence}`)
    .join('、')
})

const countdown = computed<string>(() => {
  const d = new Date(now.value)
  const target = new Date(d.getFullYear(), d.getMonth(), d.getDate(), 21, 0, 0)
  if (d.getTime() >= target.getTime()) target.setDate(target.getDate() + 1)
  const ms = target.getTime() - d.getTime()
  const h = Math.floor(ms / 3600000)
  const m = Math.floor((ms % 3600000) / 60000)
  return `${h}:${String(m).padStart(2, '0')}`
})
const ringPct = computed<number>(() => {
  const d = new Date(now.value)
  const target = new Date(d.getFullYear(), d.getMonth(), d.getDate(), 21, 0, 0)
  if (d.getTime() >= target.getTime()) target.setDate(target.getDate() + 1)
  const remaining = Math.max(0, target.getTime() - d.getTime())
  return Math.round(Math.min(100, Math.max(0, (1 - remaining / 86400000) * 100)))
})
const ringDash = computed(() => `${((ringPct.value / 100) * 113.1).toFixed(1)} 113.1`)

const modeLabel = computed(() => (card.value?.generateMode === 'MANUAL' ? '手动重算' : '定时生成'))
const methodLabel = (m: string | null): string => {
  switch (m) {
    case 'HW':
      return '指数平滑 + 星期因子'
    case 'WMA':
      return '加权移动平均（4 周）'
    case 'AVG4':
      return '近 4 周均值'
    case 'COLD_START':
      return '冷启动（同品类日均 × 0.9）'
    default:
      return m ?? '—'
  }
}
/** 标准正态分位 z 的近似（Acklam）：用于「安全库存」账本里展示 ⌈z × σ × √L⌉ */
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
const zOf = (sl: number | null): string => {
  if (sl === null) return '—'
  if (Math.abs(sl - 0.85) < 1e-6) return '1.036'
  if (Math.abs(sl - 0.90) < 1e-6) return '1.282'
  if (Math.abs(sl - 0.95) < 1e-6) return '1.645'
  if (Math.abs(sl - 0.975) < 1e-6) return '1.96'
  if (Math.abs(sl - 0.99) < 1e-6) return '2.33'
  return invNorm(sl).toFixed(2)
}

function fmtNum(v: number | string | null | undefined, digits = 2): string {
  if (v === null || v === undefined || v === '') return '—'
  const n = typeof v === 'number' ? v : Number(v)
  if (Number.isNaN(n)) return '—'
  return n.toFixed(digits)
}
function fmtQty(v: number | string | null | undefined): string {
  if (v === null || v === undefined) return '—'
  const n = Number(v)
  if (Number.isNaN(n)) return '—'
  return String(Math.round(n * 1000) / 1000)
}
function confClass(c: string | null): string {
  if (c === '高') return 'success'
  if (c === '中') return 'warning'
  if (c === '低') return 'danger'
  return 'neutral'
}
function pct(sl: number | null): string {
  if (sl === null) return '—'
  return `${Math.round(Number(sl) * 1000) / 10}%`
}
function cartonNote(it: SuggestionItem): string {
  if (Number(it.suggestQty) <= 0) return '库存可覆盖'
  const carton = Number(it.cartonQty ?? 1)
  const boxes = Number((Number(it.suggestQty) / carton).toFixed(2))
  return `${boxes} 箱 × ${fmtQty(carton)} ${it.baseUnit}`
}
function intervalText(it: SuggestionItem): string {
  if (Number(it.suggestQty) <= 0) return '—'
  return `${fmtQty(it.suggestMin ?? 0)}–${fmtQty(it.suggestMax ?? 0)}`
}

// 近 14 天销量 + 预测柱状图（ECharts）
const chartOption = computed<EChartsOption>(() => {
  const it = selected.value
  const days: string[] = []
  for (let i = 13; i >= 0; i--) days.push(shift(sugDate.value, -1 - i))
  const map = new Map(history.value.map((h) => [h.saleDate, Number(h.qtySold)]))
  const values = days.map((d) => map.get(d) ?? 0)
  const fc = it ? Number(it.forecastQty) : 0
  const maxV = Math.max(...values, fc, 1)
  type BarDatum = { value: number; itemStyle?: Record<string, string | number> }
  const data: BarDatum[] = values.map((v) => ({ value: v, itemStyle: { color: '#a9c9b8' } }))
  data.push({
    value: fc,
    itemStyle: { color: '#ffffff', borderColor: '#c4842f', borderWidth: 1.5, borderType: 'solid' },
  })
  const option = {
    animationDuration: 200,
    grid: { left: 30, right: 6, top: 14, bottom: 16 },
    tooltip: { trigger: 'axis', confine: true, textStyle: { fontSize: 11 } },
    xAxis: {
      type: 'category',
      data: [...days.map((d) => d.slice(5)), sugDate.value.slice(5)],
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#e1e7e2' } },
      axisLabel: { color: '#8b9a93', fontSize: 9, interval: 2 },
    },
    yAxis: {
      type: 'value',
      max: Math.ceil((maxV * 1.15) / 5) * 5,
      splitNumber: 2,
      axisLabel: { color: '#8b9a93', fontSize: 9 },
      splitLine: { lineStyle: { color: '#eef2ee' } },
    },
    series: [{ type: 'bar', data, barWidth: '62%' }],
  }
  return option as EChartsOption
})

// 库存构成条（现有 / 在途 / 建议）
const stack = computed(() => {
  const it = selected.value
  if (!it) return null
  const a = Number(it.availableQty)
  const t = Number(it.inTransitQty)
  const s = Number(it.suggestQty)
  const total = a + t + s
  return {
    total,
    availPct: total > 0 ? (a / total) * 100 : 0,
    transitPct: total > 0 ? (t / total) * 100 : 0,
    suggestPct: total > 0 ? (s / total) * 100 : 0,
    avail: a,
    transit: t,
    suggest: s,
    demand: Number(it.forecastQty),
  }
})
</script>

<template>
  <div class="page">
    <PageHeader title="补货建议" :subtitle="card ? `${modeLabel} · v${card.versionNo} · 发布 ${tick(new Date(card.publishedAt || card.createdAt))}` : '每日 22:00 自动生成次日建议；也可手动重算'">
      <template #actions>
        <input v-model="sugDate" class="date-input" type="date" aria-label="建议日期" />
        <button class="btn" type="button" @click="onExport">导出</button>
        <button class="btn primary" type="button" :disabled="recalculating || !canRecalc" @click="onRecalc">
          {{ recalculating ? '重算中…' : '手动重算' }}
        </button>
      </template>
    </PageHeader>

    <div class="kpis">
      <StatCard label="建议 SKU" :value="items.length" unit="条"
        :note="card ? `${storeName} · ${card.generateMode === 'MANUAL' ? '手动' : '定时'} v${card.versionNo}` : storeName" />
      <StatCard label="建议合计" :value="fmtNum(subtotal, 1)" unit="基本单位" :note="diffText" />
      <StatCard label="需留意" :value="watchItems.length" unit="条" :note="watchNote" :tone="watchItems.length ? 'warn' : 'default'" />
      <StatCard label="距 21:00 截单" :value="countdown" note="截单前可手动重算">
        <svg class="ring" viewBox="0 0 46 46" aria-hidden="true">
          <circle cx="23" cy="23" r="18" fill="none" stroke="#e7ece8" stroke-width="4" />
          <circle cx="23" cy="23" r="18" fill="none" stroke="#1e7a59" stroke-width="4" stroke-linecap="round"
            :stroke-dasharray="ringDash" transform="rotate(-90 23 23)" />
          <text x="23" y="27" text-anchor="middle" font-family="Bahnschrift" font-size="11" fill="#1d2c26">{{ ringPct }}%</text>
        </svg>
      </StatCard>
    </div>

    <div v-if="loading && !card" class="empty card"><p>加载中…</p></div>

    <div v-else-if="!card" class="empty card">
      <p class="et">{{ loadError || `该日期（${sugDate}）暂无补货建议` }}</p>
      <p class="es">每日 22:00 定时生成次日建议；也可点右上角「手动重算」立即生成（同店同日重跑会生成新版本，旧版保留）。</p>
      <button v-if="canRecalc && !loadError" class="btn primary" type="button" :disabled="recalculating" @click="onRecalc">
        {{ recalculating ? '生成中…' : '立即生成' }}
      </button>
    </div>

    <div v-else class="grid">
      <section class="card tablecard">
        <div class="chead">
          <b>建议明细</b>
          <span class="tag">{{ modeLabel }} · v{{ card.versionNo }}</span>
          <span v-if="items.some((i) => i.algoDegraded)" class="tag warn">算法降级</span>
          <span class="hint">点行查看右侧计算过程</span>
        </div>
        <table>
          <colgroup>
            <col><col style="width: 96px"><col style="width: 52px"><col style="width: 52px">
            <col style="width: 52px"><col style="width: 52px"><col style="width: 82px"><col style="width: 108px">
          </colgroup>
          <thead>
            <tr>
              <th>商品</th><th class="q">建议量</th><th>预测</th><th>安全</th><th>现有</th><th>在途</th><th>建议区间</th><th>置信度</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="it in items" :key="it.skuId" :class="{ sel: selected?.skuId === it.skuId }" @click="selectedSkuId = it.skuId">
              <td class="item">
                <span class="nm">{{ it.skuName }}
                  <span v-if="it.forecastMethod === 'COLD_START'" class="sr-tag neutral">冷启动</span>
                  <span v-if="it.algoDegraded" class="sr-tag warning">降级</span>
                </span>
                <span class="code">{{ it.categoryCode || '—' }}　{{ it.skuId }}</span>
              </td>
              <td class="q">
                <span class="v num" :class="{ zero: Number(it.suggestQty) <= 0 }">{{ fmtQty(it.suggestQty) }}<u>{{ it.baseUnit }}</u></span>
                <span class="pk">{{ cartonNote(it) }}</span>
              </td>
              <td>{{ fmtQty(it.forecastQty) }}</td>
              <td>{{ fmtQty(it.safetyStock) }}</td>
              <td>{{ fmtQty(it.availableQty) }}</td>
              <td>{{ fmtQty(it.inTransitQty) }}</td>
              <td>{{ intervalText(it) }}</td>
              <td class="cf"><span class="sr-tag" :class="confClass(it.confidence)">{{ it.confidence || '—' }}</span></td>
            </tr>
          </tbody>
        </table>
        <div class="tfoot">
          建议量 = 按箱规向上取整且不低于 MOQ（效期封顶后可能低于 MOQ）；置信度按有效样本周数：高 ≥ 8 周，中 4–7 周，低 = 冷启动。
        </div>
      </section>

      <aside v-if="selected" class="card why">
        <div class="whead">
          <div>
            <h3>{{ selected.skuName }}</h3>
            <div class="wm">
              SKU {{ selected.skuId }}　{{ selected.baseUnit }}　提前期 {{ selected.leadTimeDays ?? '—' }} 天　服务水平 {{ pct(selected.serviceLevel) }}
            </div>
          </div>
          <span class="sr-tag" :class="confClass(selected.confidence)">置信度 {{ selected.confidence || '—' }}</span>
        </div>

        <div class="wans">
          <div>
            <span class="k">建议量</span>
            <div class="v"><span class="num">{{ fmtQty(selected.suggestQty) }}</span><u>{{ selected.baseUnit }}</u></div>
          </div>
          <div class="r">
            <div><span class="k">建议区间</span><b class="num">{{ Number(selected.suggestQty) > 0 ? `${fmtQty(selected.suggestMin)}–${fmtQty(selected.suggestMax)}` : '—' }} {{ selected.baseUnit }}</b></div>
            <div><span class="k">目标库存</span><b class="num">{{ fmtQty(selected.targetStock) }} {{ selected.baseUnit }}</b></div>
          </div>
        </div>

        <div class="cbox">
          <div class="cbh">
            <span>近 14 天销量与预测</span>
            <span class="lg"><i class="sw act"></i>实际<i class="sw fc"></i>预测</span>
          </div>
          <BaseChart :option="chartOption" height="112px" />
        </div>

        <div v-if="stack" class="cbox">
          <div class="cbh"><span>库存构成</span><span class="lg">合计 {{ fmtQty(stack.total) }} {{ selected.baseUnit }}</span></div>
          <div class="stack">
            <span class="seg-now" :style="{ width: `${stack.availPct}%` }"></span>
            <span class="seg-tr" :style="{ width: `${stack.transitPct}%` }"></span>
            <span class="seg-sg" :style="{ width: `${stack.suggestPct}%` }"></span>
          </div>
          <div class="slg">
            <span><i class="seg-now"></i>现有 <b>{{ fmtQty(stack.avail) }}</b></span>
            <span><i class="seg-tr"></i>在途 <b>{{ fmtQty(stack.transit) }}</b></span>
            <span><i class="seg-sg"></i>建议 <b>{{ fmtQty(stack.suggest) }}</b></span>
            <span>需求 <b>{{ fmtQty(stack.demand) }}</b></span>
          </div>
        </div>

        <div class="ledger">
          <div class="lr">
            <span>预测量<em>{{ methodLabel(selected.forecastMethod) }} · 样本 近 {{ selected.sampleWeeks ?? 0 }} 周</em></span>
            <b>{{ fmtNum(selected.forecastQty, 1) }}</b>
          </div>
          <div class="lr">
            <span>安全库存<em>⌈{{ zOf(selected.serviceLevel) }} × {{ fmtNum(selected.sigma, 1) }} × √{{ selected.leadTimeDays ?? 0 }}⌉</em></span>
            <b>+ {{ fmtNum(selected.safetyStock, 1) }}</b>
          </div>
          <div class="lr">
            <span>净需求<em>{{ fmtQty(selected.targetStock) }} − {{ fmtQty(selected.availableQty) }} − {{ fmtQty(selected.inTransitQty) }}</em></span>
            <b>{{ fmtNum(selected.netDemand, 1) }}</b>
          </div>
          <div class="lr tot">
            <span>取整与 MOQ<em>箱规 {{ fmtQty(selected.cartonQty) }} {{ selected.baseUnit }}　MOQ {{ fmtQty(selected.moq) }} {{ selected.baseUnit }}</em></span>
            <b>{{ fmtQty(selected.suggestQty) }} {{ selected.baseUnit }}</b>
          </div>
        </div>
        <p class="note">{{ selected.constraintNote || '—' }}</p>

        <div class="wacts">
          <button class="btn primary" type="button" @click="onAdopt('采纳建议')">采纳建议</button>
          <button class="btn" type="button" @click="onAdopt('调整数量')">调整数量</button>
        </div>
        <div class="wmeta">
          {{ tick(new Date(card.createdAt)) }} 生成　模型 v1.0　{{ modeLabel }} · v{{ card.versionNo }}　采纳/调量需 F3 订货单接入
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; height: 100%; min-height: 0; }
.date-input {
  font: inherit; font-size: 12.5px; height: 30px; padding: 0 8px; border: 1px solid var(--c-line);
  border-radius: var(--r-ctl); color: var(--c-text); background: #fff; outline: none;
}
.date-input:focus { border-color: var(--c-pri); }
.btn {
  font-family: var(--font-sans); font-size: 12.5px; height: 30px; padding: 0 13px; border-radius: var(--r-ctl);
  border: 1px solid var(--c-line); background: #fff; color: var(--c-text-2); cursor: pointer; white-space: nowrap;
  display: inline-flex; align-items: center; justify-content: center; gap: 5px;
}
.btn:hover { border-color: #c5d2c9; color: var(--c-text); }
.btn.primary { background: var(--c-pri); border-color: var(--c-pri); color: #fff; font-weight: 600; letter-spacing: 0.3px; }
.btn.primary:hover { background: var(--c-pri-d); border-color: var(--c-pri-d); }
.btn:disabled { opacity: 0.6; cursor: default; }
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-top: 12px; flex: none; }
.ring { width: 46px; height: 46px; }
.grid { flex: 1; min-height: 0; display: grid; grid-template-columns: minmax(0, 1fr) 330px; gap: 12px; margin-top: 12px; }
.card { background: var(--c-surface); border: 1px solid var(--c-line); border-radius: var(--r-card); min-height: 0; }
.empty { margin-top: 12px; padding: 40px 36px; text-align: center; }
.empty .et { font-size: 14px; font-weight: 600; }
.empty .es { margin: 8px auto 16px; max-width: 460px; font-size: 12px; color: var(--c-muted); line-height: 1.8; }

.tablecard { display: flex; flex-direction: column; overflow: hidden; }
.chead { display: flex; align-items: center; gap: 8px; padding: 11px 14px 10px; border-bottom: 1px solid var(--c-line-soft); flex: none; }
.chead b { font-size: 13.5px; font-weight: 600; }
.tag { font-size: 11px; color: var(--c-pri); background: var(--c-pri-soft); border-radius: 3px; padding: 1.5px 6px; line-height: 1.4; }
.tag.warn { color: var(--c-amber); background: var(--c-amber-soft); }
.chead .hint { margin-left: auto; font-size: 11px; color: var(--c-muted); }
table { width: 100%; border-collapse: collapse; table-layout: fixed; }
thead th { font-weight: 400; font-size: 11.5px; color: var(--c-muted); text-align: right; padding: 7px 4px 7px 0; border-bottom: 1px solid var(--c-line-soft); white-space: nowrap; }
thead th:first-child { text-align: left; padding-left: 15px; }
thead th.q { text-align: left; padding-left: 4px; }
tbody td { text-align: right; padding: 0 4px 0 0; height: 48px; border-bottom: 1px solid var(--c-line-soft); vertical-align: middle; font-family: var(--font-num); font-size: 13px; color: var(--c-text-2); white-space: nowrap; font-variant-numeric: tabular-nums; }
tbody td:first-child { text-align: left; font-family: var(--font-sans); padding-left: 15px; }
tbody tr { cursor: pointer; }
tbody tr:hover td { background: #f7faf8; }
tbody tr.sel td { background: #eff6f2; }
tbody tr.sel td:first-child { box-shadow: inset 3px 0 0 var(--c-pri); }
td.item .nm { display: flex; align-items: center; gap: 5px; font-size: 13px; font-weight: 600; color: var(--c-text); line-height: 1.35; }
td.item .code { display: block; font-family: var(--font-num); font-size: 10.5px; color: var(--c-muted); letter-spacing: 0.2px; }
td.q { text-align: left; padding-left: 4px; }
td.q .v { font-family: var(--font-num); font-size: 14.5px; font-weight: 600; color: var(--c-text); }
td.q .v.zero { color: var(--c-muted); font-weight: 400; }
td.q .v u { text-decoration: none; font-family: var(--font-sans); font-size: 10.5px; font-weight: 400; color: var(--c-muted); margin-left: 2px; }
td.q .pk { display: block; font-size: 10.5px; color: var(--c-muted); line-height: 1.35; }
td.cf .sr-tag + .sr-tag { margin-left: 3px; }
.tfoot { padding: 8px 15px; font-size: 11px; color: var(--c-muted); line-height: 1.55; margin-top: auto; }

.why { padding: 13px 15px 12px; display: flex; flex-direction: column; overflow-y: auto; }
.whead { display: flex; align-items: flex-start; gap: 8px; }
.whead h3 { font-size: 16px; font-weight: 600; margin: 0; line-height: 1.3; letter-spacing: 0.3px; }
.whead .wm { font-size: 11px; color: var(--c-muted); margin-top: 3px; }
.whead .sr-tag { margin-left: auto; flex: none; margin-top: 2px; }
.wans { display: flex; justify-content: space-between; align-items: flex-end; margin-top: 6px; padding-bottom: 6px; border-bottom: 1px solid var(--c-line-soft); }
.wans .k { display: block; font-size: 11px; color: var(--c-muted); }
.wans .v { font-family: var(--font-num); font-size: 30px; font-weight: 600; line-height: 1.05; margin-top: 2px; color: var(--c-text); letter-spacing: -0.3px; }
.wans .v u { text-decoration: none; font-family: var(--font-sans); font-size: 12.5px; font-weight: 400; color: var(--c-text-2); margin-left: 3px; }
.wans .r { text-align: right; }
.wans .r div + div { margin-top: 5px; }
.wans .r b { font-family: var(--font-num); font-size: 13.5px; font-weight: 600; color: var(--c-text); }
.cbox { margin-top: 7px; border: 1px solid var(--c-line-soft); background: #fafcfb; border-radius: 5px; padding: 7px 10px 5px; }
.cbh { display: flex; align-items: center; gap: 8px; font-size: 11px; color: var(--c-muted); }
.cbh .lg { margin-left: auto; display: flex; align-items: center; gap: 4px; font-size: 10.5px; }
.cbh .sw { display: inline-block; width: 8px; height: 8px; border-radius: 1.5px; margin-left: 7px; }
.sw.act { background: #a9c9b8; }
.sw.fc { background: #fff; border: 1.5px solid var(--c-amber); }
.stack { display: flex; height: 12px; border-radius: 2px; overflow: hidden; margin-top: 8px; background: #eef2ee; }
.stack span { display: block; height: 100%; }
.seg-now { background: #2f8a66; }
.seg-tr { background: #9cc7b3; }
.seg-sg { background: #d6a252; }
.slg { display: flex; gap: 12px; margin-top: 6px; font-size: 10.5px; color: var(--c-muted); white-space: nowrap; }
.slg i { display: inline-block; width: 7px; height: 7px; border-radius: 1.5px; margin-right: 4px; vertical-align: 0; }
.slg b { font-family: var(--font-num); color: var(--c-text-2); font-weight: 600; }
.ledger { margin-top: 7px; }
.lr { display: flex; align-items: baseline; justify-content: space-between; gap: 8px; padding: 2.5px 0; border-bottom: 1px dotted var(--c-line); font-size: 12px; color: var(--c-text-2); }
.lr em { font-style: normal; font-size: 10.5px; color: var(--c-muted); margin-left: 6px; }
.lr b { font-family: var(--font-num); font-size: 12.5px; font-weight: 500; color: var(--c-text); white-space: nowrap; font-variant-numeric: tabular-nums; }
.lr.tot { border-bottom: 0; padding-top: 4px; }
.lr.tot b { font-weight: 600; }
.note { margin: 5px 0 0; font-size: 10.5px; color: var(--c-muted); line-height: 1.5; }
.wacts { display: flex; align-items: center; gap: 8px; margin-top: auto; padding-top: 8px; }
.wacts .btn.primary { flex: 0 0 110px; }
.wmeta { margin-top: 5px; font-size: 10px; color: #94a29b; letter-spacing: 0.1px; }
</style>
