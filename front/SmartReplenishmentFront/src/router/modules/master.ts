import type { RouteRecordRaw } from 'vue-router'

/**
 * F1 主数据与数据接入 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：罗彬。只在文件里登记本模块页面，示例：
 * {
 *   path: 'master/xxx',
 *   name: 'master-xxx',
 *   component: () => import('@/views/master/StoreListView.vue'),
 *   meta: { title: 'F1', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
