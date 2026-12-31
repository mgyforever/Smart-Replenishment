<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import MasterNav from './components/MasterNav.vue'
import { useMasterAccess } from './useMasterAccess'
import {
  createCalendar,
  deleteCalendar,
  getCalendar,
  getStores,
  updateCalendar,
} from '@/api/master'
import {
  EVENT_TYPE_LABEL,
  type CalendarEventDto,
  type CalendarSaveRequest,
  type EventType,
  type StoreDto,
} from '@/types/master'
import './master.css'

const { canMaintain } = useMasterAccess()

function dateStr(d: Date): string {
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const today = dateStr(new Date())
const monthStart = today.slice(0, 8) + '01'

const stores = ref<StoreDto[]>([])
const selectedStoreId = ref<number | null>(null)
const fromDate = ref(monthStart)
const toDate = ref(today)
const events = ref<CalendarEventDto[]>([])
const loading = ref(false)

const storeMap = computed(() => {
  const map = new Map<number, StoreDto>()
  stores.value.forEach((s) => map.set(s.storeId, s))
  return map
})

function eventLabel(type: string): string {
  return EVENT_TYPE_LABEL[type as EventType] ?? type
}

async function loadStores() {
  stores.value = await getStores()
  const firstEnabled = stores.value.find((s) => s.status === 'ENABLED') ?? stores.value[0]
  if (firstEnabled) selectedStoreId.value = firstEnabled.storeId
}

async function loadEvents() {
  if (!selectedStoreId.value) {
    events.value = []
    return
  }
  loading.value = true
  try {
    events.value = await getCalendar(selectedStoreId.value, fromDate.value, toDate.value)
  } finally {
    loading.value = false
  }
}

async function reload() {
  await loadEvents()
}

const dialog = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const form = reactive<CalendarSaveRequest>({
  storeId: 0,
  eventDate: today,
  eventType: 'PROMO',
  eventName: '',
  upliftFactor: 1,
  note: null,
})

function openCreate() {
  if (!selectedStoreId.value) {
    ElMessage.warning('请先选择门店')
    return
  }
  editingId.value = null
  Object.assign(form, {
    storeId: selectedStoreId.value,
    eventDate: fromDate.value <= today && today <= toDate.value ? today : fromDate.value,
    eventType: 'PROMO',
    eventName: '',
    upliftFactor: 1,
    note: null,
  })
  dialog.value = true
}

function openEdit(row: CalendarEventDto) {
  editingId.value = row.calendarId
  Object.assign(form, {
    storeId: row.storeId,
    eventDate: row.eventDate,
    eventType: row.eventType,
    eventName: row.eventName,
    upliftFactor: row.upliftFactor,
    note: row.note,
  })
  dialog.value = true
}

async function submit() {
  if (!form.storeId) {
    ElMessage.warning('请选择门店')
    return
  }
  if (!form.eventName.trim()) {
    ElMessage.warning('事件名称不能为空')
    return
  }
  if (form.upliftFactor === null || form.upliftFactor === undefined || form.upliftFactor <= 0) {
    ElMessage.warning('销量提升系数必须大于 0')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateCalendar(editingId.value, { ...form })
      ElMessage.success('日历事件已更新')
    } else {
      await createCalendar({ ...form })
      ElMessage.success('日历事件已创建')
    }
    dialog.value = false
    if (form.storeId !== selectedStoreId.value) {
      selectedStoreId.value = form.storeId
    }
    await loadEvents()
  } finally {
    saving.value = false
  }
}

async function remove(row: CalendarEventDto) {
  const confirmed = await ElMessageBox.confirm(
    `删除 ${row.eventDate}「${row.eventName}」？删除后该日期不再参与 F2–F6 的销量预测。`,
    '删除日历事件',
    { type: 'warning', confirmButtonText: '确认删除', cancelButtonText: '取消' },
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  await deleteCalendar(row.calendarId)
  ElMessage.success('已删除')
  await loadEvents()
}

onMounted(async () => {
  await loadStores()
  await loadEvents()
})
</script>

<template>
  <div class="master-page">
    <PageHeader title="促销与团餐日历" subtitle="维护门店的促销、团餐与节假日事件，供需求预测与补货计算使用。">
      <template #actions>
        <el-button @click="reload">刷新</el-button>
        <el-button v-if="canMaintain" type="primary" @click="openCreate">新增事件</el-button>
      </template>
    </PageHeader>
    <MasterNav />

    <div class="master-card">
      <div class="master-toolbar">
        <el-select v-model="selectedStoreId" placeholder="选择门店" style="width: 220px" @change="loadEvents">
          <el-option
            v-for="s in stores"
            :key="s.storeId"
            :label="`${s.storeName}（${s.storeCode}）`"
            :value="s.storeId"
            :disabled="s.status !== 'ENABLED'"
          />
        </el-select>
        <span class="master-muted">日期范围</span>
        <el-date-picker v-model="fromDate" type="date" value-format="YYYY-MM-DD" style="width: 140px" />
        <span class="master-muted">至</span>
        <el-date-picker v-model="toDate" type="date" value-format="YYYY-MM-DD" style="width: 140px" />
        <el-button @click="loadEvents">查询</el-button>
        <span class="master-muted">共 {{ events.length }} 条事件</span>
      </div>
    </div>

    <div class="master-card">
      <el-table v-loading="loading" :data="events" stripe style="width: 100%">
        <el-table-column prop="eventDate" label="日期" width="120" />
        <el-table-column label="门店" min-width="150">
          <template #default="{ row }">
            {{ storeMap.get(row.storeId)?.storeName ?? `#${row.storeId}` }}
          </template>
        </el-table-column>
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <StatusTag
              :text="eventLabel(row.eventType)"
              :tone="row.eventType === 'PROMO' ? 'warning' : row.eventType === 'GROUP_MEAL' ? 'info' : 'success'"
            />
          </template>
        </el-table-column>
        <el-table-column prop="eventName" label="事件名称" min-width="170" />
        <el-table-column label="提升系数" width="110" align="right">
          <template #default="{ row }">
            <span class="num">{{ Number(row.upliftFactor).toFixed(2) }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="note" label="备注" min-width="180">
          <template #default="{ row }">{{ row.note || '—' }}</template>
        </el-table-column>
        <el-table-column v-if="canMaintain" label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="master-empty">当前门店在所选日期范围内暂无事件</div>
        </template>
      </el-table>
    </div>

    <el-dialog v-model="dialog" :title="editingId ? '编辑日历事件' : '新增日历事件'" width="620px" destroy-on-close>
      <el-form label-position="top">
        <div class="master-form-grid">
          <el-form-item label="门店">
            <el-select v-model="form.storeId" style="width: 100%">
              <el-option
                v-for="s in stores"
                :key="s.storeId"
                :label="`${s.storeName}（${s.storeCode}）`"
                :value="s.storeId"
                :disabled="s.status !== 'ENABLED'"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="日期">
            <el-date-picker v-model="form.eventDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
          <el-form-item label="类型">
            <el-select v-model="form.eventType" style="width: 100%">
              <el-option label="促销" value="PROMO" />
              <el-option label="团餐" value="GROUP_MEAL" />
              <el-option label="节假日" value="HOLIDAY" />
            </el-select>
          </el-form-item>
          <el-form-item label="销量提升系数">
            <el-input-number v-model="form.upliftFactor" :min="0.0001" :max="10" :step="0.1" :precision="2" style="width: 100%" />
          </el-form-item>
          <el-form-item label="事件名称" style="grid-column: 1 / -1">
            <el-input v-model="form.eventName" placeholder="如 周年庆满减、附近学校团餐" />
          </el-form-item>
          <el-form-item label="备注" style="grid-column: 1 / -1">
            <el-input v-model="form.note" type="textarea" :rows="2" placeholder="可空" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>
