<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { Bell, Box, DataAnalysis, Files, List, Setting, TrendCharts, Van } from '@element-plus/icons-vue'
import { useAuthStore } from '@/stores/auth'
import { useAppStore } from '@/stores/app'
import { ROLE_LABEL } from '@/types/auth'

const route = useRoute()
const auth = useAuthStore()
const app = useAppStore()

interface NavItem {
  label: string
  path: string
  icon: unknown
}

const groups: { label: string; items: NavItem[] }[] = [
  {
    label: '日常作业',
    items: [
      { label: '补货建议', path: '/replenishment/suggestions', icon: List },
      { label: '订货单', path: '/orders', icon: Box },
      { label: '收货验收', path: '/inventory/receipts', icon: Van },
      { label: '库存台账', path: '/inventory/ledger', icon: Files },
    ],
  },
  {
    label: '分析与预警',
    items: [
      { label: '预警中心', path: '/alerts', icon: Bell },
      { label: '指标看板', path: '/dashboard', icon: DataAnalysis },
    ],
  },
  {
    label: '配置',
    items: [
      { label: '补货参数', path: '/replenishment/params', icon: Setting },
      { label: '回测记录', path: '/replenishment/backtests', icon: TrendCharts },
    ],
  },
]

const displayName = computed(() => auth.user?.displayName ?? '张伟')
const roleLabel = computed(() => ROLE_LABEL[auth.user?.role ?? 'MANAGER'])

function isActive(path: string): boolean {
  return route.path === path || route.path.startsWith(path + '/')
}
</script>

<template>
  <aside class="sidebar">
    <div class="logo">
      <img class="mark" src="@/assets/logo.svg" alt="青禾" />
      <div class="lt">
        <b>青禾餐饮</b>
        <span>智能补货</span>
      </div>
    </div>

    <template v-for="g in groups" :key="g.label">
      <div class="grp">{{ g.label }}</div>
      <router-link
        v-for="item in g.items"
        :key="item.path"
        class="nv"
        :class="{ on: isActive(item.path) }"
        :to="item.path"
      >
        <el-icon><component :is="item.icon" /></el-icon>
        {{ item.label }}
      </router-link>
    </template>

    <div class="side-foot">
      <div class="sf-b">{{ app.currentStoreName }}</div>
      <div class="sf-s">S001　{{ roleLabel }} {{ displayName }}</div>
    </div>
  </aside>
</template>

<style scoped>
.sidebar {
  width: var(--layout-side);
  flex: none;
  background: var(--c-side);
  color: #dbe7e0;
  display: flex;
  flex-direction: column;
  padding: 18px 10px 14px;
  overflow: hidden;
}
.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 6px 16px;
}
.mark { width: 34px; height: 34px; border-radius: 8px; flex: none; }
.lt b {
  display: block;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 1.2px;
  color: #fff;
  line-height: 1.25;
}
.lt span {
  display: block;
  font-size: 10.5px;
  color: var(--c-side-dim);
  letter-spacing: 1.6px;
}
.grp {
  font-size: 11px;
  color: var(--c-side-dim);
  letter-spacing: 0.8px;
  padding: 14px 8px 6px;
}
.nv {
  display: flex;
  align-items: center;
  gap: 9px;
  height: 34px;
  padding: 0 9px;
  border-radius: 5px;
  font-size: 13px;
  color: var(--c-side-text);
  margin-bottom: 2px;
  position: relative;
}
.nv .el-icon { font-size: 16px; opacity: 0.85; }
.nv:hover { color: #fff; background: rgba(255, 255, 255, 0.05); }
.nv.on {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
  font-weight: 600;
}
.nv.on::before {
  content: '';
  position: absolute;
  left: 0;
  top: 9px;
  bottom: 9px;
  width: 3px;
  border-radius: 2px;
  background: #4ea781;
}
.nv.on .el-icon { opacity: 1; color: #7cc4a3; }
.side-foot {
  margin-top: auto;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
  padding: 12px 8px 0;
}
.sf-b { font-size: 12.5px; color: #fff; font-weight: 600; }
.sf-s { font-size: 11px; color: var(--c-side-dim); margin-top: 2px; }
</style>
