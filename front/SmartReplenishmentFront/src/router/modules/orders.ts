import type { RouteRecordRaw } from 'vue-router'

/**
 * F3 订货单与例外审批 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：宋懿达。只在文件里登记本模块页面，示例：
 * {
 *   path: 'orders/xxx',
 *   name: 'orders-xxx',
 *   component: () => import('@/views/orders/OrderListView.vue'),
 *   meta: { title: 'F3', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
