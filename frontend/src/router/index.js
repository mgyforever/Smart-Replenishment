import { createRouter, createWebHistory } from 'vue-router'

import { useAuthStore } from '@/stores/auth'
import MainLayout from '@/layouts/MainLayout.vue'

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/Login.vue'),
    meta: { title: '登录', public: true },
  },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/Dashboard.vue'),
        meta: { title: '运营总览', requiresAuth: true },
      },
      {
        path: 'suggestions',
        name: 'suggestions',
        component: () => import('@/views/Suggestions.vue'),
        meta: { title: '补货建议', requiresAuth: true },
      },
      {
        path: 'approvals',
        name: 'approvals',
        component: () => import('@/views/Approvals.vue'),
        meta: { title: '调整与审批', requiresAuth: true },
      },
      {
        path: 'ingredients',
        name: 'ingredients',
        component: () => import('@/views/Ingredients.vue'),
        meta: { title: '食材档案', requiresAuth: true },
      },
      {
        path: 'stores',
        name: 'stores',
        component: () => import('@/views/Stores.vue'),
        meta: { title: '门店管理', requiresAuth: true, roles: ['ADMIN'] },
      },
      {
        path: 'forbidden',
        name: 'forbidden',
        component: () => import('@/views/Forbidden.vue'),
        meta: { title: '无访问权限', requiresAuth: true },
      },
      {
        path: ':pathMatch(.*)*',
        name: 'not-found',
        component: () => import('@/views/NotFound.vue'),
        meta: { title: '页面未找到', requiresAuth: true },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  },
})

router.beforeEach((to) => {
  const auth = useAuthStore()

  if (to.meta.requiresAuth && !auth.isAuthenticated) {
    return {
      name: 'login',
      query: to.fullPath && to.fullPath !== '/dashboard' ? { redirect: to.fullPath } : {},
    }
  }

  if (to.name === 'login' && auth.isAuthenticated) {
    return { name: 'dashboard' }
  }

  if (to.meta.roles && !to.meta.roles.includes(auth.role)) {
    return { name: 'forbidden' }
  }

  const baseTitle = '鲜链智补'
  document.title = to.name === 'login' ? `${to.meta.title} · ${baseTitle}` : `${to.meta.title} · ${baseTitle}`
  return true
})

export default router
