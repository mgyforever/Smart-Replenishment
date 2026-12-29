import axios from 'axios'

export const TOKEN_KEY = 'chainfresh_token'
export const USER_KEY = 'chainfresh_user'

const http = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 20000,
  headers: {
    'Content-Type': 'application/json',
  },
})

http.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload.code === 'number') {
      if (payload.code !== 0) {
        return Promise.reject(new Error(payload.message || '请求失败，请稍后重试'))
      }
      return payload.data
    }
    return payload
  },
  (error) => {
    const status = error.response?.status
    const serverMessage = error.response?.data?.message
    let message = serverMessage

    if (!message) {
      if (error.code === 'ECONNABORTED') {
        message = '请求超时，请检查后端服务是否正常运行'
      } else if (error.message === 'Network Error') {
        message = '无法连接后端服务，请确认 Spring Boot 已启动'
      } else {
        message = error.message || '请求失败，请稍后重试'
      }
    }

    if (status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      if (window.location.pathname !== '/login') {
        window.location.assign('/login?expired=1')
      }
    }

    return Promise.reject(new Error(message))
  },
)

export default http
