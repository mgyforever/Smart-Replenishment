import http from './request'
import type { CurrentUser, LoginRequest, LoginResponse } from '@/types/auth'

/** POST /api/v1/auth/login */
export function login(data: LoginRequest): Promise<LoginResponse> {
  return http.post<LoginResponse>('/auth/login', data)
}

/** GET /api/v1/auth/me */
export function fetchMe(): Promise<CurrentUser> {
  return http.get<CurrentUser>('/auth/me')
}
