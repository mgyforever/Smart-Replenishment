import type { RouteRecordRaw } from 'vue-router'

/**
 * F5 预警中心 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：马晓俊毅。只在文件里登记本模块页面，示例：
 * {
 *   path: 'alerts/xxx',
 *   name: 'alerts-xxx',
 *   component: () => import('@/views/alerts/AlertListView.vue'),
 *   meta: { title: 'F5', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
