<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElButton, ElIcon } from 'element-plus'
import { ArrowLeft, House, Search } from '@element-plus/icons-vue'

import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const continueLinks = computed(() => [
  { name: 'dashboard', label: '运营总览', tone: 'green' },
  { name: 'suggestions', label: '补货建议', tone: 'terracotta' },
  { name: 'approvals', label: auth.isManager ? '我的调整' : '审批中心', tone: 'amber' },
  { name: 'ingredients', label: '食材档案', tone: 'blue' },
])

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
    <section class="state-card state-card--not-found">
      <div class="state-copy">
        <p class="state-eyebrow">Page Not Found · 404</p>
        <h1>你要找的页面，<br /><span class="state-highlight">走丢了</span></h1>
        <p class="state-lead">
          这个地址没有对应的页面，可能链接不完整、页面已调整，或者这条路径从未出现在今天的补货单上。
          不妨回到运营总览，从工作台重新出发。
        </p>

        <div class="route-chip">
          <span class="route-chip__icon">
            <el-icon :size="14"><Search /></el-icon>
          </span>
          <span class="route-chip__meta">
            <small>当前请求路径</small>
            <code>{{ route.fullPath }}</code>
          </span>
        </div>

        <div class="state-actions">
          <el-button type="primary" size="large" :icon="House" @click="goDashboard">回到运营总览</el-button>
          <el-button size="large" :icon="Search" @click="goSuggestions">查看补货建议</el-button>
          <el-button link :icon="ArrowLeft" class="state-back" @click="goBack">返回上一页</el-button>
        </div>
      </div>

      <div class="state-visual">
        <div class="state-art state-art--not-found" aria-hidden="true">
          <span class="art-figure">404</span>
          <span class="art-orbit"></span>

          <div class="lost-ticket">
            <span class="ticket-tape"></span>
            <div class="ticket-head">
              <span>FRESH LINK</span>
              <strong>NO. 404</strong>
            </div>
            <div class="ticket-title">今日补货单</div>
            <div class="ticket-lines">
              <i></i>
              <i></i>
              <i></i>
            </div>
            <div class="ticket-shelf">
              <span><b class="crate--green"></b><small>蔬菜</small></span>
              <span><b class="crate--amber"></b><small>粮油</small></span>
              <span><b class="crate--terracotta"></b><small>肉禽</small></span>
            </div>
            <div class="ticket-barcode"></div>
          </div>

          <div class="art-lens">
            <el-icon :size="31"><Search /></el-icon>
          </div>
          <span class="art-tag art-tag--top"><i></i>路线走丢了</span>
          <span class="art-tag art-tag--bottom">不在今天的补货单上</span>
        </div>
        <p class="art-caption">
          请检查链接是否完整，或使用上方导航重新进入相应的工作区。
        </p>
      </div>
    </section>

    <section class="state-continue" aria-label="常用工作区入口">
      <div class="state-continue__label">
        <span>常用入口</span>
        <small>从这里继续</small>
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
    radial-gradient(circle at 91% 7%, rgba(224, 180, 128, 0.18), transparent 32%),
    linear-gradient(132deg, #ffffff 0%, #fbfaf6 100%);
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
  line-height: 1.22;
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

.route-chip {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  max-width: 100%;
  padding: 9px 14px 9px 9px;
  border: 1px solid #ebe6da;
  border-radius: 14px;
  background: rgba(247, 245, 238, 0.88);
}

.route-chip__icon {
  flex: none;
  width: 31px;
  height: 31px;
  display: grid;
  place-items: center;
  border-radius: 10px;
  color: #9a754e;
  background: #f0e6d6;
}

.route-chip__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.route-chip__meta small {
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.1em;
  color: #a19581;
}

.route-chip__meta code {
  overflow: hidden;
  max-width: 290px;
  font-family: var(--cf-font-numeric);
  font-size: 11.5px;
  font-weight: 500;
  line-height: 1.5;
  color: #3c5646;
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
  bottom: 9px;
  left: 50%;
  width: 230px;
  height: 181px;
  border: 1px dashed #d8c8b2;
  border-radius: 50%;
  transform: translateX(-50%) rotate(13deg);
}

.art-orbit::before {
  position: absolute;
  top: 20px;
  left: 19px;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #d3986e;
  box-shadow: 0 0 0 5px rgba(211, 152, 110, 0.13);
  content: '';
}

.lost-ticket {
  position: absolute;
  top: 39px;
  left: 50%;
  width: 153px;
  height: 183px;
  padding: 22px 14px 12px;
  border: 1px solid #eee5d6;
  border-radius: 15px;
  background:
    linear-gradient(135deg, rgba(255, 255, 255, 0.62), transparent 45%),
    #fffdf8;
  box-shadow:
    0 21px 34px rgba(36, 58, 46, 0.19),
    0 2px 4px rgba(36, 58, 46, 0.06);
  transform: translateX(-50%) rotate(-6deg);
}

.lost-ticket::after {
  position: absolute;
  right: 0;
  bottom: 28px;
  left: 0;
  height: 1px;
  background: repeating-linear-gradient(90deg, #ded4c2 0 5px, transparent 5px 10px);
  content: '';
}

.ticket-tape {
  position: absolute;
  top: -9px;
  left: 50%;
  width: 62px;
  height: 19px;
  border-radius: 2px;
  background:
    linear-gradient(90deg, rgba(255, 255, 255, 0.16), transparent 28%),
    rgba(213, 163, 114, 0.74);
  box-shadow: 1px 2px 3px rgba(86, 60, 35, 0.08);
  transform: translateX(-50%) rotate(4deg);
}

.ticket-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px;
  font-family: var(--cf-font-numeric);
}

.ticket-head span {
  font-size: 6.5px;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: #a89a85;
}

.ticket-head strong {
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: #36604d;
}

.ticket-title {
  margin-top: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebe2d4;
  font-family: var(--cf-font-display);
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.12em;
  color: #284b3b;
}

.ticket-lines {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 5px;
  margin: 10px 0 11px;
}

.ticket-lines i {
  width: 100%;
  height: 3px;
  border-radius: 99px;
  background: #eee7da;
}

.ticket-lines i:nth-child(2) {
  width: 67%;
}

.ticket-lines i:nth-child(3) {
  width: 84%;
}

.ticket-shelf {
  display: flex;
  gap: 5px;
  padding: 6px 6px 5px;
  border-radius: 9px;
  background: #f7f3e9;
}

.ticket-shelf span {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 3px;
}

.ticket-shelf b {
  position: relative;
  width: 25px;
  height: 17px;
  border-radius: 4px;
}

.ticket-shelf b::before {
  position: absolute;
  top: 4px;
  right: 4px;
  left: 4px;
  height: 2px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.38);
  box-shadow: 0 6px 0 rgba(255, 255, 255, 0.28);
  content: '';
}

.crate--green {
  background: #79a48c;
}

.crate--amber {
  background: #d3a763;
}

.crate--terracotta {
  background: #cb8766;
}

.ticket-shelf small {
  font-size: 7.5px;
  line-height: 1.2;
  color: #8e8370;
}

.ticket-barcode {
  height: 13px;
  margin-top: 14px;
  border-radius: 1px;
  background: repeating-linear-gradient(
    90deg,
    #536357 0 1px,
    transparent 1px 3px,
    #536357 3px 4px,
    transparent 4px 7px,
    #536357 7px 9px,
    transparent 9px 11px
  );
  opacity: 0.5;
}

.art-lens {
  position: absolute;
  right: 34px;
  bottom: 38px;
  z-index: 2;
  width: 64px;
  height: 64px;
  display: grid;
  place-items: center;
  border: 8px solid #2d5947;
  border-radius: 50%;
  color: #2d5947;
  background: rgba(255, 255, 255, 0.3);
  box-shadow:
    0 12px 22px rgba(24, 55, 42, 0.2),
    inset 0 0 0 1px rgba(255, 255, 255, 0.2);
  backdrop-filter: blur(1px);
  transform: rotate(9deg);
}

.art-lens::after {
  position: absolute;
  right: -19px;
  bottom: -35px;
  width: 11px;
  height: 40px;
  border-radius: 7px;
  background: linear-gradient(90deg, #285342, #376c56);
  box-shadow: 2px 3px 5px rgba(22, 51, 38, 0.15);
  content: '';
  transform: rotate(-43deg);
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
  top: 47px;
  left: 0;
  padding: 8px 13px;
  font-size: 11px;
  transform: rotate(-4deg);
}

.art-tag--top i {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #c87c57;
  box-shadow: 0 0 0 3px rgba(200, 124, 87, 0.13);
}

.art-tag--bottom {
  right: 0;
  bottom: 5px;
  padding: 7px 12px;
  font-size: 10px;
  color: #846a4c;
  transform: rotate(2.5deg);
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

  .route-chip__meta code {
    max-width: 210px;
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
