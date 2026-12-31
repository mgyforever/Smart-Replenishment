import type { RouteRecordRaw } from 'vue-router'

/**
 * F1 主数据与数据接入 · 子路由（挂在 MainLayout 下，path 不要以 / 开头）
 */
const routes: RouteRecordRaw[] = [
  {
    path: 'master',
    redirect: '/master/stores',
  },
  {
    path: 'master/stores',
    name: 'master-stores',
    component: () => import('@/views/master/StoreListView.vue'),
    meta: { title: '门店管理', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
  {
    path: 'master/skus',
    name: 'master-skus',
    component: () => import('@/views/master/SkuBomView.vue'),
    meta: { title: 'SKU 与 BOM', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
  {
    path: 'master/suppliers',
    name: 'master-suppliers',
    component: () => import('@/views/master/SupplierListView.vue'),
    meta: { title: '供应商', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
  {
    path: 'master/calendar',
    name: 'master-calendar',
    component: () => import('@/views/master/CalendarView.vue'),
    meta: { title: '促销与团餐日历', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
  {
    path: 'master/import',
    name: 'master-import',
    component: () => import('@/views/master/PosImportView.vue'),
    meta: { title: 'POS 销售导入', roles: ['ADMIN', 'PLANNER'], menu: true },
  },
]

export default routes
