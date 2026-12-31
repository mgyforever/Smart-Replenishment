import type { AxiosRequestConfig } from 'axios'
import http from './request'
import type {
  BacktestRecord,
  BacktestRequest,
  ParamItem,
  ParamUpdateRequest,
  RecalculateRequest,
  RecalculateResponse,
  SalesDaily,
  SuggestionResponse,
} from '@/types/replenishment'

type SilentConfig = AxiosRequestConfig & { silent?: boolean }

/** GET /api/v1/replenishment/suggestions —— 某门店某日的已发布建议；无建议时后端 404（silent：不弹全屏错误） */
export function getSuggestions(storeId: number, sugDate: string): Promise<SuggestionResponse> {
  const cfg: SilentConfig = { params: { storeId, sugDate }, silent: true }
  return http.get<SuggestionResponse>('/replenishment/suggestions', cfg)
}

/** POST /api/v1/replenishment/suggestions/recalculate —— 手动重算，发布为新版本 */
export function recalculate(req: RecalculateRequest): Promise<RecalculateResponse> {
  return http.post<RecalculateResponse>('/replenishment/suggestions/recalculate', req)
}

/** GET /api/v1/replenishment/params —— 参数版本列表（skuId 可选） */
export function listParams(storeId: number, skuId?: number): Promise<ParamItem[]> {
  return http.get<ParamItem[]>('/replenishment/params', { params: { storeId, skuId } })
}

/** PUT /api/v1/replenishment/params/{paramId} —— 修改参数（保存为新版本） */
export function updateParam(paramId: number, req: ParamUpdateRequest): Promise<ParamItem> {
  return http.put<ParamItem>(`/replenishment/params/${paramId}`, req)
}

/** GET /api/v1/replenishment/backtests —— 回测记录 */
export function listBacktests(storeId: number, from?: string, to?: string): Promise<BacktestRecord[]> {
  return http.get<BacktestRecord[]>('/replenishment/backtests', { params: { storeId, from, to } })
}

/** POST /api/v1/replenishment/backtests —— 发起回测 */
export function createBacktest(req: BacktestRequest): Promise<BacktestRecord> {
  return http.post<BacktestRecord>('/replenishment/backtests', req)
}

/** GET /api/v1/master/sales-daily —— 读 F1 销售日快照（解释栏的 14 天销量柱图用） */
export function listSalesDaily(storeId: number, skuId: number, from: string, to: string): Promise<SalesDaily[]> {
  const cfg: SilentConfig = { params: { storeId, skuId, from, to }, silent: true }
  return http.get<SalesDaily[]>('/master/sales-daily', cfg)
}
