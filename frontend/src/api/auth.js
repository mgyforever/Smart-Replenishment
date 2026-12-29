import http from './request'

export function loginApi(data) {
  return http.post('/auth/login', data)
}

export function getProfileApi() {
  return http.get('/auth/me')
}
