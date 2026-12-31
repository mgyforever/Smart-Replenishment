import { computed, onMounted } from 'vue'
import { useAuthStore } from '@/stores/auth'

/**
 * F1 主数据页面共用：刷新页面后补拉当前用户，并按后端角色矩阵控制写按钮。
 * 公共 AppTopbar / AppSidebar 不在 F1 修改范围内，这里只负责 F1 页面内部。
 */
export function useMasterAccess() {
  const auth = useAuthStore()

  const canMaintain = computed(() => auth.hasRole('ADMIN', 'PLANNER'))
  const canHandleException = computed(() => auth.hasRole('ADMIN', 'PLANNER', 'MANAGER'))

  onMounted(async () => {
    if (!auth.user) {
      try {
        await auth.fetchMe()
      } catch {
        // 401 由请求拦截器统一跳转登录；其余错误保留只读展示。
      }
    }
  })

  return { auth, canMaintain, canHandleException }
}
