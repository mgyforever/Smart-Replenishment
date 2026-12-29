<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  CircleCheck,
  Clock,
  Close,
  InfoFilled,
  Refresh,
  Right,
  Search,
  Stamp,
  WarningFilled,
} from '@element-plus/icons-vue'

import PageHeader from '@/components/PageHeader.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { getSuggestionApi, getAdjustmentsApi, reviewAdjustmentApi } from '@/api/replenishment'
import { useAuthStore } from '@/stores/auth'
import { ADJUSTMENT_STATUS } from '@/utils/constants'
import { formatDateTime, formatQty } from '@/utils/format'

const auth = useAuthStore()

const query = reactive({
  status: auth.isReviewer ? 'PENDING' : '',
})
const pagination = reactive({ page: 1, size: 10, total: 0, pages: 0 })

const rows = ref([])
const loading = ref(false)
const listError = ref('')
let listRequestSeq = 0

const detailVisible = ref(false)
const detail = ref(null)
const context = ref(null)
const contextLoading = ref(false)
const contextError = ref('')
let contextRequestSeq = 0

const reviewComment = ref('')
const reviewing = ref('')

const suggestionContext = computed(() => context.value?.suggestion || null)
const contextHistory = computed(() => context.value?.history || [])
const canReview = computed(
  () => auth.isReviewer && detail.value?.status === 'PENDING' && !reviewing.value,
)
const rangeAssessment = computed(() => {
  const item = detail.value
  const suggestion = suggestionContext.value
  if (!item || !suggestion) return null
  const qty = Number(item.afterQty)
  const lower = Number(suggestion.lowerQty)
  const upper = Number(suggestion.upperQty)
  if (qty > upper) {
    return {
      tone: 'amber',
      label: `高于建议上限 ${formatQty(qty - upper)} ${item.unit}`,
    }
  }
  if (qty < lower) {
    return {
      tone: 'amber',
      label: `低于建议下限 ${formatQty(lower - qty)} ${item.unit}`,
    }
  }
  return { tone: 'green', label: '位于建议区间内' }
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

function contextCategory(row) {
  return context.value?.suggestion?.category || row.category || ''
}

function buildParams() {
  const params = { page: pagination.page, size: pagination.size }
  if (query.status) params.status = query.status
  return params
}

async function loadList() {
  const seq = ++listRequestSeq
  loading.value = true
  listError.value = ''
  try {
    const result = await getAdjustmentsApi(buildParams())
    if (seq !== listRequestSeq) return
    rows.value = result.records || []
    pagination.total = Number(result.total) || 0
    pagination.pages = Number(result.pages) || 0
  } catch (error) {
    if (seq !== listRequestSeq) return
    rows.value = []
    pagination.total = 0
    pagination.pages = 0
    listError.value = error.message || '调整申请加载失败'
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
  query.status = auth.isReviewer ? 'PENDING' : ''
  pagination.page = 1
  loadList()
}

function handlePageChange(page) {
  pagination.page = page
  loadList()
}

async function loadContext() {
  if (!detail.value) return
  const seq = ++contextRequestSeq
  contextLoading.value = true
  contextError.value = ''
  context.value = null
  try {
    const result = await getSuggestionApi(detail.value.suggestionId)
    if (seq !== contextRequestSeq) return
    context.value = result
  } catch (error) {
    if (seq !== contextRequestSeq) return
    contextError.value = error.message || '补货依据加载失败'
  } finally {
    if (seq === contextRequestSeq) contextLoading.value = false
  }
}

function openDetail(row) {
  detail.value = row
  reviewComment.value = ''
  context.value = null
  contextError.value = ''
  detailVisible.value = true
  loadContext()
}

function handleDrawerClosed() {
  contextRequestSeq += 1
  detail.value = null
  context.value = null
  contextError.value = ''
  contextLoading.value = false
  reviewComment.value = ''
  reviewing.value = ''
}

function emptyTitle() {
  if (auth.isReviewer) {
    return query.status === 'PENDING' ? '待审批队列已清空' : '没有符合条件的调整申请'
  }
  return '还没有调整记录'
}

function emptyDescription() {
  if (auth.isReviewer) {
    if (query.status === 'PENDING') {
      return '当前没有超出建议区间的调整，门店在建议区间内的申请已自动确认。'
    }
    return '可以切换审批状态或稍后刷新，查看其他调整记录。'
  }
  return '当您提交超出建议区间的调整后，会在这里显示审批进度与复核意见。'
}

async function handleReview(decision) {
  const row = detail.value
  if (!row || reviewing.value) return

  const comment = reviewComment.value.trim()
  if (decision === 'REJECT' && !comment) {
    ElMessage.warning('驳回申请时请填写复核意见，说明需要门店注意或补充的问题')
    return
  }
  if (comment.length > 200) {
    ElMessage.warning('复核意见不能超过 200 个字符')
    return
  }

  const isApprove = decision === 'APPROVE'
  try {
    await ElMessageBox.confirm(
      isApprove
        ? `批准后，本建议的最终确认量将从 ${formatQty(row.finalQty)} 更新为 ${formatQty(row.afterQty)} ${row.unit}，并向门店同步结果。`
        : `驳回后，本建议的最终确认量将恢复为系统建议量 ${formatQty(row.recommendedQty)} ${row.unit}，门店可重新提交调整。`,
      isApprove ? `批准调整至 ${formatQty(row.afterQty)} ${row.unit}？` : '驳回这笔调整申请？',
      {
        confirmButtonText: isApprove ? '确认批准' : '确认驳回',
        cancelButtonText: '再看看',
        type: isApprove ? 'info' : 'warning',
      },
    )
  } catch {
    return
  }

  reviewing.value = decision
  const wasLastOnPage = rows.value.length === 1 && pagination.page > 1
  try {
    const result = await reviewAdjustmentApi(row.id, { decision, comment })
    const finalQty = result?.suggestion?.finalQty ?? (isApprove ? row.afterQty : row.recommendedQty)
    ElMessage.success(
      isApprove
        ? `调整已批准，最终确认量已更新为 ${formatQty(finalQty)} ${row.unit}`
        : `调整已驳回，最终确认量已恢复为 ${formatQty(finalQty)} ${row.unit}`,
    )
    detailVisible.value = false
    if (wasLastOnPage) pagination.page -= 1
    await loadList()
  } catch (error) {
    ElMessage.error(error.message || '审批操作失败，请稍后重试')
  } finally {
    reviewing.value = ''
  }
}

onMounted(loadList)
</script>

<template>
  <div class="approvals-page">
    <PageHeader eyebrow="Adjustment Review" :title="auth.isReviewer ? '审批中心' : '我的调整'" :description="auth.isReviewer
      ? '审核门店超出建议区间的补货调整。结合申请原因、库存与预测依据作出判断，批准或驳回后结果会立即回写补货建议。'
      : '查看你提交的数量调整、当前审批进度和总部复核意见；只有超出建议区间的申请需要审批。'">
      <template #actions>
        <el-button :icon="Refresh" :loading="loading" @click="loadList">刷新</el-button>
      </template>
    </PageHeader>

    <section class="workflow-note" :class="{ 'workflow-note--manager': auth.isManager }">
      <span class="workflow-note__icon">
        <el-icon :size="21">
          <Stamp v-if="auth.isReviewer" />
          <Clock v-else />
        </el-icon>
      </span>
      <div class="workflow-note__text">
        <strong>{{ auth.isReviewer ? '需要你判断的，是超出建议区间的调整' : '提交之后，审批进度在这里跟踪' }}</strong>
        <p v-if="auth.isReviewer">
          建议区间内的调整已自动确认，不会进入审批队列。审核时请重点关注申请原因与建议区间的偏离幅度；驳回后，门店可以补充理由再次提交。
        </p>
        <p v-else>
          建议区间内的调整会立即生效；只有超出区间的申请会进入总部审批。审批通过前保持原最终确认量，驳回后恢复为系统建议量。
        </p>
      </div>
      <span v-if="auth.isReviewer" class="workflow-note__tag">只有超区间调整需要审批</span>
    </section>

    <section class="filter-bar approvals-filter" aria-label="调整申请筛选">
      <div class="filter-field">
        <label>审批状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option
            v-for="(meta, key) in ADJUSTMENT_STATUS"
            :key="key"
            :label="meta.label"
            :value="key"
          />
        </el-select>
      </div>
      <div class="approvals-filter__hint">
        <el-icon :size="14"><InfoFilled /></el-icon>
        <span>{{ auth.isReviewer ? '默认展示“待审批”申请，切换状态可回看已处理记录。' : '每次调整的申请量、最终确认量与复核结果都会保留在调整历史中。' }}</span>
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
          <h3>{{ auth.isReviewer ? '审批队列' : '调整记录' }}</h3>
          <p class="data-card__count">
            {{ query.status ? ADJUSTMENT_STATUS[query.status]?.label : '全部状态' }}
            <span class="count-divider"></span>
            共 <strong>{{ pagination.total }}</strong> 条
          </p>
        </div>
        <span class="data-card__legend">
          <i></i>
          {{ auth.isReviewer ? '点击“审批”查看依据并作出决定' : '点击“查看”了解本次调整的完整上下文' }}
        </span>
      </div>

      <el-table v-loading="loading" :data="rows" row-key="id" class="adjustment-table">
        <el-table-column label="食材 / 门店" min-width="200">
          <template #default="{ row }">
            <div class="product-cell">
              <span class="product-glyph" :class="`product-glyph--${categoryTone(contextCategory(row))}`">
                {{ row.ingredientName?.slice(0, 1) }}
              </span>
              <div class="cell-main">
                <strong>{{ row.ingredientName }}</strong>
                <small>{{ row.storeName }} · 申请 #{{ row.id }}</small>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="数量调整" min-width="156">
          <template #default="{ row }">
            <div class="delta-qty">
              <span>{{ formatQty(row.beforeQty) }}</span>
              <el-icon :size="11"><Right /></el-icon>
              <strong>{{ formatQty(row.afterQty) }}<small>{{ row.unit }}</small></strong>
            </div>
            <p class="delta-sub">
              建议 {{ formatQty(row.recommendedQty) }} · 当前确认 {{ formatQty(row.finalQty) }} {{ row.unit }}
            </p>
          </template>
        </el-table-column>
        <el-table-column label="申请说明" min-width="260">
          <template #default="{ row }">
            <p class="reason-text" :title="row.reason">{{ row.reason }}</p>
            <p class="applicant-line">{{ row.requestedByName }} · {{ formatDateTime(row.createdAt) }}</p>
          </template>
        </el-table-column>
        <el-table-column label="状态" min-width="142">
          <template #default="{ row }">
            <div class="status-cell">
              <StatusBadge kind="adjustment" :value="row.status" />
              <small v-if="row.reviewedByName">复核人 {{ row.reviewedByName }}</small>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="92" fixed="right" align="right">
          <template #default="{ row }">
            <el-button link type="primary" class="row-action" @click="openDetail(row)">
              {{ auth.isReviewer && row.status === 'PENDING' ? '审批' : '查看' }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <div class="table-empty">
            <span class="table-empty__icon">
              <el-icon :size="24">
                <CircleCheck v-if="auth.isReviewer && query.status === 'PENDING'" />
                <Search v-else />
              </el-icon>
            </span>
            <strong>{{ emptyTitle() }}</strong>
            <p>{{ emptyDescription() }}</p>
          </div>
        </template>
      </el-table>

      <div class="table-footer">
        <span class="table-footer__hint">
          {{ auth.isReviewer ? '批准后按申请数量更新最终确认量；驳回后恢复系统建议量。' : '审批结果会同步回写到补货建议的最终确认量。' }}
        </span>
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
      class="adjustment-drawer"
      :with-header="false"
      size="660px"
      @closed="handleDrawerClosed"
    >
      <div v-if="detail" class="drawer-body">
        <header class="drawer-head">
          <div class="drawer-head__row">
            <span class="drawer-head__eyebrow">
              调整申请 #{{ detail.id }} · {{ formatDateTime(detail.createdAt) }}
            </span>
            <button type="button" class="drawer-close" aria-label="关闭调整申请详情" @click="detailVisible = false">
              <el-icon :size="19"><Close /></el-icon>
            </button>
          </div>
          <div class="drawer-title">
            <span class="drawer-glyph" :class="`product-glyph--${categoryTone(suggestionContext?.category)}`">
              {{ detail.ingredientName?.slice(0, 1) }}
            </span>
            <div class="drawer-title__text">
              <h2>{{ detail.ingredientName }}</h2>
              <p>{{ detail.storeName }} · {{ detail.unit }} 计量</p>
            </div>
            <StatusBadge kind="adjustment" :value="detail.status" />
          </div>
        </header>

        <section class="compare-card" :class="`compare-card--${detail.status === 'PENDING' ? 'amber' : 'settled'}`">
          <div class="compare-card__label">
            <span>本次申请</span>
            <StatusBadge v-if="detail.status === 'PENDING'" label="尚未改变最终确认量" tone="amber" />
            <StatusBadge v-else-if="detail.suggestionStatus === 'APPROVED'" label="已回写补货建议" tone="green" />
          </div>
          <div class="compare-main">
            <div class="compare-col">
              <span>调整前确认量</span>
              <strong>{{ formatQty(detail.beforeQty) }}<small>{{ detail.unit }}</small></strong>
            </div>
            <div class="compare-change">
              <small>申请调整</small>
              <span><el-icon :size="18"><Right /></el-icon></span>
            </div>
            <div class="compare-col compare-col--target">
              <span>申请调整至</span>
              <strong>{{ formatQty(detail.afterQty) }}<small>{{ detail.unit }}</small></strong>
            </div>
          </div>
          <div class="compare-meta">
            <div><span>系统建议量</span><strong>{{ formatQty(detail.recommendedQty) }} {{ detail.unit }}</strong></div>
            <div><span>当前最终确认量</span><strong>{{ formatQty(detail.finalQty) }} {{ detail.unit }}</strong></div>
            <div v-if="suggestionContext"><span>建议区间</span><strong>{{ formatQty(suggestionContext.lowerQty) }} – {{ formatQty(suggestionContext.upperQty) }} {{ detail.unit }}</strong></div>
            <div v-else><span>补货建议编号</span><strong>#{{ detail.suggestionId }}</strong></div>
          </div>
        </section>

        <section class="drawer-section">
          <div class="drawer-section__head">
            <div>
              <p class="section-eyebrow">Reason for adjustment</p>
              <h3>申请说明</h3>
            </div>
          </div>
          <div class="reason-card">
            <p class="reason-card__text">“{{ detail.reason }}”</p>
            <p class="reason-card__meta">{{ detail.requestedByName }} · {{ formatDateTime(detail.createdAt) }}</p>
          </div>
        </section>

        <section v-if="canReview" class="decision-card">
          <div class="decision-card__head">
            <span class="decision-card__icon"><el-icon :size="20"><Stamp /></el-icon></span>
            <div>
              <h3>审批这笔调整</h3>
              <p v-if="suggestionContext">
                批准后最终确认量为 {{ formatQty(detail.afterQty) }} {{ detail.unit }}；驳回后恢复为系统建议量
                {{ formatQty(detail.recommendedQty) }} {{ detail.unit }}。
              </p>
              <p v-else>
                批准后按申请数量 {{ formatQty(detail.afterQty) }} {{ detail.unit }} 更新最终确认量，驳回后恢复系统建议量。
              </p>
            </div>
          </div>
          <el-input
            v-model="reviewComment"
            type="textarea"
            :rows="3"
            resize="vertical"
            maxlength="200"
            show-word-limit
            :disabled="!!reviewing"
            placeholder="填写复核意见（批准时可选，驳回时必填）。例如：已确认周末预订增加，同意本次备货调整。"
          />
          <div class="decision-actions">
            <el-button
              type="danger"
              plain
              :loading="reviewing === 'REJECT'"
              :disabled="!!reviewing"
              @click="handleReview('REJECT')"
            >
              驳回申请
            </el-button>
            <el-button
              type="primary"
              :loading="reviewing === 'APPROVE'"
              :disabled="!!reviewing"
              @click="handleReview('APPROVE')"
            >
              批准调整
            </el-button>
          </div>
          <p class="decision-hint">操作会立即更新该补货建议的最终确认量，并记录到调整历史中。</p>
        </section>

        <div v-else-if="auth.isManager && detail.status === 'PENDING'" class="status-note status-note--amber">
          <el-icon :size="17"><Clock /></el-icon>
          <span>正在等待总部审批。审批通过前，最终确认量保持为 {{ formatQty(detail.finalQty) }} {{ detail.unit }}。</span>
        </div>

        <section v-if="detail.reviewedByName" class="drawer-section">
          <div class="drawer-section__head">
            <div>
              <p class="section-eyebrow">Review result</p>
              <h3>复核结果</h3>
            </div>
            <StatusBadge kind="adjustment" :value="detail.status" />
          </div>
          <div class="review-result">
            <div class="review-result__head">
              <strong>{{ detail.reviewedByName }}</strong>
              <span>{{ formatDateTime(detail.reviewedAt) }}</span>
            </div>
            <p v-if="detail.reviewComment">{{ detail.reviewComment }}</p>
            <p v-else class="review-result__empty">复核人未填写补充意见。</p>
          </div>
        </section>

        <section class="drawer-section">
          <div class="drawer-section__head">
            <div>
              <p class="section-eyebrow">Replenishment rationale</p>
              <h3>补货依据</h3>
            </div>
            <StatusBadge v-if="rangeAssessment" :tone="rangeAssessment.tone" :label="rangeAssessment.label" />
          </div>

          <div v-if="contextLoading" class="drawer-panel skeleton-panel">
            <el-skeleton :rows="4" animated />
          </div>
          <div v-else-if="contextError" class="context-error">
            <el-icon :size="18"><WarningFilled /></el-icon>
            <span>{{ contextError }}。你仍可依据上方申请说明完成审批。</span>
            <el-button link type="primary" @click="loadContext">重新加载</el-button>
          </div>
          <template v-else-if="suggestionContext">
            <div class="drawer-panel">
              <div class="evidence-grid">
                <div class="evidence-item">
                  <span>近 7 日加权日均</span>
                  <strong>{{ formatQty(suggestionContext.averageDailyQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>有效数据 {{ suggestionContext.dataDays ?? 0 }} 天</em>
                </div>
                <div class="evidence-item">
                  <span>需求预测</span>
                  <strong>{{ formatQty(suggestionContext.forecastQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>覆盖 {{ suggestionContext.leadTimeDays }} 天提前期</em>
                </div>
                <div class="evidence-item">
                  <span>当前库存</span>
                  <strong>{{ formatQty(suggestionContext.onHandQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>门店可用库存</em>
                </div>
                <div class="evidence-item">
                  <span>在途库存</span>
                  <strong>{{ formatQty(suggestionContext.inTransitQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>已下单未到货</em>
                </div>
                <div class="evidence-item">
                  <span>安全库存</span>
                  <strong>{{ formatQty(suggestionContext.safetyStockQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>目标库存 {{ formatQty(suggestionContext.targetQty) }} {{ detail.unit }}</em>
                </div>
                <div class="evidence-item">
                  <span>系统建议量</span>
                  <strong>{{ formatQty(suggestionContext.recommendedQty) }}<small>{{ detail.unit }}</small></strong>
                  <em>区间 {{ formatQty(suggestionContext.lowerQty) }} – {{ formatQty(suggestionContext.upperQty) }} {{ detail.unit }}</em>
                </div>
              </div>
              <div class="formula-note">
                <el-icon :size="16"><InfoFilled /></el-icon>
                <p>
                  系统按近期销售推算需求，再扣除当前库存与在途库存得到净需求；建议量按箱规
                  <strong>{{ formatQty(suggestionContext.boxSpec) }} {{ detail.unit }}/箱</strong>
                  向上取整，并满足
                  <strong>{{ suggestionContext.moqBoxes }} 箱</strong>
                  起订量。申请量超出建议区间时，需要总部结合门店实际情况进行人工判断。
                </p>
              </div>
            </div>
          </template>
        </section>

        <section v-if="contextHistory.length" class="drawer-section">
          <div class="drawer-section__head">
            <div>
              <p class="section-eyebrow">Audit trail</p>
              <h3>调整轨迹</h3>
            </div>
            <span class="history-count">{{ contextHistory.length }} 条</span>
          </div>
          <div class="history-list">
            <article v-for="item in contextHistory" :key="item.id" class="history-item">
              <div class="history-item__top">
                <div class="history-item__qty">
                  <span>{{ formatQty(item.beforeQty) }}</span>
                  <el-icon><ArrowRight /></el-icon>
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
        </section>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.workflow-note {
  display: flex;
  align-items: flex-start;
  gap: 13px;
  margin-bottom: 16px;
  padding: 16px 18px;
  border: 1px solid #dce9e1;
  border-radius: 16px;
  background:
    radial-gradient(circle at 96% 0%, rgba(93, 144, 119, 0.09), transparent 35%),
    #f6faf7;
}

.workflow-note--manager {
  border-color: #eee3d2;
  background:
    radial-gradient(circle at 96% 0%, rgba(188, 134, 77, 0.1), transparent 35%),
    #fcf9f3;
}

.workflow-note__icon {
  flex: none;
  width: 39px;
  height: 39px;
  display: grid;
  place-items: center;
  border-radius: 11px;
  color: #386d58;
  background: #e3f0e8;
}

.workflow-note--manager .workflow-note__icon {
  color: #9b7037;
  background: #f4e8d5;
}

.workflow-note__text {
  min-width: 0;
  flex: 1;
}

.workflow-note__text strong {
  display: block;
  margin: 1px 0 4px;
  font-family: var(--cf-font-display);
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.01em;
  color: #294a3b;
}

.workflow-note--manager .workflow-note__text strong {
  color: #5f4c32;
}

.workflow-note__text p {
  margin: 0;
  max-width: 790px;
  font-size: 11.5px;
  line-height: 1.8;
  color: #788b80;
}

.workflow-note--manager .workflow-note__text p {
  color: #90856f;
}

.workflow-note__tag {
  flex: none;
  align-self: center;
  padding: 5px 10px;
  border: 1px solid rgba(79, 129, 105, 0.18);
  border-radius: 20px;
  font-size: 10px;
  font-weight: 500;
  color: #4e7d68;
  background: rgba(255, 255, 255, 0.55);
  white-space: nowrap;
}

.approvals-filter {
  display: grid;
  align-items: center;
  grid-template-columns: minmax(160px, 220px) minmax(0, 1fr) auto;
}

.approvals-filter .filter-field {
  min-width: 0;
}

.approvals-filter__hint {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  align-self: center;
  padding: 0 4px;
  font-size: 11px;
  line-height: 1.7;
  color: #8f9c95;
}

.approvals-filter__hint .el-icon {
  flex: none;
  margin-top: 3px;
  color: #9aaa9f;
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

.adjustment-table {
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

.adjustment-table .cell-main {
  gap: 2px;
}

.delta-qty {
  display: flex;
  align-items: baseline;
  gap: 6px;
  color: #334e42;
  white-space: nowrap;
}

.delta-qty > span {
  font-family: var(--cf-font-numeric);
  font-size: 13px;
  color: #8e9a94;
}

.delta-qty .el-icon {
  align-self: center;
  color: #a6b1ac;
}

.delta-qty strong {
  font-family: var(--cf-font-numeric);
  font-size: 16px;
  font-weight: 600;
  color: #a55a3d;
}

.delta-qty strong small {
  margin-left: 3px;
  font-family: var(--cf-font-body);
  font-size: 10px;
  font-weight: 400;
  color: #8d9993;
}

.delta-sub {
  margin: 4px 0 0;
  font-size: 10px;
  color: #97a29c;
  white-space: nowrap;
}

.reason-text {
  margin: 0;
  font-size: 12px;
  line-height: 1.7;
  color: #465a50;
  display: -webkit-box;
  overflow: hidden;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.applicant-line {
  margin: 4px 0 0;
  font-size: 10.5px;
  color: #9aa59f;
}

.status-cell {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
}

.status-cell > small {
  font-size: 10px;
  color: #97a29c;
}

.row-action {
  padding: 4px 0;
  font-size: 12px;
  font-weight: 600;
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

/* ---------- Drawer ---------- */
.drawer-body {
  min-height: 100%;
  padding: 0 26px 30px;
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
  letter-spacing: 0.03em;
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
  margin: 0;
  font-size: 11px;
  color: #8b9791;
}

.drawer-title > .cf-badge {
  margin-left: auto;
  align-self: flex-start;
  flex: none;
}

.compare-card {
  margin-top: 20px;
  padding: 16px 18px 14px;
  border: 1px solid #ebdfcd;
  border-radius: 17px;
  background:
    radial-gradient(circle at 96% 0%, rgba(201, 145, 86, 0.12), transparent 39%),
    #fffdf9;
}

.compare-card--settled {
  border-color: #e4ebe5;
  background:
    radial-gradient(circle at 96% 0%, rgba(90, 138, 113, 0.08), transparent 39%),
    #fcfdfb;
}

.compare-card__label {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 13px;
}

.compare-card__label > span:first-child {
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: #9c8970;
  text-transform: uppercase;
}

.compare-main {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  align-items: center;
  gap: 10px;
}

.compare-col {
  display: flex;
  flex-direction: column;
  gap: 5px;
  padding: 11px 13px;
  border: 1px solid #e9e7df;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.65);
}

.compare-col--target {
  border-color: #edc6ac;
  background: #fdf0e7;
}

.compare-card--settled .compare-col--target {
  border-color: #cfe4d9;
  background: #f1f8f3;
}

.compare-col > span {
  font-size: 10.5px;
  color: #8e938b;
}

.compare-col > strong {
  font-family: var(--cf-font-numeric);
  font-size: 25px;
  font-weight: 600;
  line-height: 1.2;
  color: #4a554e;
  white-space: nowrap;
}

.compare-col--target > strong {
  color: #a65b3e;
}

.compare-card--settled .compare-col--target > strong {
  color: #2e5c47;
}

.compare-col > strong small {
  margin-left: 4px;
  font-family: var(--cf-font-body);
  font-size: 10px;
  font-weight: 500;
  color: #8e978f;
}

.compare-change {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
  color: #b48c67;
}

.compare-change small {
  font-size: 9px;
  color: #ac9b87;
  white-space: nowrap;
}

.compare-change span {
  width: 27px;
  height: 27px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: rgba(196, 148, 101, 0.14);
}

.compare-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 7px 22px;
  margin-top: 13px;
  padding-top: 11px;
  border-top: 1px dashed #e8e2d8;
}

.compare-meta > div {
  display: flex;
  align-items: baseline;
  gap: 7px;
  font-size: 10.5px;
}

.compare-meta span {
  color: #9a9b92;
}

.compare-meta strong {
  font-family: var(--cf-font-numeric);
  font-size: 11px;
  font-weight: 500;
  color: #5d584d;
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

.history-count {
  font-family: var(--cf-font-numeric);
  font-size: 11px;
  color: #8e9a94;
}

.reason-card {
  padding: 16px 18px;
  border: 1px solid #e9e7e0;
  border-left: 3px solid #d2a37c;
  border-radius: 4px 15px 15px 4px;
  background: #fffdf9;
}

.reason-card__text {
  margin: 0 0 10px;
  font-family: var(--cf-font-display);
  font-size: 16px;
  line-height: 1.8;
  letter-spacing: 0.01em;
  color: #3e4c43;
}

.reason-card__meta {
  margin: 0;
  font-size: 10.5px;
  color: #9b9c92;
}

.decision-card {
  margin-top: 22px;
  padding: 18px 18px 15px;
  border: 1px solid #c5dccf;
  border-radius: 17px;
  background:
    radial-gradient(circle at 98% 0%, rgba(94, 152, 123, 0.11), transparent 38%),
    #f6fbf8;
  box-shadow: 0 8px 22px rgba(32, 87, 62, 0.05);
}

.decision-card__head {
  display: flex;
  align-items: flex-start;
  gap: 11px;
  margin-bottom: 14px;
}

.decision-card__icon {
  flex: none;
  width: 36px;
  height: 36px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  color: #32634f;
  background: #deeee4;
}

.decision-card__head h3 {
  margin: 1px 0 4px;
  font-family: var(--cf-font-display);
  font-size: 19px;
  font-weight: 700;
  color: #1e4434;
}

.decision-card__head p {
  margin: 0;
  font-size: 11px;
  line-height: 1.75;
  color: #6f8579;
}

.decision-card :deep(.el-textarea__inner) {
  background: rgba(255, 255, 255, 0.85);
}

.decision-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 13px;
}

.decision-hint {
  margin: 11px 0 0;
  text-align: right;
  font-size: 10px;
  color: #99a69f;
}

.status-note {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 18px;
  padding: 13px 15px;
  border: 1px solid #f0dfc2;
  border-radius: 13px;
  font-size: 11.5px;
  line-height: 1.75;
  color: #96733c;
  background: #fcf6ea;
}

.status-note .el-icon {
  flex: none;
  margin-top: 3px;
  color: #b2843f;
}

.review-result {
  padding: 15px 17px;
  border: 1px solid #e8ebe5;
  border-radius: 15px;
  background: #fff;
}

.review-result__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 7px;
}

.review-result__head strong {
  font-size: 12px;
  font-weight: 600;
  color: #3e5547;
}

.review-result__head span {
  font-size: 10.5px;
  color: #98a29d;
}

.review-result p {
  margin: 0;
  font-size: 12px;
  line-height: 1.8;
  color: #596b60;
}

.review-result .review-result__empty {
  color: #98a39d;
}

.drawer-panel {
  padding: 18px;
  border: 1px solid #e9ece6;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 5px 15px rgba(23, 55, 44, 0.025);
}

.skeleton-panel {
  min-height: 120px;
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

.context-error {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
  padding: 13px 15px;
  border: 1px solid #eedfd2;
  border-radius: 13px;
  font-size: 11px;
  line-height: 1.7;
  color: #987054;
  background: #fdf7f2;
}

.context-error > .el-icon {
  flex: none;
  color: #b57a57;
}

.context-error .el-button {
  margin-left: auto;
  font-size: 11px;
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

@media (max-width: 900px) {
  .approvals-filter {
    grid-template-columns: minmax(160px, 220px) minmax(0, 1fr);
  }

  .approvals-filter__hint {
    display: none;
  }

  .approvals-filter .filter-actions {
    grid-column: 2;
    justify-self: end;
  }
}

@media (max-width: 760px) {
  .workflow-note__tag,
  .data-card__legend {
    display: none;
  }

  .workflow-note {
    padding: 14px;
    gap: 11px;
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
}

@media (max-width: 640px) {
  .approvals-filter {
    grid-template-columns: minmax(0, 1fr);
  }

  .approvals-filter .filter-actions {
    grid-column: auto;
    justify-self: stretch;
  }

  .compare-main {
    gap: 6px;
  }

  .compare-col {
    padding: 10px;
  }

  .compare-col > strong {
    font-size: 21px;
  }

  .compare-change small {
    display: none;
  }

  .evidence-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .drawer-section__head {
    align-items: center;
  }

  .decision-hint {
    text-align: left;
  }
}
</style>

<style>
.adjustment-drawer .el-drawer__body {
  padding: 0;
  overflow: auto;
}

@media (max-width: 720px) {
  .adjustment-drawer {
    width: 100% !important;
  }
}
</style>
