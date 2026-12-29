<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  CircleCheck,
  InfoFilled,
  Money,
  Refresh,
  Stamp,
  Warning,
} from '@element-plus/icons-vue'

import MetricCard from '@/components/MetricCard.vue'
import { generateSuggestionsApi, getDashboardApi } from '@/api/replenishment'
import { useAuthStore } from '@/stores/auth'
import {
  formatDate,
  formatInteger,
  formatMoney,
  formatMoneyPlain,
  formatPercent,
  greetingText,
  todayString,
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const generating = ref(false)
const error = ref('')
const data = ref(null)

const categoryColors = ['#2f7059', '#c87f55', '#cc9a4d', '#5d8498', '#7b9870', '#b36d67', '#8e7aa5']

const summary = computed(() => data.value?.summary || {})
const stores = computed(() => data.value?.stores || [])
const categories = computed(() => data.value?.categories || [])
const suggestionDate = computed(() => data.value?.suggestionDate || todayString())
const approvedRate = computed(() => formatPercent(summary.value.approvedCount, summary.value.suggestionCount))
const ringStyle = computed(() => ({
  background: `conic-gradient(#efb284 0 ${approvedRate.value}%, rgba(255, 255, 255, 0.13) ${approvedRate.value}% 100%)`,
}))
const maxCategoryValue = computed(() => {
  const values = categories.value.map((item) => Number(item.finalValue) || 0)
  return Math.max(...values, 1)
})
const pendingCount = computed(() => summary.value.pendingApprovalCount || 0)
const lowStockCount = computed(() => summary.value.lowStockCount || 0)

const metrics = computed(() => [
  {
    label: '建议补货金额',
    value: formatMoneyPlain(summary.value.finalValue),
    prefix: '¥',
    hint: `按最终确认量 × 单价估算 · 覆盖 ${summary.value.storeCount || 0} 家门店`,
    icon: Money,
    tone: 'green',
  },
  {
    label: '已确认金额',
    value: formatMoneyPlain(summary.value.approvedValue),
    prefix: '¥',
    hint: `已确认 ${summary.value.approvedCount || 0} / ${summary.value.suggestionCount || 0} 条 · 确认率 ${approvedRate.value}%`,
    icon: CircleCheck,
    tone: 'blue',
  },
  {
    label: '待审批调整',
    value: formatInteger(pendingCount.value),
    suffix: '条',
    hint: pendingCount.value > 0 ? '门店提交的超区间调整，等待总部复核' : '当前没有等待复核的调整',
    icon: Stamp,
    tone: 'amber',
  },
  {
    label: '低库存食材项',
    value: formatInteger(lowStockCount.value),
    suffix: '项',
    hint: lowStockCount.value > 0 ? '库存已低于安全线，建议优先关注补货' : '全部门店库存均处于安全线之上',
    icon: Warning,
    tone: 'terracotta',
  },
])

const heroMessage = computed(() => {
  const value = summary.value
  if (!value.suggestionCount) {
    return auth.isManager
      ? '今天还没有分配到你的补货建议，可以稍后刷新，或联系总部确认数据生成情况。'
      : '今天还没有补货建议，可以先为全部门店生成一份建议。'
  }
  if (auth.isManager) {
    return `今天为你准备了 ${value.suggestionCount} 条补货建议，其中 ${value.openCount ?? 0} 条等待门店确认；有 ${value.pendingApprovalCount ?? 0} 条调整正在等待总部复核。`
  }
  return `全部门店已形成 ${value.suggestionCount} 条补货建议，${value.openCount ?? 0} 条仍待门店确认；有 ${value.pendingApprovalCount ?? 0} 条超区间调整等待总部复核。`
})

const focus = computed(() => {
  if (pendingCount.value > 0) {
    return {
      title: '有调整等待复核',
      text: `${pendingCount.value} 条超区间调整已提交，复核后将更新最终确认量与建议金额。`,
      action: auth.isManager ? '查看调整进度' : '前往审批中心',
      target: 'approvals',
      tone: 'amber',
    }
  }
  if (lowStockCount.value > 0) {
    return {
      title: '优先关注低库存食材',
      text: `${lowStockCount.value} 项食材库存低于安全库存，建议结合今天的需求预测优先处理。`,
      action: '查看补货建议',
      target: 'suggestions',
      tone: 'terracotta',
    }
  }
  return {
    title: '今日补货运行平稳',
    text: '库存水位与调整流程均无异常，可以按计划推进门店确认。',
    action: '查看补货建议',
    target: 'suggestions',
    tone: 'green',
  }
})

function percentOf(value, total) {
  return formatPercent(value, total)
}

async function loadDashboard(silent = false) {
  if (!silent) {
    loading.value = true
    error.value = ''
  }
  try {
    data.value = await getDashboardApi()
    if (route.query.denied) {
      ElMessage.warning('当前账号没有访问该页面的权限')
      router.replace({ name: 'dashboard' })
    }
  } catch (err) {
    error.value = err.message || '看板数据加载失败'
    if (silent) ElMessage.error(error.value)
  } finally {
    loading.value = false
  }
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
    await loadDashboard(true)
  } catch (err) {
    ElMessage.error(err.message || '生成补货建议失败')
  } finally {
    generating.value = false
  }
}

function go(name, query) {
  router.push({ name, query })
}

onMounted(() => loadDashboard())
</script>

<template>
  <div class="dashboard-page">
    <div v-if="error && !data" class="load-error cf-card">
      <span class="load-error__icon"><el-icon :size="26"><Warning /></el-icon></span>
      <h3>暂时无法获取运营数据</h3>
      <p>{{ error }}</p>
      <el-button type="primary" :icon="Refresh" @click="loadDashboard()">重新加载</el-button>
    </div>

    <div v-else v-loading="loading" element-loading-text="正在整理今日补货简报..." class="dashboard-body">
      <template v-if="data">
        <section class="dashboard-hero">
          <div class="dashboard-hero__inner">
            <div class="dashboard-hero__main">
              <p class="dashboard-hero__eyebrow">
                {{ formatDate(suggestionDate) }} · {{ auth.isManager ? auth.user?.storeName || '门店补货简报' : '今日补货简报' }}
              </p>
              <h2>{{ greetingText() }}，{{ auth.displayName }}。</h2>
              <p class="dashboard-hero__message">{{ heroMessage }}</p>
              <div class="dashboard-hero__actions">
                <el-button
                  v-if="auth.isAdmin"
                  size="large"
                  class="hero-button hero-button--light"
                  :loading="generating"
                  :icon="Stamp"
                  @click="generateSuggestions"
                >
                  {{ generating ? '正在生成...' : '生成今日补货建议' }}
                </el-button>
                <el-button
                  size="large"
                  class="hero-button hero-button--ghost"
                  :class="{ 'hero-button--primary-ghost': !auth.isAdmin }"
                  @click="go('suggestions')"
                >
                  {{ auth.isManager ? '查看我的补货建议' : '查看全部补货建议' }}
                  <el-icon class="el-icon--right"><ArrowRight /></el-icon>
                </el-button>
              </div>
            </div>

            <div class="dashboard-hero__side">
              <div class="hero-ring" :style="ringStyle">
                <div class="hero-ring__inner">
                  <strong>{{ approvedRate }}<small>%</small></strong>
                  <span>确认进度</span>
                </div>
              </div>
              <div class="hero-side-stats">
                <div>
                  <span>待确认</span>
                  <strong>{{ summary.openCount ?? 0 }}</strong>
                </div>
                <div>
                  <span>待审批</span>
                  <strong>{{ summary.pendingApprovalCount ?? 0 }}</strong>
                </div>
              </div>
            </div>
          </div>
          <span class="hero-decoration hero-decoration--one" aria-hidden="true"></span>
          <span class="hero-decoration hero-decoration--two" aria-hidden="true"></span>
        </section>

        <section class="metrics-grid" aria-label="关键运营指标">
          <MetricCard
            v-for="item in metrics"
            :key="item.label"
            :label="item.label"
            :value="item.value"
            :prefix="item.prefix"
            :suffix="item.suffix"
            :hint="item.hint"
            :icon="item.icon"
            :tone="item.tone"
          />
        </section>

        <section class="dashboard-grid">
          <article class="data-card store-card">
            <div class="data-card__head">
              <div>
                <h3>门店补货进度</h3>
                <p class="cf-card__sub">比较各门店建议确认情况，优先跟进低库存与待审批较多的门店。</p>
              </div>
              <button type="button" class="cf-card__more" @click="go('suggestions')">
                全部建议 <el-icon><ArrowRight /></el-icon>
              </button>
            </div>
            <el-table :data="stores" class="store-table" empty-text="暂无门店补货数据">
              <el-table-column label="门店 / 区域" min-width="160">
                <template #default="{ row }">
                  <button type="button" class="store-link" @click="go('suggestions', { storeId: row.storeId })">
                    {{ row.storeName }}
                  </button>
                  <div class="store-region">
                    {{ row.region }}
                    <span v-if="row.lowStockCount > 0" class="store-low">
                      <i></i>{{ row.lowStockCount }} 项低库存
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="建议 / 待确认" min-width="102">
                <template #default="{ row }">
                  <div class="store-count">
                    <strong>{{ row.suggestionCount }}</strong>
                    <span>待确认 {{ row.openCount }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="确认进度" min-width="170">
                <template #default="{ row }">
                  <div class="store-progress">
                    <div class="store-progress__track">
                      <span
                        :style="{ width: `${percentOf(row.approvedCount, row.suggestionCount)}%` }"
                        :class="{ 'store-progress__fill--warm': percentOf(row.approvedCount, row.suggestionCount) < 30 }"
                      ></span>
                    </div>
                    <div class="store-progress__meta">
                      <strong>{{ percentOf(row.approvedCount, row.suggestionCount) }}%</strong>
                      <span>{{ row.approvedCount }} / {{ row.suggestionCount }} 条</span>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="建议金额" min-width="112" align="right">
                <template #default="{ row }">
                  <span class="store-amount">{{ formatMoney(row.finalValue) }}</span>
                </template>
              </el-table-column>
            </el-table>
          </article>

          <article class="cf-card category-card">
            <div class="cf-card__head">
              <div>
                <h3 class="cf-card__title">品类建议金额</h3>
                <p class="cf-card__sub">按食材分类查看本日补货资金分布。</p>
              </div>
            </div>

            <div v-if="categories.length" class="category-list">
              <div v-for="(category, index) in categories" :key="category.category" class="category-row">
                <div class="category-row__head">
                  <span class="category-row__name">
                    <i :style="{ background: categoryColors[index % categoryColors.length] }"></i>
                    {{ category.category }}
                  </span>
                  <strong>{{ formatMoney(category.finalValue) }}</strong>
                </div>
                <div class="category-row__track">
                  <span
                    :style="{
                      width: `${Math.max((Number(category.finalValue) / maxCategoryValue) * 100, 3)}%`,
                      background: categoryColors[index % categoryColors.length],
                    }"
                  ></span>
                </div>
                <div class="category-row__meta">
                  <span>{{ category.suggestionCount }} 条建议 · 已确认 {{ category.approvedCount }} 条</span>
                  <span>{{ percentOf(category.approvedCount, category.suggestionCount) }}%</span>
                </div>
              </div>
            </div>
            <div v-else class="inline-empty">暂无品类金额数据</div>

            <div class="focus-note" :class="`focus-note--${focus.tone}`">
              <span class="focus-note__icon">
                <el-icon :size="17"><InfoFilled /></el-icon>
              </span>
              <div class="focus-note__text">
                <strong>{{ focus.title }}</strong>
                <p>{{ focus.text }}</p>
              </div>
              <button type="button" class="focus-note__link" @click="go(focus.target)">
                {{ focus.action }} <el-icon><ArrowRight /></el-icon>
              </button>
            </div>
          </article>
        </section>

        <p class="dashboard-footnote">
          <el-icon><InfoFilled /></el-icon>
          补货金额按「最终确认量 × 采购参考单价」估算，用于经营看板与决策参考，不等同采购订单结算金额。
        </p>
      </template>

      <div v-else class="dashboard-placeholder" aria-hidden="true">
        <div class="placeholder-block placeholder-block--hero"></div>
        <div class="placeholder-metrics">
          <div v-for="index in 4" :key="index" class="placeholder-block"></div>
        </div>
        <div class="placeholder-block placeholder-block--table"></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dashboard-body {
  min-height: 520px;
  border-radius: 18px;
}

.load-error {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 420px;
  padding: 40px 24px;
  text-align: center;
}

.load-error__icon {
  width: 58px;
  height: 58px;
  display: grid;
  place-items: center;
  margin-bottom: 16px;
  border-radius: 18px;
  color: #b36c4c;
  background: #f8e9df;
}

.load-error h3 {
  margin: 0 0 8px;
  font-family: var(--cf-font-display);
  font-size: 22px;
  color: #1e3c31;
}

.load-error p {
  max-width: 480px;
  margin: 0 0 20px;
  font-size: 13px;
  line-height: 1.75;
  color: #839089;
}

.dashboard-hero {
  position: relative;
  overflow: hidden;
  margin-bottom: 18px;
  border-radius: 22px;
  color: #f9f5eb;
  background:
    radial-gradient(circle at 88% 15%, rgba(224, 138, 98, 0.28), transparent 33%),
    linear-gradient(124deg, #14382f 0%, #194538 52%, #225342 100%);
  box-shadow: 0 22px 48px rgba(17, 51, 41, 0.19);
}

.dashboard-hero__inner {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 30px;
  padding: 29px 34px 28px;
}

.dashboard-hero__main {
  min-width: 0;
  max-width: 660px;
}

.dashboard-hero__eyebrow {
  margin: 0 0 10px;
  font-size: 11px;
  font-weight: 500;
  letter-spacing: 0.12em;
  color: #e6b58e;
}

.dashboard-hero h2 {
  margin: 0;
  font-family: var(--cf-font-display);
  font-size: clamp(25px, 2.5vw, 34px);
  font-weight: 700;
  letter-spacing: 0.03em;
  color: #fcf8ee;
}

.dashboard-hero__message {
  margin: 11px 0 0;
  max-width: 590px;
  font-size: 13px;
  line-height: 1.8;
  color: rgba(246, 241, 230, 0.72);
}

.dashboard-hero__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 21px;
}

.hero-button {
  height: 40px;
  padding: 0 17px;
  border-radius: 10px;
  font-size: 12.5px;
  font-weight: 600;
  letter-spacing: 0.02em;
  box-shadow: none;
}

.hero-button--light {
  color: #1d4537;
  background: #f4eadb;
  border: 1px solid #f4eadb;
  box-shadow: 0 9px 20px rgba(3, 26, 18, 0.2);
}

.hero-button--light:hover,
.hero-button--light:focus {
  color: #143a2d;
  background: #fbf3e6;
  border-color: #fbf3e6;
}

.hero-button--ghost {
  color: #f4eee2;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(255, 255, 255, 0.24);
}

.hero-button--ghost:hover,
.hero-button--ghost:focus {
  color: #fffaf0;
  background: rgba(255, 255, 255, 0.14);
  border-color: rgba(255, 255, 255, 0.38);
}

.dashboard-hero__side {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.hero-ring {
  width: 126px;
  height: 126px;
  padding: 9px;
  border-radius: 50%;
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.08), 0 14px 32px rgba(4, 25, 18, 0.22);
}

.hero-ring__inner {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 1px;
  border-radius: 50%;
  background: #173f33;
}

.hero-ring__inner strong {
  font-family: var(--cf-font-numeric);
  font-size: 26px;
  font-weight: 600;
  line-height: 1.1;
  color: #fff8ec;
}

.hero-ring__inner strong small {
  margin-left: 1px;
  font-size: 11px;
  font-weight: 400;
  color: rgba(255, 248, 236, 0.7);
}

.hero-ring__inner span {
  font-size: 10px;
  letter-spacing: 0.06em;
  color: rgba(244, 235, 218, 0.62);
}

.hero-side-stats {
  display: flex;
  gap: 26px;
  width: 100%;
  justify-content: center;
}

.hero-side-stats div {
  display: flex;
  align-items: baseline;
  gap: 6px;
  white-space: nowrap;
}

.hero-side-stats span {
  font-size: 10px;
  color: rgba(244, 235, 218, 0.56);
}

.hero-side-stats strong {
  font-family: var(--cf-font-numeric);
  font-size: 14px;
  font-weight: 500;
  color: #f8e7d0;
}

.hero-decoration {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.hero-decoration--one {
  width: 250px;
  height: 250px;
  right: -96px;
  bottom: -150px;
  border: 1px solid rgba(246, 223, 191, 0.13);
  box-shadow: 0 0 0 32px rgba(246, 223, 191, 0.025), 0 0 0 64px rgba(246, 223, 191, 0.018);
}

.hero-decoration--two {
  width: 160px;
  height: 160px;
  left: 48%;
  top: -135px;
  border: 1px solid rgba(255, 255, 255, 0.06);
}

.metrics-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  margin-bottom: 18px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.68fr) minmax(310px, 1fr);
  align-items: stretch;
  gap: 18px;
}

.store-card {
  min-width: 0;
}

.store-table {
  width: 100%;
}

.store-link {
  padding: 0;
  border: none;
  background: transparent;
  color: #243d32;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
  text-align: left;
  transition: color var(--cf-transition);
}

.store-link:hover {
  color: var(--cf-green-600);
}

.store-region {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 7px;
  margin-top: 4px;
  font-size: 11px;
  color: #8b9891;
}

.store-low {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #b56949;
}

.store-low i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #d68b64;
}

.store-count {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.store-count strong {
  font-family: var(--cf-font-numeric);
  font-size: 17px;
  font-weight: 500;
  line-height: 1.2;
  color: #264336;
}

.store-count span {
  font-size: 11px;
  color: #95a19a;
}

.store-progress {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-width: 118px;
}

.store-progress__track {
  height: 6px;
  overflow: hidden;
  border-radius: 999px;
  background: #edf0eb;
}

.store-progress__track span {
  display: block;
  height: 100%;
  min-width: 0;
  border-radius: inherit;
  background: linear-gradient(90deg, #4b8a70, #2c6a55);
  transition: width 0.5s ease;
}

.store-progress__track .store-progress__fill--warm {
  background: linear-gradient(90deg, #e2b47c, #cf8d61);
}

.store-progress__meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  font-size: 11px;
  color: #8f9b95;
}

.store-progress__meta strong {
  font-family: var(--cf-font-numeric);
  font-weight: 600;
  color: #3a5b4c;
}

.store-amount {
  font-family: var(--cf-font-numeric);
  font-size: 13px;
  font-weight: 600;
  color: #294a3b;
  white-space: nowrap;
}

.category-card {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.category-card .cf-card__head {
  padding-bottom: 10px;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 17px;
  padding: 8px 24px 4px;
}

.category-row__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.category-row__name {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 12.5px;
  font-weight: 600;
  color: #3b5146;
}

.category-row__name i {
  width: 7px;
  height: 7px;
  border-radius: 2px;
}

.category-row__head strong {
  font-family: var(--cf-font-numeric);
  font-size: 13px;
  font-weight: 600;
  color: #284638;
}

.category-row__track {
  height: 6px;
  margin: 8px 0 6px;
  border-radius: 999px;
  background: #f0f2ed;
  overflow: hidden;
}

.category-row__track span {
  display: block;
  height: 100%;
  border-radius: inherit;
  opacity: 0.88;
  transition: width 0.5s ease;
}

.category-row__meta {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  font-size: 10.5px;
  color: #95a09a;
}

.category-row__meta span:last-child {
  font-family: var(--cf-font-numeric);
}

.focus-note {
  display: flex;
  align-items: flex-start;
  gap: 10px;
  margin: auto 20px 20px;
  padding: 14px 14px 13px;
  border-radius: 14px;
  border: 1px solid transparent;
}

.category-list + .focus-note {
  margin-top: 20px;
}

.focus-note--amber {
  background: #fdf7ea;
  border-color: #f3e7cf;
}

.focus-note--terracotta {
  background: #fcf2ec;
  border-color: #f4e2d8;
}

.focus-note--green {
  background: #f1f7f2;
  border-color: #e0ede4;
}

.focus-note__icon {
  flex: none;
  width: 28px;
  height: 28px;
  display: grid;
  place-items: center;
  border-radius: 9px;
  color: #a67231;
  background: rgba(255, 255, 255, 0.76);
}

.focus-note--terracotta .focus-note__icon {
  color: #b46245;
}

.focus-note--green .focus-note__icon {
  color: #37715a;
}

.focus-note__text {
  min-width: 0;
}

.focus-note__text strong {
  display: block;
  margin: 1px 0 4px;
  font-size: 12px;
  font-weight: 600;
  color: #4e4632;
}

.focus-note--terracotta .focus-note__text strong {
  color: #6b4131;
}

.focus-note--green .focus-note__text strong {
  color: #2e5544;
}

.focus-note__text p {
  margin: 0;
  font-size: 11px;
  line-height: 1.65;
  color: #8d8370;
}

.focus-note--terracotta .focus-note__text p {
  color: #987766;
}

.focus-note--green .focus-note__text p {
  color: #74887b;
}

.focus-note__link {
  flex: none;
  display: inline-flex;
  align-items: center;
  gap: 3px;
  align-self: center;
  margin-left: auto;
  padding: 3px 0;
  border: none;
  background: transparent;
  color: #6f7462;
  font-size: 11px;
  font-weight: 600;
  cursor: pointer;
  white-space: nowrap;
}

.focus-note__link:hover {
  color: #3c5e4c;
}

.dashboard-footnote {
  display: flex;
  align-items: flex-start;
  gap: 7px;
  margin: 16px 4px 0;
  font-size: 11px;
  line-height: 1.65;
  color: #939e98;
}

.dashboard-footnote .el-icon {
  flex: none;
  margin-top: 2px;
}

.dashboard-placeholder {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.placeholder-block {
  height: 132px;
  border-radius: 18px;
  background: linear-gradient(90deg, #e9ebe5 25%, #f2f3ef 37%, #e9ebe5 63%);
  background-size: 400% 100%;
  animation: shimmer 1.6s infinite ease;
}

.placeholder-block--hero {
  height: 226px;
  border-radius: 22px;
}

.placeholder-block--table {
  height: 320px;
}

.placeholder-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.placeholder-metrics .placeholder-block {
  height: 132px;
}

@keyframes shimmer {
  0% {
    background-position: 100% 0;
  }
  100% {
    background-position: 0 0;
  }
}

@media (max-width: 1240px) {
  .metrics-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .dashboard-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .category-list {
    padding-bottom: 8px;
  }

  .focus-note {
    margin-top: 18px;
  }
}

@media (max-width: 760px) {
  .dashboard-hero__inner {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px 22px 23px;
    gap: 22px;
  }

  .dashboard-hero__side {
    flex-direction: row;
    align-items: center;
    gap: 22px;
  }

  .hero-ring {
    width: 104px;
    height: 104px;
    padding: 8px;
  }

  .hero-ring__inner strong {
    font-size: 22px;
  }

  .hero-side-stats {
    flex-direction: column;
    gap: 7px;
    width: auto;
  }

  .category-list {
    padding-left: 18px;
    padding-right: 18px;
  }

  .focus-note {
    flex-wrap: wrap;
  }

  .focus-note__link {
    margin-left: 38px;
  }
}

@media (max-width: 560px) {
  .metrics-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .placeholder-metrics {
    grid-template-columns: minmax(0, 1fr);
  }

  .dashboard-hero__actions {
    width: 100%;
  }

  .dashboard-hero__actions .el-button {
    flex: 1 1 auto;
    margin-left: 0;
  }
}
</style>
