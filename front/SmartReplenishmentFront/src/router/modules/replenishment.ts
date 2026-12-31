import type { RouteRecordRaw } from 'vue-router'

/**
 * F2 智能补货建议 · 子路由（挂在 MainLayout 下，path 以 / 开头也兼容；本文件只登记本模块页面）
 * 负责人：孟远。页面清单见 docs/CODING_GUIDE.md §11.3。
 */
const routes: RouteRecordRaw[] = [
  {
    path: '/replenishment/suggestions',
    name: 'replenishment-suggestions',
    component: () => import('@/views/replenishment/SuggestionListView.vue'),
    meta: { title: '补货建议', roles: ['ADMIN', 'PLANNER', 'SUPERVISOR', 'MANAGER', 'CHEF'], menu: true },
  },
  {
    path: '/replenishment/params',
    name: 'replenishment-params',
    component: () => import('@/views/replenishment/ParamListView.vue'),
    meta: { title: '补货参数', roles: ['ADMIN', 'PLANNER', 'SUPERVISOR', 'MANAGER'], menu: true },
  },
  {
    path: '/replenishment/backtests',
    name: 'replenishment-backtests',
    component: () => import('@/views/replenishment/BacktestView.vue'),
    meta: { title: '回测记录', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
]

export default routes
