<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Box,
  CircleCheck,
  Food,
  Goods,
  Lock,
  TrendCharts,
  User,
} from '@element-plus/icons-vue'

import BrandMark from '@/components/BrandMark.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少为 6 位', trigger: 'blur' },
  ],
}

const demoAccounts = [
  { role: '管理员', username: 'admin', password: 'Admin@123', initial: '管', tone: 'green' },
  { role: '区域督导', username: 'supervisor', password: 'Supervisor@123', initial: '督', tone: 'amber' },
  { role: '门店店长', username: 'manager1', password: 'Manager@123', initial: '店', tone: 'terracotta' },
]

const previewItems = [
  { name: '西兰花', note: '近 7 日销量平稳 · 安全库存 8 千克', qty: '18 千克', icon: Food, tone: 'green' },
  { name: '鲜鸡腿肉', note: '周末需求上行 · 提前期 1 天', qty: '40 千克', icon: Goods, tone: 'amber' },
  { name: '全脂牛奶', note: '保质期 7 天 · 按箱规取整', qty: '24 升', icon: Box, tone: 'blue' },
]

function fillAccount(account) {
  form.username = account.username
  form.password = account.password
  nextTick(() => formRef.value?.clearValidate())
}

async function handleSubmit() {
  if (!formRef.value || loading.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success(`欢迎回来，${auth.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    const safeRedirect = redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/dashboard'
    await router.replace(safeRedirect)
  } catch (error) {
    ElMessage.error(error.message || '登录失败，请检查账号与密码')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (route.query.expired) {
    ElMessage.warning('登录状态已失效，请重新登录')
    router.replace({ name: 'login' })
  }
})
</script>

<template>
  <div class="login-page">
    <section class="login-showcase">
      <div class="showcase-orb showcase-orb--one"></div>
      <div class="showcase-orb showcase-orb--two"></div>
      <div class="showcase-grid" aria-hidden="true"></div>

      <header class="showcase-brand">
        <BrandMark :size="46" inverse />
        <div class="showcase-brand__text">
          <strong>鲜链智补</strong>
          <span>FRESH LINK</span>
        </div>
      </header>

      <div class="showcase-body">
        <p class="showcase-eyebrow"><span></span>连锁餐饮 · 补货决策协同平台</p>
        <h1>让每一份食材，<br /><em>都在需要时抵达。</em></h1>
        <p class="showcase-desc">
          从销量预测到门店确认，再到总部复核，把经验沉淀成可解释、可追溯的补货决策。
        </p>

        <div class="showcase-preview">
          <div class="preview-card">
            <div class="preview-card__head">
              <div>
                <span class="preview-card__date">下一补货日 · 建议预览</span>
                <strong>静安旗舰店 <small>12 项食材</small></strong>
              </div>
              <span class="preview-card__pill">已生成</span>
            </div>

            <div class="preview-rows">
              <div v-for="item in previewItems" :key="item.name" class="preview-row">
                <span class="preview-row__icon" :class="`preview-row__icon--${item.tone}`">
                  <el-icon :size="18"><component :is="item.icon" /></el-icon>
                </span>
                <div class="preview-row__info">
                  <strong>{{ item.name }}</strong>
                  <small>{{ item.note }}</small>
                </div>
                <span class="preview-row__qty">{{ item.qty }}</span>
              </div>
            </div>

            <div class="preview-card__foot">
              <span><i></i>建议区间自动校验</span>
              <span>鲜链智补 · 补货建议</span>
            </div>
          </div>

          <div class="preview-float preview-float--top">
            <span class="preview-float__icon preview-float__icon--green">
              <el-icon :size="18"><TrendCharts /></el-icon>
            </span>
            <div>
              <span>近 7 日需求趋势</span>
              <strong>稳中有升 <small>+8.6%</small></strong>
            </div>
          </div>

          <div class="preview-float preview-float--bottom">
            <span class="preview-float__avatar">顾</span>
            <div>
              <span>总部复核</span>
              <strong>调整已通过</strong>
            </div>
            <el-icon :size="20" class="preview-float__check"><CircleCheck /></el-icon>
          </div>
        </div>

        <div class="showcase-metrics">
          <div><strong>3 级</strong><span>角色协同</span></div>
          <div><strong>全链路</strong><span>调整留痕</span></div>
          <div><strong>可解释</strong><span>补货依据</span></div>
        </div>
      </div>

      <footer class="showcase-footer">
        <span>© 2026 鲜链智补</span>
        <span>为每一餐的新鲜负责</span>
      </footer>
    </section>

    <section class="login-panel">
      <div class="login-mobile-brand">
        <BrandMark :size="38" />
        <div>
          <strong>鲜链智补</strong>
          <span>连锁餐饮智能补货系统</span>
        </div>
      </div>

      <div class="login-form-wrap">
        <p class="login-eyebrow">欢迎回来</p>
        <h2>登录你的补货工作台</h2>
        <p class="login-sub">使用分配给您的账号，查看门店建议并完成确认。</p>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-position="top"
          class="login-form"
          @keyup.enter="handleSubmit"
        >
          <el-form-item label="账号" prop="username">
            <el-input
              v-model="form.username"
              size="large"
              placeholder="请输入用户名"
              :prefix-icon="User"
              autocomplete="username"
              clearable
            />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              autocomplete="current-password"
              show-password
            />
          </el-form-item>

          <div class="login-assist">
            <span>初始密码由系统管理员提供</span>
            <span class="login-secure"><el-icon><Lock /></el-icon>安全登录</span>
          </div>

          <el-button type="primary" size="large" class="login-submit" :loading="loading" @click="handleSubmit">
            <span>{{ loading ? '正在验证...' : '进入工作台' }}</span>
            <el-icon v-if="!loading" class="el-icon--right"><ArrowRight /></el-icon>
          </el-button>
        </el-form>

        <div class="demo-block">
          <div class="demo-block__title">
            <span>演示账号</span>
            <small>点击角色卡片，自动填入账号</small>
          </div>
          <div class="demo-grid">
            <button
              v-for="account in demoAccounts"
              :key="account.username"
              type="button"
              class="demo-account"
              :class="{ 'demo-account--active': form.username === account.username }"
              @click="fillAccount(account)"
            >
              <span class="demo-account__avatar" :class="`demo-account__avatar--${account.tone}`">
                {{ account.initial }}
              </span>
              <span class="demo-account__text">
                <strong>{{ account.role }}</strong>
                <small>{{ account.username }}</small>
              </span>
            </button>
          </div>
        </div>

        <p class="login-footnote">登录即表示您同意遵循企业的数据使用与操作规范。</p>
      </div>
    </section>
  </div>
</template>

<style scoped>
.login-page {
  min-height: 100vh;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(480px, 0.88fr);
  background: #f7f4ed;
}

.login-showcase {
  position: relative;
  overflow: hidden;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  padding: 38px 58px 28px;
  color: #f5f0e5;
  background:
    radial-gradient(circle at 88% 12%, rgba(224, 138, 98, 0.24), transparent 28%),
    radial-gradient(circle at 6% 86%, rgba(90, 148, 123, 0.32), transparent 34%),
    linear-gradient(145deg, #102f28 0%, #183f35 48%, #1b493d 100%);
}

.showcase-orb {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(2px);
}

.showcase-orb--one {
  width: 420px;
  height: 420px;
  right: -180px;
  top: -140px;
  border: 1px solid rgba(243, 230, 205, 0.15);
  box-shadow: 0 0 0 52px rgba(243, 230, 205, 0.035), 0 0 0 104px rgba(243, 230, 205, 0.025);
}

.showcase-orb--two {
  width: 270px;
  height: 270px;
  left: -120px;
  bottom: 80px;
  background: rgba(216, 122, 82, 0.1);
  border: 1px solid rgba(216, 122, 82, 0.18);
}

.showcase-grid {
  position: absolute;
  inset: 0;
  opacity: 0.16;
  pointer-events: none;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: 46px 46px;
  mask-image: linear-gradient(to bottom, transparent 4%, #000 30%, transparent 92%);
}

.showcase-brand {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 13px;
}

.showcase-brand__text {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.showcase-brand__text strong {
  font-family: var(--cf-font-display);
  font-size: 23px;
  font-weight: 700;
  letter-spacing: 0.14em;
  line-height: 1;
}

.showcase-brand__text span {
  font-size: 9px;
  letter-spacing: 0.34em;
  color: rgba(245, 240, 229, 0.56);
}

.showcase-body {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 590px;
  margin: auto;
  padding: 34px 0 20px;
}

.showcase-eyebrow {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 0 0 22px;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.16em;
  color: #e4bd98;
}

.showcase-eyebrow span {
  width: 24px;
  height: 1px;
  background: #dd8e65;
}

.showcase-body h1 {
  margin: 0;
  font-family: var(--cf-font-display);
  font-size: clamp(38px, 4.2vw, 60px);
  font-weight: 700;
  line-height: 1.28;
  letter-spacing: 0.015em;
  color: #fbf7ef;
}

.showcase-body h1 em {
  font-style: normal;
  color: #efb284;
  position: relative;
}

.showcase-body h1 em::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -10px;
  height: 9px;
  background: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='240' height='9' viewBox='0 0 240 9'%3E%3Cpath d='M2 6.5C48 1.5 102 1 150 4.2c33 2.2 61 -2.2 88 -1.2' fill='none' stroke='%23dc7b53' stroke-width='2.2' stroke-linecap='round' opacity='.8'/%3E%3C/svg%3E") no-repeat left center / 100% 100%;
}

.showcase-desc {
  max-width: 460px;
  margin: 28px 0 0;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(243, 238, 226, 0.7);
}

.showcase-preview {
  position: relative;
  width: 100%;
  max-width: 520px;
  margin-top: 38px;
  padding: 12px 10px 16px 0;
}

.preview-card {
  position: relative;
  z-index: 1;
  padding: 22px 22px 16px;
  border-radius: 22px;
  color: var(--cf-ink);
  background: rgba(250, 247, 239, 0.97);
  box-shadow: 0 26px 60px rgba(4, 22, 17, 0.34);
  border: 1px solid rgba(255, 255, 255, 0.5);
}

.preview-card__head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
}

.preview-card__date {
  display: block;
  margin-bottom: 6px;
  font-size: 11px;
  letter-spacing: 0.04em;
  color: var(--cf-muted);
}

.preview-card__head strong {
  font-family: var(--cf-font-display);
  font-size: 21px;
  color: #1c352c;
}

.preview-card__head strong small {
  margin-left: 5px;
  font-family: var(--cf-font-body);
  font-size: 11px;
  font-weight: 500;
  color: #819089;
}

.preview-card__pill {
  flex: none;
  padding: 5px 10px;
  border-radius: 999px;
  font-size: 11px;
  font-weight: 600;
  color: #24604d;
  background: #e6f0ea;
}

.preview-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 0;
  border-top: 1px solid #e9eae4;
}

.preview-row__icon {
  flex: none;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  display: grid;
  place-items: center;
}

.preview-row__icon--green {
  color: #2b6c57;
  background: #e6f0ea;
}

.preview-row__icon--amber {
  color: #af7b36;
  background: #f5ead8;
}

.preview-row__icon--blue {
  color: #567c91;
  background: #e6eef2;
}

.preview-row__info {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.preview-row__info strong {
  font-size: 13px;
  font-weight: 600;
  color: #253b33;
}

.preview-row__info small {
  font-size: 11px;
  color: #87928d;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.preview-row__qty {
  margin-left: auto;
  flex: none;
  font-family: var(--cf-font-numeric);
  font-size: 14px;
  font-weight: 600;
  color: #1f4e3f;
}

.preview-card__foot {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding-top: 13px;
  border-top: 1px dashed #dfe2da;
  font-size: 10px;
  letter-spacing: 0.02em;
  color: #8b9691;
}

.preview-card__foot span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.preview-card__foot i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #4e9175;
}

.preview-float {
  position: absolute;
  z-index: 2;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: 15px;
  background: rgba(252, 249, 243, 0.96);
  color: var(--cf-ink);
  box-shadow: 0 16px 36px rgba(2, 19, 14, 0.3);
  backdrop-filter: blur(8px);
}

.preview-float > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.preview-float span {
  font-size: 10px;
  color: #85918b;
}

.preview-float strong {
  font-size: 12px;
  font-weight: 600;
  color: #243a32;
}

.preview-float strong small {
  margin-left: 4px;
  color: #2e7b5e;
}

.preview-float--top {
  top: -12px;
  right: 24px;
}

.preview-float--bottom {
  right: -8px;
  bottom: -14px;
}

.preview-float__icon {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: grid;
  place-items: center;
}

.preview-float__icon--green {
  color: #2e725a;
  background: #e4f0e8;
}

.preview-float__avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  font-size: 12px;
  font-weight: 600;
  color: #fff5e9 !important;
  background: #cb6e49;
}

.preview-float__check {
  color: #4a8b6c;
}

.showcase-metrics {
  display: flex;
  gap: 34px;
  margin-top: 36px;
}

.showcase-metrics div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.showcase-metrics strong {
  font-family: var(--cf-font-display);
  font-size: 20px;
  font-weight: 600;
  color: #f4e8d5;
  letter-spacing: 0.03em;
}

.showcase-metrics span {
  font-size: 11px;
  letter-spacing: 0.1em;
  color: rgba(243, 238, 226, 0.52);
}

.showcase-footer {
  position: relative;
  z-index: 2;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 10px;
  letter-spacing: 0.06em;
  color: rgba(243, 238, 226, 0.38);
}

.login-panel {
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px clamp(32px, 5vw, 76px);
  background:
    radial-gradient(circle at 92% 8%, rgba(230, 198, 167, 0.23), transparent 27%),
    #f8f5ef;
}

.login-panel::before {
  content: '';
  position: absolute;
  inset: 0;
  pointer-events: none;
  opacity: 0.5;
  background-image: radial-gradient(rgba(24, 63, 53, 0.09) 0.7px, transparent 0.7px);
  background-size: 16px 16px;
  mask-image: linear-gradient(140deg, transparent 25%, #000 100%);
}

.login-mobile-brand {
  display: none;
}

.login-form-wrap {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 420px;
  animation: login-rise 0.5s ease both;
}

.login-eyebrow {
  margin: 0 0 12px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.18em;
  color: #b56a47;
  text-transform: uppercase;
}

.login-form-wrap h2 {
  margin: 0;
  font-family: var(--cf-font-display);
  font-size: clamp(27px, 2.4vw, 34px);
  font-weight: 700;
  letter-spacing: 0.02em;
  color: #17372d;
  line-height: 1.3;
}

.login-sub {
  margin: 13px 0 30px;
  font-size: 13px;
  line-height: 1.75;
  color: #7a8680;
}

.login-form :deep(.el-form-item) {
  margin-bottom: 19px;
}

.login-form :deep(.el-form-item__label) {
  padding-bottom: 7px;
  font-size: 12px;
  font-weight: 600;
  color: #3d4f47;
  letter-spacing: 0.03em;
}

.login-form :deep(.el-input__wrapper) {
  padding: 1px 14px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 0 0 1px #e3e3da inset;
  transition: box-shadow 0.2s ease, background 0.2s ease;
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #bcc9c1 inset;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px var(--cf-green-700) inset, 0 0 0 4px rgba(37, 93, 76, 0.08);
}

.login-form :deep(.el-input__inner) {
  height: 44px;
  font-size: 14px;
}

.login-assist {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin: -1px 0 20px;
  font-size: 11px;
  color: #929a95;
}

.login-secure {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #637b70;
}

.login-submit {
  width: 100%;
  height: 48px;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.07em;
  background: linear-gradient(120deg, #1c5140, #2b6c56);
  border: none;
  box-shadow: 0 12px 24px rgba(27, 83, 64, 0.2);
}

.login-submit:hover,
.login-submit:focus {
  background: linear-gradient(120deg, #184837, #2b6a55);
  box-shadow: 0 14px 26px rgba(27, 83, 64, 0.28);
}

.login-submit .el-icon {
  margin-left: 8px;
}

.demo-block {
  margin-top: 30px;
  padding-top: 21px;
  border-top: 1px solid #e8e6de;
}

.demo-block__title {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 12px;
}

.demo-block__title span {
  font-size: 12px;
  font-weight: 600;
  color: #44554d;
  letter-spacing: 0.03em;
}

.demo-block__title small {
  font-size: 10px;
  color: #969d98;
}

.demo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 9px;
}

.demo-account {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  width: 100%;
  padding: 11px 10px;
  border: 1px solid #e5e4dc;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.55);
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.2s ease;
}

.demo-account:hover {
  border-color: #c8d6ce;
  background: #fff;
  transform: translateY(-1px);
  box-shadow: 0 8px 18px rgba(30, 68, 55, 0.06);
}

.demo-account--active {
  border-color: #2a6451;
  background: #fff;
  box-shadow: 0 0 0 2px rgba(38, 93, 75, 0.08);
}

.demo-account__avatar {
  width: 27px;
  height: 27px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 11px;
  font-weight: 700;
}

.demo-account__avatar--green {
  color: #255e4c;
  background: #deede5;
}

.demo-account__avatar--amber {
  color: #a97736;
  background: #f5e9d6;
}

.demo-account__avatar--terracotta {
  color: #b85f3c;
  background: #f7e2d8;
}

.demo-account__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.demo-account__text strong {
  font-size: 12px;
  font-weight: 600;
  color: #31443b;
}

.demo-account__text small {
  font-family: var(--cf-font-numeric);
  font-size: 10px;
  color: #8d9792;
}

.login-footnote {
  margin: 24px 0 0;
  text-align: center;
  font-size: 10px;
  color: #a2a7a3;
  letter-spacing: 0.02em;
}

@keyframes login-rise {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 1120px) {
  .login-showcase {
    padding-left: 38px;
    padding-right: 38px;
  }

  .login-page {
    grid-template-columns: minmax(0, 1fr) minmax(430px, 0.9fr);
  }

  .preview-float--bottom {
    right: 0;
  }
}

@media (max-width: 900px) {
  .login-page {
    grid-template-columns: 1fr;
  }

  .login-showcase {
    display: none;
  }

  .login-panel {
    align-items: flex-start;
    padding: 28px 22px 40px;
  }

  .login-mobile-brand {
    display: flex;
    align-items: center;
    gap: 10px;
    width: 100%;
    max-width: 420px;
    margin-bottom: 46px;
  }

  .login-mobile-brand > div {
    display: flex;
    flex-direction: column;
    gap: 3px;
  }

  .login-mobile-brand strong {
    font-family: var(--cf-font-display);
    font-size: 19px;
    letter-spacing: 0.12em;
    color: #1c4336;
  }

  .login-mobile-brand span {
    font-size: 10px;
    letter-spacing: 0.08em;
    color: #8b958f;
  }

  .login-panel {
    flex-direction: column;
  }
}

@media (max-width: 420px) {
  .demo-block__title small {
    display: none;
  }

  .demo-account {
    padding: 10px 8px;
  }
}
</style>
