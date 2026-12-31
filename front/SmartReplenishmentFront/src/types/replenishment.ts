export type Confidence = '高' | '中' | '低'

export interface SuggestionItem {
  itemId: number
  skuId: number
  skuName: string
  baseUnit: string
  categoryCode: string | null
  forecastQty: number
  safetyStock: number
  targetStock: number
  availableQty: number
  inTransitQty: number
  netDemand: number
  suggestQty: number
  suggestMin: number | null
  suggestMax: number | null
  confidence: Confidence | null
  constraintNote: string | null
  algoDegraded: boolean
  forecastMethod: string | null
  sigma: number | null
  serviceLevel: number | null
  leadTimeDays: number | null
  moq: number | null
  cartonQty: number | null
  sampleWeeks: number | null
}

export interface SuggestionCard {
  sugId: number
  generateMode: string
  versionNo: number
  status: string
  createdAt: string
  publishedAt: string | null
  createdBy: number | null
  itemCount: number
  items: SuggestionItem[]
}

export interface SuggestionResponse {
  storeId: number
  sugDate: string
  suggestions: SuggestionCard[]
}

export interface RecalculateRequest {
  storeId: number
  sugDate: string
}

export interface RecalculateResponse {
  sugId: number
  storeId: number
  sugDate: string
  generateMode: string
  versionNo: number
  status: string
  supersededSugId: number | null
  itemCount: number
}

export interface ParamItem {
  paramId: number
  storeId: number
  skuId: number
  skuName: string | null
  baseUnit: string | null
  versionOf: number | null
  leadTimeDays: number
  serviceLevel: number
  moq: number
  cartonQty: number
  avgWindowDays: number
  effectiveDate: string
  isActive: boolean
  updatedBy: number | null
}

export interface ParamUpdateRequest {
  serviceLevel: number
  leadTimeDays: number
  moq: number
  cartonQty: number
  avgWindowDays: number
  effectiveDate: string
}

export interface BacktestRecord {
  btId: number
  storeId: number
  startDate: string
  endDate: string
  scope: string
  mape: number | null
  bias: number | null
  sampleCount: number
  modelVersion: string
  createdAt: string
}

export interface BacktestRequest {
  storeId: number
  startDate: string
  endDate: string
}

export interface SalesDaily {
  storeId: number
  skuId: number
  saleDate: string
  qtySold: number
  salesAmount: number
}
