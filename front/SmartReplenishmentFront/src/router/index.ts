import { createRouter, createWebHistory } from 'vue-router'
import MainLayout from '@/layouts/MainLayout.vue'
import { TOKEN_KEY } from '@/api/request'
import { useAuthStore } from '@/stores/auth'

import masterRoutes from './modules/master'
import replenishmentRoutes from './modules/replenishment'
import ordersRoutes from './modules/orders'
import inventoryRoutes from './modules/inventory'
import alertsRoutes from './modules/alerts'
import dashboardRoutes from './modules/dashboard'

const moduleRoutes = [
  ...masterRoutes,
  ...replenishmentRoutes,
  ...ordersRoutes,
  ...inventoryRoutes,
  ...alertsRoutes,
  ...dashboardRoutes,
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/login/LoginView.vue'),
      meta: { public: true, title: '登录' },
    },
    {
      path: '/',
      component: MainLayout,
      children: [
        { path: '', name: 'home', redirect: '/replenishment/suggestions' },
        ...moduleRoutes,
        {
          path: '/403',
          name: 'forbidden',
          component: () => import('@/views/placeholder/ForbiddenView.vue'),
          meta: { title: '无权限' },
        },
        {
          path: ':pathMatch(.*)*',
          name: 'not-ready',
          component: () => import('@/views/placeholder/NotReadyView.vue'),
          meta: { title: '建设中' },
        },
      ],
    },
  ],
})

router.beforeEach(async (to) => {
  if (to.meta.public) return true
  const token = localStorage.getItem(TOKEN_KEY)
  if (!token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const auth = useAuthStore()
  if (!auth.user) {
    try {
      await auth.fetchMe()
    } catch {
      auth.logout()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }
  const roles = to.meta.roles as string[] | undefined
  if (roles && auth.user && !roles.includes(auth.user.role)) {
    return { path: '/403' }
  }
  return true
})

router.afterEach((to) => {
  const title = typeof to.meta.title === 'string' ? to.meta.title : ''
  document.title = title ? `${title} · 青禾餐饮` : '青禾餐饮 · 智能补货'
})

export default router
