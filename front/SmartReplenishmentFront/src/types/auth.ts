export type RoleCode =
  | 'ADMIN'
  | 'PLANNER'
  | 'BUYER'
  | 'SUPERVISOR'
  | 'MANAGER'
  | 'CHEF'
  | 'CLERK'
  | 'FINANCE'

export const ROLE_LABEL: Record<RoleCode, string> = {
  ADMIN: '管理员',
  PLANNER: '总部计划员',
  BUYER: '采购员',
  SUPERVISOR: '区域督导',
  MANAGER: '店长',
  CHEF: '厨师长',
  CLERK: '库管/收货员',
  FINANCE: '财务',
}

export interface LoginRequest {
  username: string
  password: string
}

/** POST /api/v1/auth/login 的 data（与 F1 约定，见 CODING_GUIDE §9.3） */
export interface LoginResponse {
  token: string
  userId: number
  displayName: string
  role: RoleCode
  storeIds: number[]
  regionIds: string[]
}

/** GET /api/v1/auth/me 的 data */
export interface CurrentUser {
  userId: number
  displayName: string
  role: RoleCode
  storeIds: number[]
  regionIds: string[]
}
