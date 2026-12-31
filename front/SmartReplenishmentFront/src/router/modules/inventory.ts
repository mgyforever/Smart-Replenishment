import type { RouteRecordRaw } from 'vue-router'

/**
 * F4 收货验收与库存 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：罗肖辉。只在文件里登记本模块页面，示例：
 * {
 *   path: 'inventory/xxx',
 *   name: 'inventory-xxx',
 *   component: () => import('@/views/inventory/ReceiptListView.vue'),
 *   meta: { title: 'F4', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
