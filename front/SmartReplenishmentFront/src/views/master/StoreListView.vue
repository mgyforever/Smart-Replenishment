<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import PageHeader from '@/components/PageHeader.vue'
import StatusTag from '@/components/StatusTag.vue'
import MasterNav from './components/MasterNav.vue'
import { useMasterAccess } from './useMasterAccess'
import {
  createStore,
  getAssortment,
  getSkus,
  getStores,
  saveAssortment,
  updateStore,
} from '@/api/master'
import {
  STATUS_LABEL,
  STORE_TYPE_LABEL,
  type SkuDto,
  type StoreDto,
  type StoreSaveRequest,
  type StoreType,
} from '@/types/master'
import './master.css'

const { canMaintain } = useMasterAccess()

function todayStr(): string {
  const d = new Date()
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`
}

const loading = ref(false)
const stores = ref<StoreDto[]>([])
const statusFilter = ref('')
const keyword = ref('')

const filteredStores = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  return stores.value.filter((s) => {
    const matchStatus = !statusFilter.value || s.status === statusFilter.value
    const matchKey =
      !key ||
      s.storeCode.toLowerCase().includes(key) ||
      s.storeName.toLowerCase().includes(key) ||
      s.city.toLowerCase().includes(key)
    return matchStatus && matchKey
  })
})

function labelOf(map: Record<string, string>, code: string): string {
  return map[code] ?? code
}

async function loadStores() {
  loading.value = true
  try {
    stores.value = await getStores()
  } finally {
    loading.value = false
  }
}

// ---------- 门店编辑 ----------
const storeDialog = ref(false)
const saving = ref(false)
const editingId = ref<number | null>(null)
const form = reactive<StoreSaveRequest>({
  storeCode: '',
  storeName: '',
  storeType: 'STANDARD',
  city: '上海',
  regionId: 'SH',
  openDate: todayStr(),
  status: 'ENABLED',
})

function resetForm() {
  Object.assign(form, {
    storeCode: '',
    storeName: '',
    storeType: 'STANDARD',
    city: '上海',
    regionId: 'SH',
    openDate: todayStr(),
    status: 'ENABLED',
  })
}

function openCreate() {
  editingId.value = null
  resetForm()
  storeDialog.value = true
}

function openEdit(row: StoreDto) {
  editingId.value = row.storeId
  Object.assign(form, {
    storeCode: row.storeCode,
    storeName: row.storeName,
    storeType: row.storeType,
    city: row.city,
    regionId: row.regionId,
    openDate: row.openDate,
    status: row.status,
  })
  storeDialog.value = true
}

async function submitStore() {
  if (!form.storeCode.trim() || !form.storeName.trim() || !form.city.trim() || !form.regionId.trim()) {
    ElMessage.warning('门店编码、门店名称、城市、区域不能为空')
    return
  }
  saving.value = true
  try {
    if (editingId.value) {
      await updateStore(editingId.value, { ...form })
      ElMessage.success('门店已更新')
    } else {
      await createStore({ ...form })
      ElMessage.success('门店已创建')
    }
    storeDialog.value = false
    await loadStores()
  } finally {
    saving.value = false
  }
}

// ---------- 在售清单 ----------
const assortDialog = ref(false)
const assortStore = ref<StoreDto | null>(null)
const assortDate = ref(todayStr())
const allSkus = ref<SkuDto[]>([])
const selectedSkuIds = ref<number[]>([])
const assortLoading = ref(false)
const assortSaving = ref(false)

async function openAssort(store: StoreDto) {
  assortStore.value = store
  assortDate.value = todayStr()
  assortDialog.value = true
  assortLoading.value = true
  try {
    const [skus, activeIds] = await Promise.all([
      getSkus({}),
      getAssortment(store.storeId, assortDate.value),
    ])
    allSkus.value = skus
    selectedSkuIds.value = activeIds
  } finally {
    assortLoading.value = false
  }
}

async function reloadAssort() {
  if (!assortStore.value) return
  assortLoading.value = true
  try {
    selectedSkuIds.value = await getAssortment(assortStore.value.storeId, assortDate.value)
  } finally {
    assortLoading.value = false
  }
}

function toggleSku(skuId: number, value: string | number | boolean) {
  if (value) {
    if (!selectedSkuIds.value.includes(skuId)) selectedSkuIds.value.push(skuId)
  } else {
    selectedSkuIds.value = selectedSkuIds.value.filter((id) => id !== skuId)
  }
}

async function submitAssort() {
  if (!assortStore.value) return
  const confirmed = await ElMessageBox.confirm(
    `将以 ${assortDate.value} 为生效起日，用本次勾选整体替换「${assortStore.value.storeName}」的在售清单；未勾选的 SKU 将从该日期起停售，历史区间不保留。`,
    '保存在售清单',
    { type: 'warning', confirmButtonText: '确认替换', cancelButtonText: '取消' },
  )
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return

  assortSaving.value = true
  try {
    await saveAssortment({
      storeId: assortStore.value.storeId,
      items: selectedSkuIds.value.map((skuId) => ({
        skuId,
        isOnSale: true,
        effectiveFrom: assortDate.value,
        effectiveTo: null,
      })),
    })
    ElMessage.success('在售清单已保存')
    assortDialog.value = false
  } finally {
    assortSaving.value = false
  }
}

onMounted(loadStores)
</script>

<template>
  <div class="master-page">
    <PageHeader title="门店管理" subtitle="维护门店档案与在售 SKU 清单；F2–F6 只读消费 F1 主数据。">
      <template #actions>
        <el-button @click="loadStores">刷新</el-button>
        <el-button v-if="canMaintain" type="primary" @click="openCreate">新增门店</el-button>
      </template>
    </PageHeader>
    <MasterNav />

    <div class="master-card">
      <div class="master-toolbar">
        <el-input v-model="keyword" placeholder="搜索门店编码 / 名称 / 城市" clearable style="width: 250px" />
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width: 120px">
          <el-option label="启用" value="ENABLED" />
          <el-option label="停用" value="DISABLED" />
        </el-select>
        <span class="master-muted">共 {{ filteredStores.length }} 家门店</span>
      </div>
    </div>

    <div class="master-card">
      <el-table v-loading="loading" :data="filteredStores" stripe style="width: 100%">
        <el-table-column prop="storeCode" label="门店编码" width="140" />
        <el-table-column prop="storeName" label="门店名称" min-width="160" />
        <el-table-column label="店型" width="100">
          <template #default="{ row }">{{ labelOf(STORE_TYPE_LABEL, row.storeType) }}</template>
        </el-table-column>
        <el-table-column prop="city" label="城市" width="90" />
        <el-table-column prop="regionId" label="区域" width="90" />
        <el-table-column prop="openDate" label="开业日期" width="110" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <StatusTag
              :text="labelOf(STATUS_LABEL, row.status)"
              :tone="row.status === 'ENABLED' ? 'success' : 'neutral'"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="canMaintain" label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="primary" @click="openAssort(row)">在售清单</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="master-empty">暂无门店数据</div>
        </template>
      </el-table>
    </div>

    <el-dialog v-model="storeDialog" :title="editingId ? '编辑门店' : '新增门店'" width="620px" destroy-on-close>
      <el-form label-position="top">
        <div class="master-form-grid">
          <el-form-item label="门店编码">
            <el-input v-model="form.storeCode" placeholder="如 S001" />
          </el-form-item>
          <el-form-item label="门店名称">
            <el-input v-model="form.storeName" placeholder="门店名称" />
          </el-form-item>
          <el-form-item label="店型">
            <el-select v-model="form.storeType" style="width: 100%">
              <el-option label="标准店" value="STANDARD" />
              <el-option label="旗舰店" value="FLAGSHIP" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="form.status" style="width: 100%">
              <el-option label="启用" value="ENABLED" />
              <el-option label="停用" value="DISABLED" />
            </el-select>
          </el-form-item>
          <el-form-item label="城市">
            <el-input v-model="form.city" />
          </el-form-item>
          <el-form-item label="区域">
            <el-input v-model="form.regionId" placeholder="如 SH" />
          </el-form-item>
          <el-form-item label="开业日期">
            <el-date-picker v-model="form.openDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="storeDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitStore">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assortDialog" title="在售 SKU 清单" width="880px" destroy-on-close>
      <div class="master-toolbar" style="margin-bottom: 12px">
        <b>{{ assortStore?.storeName }}</b>
        <span class="master-muted">生效日期</span>
        <el-date-picker
          v-model="assortDate"
          type="date"
          value-format="YYYY-MM-DD"
          style="width: 140px"
          @change="reloadAssort"
        />
        <span class="master-muted">勾选即在该日期起在售，未勾选即停售。</span>
      </div>
      <el-table v-loading="assortLoading" :data="allSkus" height="380" stripe>
        <el-table-column width="60">
          <template #default="{ row }">
            <el-checkbox
              :model-value="selectedSkuIds.includes(row.skuId)"
              :disabled="row.status !== 'ENABLED'"
              @change="toggleSku(row.skuId, $event)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="skuCode" label="SKU 编码" width="120" />
        <el-table-column prop="skuName" label="名称" min-width="140" />
        <el-table-column prop="baseUnit" label="基本单位" width="90" />
        <el-table-column prop="categoryCode" label="分类" width="100" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <StatusTag
              :text="labelOf(STATUS_LABEL, row.status)"
              :tone="row.status === 'ENABLED' ? 'success' : 'neutral'"
            />
          </template>
        </el-table-column>
      </el-table>
      <div class="master-muted" style="margin-top: 10px">
        已勾选 {{ selectedSkuIds.length }} 个 SKU。保存会整体替换该门店的在售清单记录。
      </div>
      <template #footer>
        <el-button @click="assortDialog = false">取消</el-button>
        <el-button type="primary" :loading="assortSaving" @click="submitAssort">保存清单</el-button>
      </template>
    </el-dialog>
  </div>
</template>
