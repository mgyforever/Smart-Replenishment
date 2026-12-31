<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import MasterNav from './components/MasterNav.vue'
import { useMasterAccess } from './useMasterAccess'
import {
  discardImportException,
  fixImportException,
  getImportExceptions,
  getStores,
  importSales,
  reimportSales,
} from '@/api/master'
import {
  IMPORT_ROW_LABEL,
  type ImportExceptionDto,
  type ImportResult,
  type ImportRowStatus,
  type StoreDto,
} from '@/types/master'
import './master.css'

const { canMaintain, canHandleException } = useMasterAccess()

function dateStr(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

function makeBatchNo(): string {
  const d = new Date()
  const date = dateStr(d).replace(/-/g, '')
  const time = `${String(d.getHours()).padStart(2, '0')}${String(d.getMinutes()).padStart(2, '0')}${String(
    d.getSeconds(),
  ).padStart(2, '0')}`
  return `POS-${date}-${time}`
}

const stores = ref<StoreDto[]>([])
const selectedStoreId = ref<number | null>(null)
const batchNo = ref(makeBatchNo())
const saleDate = ref(dateStr(new Date()))
const file = ref<File | null>(null)
const fileInput = ref<HTMLInputElement | null>(null)

const activeBatchNo = ref('')
const exceptionBatch = ref('')
const exceptions = ref<ImportExceptionDto[]>([])
const loading = ref(false)
const importing = ref(false)
const reimporting = ref(false)
const statsVisible = ref(false)
const reimportDone = ref(false)
const baseReceived = ref(0)
const baseSuccess = ref(0)
const pendingExceptions = ref(0)
const discardedCount = ref(0)
const lastResult = ref<ImportResult | null>(null)

const selectedStore = computed(() => stores.value.find((s) => s.storeId === selectedStoreId.value) ?? null)
const canReimport = computed(
  () =>
    Boolean(activeBatchNo.value) &&
    !reimporting.value &&
    !reimportDone.value &&
    exceptions.value.some((r) => r.rowStatus === 'FIXED'),
)
const fileSizeText = computed(() => {
  if (!file.value) return ''
  return `${(file.value.size / 1024).toFixed(1)} KB`
})

function rowLabel(status: string): string {
  return IMPORT_ROW_LABEL[status as ImportRowStatus] ?? status
}

function statusTone(status: string): 'warning' | 'success' | 'neutral' {
  if (status === 'OPEN') return 'warning'
  if (status === 'FIXED') return 'success'
  return 'neutral'
}

function prettyJson(text: string | null): string {
  if (!text) return ''
  try {
    return JSON.stringify(JSON.parse(text), null, 2)
  } catch {
    return text
  }
}

function formatPayload(text: string | null): string {
  if (!text) return '—'
  return text.length > 180 ? `${text.slice(0, 180)}…` : text
}

async function loadStores() {
  stores.value = await getStores()
  const first = stores.value.find((s) => s.status === 'ENABLED') ?? stores.value[0]
  if (first) selectedStoreId.value = first.storeId
}

async function loadExceptions() {
  loading.value = true
  try {
    const batch = exceptionBatch.value.trim()
    exceptions.value = await getImportExceptions(batch ? { batchNo: batch } : {})
  } finally {
    loading.value = false
  }
}

async function queryExceptions() {
  activeBatchNo.value = exceptionBatch.value.trim()
  reimportDone.value = false
  await loadExceptions()
}

function pickFile() {
  fileInput.value?.click()
}

function onFileChange(event: Event) {
  const target = event.target as HTMLInputElement
  const picked = target.files?.[0] ?? null
  if (!picked) {
    file.value = null
    return
  }
  if (!picked.name.toLowerCase().endsWith('.csv')) {
    ElMessage.warning('仅支持 .csv 文件')
    target.value = ''
    file.value = null
    return
  }
  if (picked.size > 10 * 1024 * 1024) {
    ElMessage.warning('文件不能超过 10MB')
    target.value = ''
    file.value = null
    return
  }
  file.value = picked
}

function resetTask() {
  file.value = null
  if (fileInput.value) fileInput.value.value = ''
  batchNo.value = makeBatchNo()
  saleDate.value = dateStr(new Date())
  lastResult.value = null
  statsVisible.value = false
  reimportDone.value = false
  baseReceived.value = 0
  baseSuccess.value = 0
  pendingExceptions.value = 0
  discardedCount.value = 0
  activeBatchNo.value = ''
  exceptionBatch.value = ''
  void loadExceptions()
}

async function startImport() {
  if (!file.value) {
    ElMessage.warning('请选择 POS CSV 文件')
    return
  }
  if (!selectedStoreId.value) {
    ElMessage.warning('请选择门店')
    return
  }
  if (!saleDate.value) {
    ElMessage.warning('请选择营业日')
    return
  }
  if (!batchNo.value.trim()) {
    ElMessage.warning('批次号不能为空')
    return
  }
  importing.value = true
  try {
    const res = await importSales(file.value, batchNo.value.trim(), selectedStoreId.value, saleDate.value)
    lastResult.value = res
    activeBatchNo.value = res.batchNo
    exceptionBatch.value = res.batchNo
    batchNo.value = res.batchNo
    statsVisible.value = true
    reimportDone.value = false
    baseReceived.value = res.received
    baseSuccess.value = res.success
    pendingExceptions.value = res.exception
    discardedCount.value = res.idempotent
      ? Math.max(0, res.received - res.success - res.exception)
      : 0
    await loadExceptions()
    if (res.idempotent) {
      ElMessage.warning('该批次已存在，未重复写入，显示的是该批次当前统计')
    } else {
      ElMessage.success(`导入完成：成功 ${res.success} 行，异常 ${res.exception} 行`)
    }
  } finally {
    importing.value = false
  }
}

async function reimport() {
  if (!activeBatchNo.value) {
    ElMessage.warning('请先导入一个批次')
    return
  }
  reimporting.value = true
  try {
    const res = await reimportSales(activeBatchNo.value)
    lastResult.value = res
    if (statsVisible.value) {
      baseSuccess.value += res.success
      pendingExceptions.value = Math.max(0, pendingExceptions.value - res.success)
    }
    reimportDone.value = true
    await loadExceptions()
    ElMessage.success(`本次重导 ${res.received} 行：成功 ${res.success} 行，异常 ${res.exception} 行`)
  } finally {
    reimporting.value = false
  }
}

const fixDialog = ref(false)
const fixTarget = ref<ImportExceptionDto | null>(null)
const fixText = ref('')
const fixing = ref(false)

function openFix(row: ImportExceptionDto) {
  if (row.rowStatus === 'DISCARDED') return
  fixTarget.value = row
  fixText.value = prettyJson(row.correctedPayload ?? row.rawPayload)
  fixDialog.value = true
}

async function submitFix() {
  if (!fixTarget.value) return
  let parsed: unknown
  try {
    parsed = JSON.parse(fixText.value)
  } catch {
    ElMessage.warning('修正内容必须是合法 JSON')
    return
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    ElMessage.warning('修正内容必须是 JSON 对象')
    return
  }
  fixing.value = true
  try {
    await fixImportException(fixTarget.value.exceptionId, parsed as Record<string, unknown>)
    ElMessage.success('已保存修正内容，请点击重新导入提交该批次')
    fixDialog.value = false
    reimportDone.value = false
    await loadExceptions()
  } finally {
    fixing.value = false
  }
}

async function discard(row: ImportExceptionDto) {
  if (row.rowStatus === 'DISCARDED') return
  const confirmed = await ElMessageBox.confirm(
    `确认丢弃批次 ${row.batchNo} 第 ${row.sourceRowNo} 行异常？丢弃后该行不会参与重导。`,
    '丢弃异常行',
    { type: 'warning', confirmButtonText: '确认丢弃', cancelButtonText: '取消' },
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await discardImportException(row.exceptionId)
  if (statsVisible.value && row.batchNo === activeBatchNo.value) {
    pendingExceptions.value = Math.max(0, pendingExceptions.value - 1)
    discardedCount.value += 1
  }
  if (row.rowStatus === 'FIXED') reimportDone.value = false
  ElMessage.success('已丢弃')
  await loadExceptions()
}

function downloadTemplate() {
  const storeCode = selectedStore.value?.storeCode ?? 'S001'
  const header = 'store_code,sku_code,sale_date,qty_sold,sales_amount,source_type,external_batch_no'
  const rows = [
    `${storeCode},SKU101,${saleDate.value || dateStr(new Date())},6.000,51.00,POS,EXT-001`,
    `${storeCode},SKU102,${saleDate.value || dateStr(new Date())},10.000,180.00,POS,EXT-001`,
  ]
  const blob = new Blob(['\uFEFF' + [header, ...rows].join('\r\n') + '\r\n'], {
    type: 'text/csv;charset=utf-8',
  })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'POS_销售导入模板.csv'
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(async () => {
  await loadStores()
  await loadExceptions()
})
</script>

<template>
  <div class="master-page">
    <PageHeader title="POS 销售数据导入" subtitle="按门店与营业日导入销售日快照；逐行追溯异常，修正后可按批次重新导入。">
      <template #actions>
        <el-button v-if="canMaintain" @click="downloadTemplate">下载模板</el-button>
        <el-button @click="loadExceptions">刷新异常</el-button>
      </template>
    </PageHeader>
    <MasterNav />

    <div v-if="canMaintain" class="master-card">
      <div class="master-section-title">
        导入任务
        <span class="master-muted">
          CSV 必需表头：store_code, sku_code, sale_date, qty_sold, sales_amount, source_type；external_batch_no 可选
        </span>
      </div>
      <div class="master-form-grid">
        <el-form-item label="门店">
          <el-select v-model="selectedStoreId" placeholder="选择门店" style="width: 100%">
            <el-option
              v-for="s in stores"
              :key="s.storeId"
              :label="`${s.storeName}（${s.storeCode}）`"
              :value="s.storeId"
              :disabled="s.status !== 'ENABLED'"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="营业日">
          <el-date-picker v-model="saleDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="批次号">
          <el-input v-model="batchNo" maxlength="40" placeholder="POS-YYYYMMDD-XXX" />
        </el-form-item>
        <el-form-item label="POS 文件">
          <div class="master-toolbar" style="width: 100%">
            <input ref="fileInput" type="file" accept=".csv,text/csv" hidden @change="onFileChange" />
            <el-button @click="pickFile">选择文件</el-button>
            <span v-if="file" class="master-muted">{{ file.name }} · {{ fileSizeText }}</span>
            <span v-else class="master-muted">仅支持 UTF-8 编码 .csv，≤ 10MB</span>
          </div>
        </el-form-item>
      </div>
      <div class="master-actions" style="justify-content: flex-end">
        <el-button @click="resetTask">重置</el-button>
        <el-button type="primary" :loading="importing" @click="startImport">开始导入</el-button>
      </div>
      <div class="master-muted" style="margin-top: 8px">
        批次号相同的导入不会重复写入；重复行、SKU 不存在/停用、门店不匹配、日期或数量非法等会写入异常表。
      </div>
    </div>

    <template v-if="statsVisible">
      <div class="master-stat-grid">
        <div class="master-stat">
          <div class="label">接收行数</div>
          <div class="value">{{ baseReceived }}</div>
          <div class="master-muted">CSV 数据行（不含表头）</div>
        </div>
        <div class="master-stat">
          <div class="label">成功写入</div>
          <div class="value ok">{{ baseSuccess }}</div>
          <div class="master-muted">已生成销售日快照</div>
        </div>
        <div class="master-stat">
          <div class="label">待处理异常</div>
          <div class="value warn">{{ pendingExceptions }}</div>
          <div class="master-muted">OPEN 或已修正待重导</div>
        </div>
        <div class="master-stat">
          <div class="label">已丢弃</div>
          <div class="value">{{ discardedCount }}</div>
          <div class="master-muted">不参与重导</div>
        </div>
      </div>
      <div v-if="lastResult" class="master-card">
        <div class="master-toolbar">
          <StatusTag :text="lastResult.idempotent ? '幂等返回' : '已处理'" :tone="lastResult.idempotent ? 'warning' : 'success'" />
          <span class="master-muted">
            批次 {{ lastResult.batchNo }}：本次接收 {{ lastResult.received }} 行，成功 {{ lastResult.success }} 行，异常
            {{ lastResult.exception }} 行
          </span>
          <div class="spacer"></div>
          <el-button v-if="canMaintain" type="primary" :loading="reimporting" :disabled="!canReimport" @click="reimport">
            重新导入
          </el-button>
        </div>
      </div>
    </template>

    <div v-if="!statsVisible && activeBatchNo && canMaintain" class="master-card">
      <div class="master-toolbar">
        <StatusTag text="已选批次" tone="neutral" />
        <span class="master-muted">批次 {{ activeBatchNo }}：修正异常后可重新导入</span>
        <div class="spacer"></div>
          <el-button v-if="canMaintain" type="primary" :loading="reimporting" :disabled="!canReimport" @click="reimport">
          重新导入
        </el-button>
      </div>
    </div>

    <div class="master-card">
      <div class="master-section-title" style="flex-wrap: wrap">
        异常清单
        <span class="master-muted">按异常批次追溯来源行</span>
        <div class="master-toolbar" style="margin-left: auto">
          <el-input
            v-model="exceptionBatch"
            placeholder="按批次筛选，如 POS-20261222-001"
            clearable
            style="width: 240px"
            @keyup.enter="queryExceptions"
          />
          <el-button @click="queryExceptions">查询批次</el-button>
          <el-button @click="activeBatchNo = ''; exceptionBatch = ''; queryExceptions()">全部异常</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="exceptions" stripe style="width: 100%">
        <el-table-column prop="sourceRowNo" label="来源行号" width="90" />
        <el-table-column prop="batchNo" label="批次" width="160" />
        <el-table-column prop="errorCode" label="错误码" width="150">
          <template #default="{ row }">
            <StatusTag :text="row.errorCode" tone="danger" />
          </template>
        </el-table-column>
        <el-table-column prop="errorMsg" label="错误说明" min-width="200" />
        <el-table-column label="原始/修正数据" min-width="260">
          <template #default="{ row }">
            <div class="master-mono">{{ formatPayload(row.correctedPayload ?? row.rawPayload) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <StatusTag :text="rowLabel(row.rowStatus)" :tone="statusTone(row.rowStatus)" />
          </template>
        </el-table-column>
        <el-table-column v-if="canHandleException" label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="row.rowStatus === 'DISCARDED'" @click="openFix(row)">
              修正
            </el-button>
            <el-button link type="danger" :disabled="row.rowStatus === 'DISCARDED'" @click="discard(row)">
              丢弃
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="master-empty">暂无异常记录</div>
        </template>
      </el-table>
      <div class="master-muted" style="margin-top: 8px">
        修正会把该行置为“已修正”；点击上方“重新导入”后，成功行写入快照，失败行回到“待修正”并保留原异常行数据。丢弃行不参与重导。
      </div>
    </div>

    <el-dialog v-model="fixDialog" title="修正异常行" width="760px" destroy-on-close>
      <template v-if="fixTarget">
        <div class="master-muted" style="margin-bottom: 8px">
          批次 {{ fixTarget.batchNo }} · 来源行 {{ fixTarget.sourceRowNo }} ·
          <b>{{ fixTarget.errorCode }}</b> {{ fixTarget.errorMsg }}
        </div>
        <div class="master-section-title">原始数据（只读）</div>
        <pre class="master-mono" style="background: #f7faf8; border: 1px solid var(--c-line); border-radius: 4px; padding: 10px; max-height: 130px; overflow: auto">{{
          prettyJson(fixTarget.rawPayload)
        }}</pre>
        <div class="master-section-title" style="margin-top: 12px">修正后的 JSON 对象</div>
        <el-input
          v-model="fixText"
          type="textarea"
          :rows="10"
          style="font-family: Consolas, monospace"
          placeholder='{"storeCode":"S001","skuCode":"SKU101",...}'
        />
        <div class="master-muted" style="margin-top: 6px">
          必须为 JSON 对象，长度不超过 500 字符；字段需包含 storeCode、skuCode、saleDate、qtySold、salesAmount、sourceType。
        </div>
      </template>
      <template #footer>
        <el-button @click="fixDialog = false">取消</el-button>
        <el-button type="primary" :loading="fixing" @click="submitFix">保存修正</el-button>
      </template>
    </el-dialog>
  </div>
</template>
