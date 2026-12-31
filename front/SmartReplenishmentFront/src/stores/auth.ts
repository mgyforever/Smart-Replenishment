import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import http, { TOKEN_KEY } from '@/api/request'
import type { CurrentUser, LoginRequest, LoginResponse } from '@/types/auth'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref<CurrentUser | null>(null)

  const isLoggedIn = computed(() => Boolean(token.value))
  const role = computed(() => user.value?.role ?? '')

  async function login(payload: LoginRequest): Promise<LoginResponse> {
    const res = await http.post<LoginResponse>('/auth/login', payload)
    token.value = res.token
    localStorage.setItem(TOKEN_KEY, res.token)
    user.value = {
      userId: res.userId,
      displayName: res.displayName,
      role: res.role,
      storeIds: res.storeIds,
      regionIds: res.regionIds,
    }
    return res
  }

  async function fetchMe(): Promise<CurrentUser> {
    const me = await http.get<CurrentUser>('/auth/me')
    user.value = me
    return me
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
  }

  function hasRole(...roles: string[]): boolean {
    return roles.includes(role.value)
  }

  return { token, user, isLoggedIn, role, login, fetchMe, logout, hasRole }
})
