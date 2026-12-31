/** 统一响应信封（编码规范 §9.1） */
export interface Result<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

/** 分页数据结构：page 从 1 开始 */
export interface PageResult<T> {
  records: T[]
  total: number
  page: number
  size: number
  pages: number
}

export interface PageQuery {
  page?: number
  size?: number
}
