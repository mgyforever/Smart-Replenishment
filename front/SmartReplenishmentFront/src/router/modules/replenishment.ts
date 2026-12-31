import type { RouteRecordRaw } from 'vue-router'

/**
 * F2 智能补货建议 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 * 负责人：孟远。只在文件里登记本模块页面，示例：
 * {
 *   path: 'replenishment/xxx',
 *   name: 'replenishment-xxx',
 *   component: () => import('@/views/replenishment/SuggestionListView.vue'),
 *   meta: { title: 'F2', roles: ['ADMIN'], menu: true },
 * }
 * 页面清单见 docs/CODING_GUIDE.md §11.3
 */
const routes: RouteRecordRaw[] = []

export default routes
