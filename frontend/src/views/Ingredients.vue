<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  EditPen,
  Food,
  Plus,
  Refresh,
  Search,
  Van,
  WarningFilled,
} from '@element-plus/icons-vue'

import PageHeader from '@/components/PageHeader.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import {
  createIngredientApi,
  getIngredientsApi,
  getSuppliersApi,
  updateIngredientApi,
} from '@/api/masterData'
import { useAuthStore } from '@/stores/auth'
import { CATEGORY_OPTIONS, STORAGE_TYPES, UNIT_OPTIONS } from '@/utils/constants'
import { formatMoney, formatQty } from '@/utils/format'

const auth = useAuthStore()

const query = reactive({
  keyword: '',
  category: '',
  active: '',
})
const pagination = reactive({ page: 1, size: 10, total: 0, pages: 0 })
const rows = ref([])
const loading = ref(false)
const listError = ref('')
let listRequestSeq = 0

const suppliers = ref([])
const suppliersLoading = ref(false)
const supplierError = ref('')

const dialogVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const form = reactive({
  skuCode: '',
  name: '',
  category: '',
  unit: '千克',
  shelfLifeDays: 7,
  storageType: 'AMBIENT',
  description: '',
  isActive: true,
  supplierId: null,
  boxSpec: 1,
  moqBoxes: 1,
  leadTimeDays: 3,
  unitPrice: null,
})

const formRules = {
  skuCode: [
    { required: true, message: '请输入食材编码', trigger: 'blur' },
    {
      pattern: /^[A-Za-z0-9_-]{2,24}$/,
      message: '食材编码须为 2–24 位字母、数字、下划线或短横线',
      trigger: 'blur',
    },
  ],
  name: [
    { required: true, message: '请输入食材名称', trigger: 'blur' },
    { max: 60, message: '食材名称最多 60 个字符', trigger: 'blur' },
  ],
  category: [{ required: true, message: '请选择食材分类', trigger: 'change' }],
  unit: [
    { required: true, message: '请选择或输入计量单位', trigger: 'change' },
    { max: 10, message: '计量单位最多 10 个字符', trigger: 'blur' },
  ],
  shelfLifeDays: [
    { required: true, message: '请输入保质期', trigger: ['blur', 'change'] },
    { type: 'number', min: 1, max: 3650, message: '保质期须为 1–3650 天', trigger: ['blur', 'change'] },
  ],
  storageType: [{ required: true, message: '请选择存储方式', trigger: 'change' }],
  description: [{ max: 200, message: '食材说明最多 200 个字符', trigger: 'blur' }],
  supplierId: [{ required: true, message: '请选择供应商', trigger: 'change' }],
  boxSpec: [
    { required: true, message: '请输入箱规', trigger: ['blur', 'change'] },
    { type: 'number', min: 0.01, max: 99999999.99, message: '箱规须大于 0 且不超过 99999999.99', trigger: ['blur', 'change'] },
  ],
  moqBoxes: [
    { required: true, message: '请输入最小起订箱数', trigger: ['blur', 'change'] },
    { type: 'number', min: 1, max: 10000, message: '最小起订箱数须为 1–10000 箱', trigger: ['blur', 'change'] },
  ],
  leadTimeDays: [
    { required: true, message: '请输入采购提前期', trigger: ['blur', 'change'] },
    { type: 'number', min: 0, max: 365, message: '采购提前期须为 0–365 天', trigger: ['blur', 'change'] },
  ],
  unitPrice: [
    { required: true, message: '请输入采购单价', trigger: ['blur', 'change'] },
    { type: 'number', min: 0, max: 99999999.99, message: '采购单价须为 0–99999999.99', trigger: ['blur', 'change'] },
  ],
}

const categoryTones = {
  蔬菜: 'green',
  肉禽: 'terracotta',
  米面粮油: 'amber',
  调味品: 'terracotta',
  乳制品: 'blue',
  冷冻食材: 'blue',
}

const dialogTitle = computed(() => (editingId.value ? '编辑食材与供货条款' : '新增食材'))
const hasActiveFilter = computed(
  () => Boolean(query.keyword.trim() || query.category || query.active),
)
const activeSuppliers = computed(() => suppliers.value.filter((supplier) => supplier.isActive !== false))

function categoryTone(category) {
  return categoryTones[category] || 'neutral'
}

function buildParams() {
  const params = { page: pagination.page, size: pagination.size }
  if (query.keyword.trim()) params.keyword = query.keyword.trim()
  if (query.category) params.category = query.category
  if (query.active !== '') params.active = query.active === 'true'
  return params
}

async function loadList() {
  const seq = ++listRequestSeq
  loading.value = true
  listError.value = ''
  try {
    const result = await getIngredientsApi(buildParams())
    if (seq !== listRequestSeq) return
    const records = result.records || []
    const total = Number(result.total) || 0
    const pages = Number(result.pages) || 0
    if (records.length === 0 && total > 0 && pagination.page > pages && pages > 0) {
      pagination.page = pages
      await loadList()
      return
    }
    rows.value = records
    pagination.total = total
    pagination.pages = pages
  } catch (error) {
    if (seq !== listRequestSeq) return
    rows.value = []
    pagination.total = 0
    pagination.pages = 0
    listError.value = error.message || '食材档案加载失败'
    ElMessage.error(listError.value)
  } finally {
    if (seq === listRequestSeq) loading.value = false
  }
}

async function loadSuppliers() {
  suppliersLoading.value = true
  supplierError.value = ''
  try {
    const result = await getSuppliersApi()
    suppliers.value = Array.isArray(result) ? result : []
  } catch (error) {
    suppliers.value = []
    supplierError.value = error.message || '供应商列表加载失败'
  } finally {
    suppliersLoading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  loadList()
}

function handleReset() {
  query.keyword = ''
  query.category = ''
  query.active = ''
  pagination.page = 1
  loadList()
}

function handlePageChange(page) {
  pagination.page = page
  loadList()
}

function resetForm() {
  form.skuCode = ''
  form.name = ''
  form.category = ''
  form.unit = '千克'
  form.shelfLifeDays = 7
  form.storageType = 'AMBIENT'
  form.description = ''
  form.isActive = true
  form.supplierId = null
  form.boxSpec = 1
  form.moqBoxes = 1
  form.leadTimeDays = 3
  form.unitPrice = null
}

function clearFormValidation() {
  nextTick(() => formRef.value?.clearValidate())
}

function openCreate() {
  editingId.value = null
  resetForm()
  dialogVisible.value = true
  clearFormValidation()
}

function openEdit(row) {
  editingId.value = row.id
  form.skuCode = row.skuCode || ''
  form.name = row.name || ''
  form.category = row.category || ''
  form.unit = row.unit || '千克'
  form.shelfLifeDays = row.shelfLifeDays == null ? null : Number(row.shelfLifeDays)
  form.storageType = row.storageType || 'AMBIENT'
  form.description = row.description || ''
  form.isActive = row.isActive !== false
  form.supplierId = row.supplierId == null ? null : Number(row.supplierId)
  form.boxSpec = row.boxSpec == null ? null : Number(row.boxSpec)
  form.moqBoxes = row.moqBoxes == null ? null : Number(row.moqBoxes)
  form.leadTimeDays = row.leadTimeDays == null ? null : Number(row.leadTimeDays)
  form.unitPrice = row.unitPrice == null ? null : Number(row.unitPrice)
  dialogVisible.value = true
  clearFormValidation()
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
    skuCode: form.skuCode.trim().toUpperCase(),
    name: form.name.trim(),
    category: form.category,
    unit: form.unit.trim(),
    shelfLifeDays: Number(form.shelfLifeDays),
    storageType: form.storageType,
    description: form.description.trim(),
    isActive: Boolean(form.isActive),
    supplierId: Number(form.supplierId),
    boxSpec: Number(form.boxSpec),
    moqBoxes: Number(form.moqBoxes),
    leadTimeDays: Number(form.leadTimeDays),
    unitPrice: Number(form.unitPrice),
  }
  const isEdit = Boolean(editingId.value)
  submitting.value = true
  try {
    if (isEdit) {
      await updateIngredientApi(editingId.value, payload)
      ElMessage.success('食材档案与供货条款已更新')
    } else {
      await createIngredientApi(payload)
      ElMessage.success('食材档案已创建')
    }
    dialogVisible.value = false
    await loadList()
  } catch (error) {
    ElMessage.error(error.message || (isEdit ? '更新食材失败' : '创建食材失败'))
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadList()
  if (auth.isAdmin) loadSuppliers()
})
</script>

<template>
  <div class="ingredients-page">
    <PageHeader
      eyebrow="Ingredient Master"
      title="食材档案"
      description="集中维护食材的分类、计量、保质期与供货条款。箱规、起订量、采购提前期和单价会直接参与补货建议计算，请保持信息准确。"
    >
      <template #actions>
        <el-button :icon="Refresh" :loading="loading" @click="loadList">刷新</el-button>
        <el-button v-if="auth.isAdmin" type="primary" :icon="Plus" @click="openCreate">新增食材</el-button>
      </template>
    </PageHeader>

    <section class="ingredient-tip">
      <span class="ingredient-tip__icon"><el-icon :size="19"><Food /></el-icon></span>
      <p>
        <strong>供货条款影响建议数量与采购金额。</strong>
        系统按箱规把净需求向上取整，并保证不少于最小起订箱数；箱规、起订量与单价会在每条补货建议的计算依据中展示。
      </p>
      <span v-if="!auth.isAdmin" class="ingredient-tip__role">仅管理员可以维护食材档案</span>
    </section>

    <section class="filter-bar ingredient-filter" aria-label="食材档案筛选">
      <div class="filter-field filter-field--wide">
        <label>食材关键词</label>
        <el-input
          v-model="query.keyword"
          placeholder="搜索食材名称或编码"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
        />
      </div>
      <div class="filter-field">
        <label>食材分类</label>
        <el-select v-model="query.category" placeholder="全部分类" clearable>
          <el-option v-for="category in CATEGORY_OPTIONS" :key="category" :label="category" :value="category" />
        </el-select>
      </div>
      <div class="filter-field">
        <label>启用状态</label>
        <el-select v-model="query.active" placeholder="全部状态" clearable>
          <el-option label="启用中" value="true" />
          <el-option label="已停用" value="false" />
        </el-select>
      </div>
      <div class="filter-actions">
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" :disabled="!hasActiveFilter" @click="handleReset">重置</el-button>
      </div>
    </section>

    <el-alert
      v-if="listError"
      class="list-alert"
      type="error"
      :title="listError"
      :closable="false"
      show-icon
    />

    <section class="data-card">
      <div class="data-card__head">
        <div>
          <h3>食材清单</h3>
          <p class="data-card__count">
            {{ hasActiveFilter ? '筛选结果' : '全部食材' }}
            <span class="count-divider"></span>
            共 <strong>{{ pagination.total }}</strong> 项
          </p>
        </div>
        <span class="data-card__legend">
          <i></i>
          {{ auth.isAdmin ? '点击“编辑”可同时维护基础信息与供货条款' : '当前账号为只读视角，可查看完整供货条款' }}
        </span>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" class="ingredient-table">
        <el-table-column label="食材" min-width="218">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-glyph" :class="`product-glyph--${categoryTone(row.category)}`">
                {{ row.name?.slice(0, 1) || '食' }}
              </span>
              <div class="cell-main">
                <strong :title="row.description || row.name">{{ row.name }}</strong>
                <small><span class="cf-code">{{ row.skuCode }}</span></small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类 / 储存" min-width="122">
          <template #default="{ row }">
            <div class="category-cell">
              <span class="category-tag" :class="`category-tag--${categoryTone(row.category)}`">{{ row.category }}</span>
              <small>{{ STORAGE_TYPES[row.storageType]?.label || row.storageType }}储存</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="计量 / 保质期" min-width="108">
          <template #default="{ row }">
            <div class="unit-cell">
              <strong>{{ row.unit }}</strong>
              <span>保质期 {{ row.shelfLifeDays }} 天</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="供应商" min-width="142">
          <template #default="{ row }">
            <div class="supplier-cell">
              <el-icon :size="14"><Van /></el-icon>
              <span>{{ row.supplierName || '未配置' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="供货条款" min-width="248">
          <template #default="{ row }">
            <div class="terms-cell">
              <p>
                <strong>{{ formatMoney(row.unitPrice) }}</strong>
                <span>/ {{ row.unit }}</span>
                <i></i>
                <span>{{ formatQty(row.boxSpec) }} {{ row.unit }} / 箱</span>
              </p>
              <small>起订 {{ row.moqBoxes }} 箱 · 提前期 {{ row.leadTimeDays }} 天</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="86">
          <template #default="{ row }">
            <StatusBadge
              :label="row.isActive ? '启用中' : '已停用'"
              :tone="row.isActive ? 'green' : 'neutral'"
              :dot="true"
            />
          </template>
        </el-table-column>
        <el-table-column v-if="auth.isAdmin" label="操作" width="92" fixed="right" align="right">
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
                <WarningFilled v-if="listError" />
                <Food v-else />
              </el-icon>
            </span>
            <strong>{{ listError ? '食材档案暂时不可用' : hasActiveFilter ? '没有符合条件的食材' : '还没有食材档案' }}</strong>
            <p v-if="listError">服务恢复后，点击页面右上角的“刷新”重新获取。</p>
            <p v-else-if="hasActiveFilter">试着更换关键词、分类或启用状态，或点击“重置”查看全部食材。</p>
            <p v-else>点击右上角“新增食材”，录入第一份食材及其供货条款。</p>
          </div>
        </template>
      </el-table>

      <div class="table-footer">
        <span class="table-footer__hint">停用食材后将不再为它生成新的补货建议，历史数据仍会保留。</span>
        <el-pagination
          :current-page="pagination.page"
          :page-size="pagination.size"
          :total="pagination.total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <el-dialog
      v-model="dialogVisible"
      class="ingredient-dialog"
      :title="dialogTitle"
      width="760px"
      :close-on-click-modal="!submitting"
      :close-on-press-escape="!submitting"
      :show-close="!submitting"
      align-center
      @closed="handleDialogClosed"
    >
      <div class="dialog-scroll">
        <el-form ref="formRef" :model="form" :rules="formRules" label-position="top" class="ingredient-form">
          <div class="form-section-head">
            <span class="form-section-head__num">01</span>
            <div>
              <h3>基础信息</h3>
              <p>食材识别、分类、储存方式与保质期</p>
            </div>
          </div>
          <div class="ingredient-form-grid">
            <el-form-item label="食材编码" prop="skuCode">
              <el-input
                v-model="form.skuCode"
                placeholder="例如 VEG-BROC-01"
                maxlength="24"
                :disabled="submitting"
                @input="form.skuCode = form.skuCode.toUpperCase()"
              />
            </el-form-item>
            <el-form-item label="食材名称" prop="name">
              <el-input v-model="form.name" placeholder="例如 西兰花" maxlength="60" :disabled="submitting" />
            </el-form-item>
            <el-form-item label="食材分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择食材分类" :disabled="submitting">
                <el-option v-for="category in CATEGORY_OPTIONS" :key="category" :label="category" :value="category" />
              </el-select>
            </el-form-item>
            <el-form-item label="计量单位" prop="unit">
              <el-select
                v-model="form.unit"
                placeholder="请选择或输入计量单位"
                filterable
                allow-create
                default-first-option
                :disabled="submitting"
              >
                <el-option v-for="unit in UNIT_OPTIONS" :key="unit" :label="unit" :value="unit" />
              </el-select>
            </el-form-item>
            <el-form-item label="保质期（天）" prop="shelfLifeDays">
              <el-input-number
                v-model="form.shelfLifeDays"
                :min="1"
                :max="3650"
                :step="1"
                :precision="0"
                controls-position="right"
                :disabled="submitting"
                placeholder="请输入保质期"
              />
            </el-form-item>
            <el-form-item label="存储方式" prop="storageType">
              <el-select v-model="form.storageType" placeholder="请选择存储方式" :disabled="submitting">
                <el-option
                  v-for="(meta, key) in STORAGE_TYPES"
                  :key="key"
                  :label="meta.label"
                  :value="key"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="启用状态" class="span-2 status-form-item">
              <div class="status-switch">
                <el-switch
                  v-model="form.isActive"
                  :disabled="submitting"
                  active-text="启用"
                  inactive-text="停用"
                  inline-prompt
                  style="--el-switch-on-color: #2d6a55; --el-switch-off-color: #b9c2bc"
                />
                <span>{{ form.isActive ? '启用后可参与补货建议生成' : '停用后不再生成新的补货建议，历史记录保留' }}</span>
              </div>
            </el-form-item>
            <el-form-item label="食材说明（选填）" prop="description" class="span-2">
              <el-input
                v-model="form.description"
                type="textarea"
                :rows="2"
                resize="none"
                maxlength="200"
                show-word-limit
                :disabled="submitting"
                placeholder="可补充规格、产地或使用场景等说明，便于门店与总部识别。"
              />
            </el-form-item>
          </div>

          <div class="form-divider"></div>

          <div class="form-section-head">
            <span class="form-section-head__num form-section-head__num--amber">02</span>
            <div>
              <h3>供货条款</h3>
              <p>供应商、箱规、起订量、采购提前期与采购单价</p>
            </div>
            <span class="form-section-head__tip">参与补货建议计算</span>
          </div>
          <div class="supplier-field">
            <el-form-item label="主供应商" prop="supplierId">
              <el-select
                v-model="form.supplierId"
                placeholder="请选择主供应商"
                filterable
                :loading="suppliersLoading"
                :disabled="submitting"
              >
                <el-option
                  v-for="supplier in activeSuppliers"
                  :key="supplier.id"
                  :label="supplier.name"
                  :value="supplier.id"
                >
                  <div class="supplier-option">
                    <span>{{ supplier.name }}</span>
                    <small>默认提前期 {{ supplier.leadTimeDays }} 天</small>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>
            <div v-if="supplierError || (!suppliersLoading && activeSuppliers.length === 0)" class="supplier-alert">
              <el-icon :size="15"><WarningFilled /></el-icon>
              <span>{{ supplierError || '暂无可用的供应商档案，请确认数据库已初始化供应商数据。' }}</span>
              <el-button link type="primary" :loading="suppliersLoading" @click="loadSuppliers">重新加载</el-button>
            </div>
          </div>
          <div class="ingredient-form-grid">
            <el-form-item :label="`箱规（${form.unit || '计量单位'} / 箱）`" prop="boxSpec">
              <el-input-number
                v-model="form.boxSpec"
                :min="0.01"
                :max="99999999.99"
                :step="1"
                :precision="2"
                controls-position="right"
                :disabled="submitting"
                placeholder="请输入箱规"
              />
            </el-form-item>
            <el-form-item label="最小起订量（箱）" prop="moqBoxes">
              <el-input-number
                v-model="form.moqBoxes"
                :min="1"
                :max="10000"
                :step="1"
                :precision="0"
                controls-position="right"
                :disabled="submitting"
                placeholder="请输入起订箱数"
              />
            </el-form-item>
            <el-form-item label="采购提前期（天）" prop="leadTimeDays">
              <el-input-number
                v-model="form.leadTimeDays"
                :min="0"
                :max="365"
                :step="1"
                :precision="0"
                controls-position="right"
                :disabled="submitting"
                placeholder="请输入提前期"
              />
            </el-form-item>
            <el-form-item :label="`采购单价（元 / ${form.unit || '单位'}）`" prop="unitPrice">
              <el-input-number
                v-model="form.unitPrice"
                :min="0"
                :max="99999999.99"
                :step="0.5"
                :precision="2"
                controls-position="right"
                :disabled="submitting"
                placeholder="请输入采购单价"
              />
            </el-form-item>
          </div>
          <p class="form-footnote">
            箱规支持两位小数；最小起订量为整数箱；采购单价用于估算补货金额，不会参与建议数量的计算。
          </p>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <span class="dialog-footer__hint">保存后将同步更新食材基础信息与供货条款。</span>
          <div class="dialog-footer__actions">
            <el-button :disabled="submitting" @click="dialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="submitting" @click="submitForm">
              {{ submitting ? '正在保存...' : editingId ? '保存修改' : '创建食材' }}
            </el-button>
          </div>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.ingredient-tip {
  display: flex;
  align-items: flex-start;
  gap: 11px;
  margin-bottom: 16px;
  padding: 13px 16px;
  border: 1px solid #e7ebdf;
  border-radius: 15px;
  background:
    radial-gradient(circle at 96% 0%, rgba(183, 137, 84, 0.09), transparent 34%),
    #faf8f2;
}

.ingredient-tip__icon {
  flex: none;
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  color: #8f6d3d;
  background: #f3e9d8;
}

.ingredient-tip p {
  flex: 1;
  margin: 0;
  font-size: 11.5px;
  line-height: 1.8;
  color: #7f826f;
}

.ingredient-tip strong {
  margin-right: 5px;
  font-weight: 600;
  color: #5e5a45;
}

.ingredient-tip__role {
  flex: none;
  align-self: center;
  padding: 4px 9px;
  border: 1px solid #e1d9c9;
  border-radius: 16px;
  font-size: 10px;
  color: #8d8069;
  background: rgba(255, 255, 255, 0.55);
  white-space: nowrap;
}

.ingredient-filter {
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

.ingredient-table {
  width: 100%;
}

.product-cell {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.product-glyph {
  flex: none;
  width: 36px;
  height: 36px;
  display: inline-grid;
  place-items: center;
  border-radius: 11px;
  font-family: var(--cf-font-display);
  font-size: 16px;
  font-weight: 700;
}

.product-glyph--green {
  color: #2d6a55;
  background: #e7f1eb;
}

.product-glyph--terracotta {
  color: #af5e41;
  background: #f8e7dd;
}

.product-glyph--amber {
  color: #9f7130;
  background: #f7edd9;
}

.product-glyph--blue {
  color: #51798d;
  background: #e8f0f4;
}

.product-glyph--neutral {
  color: #6d7d75;
  background: #eef1ed;
}

.ingredient-table .cell-main {
  gap: 3px;
}

.ingredient-table .cell-main strong {
  font-size: 12.5px;
}

.category-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
}

.category-tag {
  display: inline-flex;
  align-items: center;
  padding: 3px 8px;
  border-radius: 6px;
  font-size: 10.5px;
  font-weight: 500;
  white-space: nowrap;
}

.category-tag--green {
  color: #3f735c;
  background: #edf5f0;
}

.category-tag--terracotta {
  color: #a55f45;
  background: #faeee6;
}

.category-tag--amber {
  color: #976b32;
  background: #f9f0e0;
}

.category-tag--blue {
  color: #50788a;
  background: #ebf2f5;
}

.category-tag--neutral {
  color: #6c7d73;
  background: #eff2ee;
}

.category-cell small {
  font-size: 10.5px;
  color: #95a19b;
}

.unit-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.unit-cell strong {
  font-size: 12px;
  font-weight: 600;
  color: #3e5547;
}

.unit-cell span {
  font-size: 10.5px;
  color: #929e98;
  white-space: nowrap;
}

.supplier-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11.5px;
  line-height: 1.6;
  color: #52655a;
}

.supplier-cell .el-icon {
  flex: none;
  color: #9aaa9f;
}

.terms-cell p {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 3px;
  margin: 0;
  font-size: 10.5px;
  color: #8e9a94;
  white-space: nowrap;
}

.terms-cell strong {
  font-family: var(--cf-font-numeric);
  font-size: 13px;
  font-weight: 600;
  color: #2d4f40;
}

.terms-cell i {
  width: 1px;
  height: 9px;
  margin: 0 4px;
  background: #dfe4df;
}

.terms-cell small {
  display: block;
  margin-top: 4px;
  font-size: 10px;
  color: #99a49e;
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
.dialog-scroll {
  max-height: calc(100vh - 230px);
  margin-right: -10px;
  padding-right: 10px;
  overflow-y: auto;
  scrollbar-width: thin;
}

.form-section-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 14px;
}

.form-section-head__num {
  flex: none;
  width: 33px;
  height: 33px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  font-family: var(--cf-font-numeric);
  font-size: 12px;
  font-weight: 600;
  color: #32634f;
  background: #e7f1eb;
}

.form-section-head__num--amber {
  color: #986b32;
  background: #f7edd9;
}

.form-section-head h3 {
  margin: 0 0 1px;
  font-family: var(--cf-font-display);
  font-size: 17px;
  font-weight: 700;
  letter-spacing: 0.015em;
  color: #234234;
}

.form-section-head p {
  margin: 0;
  font-size: 10.5px;
  color: #96a19b;
}

.form-section-head__tip {
  margin-left: auto;
  padding: 3px 8px;
  border: 1px solid #ede1cd;
  border-radius: 14px;
  font-size: 9.5px;
  color: #9d8057;
  background: #fcf8f1;
  white-space: nowrap;
}

.form-divider {
  height: 1px;
  margin: 5px 0 20px;
  background: linear-gradient(90deg, #e9ece6, transparent);
}

.ingredient-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 18px;
}

.ingredient-form-grid .span-2 {
  grid-column: 1 / -1;
}

.ingredient-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.ingredient-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  font-size: 12px;
}

.ingredient-form :deep(.el-select),
.ingredient-form :deep(.el-input-number) {
  width: 100%;
}

.ingredient-form :deep(.el-input-number .el-input__inner) {
  text-align: left;
}

.supplier-field {
  margin-bottom: 2px;
}

.supplier-field :deep(.el-form-item) {
  margin-bottom: 15px;
}

.supplier-field :deep(.el-form-item__label) {
  padding-bottom: 6px;
  font-size: 12px;
}

.supplier-field :deep(.el-select) {
  width: 100%;
}

.supplier-alert {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 13px;
  padding: 9px 11px;
  border: 1px solid #efdfcb;
  border-radius: 10px;
  font-size: 10.5px;
  line-height: 1.6;
  color: #98744a;
  background: #fcf7ef;
}

.supplier-alert .el-icon {
  flex: none;
  color: #b1874e;
}

.supplier-alert .el-button {
  margin-left: auto;
  font-size: 10.5px;
}

.supplier-option {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 16px;
}

.supplier-option small {
  font-size: 10px;
  color: #97a29c;
}

.status-form-item :deep(.el-form-item__content) {
  min-height: 34px;
}

.status-switch {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 9px;
  min-height: 34px;
}

.status-switch span {
  font-size: 11px;
  color: #8a9891;
}

.form-footnote {
  margin: 0;
  padding: 10px 12px;
  border-radius: 10px;
  font-size: 10.5px;
  line-height: 1.7;
  color: #8f927f;
  background: #f8f6f0;
}

.dialog-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.dialog-footer__hint {
  font-size: 10.5px;
  color: #98a29d;
}

.dialog-footer__actions {
  display: flex;
  gap: 8px;
  margin-left: auto;
}

@media (max-width: 760px) {
  .ingredient-filter {
    grid-template-columns: minmax(0, 1fr) minmax(130px, 0.7fr) minmax(130px, 0.7fr);
  }

  .ingredient-filter .filter-actions {
    grid-column: 1 / -1;
    justify-content: flex-end;
  }

  .ingredient-tip__role,
  .data-card__legend {
    display: none;
  }
}

@media (max-width: 600px) {
  .ingredient-filter {
    grid-template-columns: minmax(0, 1fr);
  }

  .ingredient-filter .filter-actions {
    grid-column: auto;
  }

  .ingredient-form-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }

  .ingredient-form-grid .span-2 {
    grid-column: auto;
  }

  .dialog-scroll {
    max-height: calc(100vh - 250px);
  }

  .form-section-head__tip {
    display: none;
  }
}
</style>

<style>
.ingredient-dialog {
  max-width: calc(100vw - 28px);
  border-radius: 22px !important;
  overflow: hidden;
}

.ingredient-dialog .el-dialog__header {
  padding: 22px 24px 8px;
  margin-right: 0;
}

.ingredient-dialog .el-dialog__title {
  font-family: var(--cf-font-display);
  font-size: 22px !important;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: #1d3b30;
}

.ingredient-dialog .el-dialog__body {
  padding: 10px 24px 14px;
}

.ingredient-dialog .el-dialog__footer {
  padding: 13px 24px 20px;
  border-top: 1px solid #eef0eb;
}

@media (max-width: 560px) {
  .ingredient-dialog .el-dialog__header {
    padding: 18px 18px 6px;
  }

  .ingredient-dialog .el-dialog__body {
    padding: 8px 18px 12px;
  }

  .ingredient-dialog .el-dialog__footer {
    padding: 13px 18px 18px;
  }
}
</style>
