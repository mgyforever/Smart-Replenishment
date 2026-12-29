<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowDown,
  Calendar,
  DataAnalysis,
  Expand,
  Food,
  List,
  Shop,
  Stamp,
  SwitchButton,
} from '@element-plus/icons-vue'

import BrandMark from '@/components/BrandMark.vue'
import { useAuthStore } from '@/stores/auth'
import { formatDate, todayString } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const mobileOpen = ref(false)
const isMobile = ref(false)
let mediaQuery

const navItems = computed(() => {
  const items = [
    { name: 'dashboard', label: '运营总览', icon: DataAnalysis },
    { name: 'suggestions', label: '补货建议', icon: Food },
    { name: 'approvals', label: auth.isManager ? '我的调整' : '审批中心', icon: Stamp },
  ]
  if (auth.isAdmin) {
    items.push({ name: 'stores', label: '门店管理', icon: Shop })
  }
  items.push({ name: 'ingredients', label: '食材档案', icon: List })
  return items
})

const activeName = computed(() => route.name)
const pageTitle = computed(() => {
  if (route.name === 'approvals') {
    return auth.isManager ? '我的调整' : '审批中心'
  }
  return route.meta.title || '鲜链智补'
})
const scopeLabel = computed(() => {
  if (auth.isManager) return auth.user?.storeName || '门店工作台'
  return auth.isAdmin ? '总部补货中心' : '区域运营中心'
})
const todayLabel = computed(() => formatDate(todayString()).replace(/^\d{4}年/, ''))
const avatarLetter = computed(() => auth.displayName.slice(0, 1))

function syncViewport(event) {
  isMobile.value = event.matches
  if (!event.matches) mobileOpen.value = false
}

onMounted(() => {
  mediaQuery = window.matchMedia('(max-width: 960px)')
  syncViewport(mediaQuery)
  mediaQuery.addEventListener('change', syncViewport)
})

onBeforeUnmount(() => {
  mediaQuery?.removeEventListener('change', syncViewport)
})

function navigate(name) {
  mobileOpen.value = false
  if (route.name !== name) {
    router.push({ name })
  }
}

async function handleLogout() {
  try {
    await ElMessageBox.confirm('退出后需要重新登录才能查看补货数据，确定继续吗？', '退出登录', {
      confirmButtonText: '退出登录',
      cancelButtonText: '继续使用',
      type: 'warning',
      customClass: 'cf-message-box',
    })
  } catch {
    return
  }
  auth.clearSession()
  ElMessage.success('已安全退出')
  router.replace({ name: 'login' })
}

function handleCommand(command) {
  if (command === 'logout') {
    handleLogout()
  } else if (command === 'records') {
    navigate('approvals')
  }
}
</script>

<template>
  <div class="app-shell">
    <transition name="backdrop-fade">
      <div v-if="mobileOpen" class="sidebar-backdrop" @click="mobileOpen = false"></div>
    </transition>

    <aside class="app-sidebar" :class="{ 'app-sidebar--open': mobileOpen }">
      <div class="sidebar-brand">
        <BrandMark :size="42" inverse />
        <div class="sidebar-brand__text">
          <strong>鲜链智补</strong>
          <span>FRESH LINK</span>
        </div>
      </div>

      <div class="sidebar-workspace">
        <span class="sidebar-workspace__eyebrow">当前工作台</span>
        <div class="sidebar-workspace__value">
          <i></i>
          <span>{{ auth.isManager ? scopeLabel : '连锁餐饮 · 智能补货' }}</span>
        </div>
      </div>

      <nav class="sidebar-nav" aria-label="主导航">
        <p class="sidebar-nav__label">工作空间</p>
        <button
          v-for="item in navItems"
          :key="item.name"
          type="button"
          class="nav-item"
          :class="{ 'nav-item--active': activeName === item.name }"
          :aria-current="activeName === item.name ? 'page' : undefined"
          @click="navigate(item.name)"
        >
          <el-icon :size="19"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
          <span v-if="item.name === 'approvals' && auth.isReviewer" class="nav-item__hint">复核</span>
        </button>
      </nav>

      <div class="sidebar-note">
        <span class="sidebar-note__mark">“</span>
        <p>用数据看见需求，<br />用经验校准每一箱。</p>
        <span class="sidebar-note__caption">补货工作手记</span>
      </div>

      <div class="sidebar-footer">
        <div class="sidebar-user">
          <span class="sidebar-user__avatar">{{ avatarLetter }}</span>
          <div class="sidebar-user__meta">
            <strong>{{ auth.displayName }}</strong>
            <span>{{ auth.roleLabel }}<template v-if="auth.user?.storeName"> · {{ auth.user.storeName }}</template></span>
          </div>
        </div>
        <button type="button" class="sidebar-logout" aria-label="退出登录" title="退出登录" @click="handleLogout">
          <el-icon :size="18"><SwitchButton /></el-icon>
        </button>
      </div>
    </aside>

    <div class="app-main">
      <header class="app-topbar">
        <div class="topbar-left">
          <button
            v-if="isMobile"
            type="button"
            class="topbar-menu"
            aria-label="打开导航菜单"
            @click="mobileOpen = true"
          >
            <el-icon :size="20"><Expand /></el-icon>
          </button>
          <div>
            <p class="topbar-eyebrow">{{ scopeLabel }}</p>
            <h2 class="topbar-title">{{ pageTitle }}</h2>
          </div>
        </div>

        <div class="topbar-right">
          <div class="topbar-date">
            <el-icon :size="15"><Calendar /></el-icon>
            <span>{{ todayLabel }}</span>
          </div>
          <span class="topbar-divider"></span>
          <el-dropdown trigger="click" @command="handleCommand">
            <button type="button" class="profile-trigger" aria-label="账号菜单">
              <span class="profile-avatar">{{ avatarLetter }}</span>
              <span class="profile-meta">
                <strong>{{ auth.displayName }}</strong>
                <small>{{ auth.roleLabel }}</small>
              </span>
              <el-icon :size="13" class="profile-arrow"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu class="profile-menu">
                <el-dropdown-item disabled>
                  {{ auth.user?.storeName || '总部 / 全部门店' }}
                </el-dropdown-item>
                <el-dropdown-item command="records" divided>
                  {{ auth.isManager ? '我的调整记录' : '审批中心' }}
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <main class="app-content">
        <router-view v-slot="{ Component }">
          <transition name="page-fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<style scoped>
.app-shell {
  min-height: 100vh;
  background:
    radial-gradient(circle at 88% -8%, rgba(209, 165, 112, 0.09), transparent 31%),
    var(--cf-canvas);
}

.app-sidebar {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 50;
  width: 238px;
  display: flex;
  flex-direction: column;
  padding: 26px 18px 18px;
  color: #eef3ef;
  background:
    radial-gradient(115% 55% at 0% 0%, rgba(205, 143, 98, 0.2), transparent 57%),
    linear-gradient(174deg, #184737 0%, #123b2e 46%, #0c2b22 100%);
  box-shadow: 10px 0 34px rgba(10, 35, 27, 0.09);
  overflow: hidden;
  transition: transform 0.26s cubic-bezier(0.4, 0, 0.2, 1);
}

.app-sidebar::before,
.app-sidebar::after {
  position: absolute;
  content: '';
  pointer-events: none;
}

.app-sidebar::before {
  top: -94px;
  right: -93px;
  width: 234px;
  height: 234px;
  border: 1px solid rgba(255, 255, 255, 0.055);
  border-radius: 50%;
  box-shadow:
    0 0 0 31px rgba(255, 255, 255, 0.024),
    0 0 0 66px rgba(255, 255, 255, 0.016);
}

.app-sidebar::after {
  right: -132px;
  bottom: -122px;
  width: 310px;
  height: 310px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(201, 137, 86, 0.17) 0%, rgba(201, 137, 86, 0) 68%);
}

.app-sidebar > * {
  position: relative;
  z-index: 1;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 0 5px;
  margin-bottom: 27px;
}

.sidebar-brand__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.sidebar-brand__text strong {
  font-family: var(--cf-font-display);
  font-size: 21px;
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: 0.14em;
  color: #f4f6f1;
  white-space: nowrap;
}

.sidebar-brand__text span {
  padding-left: 1px;
  font-family: var(--cf-font-numeric);
  font-size: 8.5px;
  font-weight: 500;
  letter-spacing: 0.31em;
  color: #a7bfb3;
}

.sidebar-workspace {
  display: flex;
  flex-direction: column;
  gap: 7px;
  padding: 12px 12px 12px;
  margin-bottom: 23px;
  border: 1px solid rgba(255, 255, 255, 0.075);
  border-radius: 13px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.08), rgba(255, 255, 255, 0.025));
}

.sidebar-workspace__eyebrow {
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.15em;
  color: #a6beb1;
}

.sidebar-workspace__value {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  font-weight: 500;
  line-height: 1.5;
  color: #eef4ef;
}

.sidebar-workspace__value i {
  flex: none;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #e0a777;
  box-shadow: 0 0 0 3px rgba(224, 167, 119, 0.16);
}

.sidebar-nav {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.sidebar-nav__label {
  margin: 0 0 5px 11px;
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.17em;
  color: #9bb2a6;
}

.nav-item {
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 12px;
  border: 0;
  border-radius: 11px;
  color: #c0d2c8;
  background: transparent;
  font-size: 12.5px;
  font-weight: 500;
  letter-spacing: 0.025em;
  text-align: left;
  cursor: pointer;
  transition:
    color var(--cf-transition),
    background-color var(--cf-transition),
    box-shadow var(--cf-transition);
}

.nav-item .el-icon {
  flex: none;
  color: #a8bfb3;
  transition: color var(--cf-transition), transform var(--cf-transition);
}

.nav-item:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.075);
}

.nav-item:hover .el-icon {
  color: #f1e4d4;
  transform: translateX(1px);
}

.nav-item--active,
.nav-item--active:hover {
  color: #fff;
  background: linear-gradient(90deg, rgba(255, 255, 255, 0.16), rgba(255, 255, 255, 0.065));
  box-shadow:
    inset 2.5px 0 0 #dfa679,
    inset 0 0 0 1px rgba(255, 255, 255, 0.065),
    0 6px 14px rgba(4, 22, 16, 0.13);
}

.nav-item--active .el-icon {
  color: #f1d0af;
}

.nav-item__hint {
  margin-left: auto;
  padding: 1px 6px;
  border: 1px solid rgba(234, 181, 135, 0.25);
  border-radius: 999px;
  font-size: 8.5px;
  font-weight: 500;
  letter-spacing: 0.04em;
  color: #f1c8a6;
  background: rgba(224, 164, 115, 0.12);
}

.sidebar-note {
  position: relative;
  margin-top: auto;
  margin-bottom: 16px;
  padding: 18px 14px 12px;
  border: 1px solid rgba(255, 255, 255, 0.075);
  border-radius: 15px;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.07), rgba(255, 255, 255, 0.02));
  overflow: hidden;
}

.sidebar-note::after {
  position: absolute;
  right: -25px;
  bottom: -28px;
  width: 82px;
  height: 82px;
  border: 1px solid rgba(255, 255, 255, 0.05);
  border-radius: 50%;
  content: '';
}

.sidebar-note__mark {
  position: absolute;
  top: -4px;
  left: 8px;
  font-family: Georgia, serif;
  font-size: 45px;
  line-height: 1;
  color: rgba(224, 172, 125, 0.3);
}

.sidebar-note p {
  position: relative;
  z-index: 1;
  margin: 0 0 9px;
  font-family: var(--cf-font-display);
  font-size: 12.5px;
  line-height: 1.85;
  letter-spacing: 0.04em;
  color: #e5ede7;
}

.sidebar-note__caption {
  position: relative;
  z-index: 1;
  font-size: 8.5px;
  font-weight: 500;
  letter-spacing: 0.17em;
  color: #9cb5a9;
}

.sidebar-footer {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 15px 2px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.085);
}

.sidebar-user {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
}

.sidebar-user__avatar {
  flex: none;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-family: var(--cf-font-display);
  font-size: 14px;
  font-weight: 700;
  color: #173d30;
  background: linear-gradient(135deg, #f1d2ae 0%, #d49a72 100%);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
}

.sidebar-user__meta {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.sidebar-user__meta strong {
  overflow: hidden;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;
  color: #f0f5f1;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-user__meta span {
  overflow: hidden;
  font-size: 9.5px;
  line-height: 1.45;
  color: #a0b7ab;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sidebar-logout {
  flex: none;
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  padding: 0;
  border: 0;
  border-radius: 9px;
  color: #a8beb2;
  background: transparent;
  cursor: pointer;
  transition: color var(--cf-transition), background-color var(--cf-transition);
}

.sidebar-logout:hover {
  color: #f6ddd0;
  background: rgba(203, 115, 78, 0.19);
}

.app-main {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 100vh;
  margin-left: 238px;
}

.app-topbar {
  position: sticky;
  top: 0;
  z-index: 35;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  min-height: 72px;
  padding: 0 30px;
  border-bottom: 1px solid rgba(31, 65, 51, 0.065);
  background: rgba(244, 242, 236, 0.85);
  backdrop-filter: blur(16px);
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 11px;
  min-width: 0;
}

.topbar-eyebrow {
  margin: 0 0 2px;
  font-size: 9px;
  font-weight: 500;
  letter-spacing: 0.14em;
  color: #a07e68;
}

.topbar-title {
  margin: 0;
  font-family: var(--cf-font-display);
  font-size: 18px;
  font-weight: 700;
  line-height: 1.35;
  letter-spacing: 0.04em;
  color: #214030;
}

.topbar-menu {
  flex: none;
  width: 37px;
  height: 37px;
  display: none;
  place-items: center;
  padding: 0;
  border: 1px solid #dfe5dd;
  border-radius: 10px;
  color: #405c4d;
  background: rgba(255, 255, 255, 0.65);
  cursor: pointer;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 13px;
  flex: none;
}

.topbar-date {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 10px;
  border: 1px solid rgba(217, 223, 214, 0.9);
  border-radius: 999px;
  font-size: 10.5px;
  font-weight: 500;
  letter-spacing: 0.02em;
  color: #687c71;
  background: rgba(255, 255, 255, 0.54);
  white-space: nowrap;
}

.topbar-date .el-icon {
  color: #b18661;
}

.topbar-divider {
  width: 1px;
  height: 21px;
  background: #dce2db;
}

.profile-trigger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 7px 4px 5px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  cursor: pointer;
  transition: background-color var(--cf-transition), box-shadow var(--cf-transition);
}

.profile-trigger:hover {
  background: rgba(255, 255, 255, 0.7);
  box-shadow: 0 4px 14px rgba(23, 55, 44, 0.065);
}

.profile-avatar {
  flex: none;
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-family: var(--cf-font-display);
  font-size: 14px;
  font-weight: 700;
  color: #f9f5ec;
  background: linear-gradient(135deg, #336f59 0%, #1e4d3d 100%);
  box-shadow: 0 4px 11px rgba(31, 79, 61, 0.2);
}

.profile-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 0;
  line-height: 1.35;
  text-align: left;
}

.profile-meta strong {
  max-width: 110px;
  overflow: hidden;
  font-size: 11.5px;
  font-weight: 600;
  color: #2d4538;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.profile-meta small {
  font-size: 9.5px;
  color: #8a988f;
  white-space: nowrap;
}

.profile-arrow {
  color: #91a198;
}

.app-content {
  flex: 1;
  width: 100%;
  min-width: 0;
  max-width: 1720px;
  margin: 0 auto;
  padding: 26px 30px 38px;
}

.sidebar-backdrop {
  display: none;
}

:global(.profile-menu) {
  min-width: 186px;
  padding: 6px;
  border-radius: 13px;
}

:global(.profile-menu .el-dropdown-menu__item) {
  padding: 8px 11px;
  border-radius: 8px;
  font-size: 12px;
}

@media (max-width: 960px) {
  .app-sidebar {
    width: 254px;
    transform: translateX(-105%);
  }

  .app-sidebar--open {
    transform: translateX(0);
  }

  .sidebar-backdrop {
    position: fixed;
    inset: 0;
    z-index: 45;
    display: block;
    background: rgba(6, 25, 19, 0.45);
    backdrop-filter: blur(3px);
  }

  .app-main {
    margin-left: 0;
  }

  .topbar-menu {
    display: grid;
  }

  .app-topbar {
    min-height: 68px;
    padding: 0 19px;
  }

  .app-content {
    padding: 22px 19px 32px;
  }
}

@media (max-width: 680px) {
  .topbar-date,
  .topbar-divider {
    display: none;
  }

  .profile-meta {
    display: none;
  }

  .profile-trigger {
    gap: 4px;
    padding: 3px;
  }

  .topbar-title {
    font-size: 16.5px;
  }
}

@media (max-width: 440px) {
  .app-topbar {
    gap: 8px;
    padding: 0 14px;
  }

  .app-content {
    padding: 18px 14px 28px;
  }
}

@media (max-height: 720px) and (min-width: 961px) {
  .app-sidebar {
    padding-top: 20px;
  }

  .sidebar-brand {
    margin-bottom: 18px;
  }

  .sidebar-workspace {
    margin-bottom: 16px;
  }

  .sidebar-note {
    display: none;
  }

  .sidebar-nav {
    margin-bottom: 20px;
  }
}
</style>
