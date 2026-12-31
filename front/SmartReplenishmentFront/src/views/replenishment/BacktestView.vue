<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatCard from '@/components/StatCard.vue'
import { useAppStore } from '@/stores/app'
import { createBacktest, listBacktests } from '@/api/replenishment'
import type { BacktestRecord } from '@/types/replenishment'

const app = useAppStore()

function fmtDate(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}
function shift(dateStr: string, days: number): string {
  const [y, m, d] = dateStr.split('-').map(Number)
  const dt = new Date(y ?? 2000, (m ?? 1) - 1, d ?? 1)
  dt.setDate(dt.getDate() + days)
  return fmtDate(dt)
}

const endDate = ref<string>(shift(fmtDate(new Date()), -1))
const startDate = ref<string>(shift(endDate.value, -28))
const loading = ref(false)
const running = ref(false)
const list = ref<BacktestRecord[]>([])
const error = ref('')

const latest = computed<BacktestRecord | null>(() => list.value[0] ?? null)
const latestMape = computed(() => (latest.value && latest.value.mape !== null ? `${(Number(latest.value.mape) * 100).toFixed(2)}` : '—'))
const latestBias = computed(() => {
  if (!latest.value || latest.value.bias === null) return '—'
  const b = Number(latest.value.bias) * 100
  return `${b > 0 ? '+' : ''}${b.toFixed(2)}`
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    list.value = await listBacktests(app.currentStoreId)
  } catch {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function onRun() {
  if (!startDate.value || !endDate.value) {
    ElMessage.warning('请选择回测开始与结束日期')
    return
  }
  if (startDate.value > endDate.value) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return
  }
  running.value = true
  try {
    const r = await createBacktest({ storeId: app.currentStoreId, startDate: startDate.value, endDate: endDate.value })
    ElMessage.success(`回测完成：MAPE ${(Number(r.mape ?? 0) * 100).toFixed(2)}%，样本 ${r.sampleCount} 条`)
    await load()
  } catch {
    // 错误提示由 request 拦截器统一弹出
  } finally {
    running.value = false
  }
}

function onShortcut() {
  const end = shift(fmtDate(new Date()), -1)
  endDate.value = end
  startDate.value = shift(end, -28)
}

const pct = (v: number | null, signed = false): string => {
  if (v === null || v === undefined) return '—'
  const n = Number(v) * 100
  return `${signed && n > 0 ? '+' : ''}${n.toFixed(2)}%`
}

watch(() => app.currentStoreId, () => {
  void load()
})

onMounted(() => {
  void load()
})
</script>

<template>
  <div class="page">
    <PageHeader title="回测记录" subtitle="滚动留出 4 周（最近 28 天）逐日比较预测与实际销量 · MAPE 只统计 actual > 0 的样本 · Bias = Σ(pred−actual)/Σactual">
      <template #actions>
        <input v-model="startDate" class="date-input" type="date" aria-label="开始日期" />
        <span class="tilde">至</span>
        <input v-model="endDate" class="date-input" type="date" aria-label="结束日期" />
        <button class="btn" type="button" @click="onShortcut">最近 4 周</button>
        <button class="btn primary" type="button" :disabled="running" @click="onRun">
          {{ running ? '回测中…' : '发起回测' }}
        </button>
      </template>
    </PageHeader>

    <div class="kpis">
      <StatCard label="回测次数" :value="list.length" unit="次" :note="`${app.currentStoreName} · 按时间倒序`" />
      <StatCard label="最近一次 MAPE" :value="latestMape" unit="%" :note="latest ? `${latest.startDate} ~ ${latest.endDate}` : '暂无记录'" />
      <StatCard label="最近一次 Bias" :value="latestBias" unit="%" :tone="latest && Number(latest.bias) > 0 ? 'warn' : 'default'"
        :note="latest ? `样本 ${latest.sampleCount} 条 · 模型 ${latest.modelVersion}` : '暂无记录'" />
      <StatCard label="最近回测时间" :value="latest ? latest.createdAt.slice(5, 16).replace('T', ' ') : '—'" note="只在算法服务可用时落库" />
    </div>

    <section class="card tablecard">
      <div class="chead">
        <b>回测记录</b>
        <span class="tag">分层 ALL</span>
        <span class="hint">预测方法：近 4 周加权移动平均（0.4/0.3/0.2/0.1）；训练窗口不足 28 天的 SKU 自动跳过</span>
      </div>
      <div v-if="loading && !list.length" class="empty"><p>加载中…</p></div>
      <div v-else-if="!list.length" class="empty">
        <p class="et">该门店还没有回测记录</p>
        <p class="es">选择区间（至少 28 天，且区间结束日前至少有 28 天销售历史）后点击「发起回测」。</p>
      </div>
      <table v-else>
        <colgroup>
          <col style="width: 190px"><col style="width: 70px"><col style="width: 78px">
          <col style="width: 90px"><col style="width: 90px"><col style="width: 76px"><col>
        </colgroup>
        <thead>
          <tr><th class="l">回测区间</th><th>分层</th><th>样本数</th><th>MAPE</th><th>Bias</th><th>模型</th><th class="l">记录时间</th></tr>
        </thead>
        <tbody>
          <tr v-for="r in list" :key="r.btId">
            <td class="l num">{{ r.startDate }} ~ {{ r.endDate }}</td>
            <td><span class="sr-tag neutral">{{ r.scope }}</span></td>
            <td>{{ r.sampleCount }}</td>
            <td>{{ pct(r.mape) }}</td>
            <td>{{ pct(r.bias, true) }}</td>
            <td>{{ r.modelVersion }}</td>
            <td class="l num">{{ r.createdAt.slice(0, 16).replace('T', ' ') }}</td>
          </tr>
        </tbody>
      </table>
      <div class="tfoot">
        口径（编码规范 §4.5）：MAPE = mean(|actual − pred| / actual)，仅统计 actual &gt; 0；Bias = Σ(pred − actual) / Σactual。MAPE / Bias 均为比例（0.0852 = 8.52%）。回测区间不能早于门店有销售历史的范围（演示数据从 2026-11-05 开始）。
      </div>
    </section>
  </div>
</template>

<style scoped>
.page { display: flex; flex-direction: column; height: 100%; min-height: 0; }
.date-input {
  font: inherit; font-size: 12.5px; height: 30px; padding: 0 8px; border: 1px solid var(--c-line);
  border-radius: var(--r-ctl); color: var(--c-text); background: #fff; outline: none;
}
.date-input:focus { border-color: var(--c-pri); }
.tilde { font-size: 12px; color: var(--c-muted); }
.btn {
  font-family: var(--font-sans); font-size: 12.5px; height: 30px; padding: 0 13px; border-radius: var(--r-ctl);
  border: 1px solid var(--c-line); background: #fff; color: var(--c-text-2); cursor: pointer; white-space: nowrap;
  display: inline-flex; align-items: center; justify-content: center; gap: 5px;
}
.btn:hover { border-color: #c5d2c9; color: var(--c-text); }
.btn.primary { background: var(--c-pri); border-color: var(--c-pri); color: #fff; font-weight: 600; }
.btn.primary:hover { background: var(--c-pri-d); }
.btn:disabled { opacity: 0.6; cursor: default; }
.kpis { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-top: 12px; flex: none; }
.card { background: var(--c-surface); border: 1px solid var(--c-line); border-radius: var(--r-card); }
.tablecard { margin-top: 12px; flex: 1; min-height: 0; display: flex; flex-direction: column; overflow: hidden; }
.chead { display: flex; align-items: center; gap: 8px; padding: 11px 14px 10px; border-bottom: 1px solid var(--c-line-soft); }
.chead b { font-size: 13.5px; font-weight: 600; }
.tag { font-size: 11px; color: var(--c-pri); background: var(--c-pri-soft); border-radius: 3px; padding: 1.5px 6px; line-height: 1.4; }
.chead .hint { margin-left: auto; font-size: 11px; color: var(--c-muted); }
.empty { padding: 44px 36px; text-align: center; }
.empty .et { font-size: 14px; font-weight: 600; }
.empty .es { margin: 8px auto 0; max-width: 480px; font-size: 12px; color: var(--c-muted); line-height: 1.8; }
table { width: 100%; border-collapse: collapse; table-layout: fixed; }
thead th { font-weight: 400; font-size: 11.5px; color: var(--c-muted); text-align: right; padding: 8px 12px 8px 0; border-bottom: 1px solid var(--c-line-soft); white-space: nowrap; }
thead th.l, td.l { text-align: left; padding-left: 15px; }
tbody td { text-align: right; padding: 0 12px 0 0; height: 40px; border-bottom: 1px solid var(--c-line-soft); font-family: var(--font-num); font-size: 12.5px; color: var(--c-text-2); white-space: nowrap; font-variant-numeric: tabular-nums; }
tbody td.l { font-family: var(--font-num); }
.tfoot { padding: 10px 15px; font-size: 11px; color: var(--c-muted); line-height: 1.6; margin-top: auto; }
</style>
