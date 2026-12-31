import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { Result } from '@/types/common'

/** localStorage 中 JWT 的 key */
export const TOKEN_KEY = 'sr_token'

const service = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

service.interceptors.response.use(
  (resp) => {
    // 文件下载（responseType: 'blob'）直接返回 Blob
    if (resp.config.responseType === 'blob') {
      return resp.data
    }
    const body = resp.data as Result<unknown>
    if (body && body.code === 0) {
      return body.data
    }
    const msg = body?.message || '请求失败'
    if (!(resp.config as { silent?: boolean }).silent) {
      ElMessage.error(msg)
    }
    return Promise.reject(new Error(msg))
  },
  (error) => {
    const status = error?.response?.status as number | undefined
    const body = error?.response?.data as Partial<Result<unknown>> | undefined
    const msg =
      body?.message ||
      (status === 401
        ? '未登录或登录已过期'
        : status === 403
          ? '无权访问该资源'
          : '网络异常，请稍后重试')
    if (!((error?.config as { silent?: boolean } | undefined)?.silent === true)) {
      ElMessage.error(msg)
    }
    if (status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  },
)

/**
 * 统一 axios 实例：baseURL=/api/v1，自动带 Bearer，自动拆 Result 返回 data。
 * 业务代码只这样用：const data = await http.get<XxxResponse>('/replenishment/suggestions', { params })
 */
export default {
  get<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return service.get(url, config) as unknown as Promise<T>
  },
  post<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return service.post(url, data, config) as unknown as Promise<T>
  },
  put<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return service.put(url, data, config) as unknown as Promise<T>
  },
  patch<T>(url: string, data?: unknown, config?: AxiosRequestConfig): Promise<T> {
    return service.patch(url, data, config) as unknown as Promise<T>
  },
  delete<T>(url: string, config?: AxiosRequestConfig): Promise<T> {
    return service.delete(url, config) as unknown as Promise<T>
  },
}
