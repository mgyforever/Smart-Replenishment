import type { RouteRecordRaw } from 'vue-router'

/**
 * F6 指标看板与报表 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：麻敬杭。只在文件里登记本模块页面，示例：
 * {
 *   path: 'dashboard/xxx',
 *   name: 'dashboard-xxx',
 *   component: () => import('@/views/dashboard/DashboardView.vue'),
 *   meta: { title: 'F6', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
