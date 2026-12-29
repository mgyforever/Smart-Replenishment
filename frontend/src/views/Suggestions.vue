<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  CircleCheck,
  Clock,
  Close,
  InfoFilled,
  Plus,
  Refresh,
  Right,
  Search,
  WarningFilled,
} from '@element-plus/icons-vue'

import PageHeader from '@/components/PageHeader.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import {
  adjustSuggestionApi,
  generateSuggestionsApi,
  getSuggestionApi,
  getSuggestionsApi,
} from '@/api/replenishment'
import { getStoresApi } from '@/api/masterData'
import { useAuthStore } from '@/stores/auth'
import { CONFIDENCE, STORAGE_TYPES, SUGGESTION_STATUS } from '@/utils/constants'
import {
  formatDate,
  formatDateTime,
  formatDelta,
  formatMoney,
  formatQty,
  todayString,
} from '@/utils/format'

const route = useRoute()
const auth = useAuthStore()

const initialStoreId = route.query.storeId ? Number(route.query.storeId) : ''
const query = reactive({
  date: typeof route.query.date === 'string' ? route.query.date : todayString(),
  storeId: auth.isManager ? auth.user?.storeId || '' : initialStoreId,
  keyword: '',
  status: '',
})
const pagination = reactive({ page: 1, size: 10, total: 0, pages: 0 })

const rows = ref([])
const stores = ref([])
const loading = ref(false)
const listError = ref('')
const generating = ref(false)
let listRequestSeq = 0

const detailVisible = ref(false)
const detailLoading = ref(false)
const detailError = ref('')
const detail = ref(null)
const adjusting = ref(false)
const adjustFormRef = ref()
const adjustForm = reactive({
  qty: null,
  reason: '',
})
let detailRequestSeq = 0

const suggestion = computed(() => detail.value?.suggestion || null)
const history = computed(() => detail.value?.history || [])
const editable = computed(
  () => auth.isManager && suggestion.value && ['OPEN', 'REJECTED'].includes(suggestion.value.status),
)
const firstChar = computed(() => suggestion.value?.ingredientName?.slice(0, 1) || '鲜')
const storageLabel = computed(
  () => STORAGE_TYPES[suggestion.value?.storageType]?.label || suggestion.value?.storageType || '—',
)
const quantityChanged = computed(
  () =>
    suggestion.value &&
    Number(suggestion.value.finalQty) !== Number(suggestion.value.recommendedQty),
)
const displayAdjustedQty = computed(() => {
  if (!suggestion.value) return 0
  return suggestion.value.adjustedQty ?? suggestion.value.finalQty
})

const adjustRules = {
  qty: [
    {
      validator: (_rule, value, callback) => {
        if (value === null || value === undefined || value === '') {
          callback(new Error('请输入调整后的订货量'))
          return
        }
        if (!Number.isFinite(Number(value)) || Number(value) < 0) {
          callback(new Error('调整后数量必须为不低于 0 的数字'))
          return
        }
        callback()
      },
      trigger: ['blur', 'change'],
    },
  ],
  reason: [
    {
      validator: (_rule, value, callback) => {
        const text = (value || '').trim()
        if (!text) {
          callback(new Error('请填写调整原因'))
        } else if (text.length < 5) {
          callback(new Error('请至少用 5 个字说明调整依据'))
        } else if (text.length > 200) {
          callback(new Error('调整原因最多 200 个字符'))
        } else {
          callback()
        }
      },
      trigger: 'blur',
    },
  ],
}

const placement = computed(() => {
  const item = suggestion.value
  if (!item) return { tone: 'neutral', text: '' }
  const value = adjustForm.qty
  if (value === null || value === undefined || value === '') {
    return { tone: 'neutral', text: '请输入调整后的订货量' }
  }
  const number = Number(value)
  const lower = Number(item.lowerQty)
  const upper = Number(item.upperQty)
  if (number < lower) {
    return {
      tone: 'amber',
      text: `低于建议下限 ${formatQty(lower)} ${item.unit}，提交后需总部审批。`,
    }
  }
  if (number > upper) {
    return {
      tone: 'amber',
      text: `高于建议上限 ${formatQty(upper)} ${item.unit}，提交后需总部审批。`,
    }
  }
  return {
    tone: 'green',
    text: `位于 ${formatQty(lower)} – ${formatQty(upper)} ${item.unit} 建议区间内，提交后将自动确认。`,
  }
})

const categoryTones = {
  蔬菜: 'green',
  肉禽: 'terracotta',
  米面粮油: 'amber',
  调味品: 'terracotta',
  乳制品: 'blue',
  冷冻食材: 'blue',
}

function categoryTone(category) {
  return categoryTones[category] || 'neutral'
}

function lineAmount(row) {
  return (Number(row.finalQty) || 0) * (Number(row.unitPrice) || 0)
}

function buildParams() {
  const params = {
    page: pagination.page,
    size: pagination.size,
  }
  if (query.date) params.date = query.date
  if (query.storeId) params.storeId = Number(query.storeId)
  if (query.keyword.trim()) params.keyword = query.keyword.trim()
  if (query.status) params.status = query.status
  return params
}

async function loadStores() {
  try {
    stores.value = await getStoresApi()
    if (auth.isManager) {
      query.storeId = auth.user?.storeId || stores.value[0]?.id || ''
    }
  } catch (error) {
    ElMessage.error(error.message || '门店列表加载失败')
  }
}

async function loadList() {
  const seq = ++listRequestSeq
  loading.value = true
  listError.value = ''
  try {
    const result = await getSuggestionsApi(buildParams())
    if (seq !== listRequestSeq) return
    rows.value = result.records || []
    pagination.total = Number(result.total) || 0
    pagination.pages = Number(result.pages) || 0
  } catch (error) {
    if (seq !== listRequestSeq) return
    rows.value = []
    pagination.total = 0
    pagination.pages = 0
    listError.value = error.message || '补货建议加载失败'
    ElMessage.error(listError.value)
  } finally {
    if (seq === listRequestSeq) loading.value = false
  }
}

function handleSearch() {
  pagination.page = 1
  loadList()
}

function handleReset() {
  query.date = todayString()
  query.keyword = ''
  query.status = ''
  query.storeId = auth.isManager ? auth.user?.storeId || '' : ''
  pagination.page = 1
  loadList()
}

function handlePageChange(page) {
  pagination.page = page
  loadList()
}

async function generateSuggestions() {
  try {
    await ElMessageBox.confirm(
      '系统将按今天的销售与库存快照，为全部门店生成补货建议；已经存在的建议会跳过，不会重复创建。',
      '生成今日补货建议',
      {
        confirmButtonText: '确认生成',
        cancelButtonText: '暂不生成',
        type: 'info',
      },
    )
  } catch {
    return
  }

  generating.value = true
  try {
    const result = await generateSuggestionsApi({ date: todayString() })
    if (result.generated > 0) {
      ElMessage.success(`已生成 ${result.generated} 条建议，跳过已存在 ${result.skippedExisting} 条`)
    } else if (result.skippedMissingData > 0) {
      ElMessage.warning(`本次没有新增建议，有 ${result.skippedMissingData} 项因基础数据不足被跳过`)
    } else {
      ElMessage.info('今日建议已全部生成，无需重复创建')
    }
    query.date = todayString()
    query.status = ''
    pagination.page = 1
    await loadList()
  } catch (error) {
    ElMessage.error(error.message || '生成补货建议失败')
  } finally {
    generating.value = false
  }
}

function initAdjustForm() {
  if (!suggestion.value) return
  adjustForm.qty = Number(suggestion.value.finalQty ?? suggestion.value.recommendedQty ?? 0)
  adjustForm.reason = ''
  nextTick(() => adjustFormRef.value?.clearValidate())
}

async function openDetail(id) {
  const seq = ++detailRequestSeq
  detailVisible.value = true
  detailLoading.value = true
  detailError.value = ''
  detail.value = null
  adjustForm.qty = null
  adjustForm.reason = ''
  try {
    const result = await getSuggestionApi(id)
    if (seq !== detailRequestSeq) return
    detail.value = result
    initAdjustForm()
  } catch (error) {
    if (seq !== detailRequestSeq) return
    detailError.value = error.message || '补货建议详情加载失败'
  } finally {
    if (seq === detailRequestSeq) detailLoading.value = false
  }
}

function handleDrawerClosed() {
  detailRequestSeq += 1
  detail.value = null
  detailError.value = ''
  detailLoading.value = false
  adjusting.value = false
}

function resetAdjustForm() {
  if (!suggestion.value) return
  adjustForm.qty = Number(suggestion.value.recommendedQty) || 0
  adjustForm.reason = ''
  nextTick(() => adjustFormRef.value?.clearValidate())
}

async function submitAdjustment() {
  if (!adjustFormRef.value || !suggestion.value || adjusting.value) return
  const valid = await adjustFormRef.value.validate().catch(() => false)
  if (!valid) return

  adjusting.value = true
  try {
    const result = await adjustSuggestionApi(suggestion.value.id, {
      qty: Number(adjustForm.qty),
      reason: adjustForm.reason.trim(),
    })
    detail.value = result
    const status = result.suggestion?.status
    if (status === 'APPROVED') {
      ElMessage.success('调整在建议区间内，已自动确认最终补货量')
    } else if (status === 'PENDING_APPROVAL') {
      ElMessage.warning('调整超出建议区间，已提交总部审批')
    } else {
      ElMessage.success('调整已提交')
    }
    initAdjustForm()
    await loadList()
  } catch (error) {
    ElMessage.error(error.message || '提交调整失败')
  } finally {
    adjusting.value = false
  }
}

onMounted(async () => {
  await loadStores()
  await loadList()
})
</script>

<template>
  <div class="suggestions-page">
    <PageHeader
      eyebrow="Replenishment"
      :title="auth.isManager ? '门店补货建议' : '补货建议'"
      :description="
        auth.isManager
          ? '查看系统给出的补货建议与计算依据，结合门店实际经营情况调整数量并跟踪审批结果。'
          : '查看各门店的补货建议、计算依据与确认进度；只有门店店长可以提交数量调整，总部负责复核超区间调整。'
      "
    >
      <template #actions>
        <el-button :icon="Refresh" :loading="loading" @click="loadList">刷新</el-button>
        <el-button v-if="auth.isAdmin" type="primary" :icon="Plus" :loading="generating" @click="generateSuggestions">
          {{ generating ? '正在生成...' : '生成今日建议' }}
        </el-button>
      </template>
    </PageHeader>

    <section class="filter-bar" aria-label="补货建议筛选">
      <div class="filter-field filter-field--date">
        <label>补货日期</label>
        <el-date-picker
          v-model="query.date"
          type="date"
          value-format="YYYY-MM-DD"
          format="YYYY-MM-DD"
          placeholder="选择补货日期"
          :clearable="false"
        />
      </div>
      <div class="filter-field">
        <label>门店</label>
        <el-select
          v-model="query.storeId"
          placeholder="全部门店"
          clearable
          :disabled="auth.isManager"
          :teleported="true"
        >
          <el-option v-for="store in stores" :key="store.id" :label="store.name" :value="store.id" />
        </el-select>
      </div>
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
        <label>建议状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option
            v-for="(meta, key) in SUGGESTION_STATUS"
            :key="key"
            :label="meta.label"
            :value="key"
          />
        </el-select>
      </div>
      <div class="filter-actions">
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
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
          <h3>建议清单</h3>
          <p class="data-card__count">
            {{ query.date }} · {{ query.storeId ? stores.find((item) => item.id === query.storeId)?.name || '当前门店' : '全部门店' }}
            <span class="count-divider"></span>
            共 <strong>{{ pagination.total }}</strong> 条
          </p>
        </div>
        <span class="data-card__legend">
          <i></i>
          {{ auth.isManager ? '待确认 / 已驳回的建议可调整数量' : '点击“查看”了解每条建议的计算依据' }}
        </span>
      </div>

      <el-table
        v-loading="loading"
        :data="rows"
        row-key="id"
        class="suggestion-table"
        empty-text="这个筛选条件下没有补货建议"
      >
        <el-table-column label="食材 / 门店" min-width="210">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-glyph" :class="`product-glyph--${categoryTone(row.category)}`">
                {{ row.ingredientName?.slice(0, 1) }}
              </span>
              <div class="cell-main">
                <strong>{{ row.ingredientName }}</strong>
                <small>{{ row.storeName }} · {{ row.ingredientSku }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="建议量 / 建议区间" min-width="144">
          <template #default="{ row }">
            <div class="qty-cell">
              <strong>{{ formatQty(row.recommendedQty) }}<small>{{ row.unit }}</small></strong>
              <span>{{ formatQty(row.lowerQty) }} – {{ formatQty(row.upperQty) }} {{ row.unit }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="最终确认量" min-width="126">
          <template #default="{ row }">
            <div class="final-cell" :class="{ 'final-cell--changed': Number(row.finalQty) !== Number(row.recommendedQty) }">
              <strong>{{ formatQty(row.finalQty) }}<small>{{ row.unit }}</small></strong>
              <span v-if="Number(row.finalQty) !== Number(row.recommendedQty)">原建议 {{ formatQty(row.recommendedQty) }}</span>
              <span v-else>与建议一致</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="当前库存 / 安全库存" min-width="142">
          <template #default="{ row }">
            <div class="stock-cell">
              <strong>{{ formatQty(row.onHandQty) }} <small>{{ row.unit }}</small></strong>
              <span>安全线 {{ formatQty(row.safetyStockQty) }} {{ row.unit }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="预估金额" min-width="112" align="right">
          <template #default="{ row }">
            <span class="amount-cell">{{ formatMoney(lineAmount(row)) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="置信度" min-width="90">
          <template #default="{ row }">
            <StatusBadge kind="confidence" :value="row.confidence" />
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="92">
          <template #default="{ row }">
            <StatusBadge :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="102" fixed="right" align="right">
          <template #default="{ row }">
            <el-button link type="primary" class="row-action" @click="openDetail(row.id)">
              {{ auth.isManager && ['OPEN', 'REJECTED'].includes(row.status) ? '查看 / 调整' : '查看' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <span class="table-footer__hint">预估金额 = 最终确认量 × 采购参考单价</span>
        <el-pagination
          :current-page="pagination.page"
          :page-size="pagination.size"
          :total="pagination.total"
          layout="total, prev, pager, next"
          @current-change="handlePageChange"
        />
      </div>
    </section>

    <el-drawer
      v-model="detailVisible"
      class="suggestion-drawer"
      :with-header="false"
      size="680px"
      @closed="handleDrawerClosed"
    >
      <div v-loading="detailLoading" element-loading-text="正在读取建议详情..." class="drawer-body">
        <template v-if="detail && suggestion">
          <header class="drawer-head">
            <div class="drawer-head__row">
              <span class="drawer-head__eyebrow">
                {{ formatDate(suggestion.suggestionDate) }} · {{ suggestion.storeName }}
                <span v-if="suggestion.storeCode">· {{ suggestion.storeCode }}</span>
              </span>
              <button type="button" class="drawer-close" aria-label="关闭补货建议详情" @click="detailVisible = false">
                <el-icon :size="19"><Close /></el-icon>
              </button>
            </div>
            <div class="drawer-title">
              <span class="drawer-glyph" :class="`product-glyph--${categoryTone(suggestion.category)}`">
                {{ firstChar }}
              </span>
              <div class="drawer-title__text">
                <h2>{{ suggestion.ingredientName }}</h2>
                <p>
                  <span class="cf-code">{{ suggestion.ingredientSku }}</span>
                  {{ suggestion.category }} · {{ storageLabel }}
                </p>
              </div>
              <StatusBadge :value="suggestion.status" />
            </div>
          </header>

          <section class="drawer-qty-grid">
            <div class="qty-tile qty-tile--primary">
              <span>建议订货量</span>
              <strong>{{ formatQty(suggestion.recommendedQty) }}<small>{{ suggestion.unit }}</small></strong>
              <p>建议区间 {{ formatQty(suggestion.lowerQty) }} – {{ formatQty(suggestion.upperQty) }} {{ suggestion.unit }}</p>
            </div>
            <div class="qty-tile" :class="{ 'qty-tile--changed': quantityChanged }">
              <span>最终确认量</span>
              <strong>{{ formatQty(suggestion.finalQty) }}<small>{{ suggestion.unit }}</small></strong>
              <p v-if="quantityChanged">已从建议量调整 {{ formatDelta(Number(suggestion.finalQty) - Number(suggestion.recommendedQty)) }} {{ suggestion.unit }}</p>
              <p v-else>当前与系统建议量一致</p>
            </div>
            <div class="qty-tile">
              <span>预估补货金额</span>
              <strong class="qty-tile__money">{{ formatMoney((Number(suggestion.finalQty) || 0) * (Number(suggestion.unitPrice) || 0)) }}</strong>
              <p>按最终确认量 × 参考单价估算</p>
            </div>
          </section>

          <section class="drawer-section">
            <div class="drawer-section__head">
              <div>
                <p class="section-eyebrow">How it works</p>
                <h3>补货依据</h3>
              </div>
              <span class="confidence-label">
                预测置信度
                <StatusBadge kind="confidence" :value="suggestion.confidence" :dot="false" />
              </span>
            </div>
            <div class="drawer-panel">
              <div class="evidence-grid">
                <div class="evidence-item">
                  <span>近 7 日加权日均</span>
                  <strong>{{ formatQty(suggestion.averageDailyQty) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>有效数据 {{ suggestion.dataDays ?? 0 }} 天</em>
                </div>
                <div class="evidence-item">
                  <span>需求预测</span>
                  <strong>{{ formatQty(suggestion.forecastQty) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>覆盖 {{ suggestion.leadTimeDays }} 天提前期</em>
                </div>
                <div class="evidence-item">
                  <span>当前库存</span>
                  <strong>{{ formatQty(suggestion.onHandQty) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>门店可用库存</em>
                </div>
                <div class="evidence-item">
                  <span>在途库存</span>
                  <strong>{{ formatQty(suggestion.inTransitQty) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>已下单未到货</em>
                </div>
                <div class="evidence-item">
                  <span>安全库存</span>
                  <strong>{{ formatQty(suggestion.safetyStockQty) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>目标库存 {{ formatQty(suggestion.targetQty) }} {{ suggestion.unit }}</em>
                </div>
                <div class="evidence-item">
                  <span>净需求</span>
                  <strong>{{ formatQty(suggestion.netRequirement) }}<small>{{ suggestion.unit }}</small></strong>
                  <em>目标库存 − 库存 − 在途</em>
                </div>
              </div>
              <div class="formula-note">
                <el-icon :size="16"><InfoFilled /></el-icon>
                <p>
                  系统先按近期销售推算加权日均与需求预测，再结合当前库存和在途库存得到净需求；建议量按箱规
                  <strong>{{ formatQty(suggestion.boxSpec) }} {{ suggestion.unit }}/箱</strong>
                  向上取整，并满足
                  <strong>{{ suggestion.moqBoxes }} 箱</strong>
                  的最小起订量，最终形成建议区间。
                </p>
              </div>
            </div>
          </section>

          <section class="drawer-section">
            <div class="drawer-section__head">
              <div>
                <p class="section-eyebrow">Supply terms</p>
                <h3>采购条款</h3>
              </div>
            </div>
            <div class="drawer-panel terms-grid">
              <div><span>供应商</span><strong>{{ suggestion.supplierName || '—' }}</strong></div>
              <div><span>参考单价</span><strong>{{ formatMoney(suggestion.unitPrice) }} / {{ suggestion.unit }}</strong></div>
              <div><span>箱规</span><strong>{{ formatQty(suggestion.boxSpec) }} {{ suggestion.unit }} / 箱</strong></div>
              <div><span>最小起订量</span><strong>{{ suggestion.moqBoxes }} 箱</strong></div>
              <div><span>采购提前期</span><strong>{{ suggestion.leadTimeDays }} 天</strong></div>
              <div><span>建议区间</span><strong>{{ formatQty(suggestion.lowerQty) }} – {{ formatQty(suggestion.upperQty) }} {{ suggestion.unit }}</strong></div>
            </div>
          </section>

          <section v-if="auth.isManager" class="drawer-section">
            <div class="drawer-section__head">
              <div>
                <p class="section-eyebrow">Store adjustment</p>
                <h3>门店调整</h3>
              </div>
              <StatusBadge v-if="editable" label="可调整" tone="green" />
            </div>

            <div v-if="editable" class="drawer-panel adjust-panel">
              <p class="adjust-intro">
                结合门店实际经营情况微调订货量。位于建议区间内会自动确认；超出区间则提交总部审批，审批通过前不会改变最终确认量。
              </p>
              <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-position="top" class="adjust-form">
                <el-form-item label="调整后订货量" prop="qty">
                  <div class="qty-input-wrap">
                    <el-input-number
                      v-model="adjustForm.qty"
                      :min="0"
                      :max="99999999.99"
                      :precision="2"
                      :step="1"
                      controls-position="right"
                      placeholder="请输入数量"
                    />
                    <span class="qty-unit">{{ suggestion.unit }}</span>
                  </div>
                  <div class="range-hint" :class="`range-hint--${placement.tone}`">
                    <i></i>{{ placement.text }}
                  </div>
                </el-form-item>
                <el-form-item label="调整原因" prop="reason">
                  <el-input
                    v-model="adjustForm.reason"
                    type="textarea"
                    :rows="3"
                    resize="vertical"
                    maxlength="200"
                    show-word-limit
                    placeholder="例如：本店周末预订增加，预计需求高于系统预测，请说明调整依据。"
                  />
                </el-form-item>
                <div class="adjust-actions">
                  <el-button @click="resetAdjustForm">恢复建议量</el-button>
                  <el-button type="primary" :loading="adjusting" @click="submitAdjustment">
                    {{ adjusting ? '正在提交...' : '提交调整' }}
                  </el-button>
                </div>
              </el-form>
            </div>

            <div v-else-if="suggestion.status === 'PENDING_APPROVAL'" class="adjust-state adjust-state--amber">
              <span class="adjust-state__icon"><el-icon :size="19"><Clock /></el-icon></span>
              <div>
                <strong>调整正在等待总部审批</strong>
                <p>
                  已申请调整至 {{ formatQty(displayAdjustedQty) }} {{ suggestion.unit }}，审批通过前最终确认量仍为
                  {{ formatQty(suggestion.finalQty) }} {{ suggestion.unit }}。
                </p>
              </div>
            </div>
            <div v-else-if="suggestion.status === 'APPROVED'" class="adjust-state adjust-state--green">
              <span class="adjust-state__icon"><el-icon :size="19"><CircleCheck /></el-icon></span>
              <div>
                <strong>当前补货量已确认</strong>
                <p>最终确认量为 {{ formatQty(suggestion.finalQty) }} {{ suggestion.unit }}。如需再次修改，请联系总部处理。</p>
              </div>
            </div>
            <div v-else-if="suggestion.status === 'REJECTED'" class="adjust-state adjust-state--red">
              <span class="adjust-state__icon"><el-icon :size="19"><WarningFilled /></el-icon></span>
              <div>
                <strong>上一次调整未通过审批</strong>
                <p>最终确认量已恢复为系统建议量 {{ formatQty(suggestion.finalQty) }} {{ suggestion.unit }}。结合复核意见后，你可以在上方重新提交调整。</p>
              </div>
            </div>
          </section>

          <section class="drawer-section history-section">
            <div class="drawer-section__head">
              <div>
                <p class="section-eyebrow">Audit trail</p>
                <h3>调整记录</h3>
              </div>
              <span class="history-count">{{ history.length }} 条</span>
            </div>
            <div v-if="history.length" class="history-list">
              <article v-for="item in history" :key="item.id" class="history-item">
                <div class="history-item__top">
                  <div class="history-item__qty">
                    <span>{{ formatQty(item.beforeQty) }}</span>
                    <el-icon><Right /></el-icon>
                    <strong>{{ formatQty(item.afterQty) }}</strong>
                    <small>{{ item.unit }}</small>
                  </div>
                  <StatusBadge kind="adjustment" :value="item.status" />
                </div>
                <p class="history-item__reason">“{{ item.reason }}”</p>
                <p class="history-item__meta">{{ item.requestedByName }} · {{ formatDateTime(item.createdAt) }}</p>
                <div v-if="item.reviewedByName" class="history-item__review">
                  <span>复核人：{{ item.reviewedByName }} · {{ formatDateTime(item.reviewedAt) }}</span>
                  <p v-if="item.reviewComment">{{ item.reviewComment }}</p>
                </div>
              </article>
            </div>
            <div v-else class="history-empty">暂时没有调整记录，当前数量为系统建议量。</div>
          </section>
        </template>

        <div v-else-if="detailError" class="drawer-error">
          <span><el-icon :size="24"><WarningFilled /></el-icon></span>
          <h3>无法读取这条建议</h3>
          <p>{{ detailError }}</p>
          <el-button @click="detailVisible = false">关闭</el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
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

.suggestion-table {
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

.product-cell .cell-main {
  gap: 2px;
}

.product-cell .cell-main strong {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.qty-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.qty-cell strong,
.final-cell strong,
.stock-cell strong {
  font-family: var(--cf-font-numeric);
  font-size: 14px;
  font-weight: 600;
  color: #2b4538;
  white-space: nowrap;
}

.qty-cell strong small,
.final-cell strong small,
.stock-cell strong small {
  margin-left: 3px;
  font-family: var(--cf-font-body);
  font-size: 10px;
  font-weight: 400;
  color: #88958f;
}

.qty-cell span,
.final-cell span,
.stock-cell span {
  font-size: 10.5px;
  color: #94a09a;
  white-space: nowrap;
}

.final-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
  padding-left: 10px;
  border-left: 2px solid #e9ede7;
}

.final-cell--changed {
  border-left-color: #d7946c;
}

.final-cell--changed strong {
  color: #a9593b;
}

.stock-cell {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.amount-cell {
  font-family: var(--cf-font-numeric);
  font-size: 13px;
  font-weight: 600;
  color: #2b493b;
  white-space: nowrap;
}

.row-action {
  padding: 4px 0;
  font-size: 12px;
  font-weight: 600;
}

:deep(.el-table__fixed-right) {
  box-shadow: -8px 0 12px -12px rgba(23, 55, 44, 0.2);
}

/* ---------- Drawer ---------- */
.drawer-body {
  min-height: 100%;
  padding: 0 26px 30px;
  border-radius: 0;
}

.drawer-head {
  position: sticky;
  top: 0;
  z-index: 8;
  margin: 0 -26px;
  padding: 22px 26px 16px;
  background: rgba(251, 251, 248, 0.96);
  border-bottom: 1px solid #ecefe9;
  backdrop-filter: blur(8px);
}

.drawer-head__row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 14px;
}

.drawer-head__eyebrow {
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.05em;
  color: #8c9892;
}

.drawer-close {
  flex: none;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border: 1px solid #e3e7e0;
  border-radius: 10px;
  background: #fff;
  color: #607168;
  cursor: pointer;
  transition: all var(--cf-transition);
}

.drawer-close:hover {
  color: #254b3c;
  border-color: #c5d5cc;
  background: #f6faf7;
}

.drawer-title {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
}

.drawer-glyph {
  flex: none;
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 14px;
  font-family: var(--cf-font-display);
  font-size: 22px;
  font-weight: 700;
}

.drawer-title__text {
  min-width: 0;
}

.drawer-title__text h2 {
  margin: 0 0 4px;
  font-family: var(--cf-font-display);
  font-size: 24px;
  font-weight: 700;
  letter-spacing: 0.03em;
  color: #1b392e;
  line-height: 1.3;
}

.drawer-title__text p {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 5px 7px;
  margin: 0;
  font-size: 11px;
  color: #8b9791;
}

.drawer-title > .cf-badge {
  margin-left: auto;
  align-self: flex-start;
  flex: none;
}

.drawer-qty-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 11px;
  margin-top: 20px;
}

.qty-tile {
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 15px 15px 13px;
  border: 1px solid #e8ece6;
  border-radius: 15px;
  background: #fff;
  box-shadow: 0 5px 14px rgba(23, 55, 44, 0.025);
}

.qty-tile > span {
  font-size: 11px;
  color: #8a9791;
}

.qty-tile > strong {
  margin: 7px 0 6px;
  font-family: var(--cf-font-numeric);
  font-size: 25px;
  font-weight: 600;
  line-height: 1.15;
  color: #244537;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.qty-tile > strong small {
  margin-left: 4px;
  font-family: var(--cf-font-body);
  font-size: 10px;
  font-weight: 500;
  color: #87968f;
}

.qty-tile > p {
  margin: 0;
  font-size: 10px;
  line-height: 1.55;
  color: #96a19b;
}

.qty-tile--primary {
  color: #f8f2e8;
  border-color: transparent;
  background:
    radial-gradient(circle at 96% 0%, rgba(224, 138, 98, 0.32), transparent 42%),
    linear-gradient(135deg, #194435, #2a614d);
  box-shadow: 0 10px 20px rgba(25, 68, 53, 0.18);
}

.qty-tile--primary > span {
  color: rgba(244, 237, 224, 0.67);
}

.qty-tile--primary > strong {
  color: #fff8eb;
}

.qty-tile--primary > strong small {
  color: rgba(244, 237, 224, 0.68);
}

.qty-tile--primary > p {
  color: rgba(244, 237, 224, 0.55);
}

.qty-tile--changed {
  border-color: #f0d8ca;
  background: #fffaf6;
}

.qty-tile--changed > strong {
  color: #a9583b;
}

.qty-tile .qty-tile__money {
  font-size: 20px;
  color: #274739;
}

.drawer-section {
  margin-top: 22px;
}

.drawer-section__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 16px;
  margin-bottom: 10px;
}

.drawer-section__head h3 {
  margin: 0;
  font-family: var(--cf-font-display);
  font-size: 19px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: #1d3b30;
}

.drawer-section__head .section-eyebrow {
  margin-bottom: 3px;
  font-size: 9px;
}

.confidence-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 10.5px;
  color: #929e98;
  white-space: nowrap;
}

.history-count {
  font-family: var(--cf-font-numeric);
  font-size: 11px;
  color: #8e9a94;
}

.drawer-panel {
  padding: 18px;
  border: 1px solid #e9ece6;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 5px 15px rgba(23, 55, 44, 0.025);
}

.evidence-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 17px 16px;
}

.evidence-item {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.evidence-item > span {
  font-size: 10.5px;
  color: #8d9993;
}

.evidence-item > strong {
  font-family: var(--cf-font-numeric);
  font-size: 17px;
  font-weight: 600;
  line-height: 1.3;
  color: #294838;
  white-space: nowrap;
}

.evidence-item > strong small {
  margin-left: 3px;
  font-family: var(--cf-font-body);
  font-size: 10px;
  font-weight: 400;
  color: #8b9790;
}

.evidence-item > em {
  font-style: normal;
  font-size: 10px;
  line-height: 1.45;
  color: #a0aaa4;
}

.formula-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 17px;
  padding: 11px 12px;
  border-radius: 10px;
  color: #688074;
  background: #f3f8f4;
}

.formula-note .el-icon {
  flex: none;
  margin-top: 2px;
  color: #4e836d;
}

.formula-note p {
  margin: 0;
  font-size: 11px;
  line-height: 1.8;
  color: #71857a;
}

.formula-note strong {
  font-weight: 600;
  color: #3e6655;
}

.terms-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 26px;
  padding-top: 7px;
  padding-bottom: 7px;
}

.terms-grid > div {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px dashed #edf0eb;
}

.terms-grid > div:nth-last-child(-n + 2) {
  border-bottom: none;
}

.terms-grid span {
  flex: none;
  font-size: 11px;
  color: #909c96;
}

.terms-grid strong {
  font-size: 11.5px;
  font-weight: 600;
  color: #3c5347;
  text-align: right;
}

.adjust-panel {
  padding: 19px 18px 17px;
}

.adjust-intro {
  margin: 0 0 16px;
  font-size: 11.5px;
  line-height: 1.8;
  color: #85938c;
}

.adjust-form :deep(.el-form-item) {
  margin-bottom: 16px;
}

.adjust-form :deep(.el-form-item__label) {
  padding-bottom: 6px;
  font-size: 12px;
}

.qty-input-wrap {
  position: relative;
  width: 220px;
  max-width: 100%;
}

.qty-input-wrap :deep(.el-input-number .el-input__wrapper) {
  padding-right: 46px;
}

.qty-input-wrap :deep(.el-input-number__increase),
.qty-input-wrap :deep(.el-input-number__decrease) {
  width: 34px;
  background: #f6f8f4;
  color: #5e7a6c;
}

.qty-unit {
  position: absolute;
  top: 50%;
  right: 46px;
  z-index: 1;
  transform: translateY(-50%);
  font-size: 11px;
  color: #8d9b94;
  pointer-events: none;
}

.range-hint {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  width: 100%;
  margin-top: 8px;
  font-size: 11px;
  line-height: 1.65;
  color: #8d9892;
}

.range-hint i {
  flex: none;
  width: 5px;
  height: 5px;
  margin-top: 5px;
  border-radius: 50%;
  background: #9aa69f;
}

.range-hint--green {
  color: #40745e;
}

.range-hint--green i {
  background: #4d8b70;
}

.range-hint--amber {
  color: #a27436;
}

.range-hint--amber i {
  background: #ca944c;
}

.adjust-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  padding-top: 2px;
}

.adjust-state {
  display: flex;
  align-items: flex-start;
  gap: 11px;
  padding: 15px 16px;
  border: 1px solid transparent;
  border-radius: 14px;
}

.adjust-state--amber {
  border-color: #f0e2c9;
  background: #fdf7ea;
}

.adjust-state--green {
  border-color: #dcece2;
  background: #f2f8f3;
}

.adjust-state--red {
  border-color: #f1ded6;
  background: #fdf3ee;
}

.adjust-state__icon {
  flex: none;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  background: rgba(255, 255, 255, 0.65);
}

.adjust-state--amber .adjust-state__icon {
  color: #ad7b37;
}

.adjust-state--green .adjust-state__icon {
  color: #3e795f;
}

.adjust-state--red .adjust-state__icon {
  color: #b76047;
}

.adjust-state strong {
  display: block;
  margin: 1px 0 4px;
  font-size: 12px;
  font-weight: 600;
  color: #48584e;
}

.adjust-state p {
  margin: 0;
  font-size: 11px;
  line-height: 1.75;
  color: #8b897a;
}

.history-empty {
  padding: 22px 16px;
  border: 1px dashed #e2e7e1;
  border-radius: 14px;
  text-align: center;
  font-size: 12px;
  color: #98a39d;
}

.history-list {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.history-item {
  padding: 14px 15px;
  border: 1px solid #eaede7;
  border-radius: 14px;
  background: #fff;
}

.history-item__top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.history-item__qty {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  color: #345143;
}

.history-item__qty span {
  font-family: var(--cf-font-numeric);
  font-size: 14px;
  color: #88968f;
}

.history-item__qty .el-icon {
  align-self: center;
  font-size: 11px;
  color: #a6b1ac;
}

.history-item__qty strong {
  font-family: var(--cf-font-numeric);
  font-size: 17px;
  font-weight: 600;
  color: #264838;
}

.history-item__qty small {
  font-size: 10px;
  color: #8d9993;
}

.history-item__reason {
  margin: 8px 0 5px;
  font-size: 12px;
  line-height: 1.7;
  color: #4f6057;
}

.history-item__meta {
  margin: 0;
  font-size: 10.5px;
  color: #98a29d;
}

.history-item__review {
  margin-top: 9px;
  padding: 8px 10px;
  border-left: 2px solid #dfbb97;
  border-radius: 0 8px 8px 0;
  background: #faf8f2;
  font-size: 10.5px;
  line-height: 1.65;
  color: #8b7a66;
}

.history-item__review span {
  display: block;
}

.history-item__review p {
  margin: 3px 0 0;
  color: #6d6759;
}

.drawer-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 420px;
  text-align: center;
}

.drawer-error > span {
  width: 52px;
  height: 52px;
  display: grid;
  place-items: center;
  margin-bottom: 12px;
  border-radius: 16px;
  color: #b76c4c;
  background: #f8e9df;
}

.drawer-error h3 {
  margin: 0 0 7px;
  font-family: var(--cf-font-display);
  font-size: 20px;
  color: #1f3c31;
}

.drawer-error p {
  max-width: 360px;
  margin: 0 0 18px;
  font-size: 12px;
  line-height: 1.7;
  color: #8b9891;
}

@media (max-width: 760px) {
  .data-card__legend {
    display: none;
  }

  .drawer-head {
    margin: 0 -18px;
    padding: 18px 18px 14px;
  }

  .drawer-body {
    padding: 0 18px 24px;
  }

  .drawer-title__text h2 {
    font-size: 21px;
  }

  .evidence-grid {
    gap: 15px 12px;
  }

  .terms-grid {
    gap: 0 16px;
  }
}

@media (max-width: 560px) {
  .drawer-qty-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .qty-tile--primary {
    grid-column: 1 / -1;
  }

  .qty-tile--primary > strong {
    font-size: 27px;
  }

  .evidence-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .terms-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 0;
  }

  .terms-grid > div:nth-last-child(-n + 2) {
    border-bottom: 1px dashed #edf0eb;
  }

  .terms-grid > div:last-child {
    border-bottom: none;
  }

  .drawer-section__head {
    align-items: center;
  }
}
</style>

<style>
.suggestion-drawer .el-drawer__body {
  padding: 0;
  overflow: auto;
}

@media (max-width: 720px) {
  .suggestion-drawer {
    width: 100% !important;
  }
}
</style>
