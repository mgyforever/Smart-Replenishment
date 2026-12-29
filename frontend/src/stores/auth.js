import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import { getProfileApi, loginApi } from '@/api/auth'
import { TOKEN_KEY, USER_KEY } from '@/api/request'

function readStoredUser() {
  try {
    const raw = localStorage.getItem(USER_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem(TOKEN_KEY) || '')
  const user = ref(readStoredUser())

  const isAuthenticated = computed(() => Boolean(token.value && user.value))
  const role = computed(() => user.value?.role || '')
  const isAdmin = computed(() => role.value === 'ADMIN')
  const isSupervisor = computed(() => role.value === 'SUPERVISOR')
  const isManager = computed(() => role.value === 'MANAGER')
  const isReviewer = computed(() => isAdmin.value || isSupervisor.value)
  const displayName = computed(() => user.value?.displayName || user.value?.username || '伙伴')
  const roleLabel = computed(() => user.value?.roleLabel || role.value)

  function persist() {
    if (token.value) {
      localStorage.setItem(TOKEN_KEY, token.value)
    } else {
      localStorage.removeItem(TOKEN_KEY)
    }
    if (user.value) {
      localStorage.setItem(USER_KEY, JSON.stringify(user.value))
    } else {
      localStorage.removeItem(USER_KEY)
    }
  }

  async function login(credentials) {
    const data = await loginApi(credentials)
    token.value = data.token
    user.value = data.user
    persist()
    return data
  }

  async function refreshProfile() {
    if (!token.value) return null
    const data = await getProfileApi()
    user.value = data
    persist()
    return data
  }

  function clearSession() {
    token.value = ''
    user.value = null
    localStorage.removeItem(TOKEN_KEY)
    localStorage.removeItem(USER_KEY)
  }

  return {
    token,
    user,
    isAuthenticated,
    role,
    isAdmin,
    isSupervisor,
    isManager,
    isReviewer,
    displayName,
    roleLabel,
    login,
    refreshProfile,
    clearSession,
  }
})
