export type MasterStatus = 'ENABLED' | 'DISABLED'
export type StoreType = 'STANDARD' | 'FLAGSHIP'
export type EventType = 'PROMO' | 'GROUP_MEAL' | 'HOLIDAY'
export type ImportRowStatus = 'OPEN' | 'FIXED' | 'DISCARDED'

export const STATUS_LABEL: Record<MasterStatus, string> = {
  ENABLED: '启用',
  DISABLED: '停用',
}

export const STORE_TYPE_LABEL: Record<StoreType, string> = {
  STANDARD: '标准店',
  FLAGSHIP: '旗舰店',
}

export const EVENT_TYPE_LABEL: Record<EventType, string> = {
  PROMO: '促销',
  GROUP_MEAL: '团餐',
  HOLIDAY: '节假日',
}

export const IMPORT_ROW_LABEL: Record<ImportRowStatus, string> = {
  OPEN: '待修正',
  FIXED: '已修正',
  DISCARDED: '已丢弃',
}

export interface StoreDto {
  storeId: number
  storeCode: string
  storeName: string
  storeType: string
  city: string
  regionId: string
  openDate: string | null
  status: string
}

export interface StoreSaveRequest {
  storeCode: string
  storeName: string
  storeType: string
  city: string
  regionId: string
  openDate: string | null
  status: string
}

export interface UnitConversionDto {
  fromUnit: string
  toUnit: string
  factor: number
  isBase: boolean
}

export interface SkuDto {
  skuId: number
  skuCode: string
  skuName: string
  categoryCode: string
  baseUnit: string
  shelfLifeDays: number
  supplierId: number
  supplierName: string
  status: string
  stdCost: number
  unitConversions: UnitConversionDto[]
}

export interface SkuSaveRequest {
  skuCode: string
  skuName: string
  categoryCode: string
  baseUnit: string
  shelfLifeDays: number
  supplierId: number
  stdCost: number
  status: string
}

export interface UnitConversionRequest {
  fromUnit: string
  toUnit: string
  factor: number
  isBase: boolean
}

export interface AssortmentItemRequest {
  skuId: number
  isOnSale: boolean
  effectiveFrom: string
  effectiveTo: string | null
}

export interface AssortmentSaveRequest {
  storeId: number
  items: AssortmentItemRequest[]
}

export interface DishDto {
  dishId: number
  dishCode: string
  dishName: string
  dishCategory: string
  salePrice: number
  status: string
  effectiveDate: string
}

export interface DishSaveRequest {
  dishCode: string
  dishName: string
  dishCategory: string
  salePrice: number
  status: string
  effectiveDate: string
}

export interface BomLineDto {
  bomId: number
  skuId: number
  skuName: string | null
  qtyPerDish: number
  unit: string
  lossRate: number
  isOptional: boolean
}

export interface BomDto {
  dishId: number
  dishCode: string
  dishName: string
  items: BomLineDto[]
}

export interface BomLineRequest {
  skuId: number
  qtyPerDish: number
  unit: string
  lossRate: number
  isOptional: boolean
}

export interface SupplierResponse {
  supplierId: number
  supplierCode: string
  supplierName: string
  contactName: string | null
  contactPhone: string | null
  leadTimeDays: number
  status: string
}

export interface SupplierSaveRequest {
  supplierCode: string
  supplierName: string
  contactName: string | null
  contactPhone: string | null
  leadTimeDays: number
  status: string
}

export interface CalendarEventDto {
  calendarId: number
  storeId: number
  eventDate: string
  eventType: string
  eventName: string
  upliftFactor: number
  note: string | null
}

export interface CalendarSaveRequest {
  storeId: number
  eventDate: string
  eventType: string
  eventName: string
  upliftFactor: number
  note: string | null
}

export interface SalesDailyDto {
  storeId: number
  skuId: number
  saleDate: string
  qtySold: number
  salesAmount: number
}

export interface ImportResult {
  batchNo: string
  received: number
  success: number
  exception: number
  idempotent: boolean
}

export interface ImportExceptionDto {
  exceptionId: number
  batchNo: string
  sourceRowNo: number
  errorCode: string
  errorMsg: string
  rawPayload: string | null
  correctedPayload: string | null
  rowStatus: string
}

export interface FixExceptionRequest {
  correctedPayload: Record<string, unknown> | string
}
