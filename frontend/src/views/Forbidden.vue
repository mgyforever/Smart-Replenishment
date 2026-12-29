<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElButton, ElIcon } from 'element-plus'
import { ArrowLeft, Food, House, Lock } from '@element-plus/icons-vue'

import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const avatarLetter = computed(() => auth.displayName.slice(0, 1))

const continueLinks = [
  { name: 'dashboard', label: '运营总览', tone: 'green' },
  { name: 'suggestions', label: '补货建议', tone: 'terracotta' },
  { name: 'approvals', label: auth.isManager ? '我的调整' : '审批中心', tone: 'amber' },
  { name: 'ingredients', label: '食材档案', tone: 'blue' },
]

function goDashboard() {
  router.push({ name: 'dashboard' })
}

function goSuggestions() {
  router.push({ name: 'suggestions' })
}

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    goDashboard()
  }
}
</script>

<template>
  <div class="state-page">
    <section class="state-card state-card--forbidden">
      <div class="state-copy">
        <p class="state-eyebrow">Access Restricted · 403</p>
        <h1>这扇门只为<br /><span class="state-highlight">管理员</span>打开</h1>
        <p class="state-lead">
          你尝试进入的工作区仅对总部管理员开放。权限校验已拦截本次访问，受保护的数据不会被加载；
          补货建议、调整记录与食材档案仍可正常使用。
        </p>

        <div class="identity-chip">
          <span class="identity-chip__avatar">{{ avatarLetter }}</span>
          <span class="identity-chip__meta">
            <small>当前登录身份</small>
            <strong>{{ auth.displayName }} · {{ auth.roleLabel }}</strong>
          </span>
        </div>

        <div class="state-actions">
          <el-button type="primary" size="large" :icon="House" @click="goDashboard">回到运营总览</el-button>
          <el-button size="large" :icon="Food" @click="goSuggestions">查看补货建议</el-button>
          <el-button link :icon="ArrowLeft" class="state-back" @click="goBack">返回上一页</el-button>
        </div>
      </div>

      <div class="state-visual">
        <div class="state-art state-art--forbidden" aria-hidden="true">
          <span class="art-figure">403</span>
          <span class="art-orbit"></span>
          <span class="art-leaf art-leaf--a"></span>
          <span class="art-leaf art-leaf--b"></span>
          <span class="art-leaf art-leaf--c"></span>

          <div class="forbidden-door">
            <span class="door-glass"></span>
            <span class="door-line"></span>
            <span class="door-plate">
              <el-icon :size="25"><Lock /></el-icon>
            </span>
            <span class="door-handle"></span>
          </div>

          <span class="art-tag art-tag--top"><i></i>仅限管理员</span>
          <span class="art-tag art-tag--bottom">当前身份 · {{ auth.roleLabel }}</span>
        </div>
        <p class="art-caption">
          门店管理用于维护门店档案与负责人信息，仅总部管理员可以进入。
        </p>
      </div>
    </section>

    <section class="state-continue" aria-label="可继续访问的工作区">
      <div class="state-continue__label">
        <span>继续工作</span>
        <small>以下工作区仍可访问</small>
      </div>
      <div class="state-continue__links">
        <router-link
          v-for="link in continueLinks"
          :key="link.name"
          :to="{ name: link.name }"
          class="continue-link"
        >
          <i :class="`continue-link__dot continue-link__dot--${link.tone}`"></i>
          {{ link.label }}
          <span aria-hidden="true">↗</span>
        </router-link>
      </div>
    </section>
  </div>
</template>

<style scoped>
.state-page {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: calc(100vh - 150px);
  max-width: 1120px;
  margin: 0 auto;
}

.state-card {
  position: relative;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(290px, 0.88fr);
  align-items: center;
  gap: 22px;
  padding: 48px 54px 46px;
  border: 1px solid rgba(28, 62, 49, 0.06);
  border-radius: 30px;
  background:
    radial-gradient(circle at 92% 6%, rgba(224, 180, 128, 0.17), transparent 31%),
    linear-gradient(135deg, #ffffff 0%, #fbfaf6 100%);
  box-shadow: 0 22px 58px rgba(23, 55, 44, 0.075);
  overflow: hidden;
}

.state-card::before {
  position: absolute;
  top: 22px;
  left: 0;
  width: 4px;
  height: 64px;
  border-radius: 0 4px 4px 0;
  background: linear-gradient(180deg, #d5986e, rgba(213, 152, 110, 0.15));
  content: '';
}

.state-card::after {
  position: absolute;
  right: -170px;
  bottom: -190px;
  width: 380px;
  height: 380px;
  border: 1px solid rgba(46, 101, 79, 0.06);
  border-radius: 50%;
  box-shadow:
    0 0 0 38px rgba(46, 101, 79, 0.018),
    0 0 0 80px rgba(46, 101, 79, 0.014);
  content: '';
  pointer-events: none;
}

.state-copy,
.state-visual {
  position: relative;
  z-index: 1;
}

.state-eyebrow {
  margin: 0 0 13px;
  font-family: var(--cf-font-numeric);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.2em;
  text-transform: uppercase;
  color: #ba7753;
}

.state-copy h1 {
  margin: 0 0 18px;
  font-family: var(--cf-font-display);
  font-size: clamp(39px, 4.5vw, 58px);
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: 0.035em;
  color: #173a2d;
}

.state-highlight {
  position: relative;
  display: inline-block;
  isolation: isolate;
  color: #b96544;
}

.state-highlight::after {
  position: absolute;
  right: -3px;
  bottom: 3px;
  left: -3px;
  z-index: -1;
  height: 12px;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(226, 165, 119, 0.34), rgba(226, 165, 119, 0.08));
  content: '';
}

.state-lead {
  max-width: 500px;
  margin: 0 0 22px;
  font-size: 13px;
  line-height: 1.9;
  color: #76857e;
}

.identity-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: 100%;
  padding: 9px 14px 9px 10px;
  border: 1px solid #ebe6da;
  border-radius: 14px;
  background: rgba(247, 245, 238, 0.88);
}

.identity-chip__avatar {
  flex: none;
  width: 33px;
  height: 33px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-family: var(--cf-font-display);
  font-size: 14px;
  font-weight: 700;
  color: #fff8f1;
  background: linear-gradient(135deg, #cb8b63, #ad5f42);
}

.identity-chip__meta {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.identity-chip__meta small {
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.11em;
  color: #a19581;
}

.identity-chip__meta strong {
  overflow: hidden;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.5;
  color: #3d5548;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.state-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 26px;
}

.state-actions :deep(.el-button--large) {
  height: 42px;
  padding: 0 17px;
  font-size: 12.5px;
  border-radius: 11px;
}

.state-actions :deep(.el-button--primary) {
  box-shadow: 0 11px 22px rgba(33, 90, 72, 0.2);
}

.state-back {
  height: 42px;
  padding: 0 6px;
  font-size: 12px;
  font-weight: 500;
  color: #7e8d85;
}

.state-back:hover {
  color: #2c5b47;
}

.state-visual {
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 0;
}

.state-art {
  position: relative;
  width: 320px;
  height: 266px;
  max-width: 100%;
  animation: art-breathe 7s ease-in-out infinite;
}

@keyframes art-breathe {
  0%,
  100% {
    transform: translateY(0);
  }

  50% {
    transform: translateY(-5px);
  }
}

.art-figure {
  position: absolute;
  top: 0;
  right: 0;
  left: 0;
  text-align: center;
  font-family: var(--cf-font-numeric);
  font-size: 136px;
  font-weight: 700;
  line-height: 1;
  letter-spacing: 0.06em;
  color: rgba(35, 85, 65, 0.085);
  user-select: none;
}

.art-orbit {
  position: absolute;
  bottom: 3px;
  left: 50%;
  width: 236px;
  height: 187px;
  border: 1px dashed #d8c8b2;
  border-radius: 50%;
  transform: translateX(-50%) rotate(-15deg);
}

.art-orbit::before {
  position: absolute;
  top: 25px;
  right: 14px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #d3986e;
  box-shadow: 0 0 0 5px rgba(211, 152, 110, 0.13);
  content: '';
}

.forbidden-door {
  position: absolute;
  bottom: 28px;
  left: 50%;
  width: 118px;
  height: 183px;
  border: 1px solid rgba(255, 255, 255, 0.09);
  border-radius: 64px 64px 15px 15px 14px;
  background:
    radial-gradient(circle at 24% 12%, rgba(255, 255, 255, 0.13), transparent 33%),
    linear-gradient(128deg, #36715a 0%, #1f513f 57%, #143a2e 100%);
  box-shadow:
    inset 10px 0 0 rgba(255, 255, 255, 0.03),
    inset -1px 0 0 rgba(255, 255, 255, 0.08),
    0 29px 34px rgba(17, 50, 37, 0.24);
  transform: translateX(-50%);
}

.door-glass {
  position: absolute;
  top: 28px;
  left: 50%;
  width: 62px;
  height: 40px;
  border: 3px solid rgba(255, 255, 255, 0.11);
  border-radius: 31px 31px 9px 9px;
  background:
    linear-gradient(125deg, transparent 28%, rgba(255, 255, 255, 0.23) 28%, rgba(255, 255, 255, 0.23) 37%, transparent 37%),
    linear-gradient(180deg, #f0d8bc, #e4b78f);
  box-shadow: inset 0 -8px 12px rgba(126, 79, 44, 0.1);
  transform: translateX(-50%);
}

.door-glass::after {
  position: absolute;
  top: 50%;
  left: 0;
  width: 100%;
  height: 1px;
  background: rgba(132, 84, 47, 0.2);
  content: '';
}

.door-line {
  position: absolute;
  top: 82px;
  bottom: 17px;
  left: 50%;
  width: 63px;
  border: 1px solid rgba(255, 255, 255, 0.075);
  border-radius: 8px 8px 11px 11px;
  transform: translateX(-50%);
}

.door-plate {
  position: absolute;
  top: 99px;
  left: 50%;
  width: 49px;
  height: 49px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  color: #fff9f2;
  background: linear-gradient(140deg, #e7b78f 0%, #c97c56 62%, #af6042 100%);
  box-shadow:
    0 9px 16px rgba(7, 28, 20, 0.27),
    0 0 0 5px rgba(255, 255, 255, 0.075);
  transform: translateX(-50%);
}

.door-handle {
  position: absolute;
  top: 111px;
  right: 16px;
  width: 7px;
  height: 27px;
  border-radius: 999px;
  background: linear-gradient(180deg, #f1d4b1, #c18a5d);
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.19);
}

.art-tag {
  position: absolute;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border: 1px solid rgba(50, 81, 66, 0.06);
  border-radius: 999px;
  color: #3c5a4a;
  background: #fffefb;
  box-shadow: 0 10px 24px rgba(27, 60, 46, 0.13);
  font-weight: 600;
  letter-spacing: 0.025em;
  white-space: nowrap;
}

.art-tag--top {
  top: 52px;
  left: 1px;
  padding: 8px 13px;
  font-size: 11px;
  transform: rotate(-5deg);
}

.art-tag--top i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #4e9173;
  box-shadow: 0 0 0 3px rgba(78, 145, 115, 0.13);
}

.art-tag--bottom {
  right: 0;
  bottom: 42px;
  padding: 7px 12px;
  font-size: 10px;
  color: #846a4c;
  transform: rotate(3deg);
}

.art-leaf {
  position: absolute;
  width: 29px;
  height: 12px;
  border-radius: 100% 0 100% 0;
  background: linear-gradient(135deg, #94b69f, #5f8d75);
  opacity: 0.76;
}

.art-leaf::after {
  position: absolute;
  top: 50%;
  left: -9px;
  width: 13px;
  height: 1px;
  background: #8bac95;
  content: '';
}

.art-leaf--a {
  bottom: 56px;
  left: 26px;
  transform: rotate(25deg);
}

.art-leaf--b {
  bottom: 30px;
  left: 49px;
  width: 23px;
  transform: rotate(-22deg);
  opacity: 0.56;
}

.art-leaf--c {
  right: 35px;
  bottom: 20px;
  width: 24px;
  transform: rotate(190deg);
  opacity: 0.48;
}

.art-caption {
  max-width: 290px;
  margin: 0;
  font-size: 10.5px;
  line-height: 1.8;
  text-align: center;
  color: #93a099;
}

.state-continue {
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
  margin-top: 17px;
  padding: 16px 22px;
  border: 1px solid rgba(28, 62, 49, 0.055);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.55);
}

.state-continue__label {
  display: flex;
  flex-direction: column;
  gap: 1px;
  flex: none;
  padding-right: 20px;
  border-right: 1px solid #e3e8e0;
}

.state-continue__label span {
  font-family: var(--cf-font-display);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #304c3d;
}

.state-continue__label small {
  font-size: 9.5px;
  color: #9aa69f;
}

.state-continue__links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.continue-link {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 11px;
  border: 1px solid #e7ebe4;
  border-radius: 10px;
  color: #405d4d;
  background: #fff;
  font-size: 11.5px;
  font-weight: 500;
  transition:
    transform var(--cf-transition),
    border-color var(--cf-transition),
    box-shadow var(--cf-transition);
}

.continue-link:hover {
  border-color: #cdd9d0;
  box-shadow: 0 7px 16px rgba(27, 63, 47, 0.08);
  transform: translateY(-1px);
}

.continue-link > span {
  font-family: var(--cf-font-numeric);
  font-size: 10px;
  color: #a9b2ac;
}

.continue-link__dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
}

.continue-link__dot--green {
  background: #448267;
}

.continue-link__dot--terracotta {
  background: #c57956;
}

.continue-link__dot--amber {
  background: #bf914c;
}

.continue-link__dot--blue {
  background: #608498;
}

@media (max-width: 900px) {
  .state-card {
    grid-template-columns: minmax(0, 1fr);
    gap: 28px;
    padding: 36px 32px 34px;
  }

  .state-visual {
    order: -1;
  }

  .state-art {
    margin: -11px 0 -9px;
    transform: scale(0.9);
    animation: none;
  }
}

@media (max-width: 640px) {
  .state-page {
    min-height: 0;
  }

  .state-card {
    padding: 27px 20px 24px;
    border-radius: 23px;
  }

  .state-copy h1 {
    margin-bottom: 14px;
    font-size: clamp(34px, 9.3vw, 43px);
  }

  .state-lead {
    margin-bottom: 18px;
    font-size: 12.5px;
  }

  .state-actions {
    margin-top: 22px;
  }

  .state-actions :deep(.el-button--large) {
    flex: 1 1 calc(50% - 5px);
    min-width: 132px;
    padding: 0 11px;
  }

  .state-back {
    flex-basis: 100%;
    margin-left: 0 !important;
  }

  .state-art {
    width: 300px;
    margin: -20px 0 -20px;
    transform: scale(0.84);
  }

  .state-continue {
    padding: 15px 17px;
    gap: 12px;
  }

  .state-continue__label {
    flex-direction: row;
    align-items: baseline;
    gap: 8px;
    width: 100%;
    padding: 0 0 10px;
    border-right: 0;
    border-bottom: 1px solid #e3e8e0;
  }
}
</style>
