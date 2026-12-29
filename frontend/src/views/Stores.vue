<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  CircleCheck,
  EditPen,
  Location,
  Plus,
  Refresh,
  Search,
  Shop,
  WarningFilled,
} from '@element-plus/icons-vue'

import PageHeader from '@/components/PageHeader.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { createStoreApi, getStoresApi, updateStoreApi } from '@/api/masterData'
import { formatDateTime } from '@/utils/format'

const PAGE_SIZE = 8

const stores = ref([])
const loading = ref(false)
const loadError = ref('')
let loadRequestSeq = 0

const keyword = ref('')
const regionFilter = ref('')
const statusFilter = ref('')
const page = ref(1)

const dialogVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  code: '',
  name: '',
  region: '',
  address: '',
  managerName: '',
  phone: '',
  isActive: true,
})

const formRules = {
  code: [
    { required: true, message: '请输入门店编码', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]{2,20}$/,
      message: '门店编码须为 2–20 位字母、数字、下划线或短横线',
      trigger: 'blur',
    },
  ],
  name: [
    { required: true, message: '请输入门店名称', trigger: 'blur' },
    { min: 2, max: 50, message: '门店名称长度为 2–50 个字符', trigger: 'blur' },
  ],
  region: [
    { required: true, message: '请输入所属区域', trigger: 'blur' },
    { max: 30, message: '所属区域最多 30 个字符', trigger: 'blur' },
  ],
  address: [
    { required: true, message: '请输入门店地址', trigger: 'blur' },
    { max: 120, message: '门店地址最多 120 个字符', trigger: 'blur' },
  ],
  managerName: [
    { required: true, message: '请输入负责人姓名', trigger: 'blur' },
    { max: 30, message: '负责人姓名最多 30 个字符', trigger: 'blur' },
  ],
  phone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    {
      pattern: /^[0-9+\- ]{7,20}$/,
      message: '联系电话须为 7–20 位数字，可包含 +、短横线或空格',
      trigger: 'blur',
    },
  ],
}

const regionOptions = computed(() => {
  const regions = new Set(stores.value.map((store) => store.region).filter(Boolean))
  return Array.from(regions).sort((a, b) => a.localeCompare(b, 'zh-CN'))
})

const activeCount = computed(() => stores.value.filter((store) => store.isActive).length)
const inactiveCount = computed(() => stores.value.length - activeCount.value)

const filteredStores = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  return stores.value.filter((store) => {
    if (regionFilter.value && store.region !== regionFilter.value) return false
    if (statusFilter.value === 'active' && !store.isActive) return false
    if (statusFilter.value === 'inactive' && store.isActive) return false
    if (!text) return true
    const haystack = [store.name, store.code, store.region, store.managerName, store.address, store.phone]
      .filter(Boolean)
      .join(' ')
      .toLowerCase()
    return haystack.includes(text)
  })
})

const total = computed(() => filteredStores.value.length)
const totalPages = computed(() => Math.max(1, Math.ceil(total.value / PAGE_SIZE)))
const pagedStores = computed(() =>
  filteredStores.value.slice((page.value - 1) * PAGE_SIZE, page.value * PAGE_SIZE),
)

const hasActiveFilter = computed(
  () => Boolean(keyword.value.trim() || regionFilter.value || statusFilter.value),
)
const dialogTitle = computed(() => (editingId.value ? '编辑门店资料' : '新增门店'))

watch([keyword, regionFilter, statusFilter], () => {
  page.value = 1
})

watch(total, (count) => {
  const maxPage = Math.max(1, Math.ceil(count / PAGE_SIZE))
  if (page.value > maxPage) page.value = maxPage
})

function storeTone(region) {
  const tones = ['green', 'amber', 'terracotta', 'blue', 'neutral']
  const text = region || ''
  let hash = 0
  for (let index = 0; index < text.length; index += 1) {
    hash = (hash * 31 + text.charCodeAt(index)) % 997
  }
  return tones[hash % tones.length]
}

async function loadStores() {
  const seq = ++loadRequestSeq
  loading.value = true
  loadError.value = ''
  try {
    const result = await getStoresApi()
    if (seq !== loadRequestSeq) return
    stores.value = Array.isArray(result) ? result : []
  } catch (error) {
    if (seq !== loadRequestSeq) return
    stores.value = []
    loadError.value = error.message || '门店列表加载失败'
    ElMessage.error(loadError.value)
  } finally {
    if (seq === loadRequestSeq) loading.value = false
  }
}

function handleReset() {
  keyword.value = ''
  regionFilter.value = ''
  statusFilter.value = ''
}

function handlePageChange(value) {
  page.value = value
}

function resetForm() {
  form.code = ''
  form.name = ''
  form.region = ''
  form.address = ''
  form.managerName = ''
  form.phone = ''
  form.isActive = true
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
  requestAnimationFrame(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  editingId.value = row.id
  form.code = row.code || ''
  form.name = row.name || ''
  form.region = row.region || ''
  form.address = row.address || ''
  form.managerName = row.managerName || ''
  form.phone = row.phone || ''
  form.isActive = row.isActive !== false
  dialogVisible.value = true
  requestAnimationFrame(() => formRef.value?.clearValidate())
}

function handleDialogClosed() {
  editingId.value = null
  resetForm()
  formRef.value?.clearValidate()
}

async function submitForm() {
  if (!formRef.value || submitting.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const payload = {
    code: form.code.trim().toUpperCase(),
    name: form.name.trim(),
    region: form.region.trim(),
    address: form.address.trim(),
    managerName: form.managerName.trim(),
    phone: form.phone.trim(),
    isActive: Boolean(form.isActive),
  }
  const isEdit = Boolean(editingId.value)
  submitting.value = true
  try {
    if (isEdit) {
      await updateStoreApi(editingId.value, payload)
      ElMessage.success('门店资料已更新')
    } else {
      await createStoreApi(payload)
      ElMessage.success('门店已创建')
      page.value = 1
    }
    dialogVisible.value = false
    await loadStores()
  } catch (error) {
    ElMessage.error(error.message || (isEdit ? '更新门店失败' : '创建门店失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(loadStores)
</script>

<template>
  <div class="stores-page">
    <PageHeader
      eyebrow="Store Directory"
      title="门店档案"
      description="管理连锁门店的基础信息与营业状态。门店编码与名称全局唯一，停用后不再参与新的补货建议生成，历史数据仍会保留。"
    >
      <template #actions>
        <el-button :icon="Refresh" :loading="loading" @click="loadStores">刷新</el-button>
        <el-button type="primary" :icon="Plus" @click="openCreate">新增门店</el-button>
      </template>
    </PageHeader>

    <section class="store-overview" aria-label="门店概况">
      <div class="store-stat">
        <span class="store-stat__icon store-stat__icon--green"><el-icon :size="20"><Shop /></el-icon></span>
        <div>
          <strong>{{ stores.length }}</strong>
          <span>门店总数</span>
        </div>
        <em>覆盖 {{ regionOptions.length }} 个区域</em>
      </div>
      <div class="store-stat">
        <span class="store-stat__icon store-stat__icon--teal"><el-icon :size="20"><CircleCheck /></el-icon></span>
        <div>
          <strong>{{ activeCount }}</strong>
          <span>营业中门店</span>
        </div>
        <em>正常参与补货计算</em>
      </div>
      <div class="store-stat">
        <span class="store-stat__icon store-stat__icon--amber"><el-icon :size="20"><Location /></el-icon></span>
        <div>
          <strong>{{ inactiveCount }}</strong>
          <span>已停用门店</span>
        </div>
        <em>历史建议与调整记录保留</em>
      </div>
    </section>

    <section class="filter-bar store-filter" aria-label="门店筛选">
      <div class="filter-field filter-field--wide">
        <label>搜索门店</label>
        <el-input
          v-model="keyword"
          placeholder="门店名称、编码、区域、负责人或地址"
          :prefix-icon="Search"
          clearable
        />
      </div>
      <div class="filter-field">
        <label>所属区域</label>
        <el-select v-model="regionFilter" placeholder="全部区域" clearable>
          <el-option v-for="region in regionOptions" :key="region" :label="region" :value="region" />
        </el-select>
      </div>
      <div class="filter-field">
        <label>营业状态</label>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable>
          <el-option label="营业中" value="active" />
          <el-option label="已停用" value="inactive" />
        </el-select>
      </div>
      <div class="filter-actions">
        <el-button :icon="Refresh" :disabled="!hasActiveFilter" @click="handleReset">清空筛选</el-button>
      </div>
    </section>

    <el-alert
      v-if="loadError"
      class="list-alert"
      type="error"
      :title="loadError"
      :closable="false"
      show-icon
    >
      <template #default>
        <span>请确认后端服务可用后重试。</span>
      </template>
    </el-alert>

    <section class="data-card">
      <div class="data-card__head">
        <div>
          <h3>门店列表</h3>
          <p class="data-card__count">
            {{ hasActiveFilter ? '筛选结果' : '全部门店' }}
            <span class="count-divider"></span>
            共 <strong>{{ total }}</strong> 家
          </p>
        </div>
        <span class="data-card__legend">
          <i></i>
          点击“编辑”维护门店资料与营业状态
        </span>
      </div>

      <el-table v-loading="loading" :data="pagedStores" row-key="id" class="store-table">
        <el-table-column label="门店" min-width="220">
          <template #default="{ row }">
            <div class="store-cell">
              <span class="store-glyph" :class="`store-glyph--${storeTone(row.region)}`">
                {{ row.name?.slice(0, 1) || '店' }}
              </span>
              <div class="cell-main">
                <strong>{{ row.name }}</strong>
                <small><span class="cf-code">{{ row.code }}</span> · {{ row.region }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="负责人 / 联系电话" min-width="172">
          <template #default="{ row }">
            <div class="contact-cell">
              <strong>{{ row.managerName }}</strong>
              <span>{{ row.phone }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="门店地址" min-width="230" show-overflow-tooltip>
          <template #default="{ row }">
            <span class="address-text">{{ row.address }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="96">
          <template #default="{ row }">
            <StatusBadge
              :label="row.isActive ? '营业中' : '已停用'"
              :tone="row.isActive ? 'green' : 'neutral'"
              :dot="true"
            />
          </template>
        </el-table-column>
        <el-table-column label="最近更新" min-width="138">
          <template #default="{ row }">
            <span class="updated-at">{{ formatDateTime(row.updatedAt) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="92" fixed="right" align="right">
          <template #default="{ row }">
            <el-button link type="primary" class="row-action" :icon="EditPen" @click="openEdit(row)">
              编辑
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="table-empty">
            <span class="table-empty__icon">
              <el-icon :size="24">
                <WarningFilled v-if="loadError" />
                <Search v-else />
              </el-icon>
            </span>
            <strong>{{ loadError ? '门店列表暂时不可用' : hasActiveFilter ? '没有符合条件的门店' : '还没有门店档案' }}</strong>
            <p v-if="loadError">服务恢复后，点击页面右上角的“刷新”重新获取。</p>
            <p v-else-if="hasActiveFilter">试着调整关键词或清空筛选条件，查看全部门店。</p>
            <p v-else>点击右上角“新增门店”，录入第一家连锁门店的基础资料。</p>
          </div>
        </template>
      </el-table>

      <div class="table-footer">
        <span class="table-footer__hint">门店编码保存后会自动转为大写，且不可与已有门店重复。</span>
        <el-pagination
          :current-page="page"
          :page-size="PAGE_SIZE"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <el-dialog
      v-model="dialogVisible"
      class="store-dialog"
      :title="dialogTitle"
      width="640px"
      :close-on-click-modal="!submitting"
      :close-on-press-escape="!submitting"
      :show-close="!submitting"
      align-center
      @closed="handleDialogClosed"
    >
      <div class="dialog-intro">
        <span class="dialog-intro__icon"><el-icon :size="18"><Shop /></el-icon></span>
        <p>{{ editingId ? '调整门店基础资料或营业状态。历史补货建议、调整与审批记录不会被修改。' : '为新的连锁门店建立档案，后续即可为该门店生成补货建议。' }}</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="formRules" label-position="top" class="store-form">
        <div class="store-form-grid">
          <el-form-item label="门店编码" prop="code">
            <el-input
              v-model="form.code"
              placeholder="例如 SH-007"
              maxlength="20"
              :disabled="submitting"
              @input="form.code = form.code.toUpperCase()"
            />
          </el-form-item>
          <el-form-item label="门店名称" prop="name">
            <el-input v-model="form.name" placeholder="例如 鲜味小馆·徐家汇店" maxlength="50" :disabled="submitting" />
          </el-form-item>
          <el-form-item label="所属区域" prop="region">
            <el-input v-model="form.region" placeholder="例如 华东一区" maxlength="30" :disabled="submitting" />
          </el-form-item>
          <el-form-item label="负责人" prop="managerName">
            <el-input v-model="form.managerName" placeholder="请输入门店负责人姓名" maxlength="30" :disabled="submitting" />
          </el-form-item>
          <el-form-item label="联系电话" prop="phone">
            <el-input v-model="form.phone" placeholder="例如 021-5555 0107" maxlength="20" :disabled="submitting" />
          </el-form-item>
          <el-form-item label="营业状态">
            <div class="status-switch">
              <el-switch
                v-model="form.isActive"
                :disabled="submitting"
                active-text="营业中"
                inactive-text="已停用"
                inline-prompt
                style="--el-switch-on-color: #2d6a55; --el-switch-off-color: #b9c2bc"
              />
              <span>{{ form.isActive ? '正常参与补货建议生成' : '暂停生成新的补货建议' }}</span>
            </div>
          </el-form-item>
          <el-form-item label="门店地址" prop="address" class="span-2">
            <el-input
              v-model="form.address"
              type="textarea"
              :rows="2"
              resize="none"
              placeholder="请输入门店详细地址"
              maxlength="120"
              show-word-limit
              :disabled="submitting"
            />
          </el-form-item>
        </div>
      </el-form>
      <p class="dialog-note">保存前请确认门店编码、名称唯一；停用门店不会删除任何历史数据。</p>
      <template #footer>
        <div class="dialog-footer">
          <el-button :disabled="submitting" @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="submitForm">
            {{ submitting ? '正在保存...' : editingId ? '保存修改' : '创建门店' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.store-overview {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.store-stat {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 11px;
  padding: 15px 16px;
  border: 1px solid var(--cf-border-soft);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: var(--cf-shadow-xs);
}

.store-stat__icon {
  flex: none;
  width: 39px;
  height: 39px;
  display: grid;
  place-items: center;
  border-radius: 11px;
}

.store-stat__icon--green {
  color: #2d6a55;
  background: #e7f1eb;
}

.store-stat__icon--teal {
  color: #3e7485;
  background: #e9f2f5;
}

.store-stat__icon--amber {
  color: #a47739;
  background: #f7eddb;
}

.store-stat > div {
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.store-stat > div strong {
  font-family: var(--cf-font-numeric);
  font-size: 23px;
  font-weight: 600;
  line-height: 1.15;
  color: #254535;
}

.store-stat > div span {
  font-size: 11px;
  color: #88958e;
}

.store-stat > em {
  margin-left: auto;
  font-style: normal;
  font-size: 10px;
  color: #9ba59f;
  white-space: nowrap;
}

.store-filter {
  display: grid;
  grid-template-columns: minmax(0, 1.4fr) minmax(150px, 0.7fr) minmax(140px, 0.65fr) auto;
}

.list-alert {
  margin-bottom: 16px;
  border-radius: 12px;
}

.data-card__head {
  align-items: flex-end;
  padding-bottom: 16px;
}

.data-card__count {
  margin: 5px 0 0;
  color: #8a9690;
  font-size: 12px;
}

.count-divider {
  display: inline-block;
  width: 1px;
  height: 10px;
  margin: 0 8px;
  background: #d9dfd9;
  vertical-align: -1px;
}

.data-card__legend {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: #909b95;
}

.data-card__legend i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #5c9179;
}

.store-table {
  width: 100%;
}

.store-cell {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}

.store-glyph {
  flex: none;
  width: 38px;
  height: 38px;
  display: grid;
  place-items: center;
  border-radius: 12px;
  font-family: var(--cf-font-display);
  font-size: 17px;
  font-weight: 700;
}

.store-glyph--green {
  color: #2d6a55;
  background: #e7f1eb;
}

.store-glyph--amber {
  color: #986c32;
  background: #f7edd9;
}

.store-glyph--terracotta {
  color: #af5e41;
  background: #f8e7dd;
}

.store-glyph--blue {
  color: #51798d;
  background: #e8f0f4;
}

.store-glyph--neutral {
  color: #6d7d75;
  background: #eef1ed;
}

.store-cell .cell-main {
  gap: 3px;
}

.store-cell .cell-main strong {
  font-size: 12.5px;
}

.contact-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.contact-cell strong {
  font-size: 12px;
  font-weight: 600;
  color: #3c5447;
}

.contact-cell span {
  font-family: var(--cf-font-numeric);
  font-size: 11px;
  letter-spacing: 0.015em;
  color: #8a9891;
}

.address-text {
  display: block;
  overflow: hidden;
  font-size: 11.5px;
  line-height: 1.6;
  color: #6d7e75;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.updated-at {
  font-family: var(--cf-font-numeric);
  font-size: 11px;
  color: #8c9993;
  white-space: nowrap;
}

.row-action {
  padding: 4px 0;
  font-size: 12px;
  font-weight: 600;
}

.row-action :deep(.el-icon) {
  margin-right: 2px;
}

.table-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 38px 16px 34px;
  line-height: 1.6;
}

.table-empty__icon {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  margin-bottom: 11px;
  border-radius: 16px;
  color: #67907b;
  background: #edf4ef;
}

.table-empty strong {
  margin-bottom: 5px;
  font-family: var(--cf-font-display);
  font-size: 17px;
  color: #3c5548;
}

.table-empty p {
  max-width: 380px;
  margin: 0;
  font-size: 11.5px;
  line-height: 1.8;
  color: #95a19b;
}

/* ---------- Dialog ---------- */
.dialog-intro {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  margin-bottom: 17px;
  padding: 11px 12px;
  border-radius: 11px;
  background: #f4f8f4;
}

.dialog-intro__icon {
  flex: none;
  display: grid;
  place-items: center;
  margin-top: 1px;
  color: #4e836d;
}

.dialog-intro p {
  margin: 0;
  font-size: 11.5px;
  line-height: 1.75;
  color: #73877b;
}

.store-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.store-form-grid .span-2 {
  grid-column: 1 / -1;
}

.store-form :deep(.el-form-item) {
  margin-bottom: 17px;
}

.store-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  font-size: 12px;
}

.status-switch {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  width: 100%;
  min-height: 34px;
}

.status-switch span {
  font-size: 11px;
  color: #8a9891;
}

.dialog-note {
  margin: 1px 0 0;
  font-size: 10.5px;
  line-height: 1.65;
  color: #9aa49f;
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 960px) {
  .store-overview {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .store-stat:last-child {
    grid-column: 1 / -1;
  }

  .store-stat > em {
    margin-left: 0;
  }

  .store-filter {
    grid-template-columns: minmax(0, 1fr) minmax(140px, 0.7fr) minmax(130px, 0.65fr);
  }

  .store-filter .filter-actions {
    grid-column: 1 / -1;
    justify-content: flex-end;
  }
}

@media (max-width: 720px) {
  .store-overview {
    grid-template-columns: minmax(0, 1fr);
  }

  .store-stat:last-child {
    grid-column: auto;
  }

  .store-filter {
    grid-template-columns: minmax(0, 1fr);
  }

  .store-filter .filter-actions {
    grid-column: auto;
    justify-content: stretch;
  }

  .store-form-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }

  .store-form-grid .span-2 {
    grid-column: auto;
  }

  .data-card__legend {
    display: none;
  }
}
</style>

<style>
.store-dialog {
  max-width: calc(100vw - 28px);
  border-radius: 22px !important;
  overflow: hidden;
}

.store-dialog .el-dialog__header {
  padding: 22px 24px 8px;
  margin-right: 0;
}

.store-dialog .el-dialog__title {
  font-family: var(--cf-font-display);
  font-size: 22px !important;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: #1d3b30;
}

.store-dialog .el-dialog__body {
  padding: 10px 24px 8px;
}

.store-dialog .el-dialog__footer {
  padding: 13px 24px 20px;
  border-top: 1px solid #eef0eb;
}

@media (max-width: 560px) {
  .store-dialog .el-dialog__header {
    padding: 18px 18px 6px;
  }

  .store-dialog .el-dialog__body {
    padding: 8px 18px 6px;
  }

  .store-dialog .el-dialog__footer {
    padding: 13px 18px 18px;
  }
}
</style>
