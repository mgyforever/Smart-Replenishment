import http from './request'
import type {
  AssortmentSaveRequest,
  BomDto,
  BomLineDto,
  BomLineRequest,
  CalendarEventDto,
  CalendarSaveRequest,
  DishDto,
  DishSaveRequest,
  ImportExceptionDto,
  ImportResult,
  SalesDailyDto,
  SkuDto,
  SkuSaveRequest,
  StoreDto,
  StoreSaveRequest,
  SupplierResponse,
  SupplierSaveRequest,
  UnitConversionDto,
  UnitConversionRequest,
} from '@/types/master'

export function getStores(params: { regionId?: string; status?: string } = {}): Promise<StoreDto[]> {
  return http.get<StoreDto[]>('/master/stores', { params })
}

export function createStore(data: StoreSaveRequest): Promise<StoreDto> {
  return http.post<StoreDto>('/master/stores', data)
}

export function updateStore(storeId: number, data: StoreSaveRequest): Promise<StoreDto> {
  return http.put<StoreDto>(`/master/stores/${storeId}`, data)
}

export function saveAssortment(data: AssortmentSaveRequest): Promise<void> {
  return http.put<void>('/master/assortment', data)
}

export function getSkus(params: { storeId?: number; status?: string } = {}): Promise<SkuDto[]> {
  return http.get<SkuDto[]>('/master/skus', { params })
}

export function getSku(skuId: number): Promise<SkuDto> {
  return http.get<SkuDto>(`/master/skus/${skuId}`)
}

export function createSku(data: SkuSaveRequest): Promise<SkuDto> {
  return http.post<SkuDto>('/master/skus', data)
}

export function updateSku(skuId: number, data: SkuSaveRequest): Promise<SkuDto> {
  return http.put<SkuDto>(`/master/skus/${skuId}`, data)
}

export function disableSku(skuId: number): Promise<void> {
  return http.delete<void>(`/master/skus/${skuId}`)
}

export function saveUnitConversions(
  skuId: number,
  data: UnitConversionRequest[],
): Promise<UnitConversionDto[]> {
  return http.put<UnitConversionDto[]>(`/master/skus/${skuId}/unit-conversions`, data)
}

export function getDishes(params: { status?: string } = {}): Promise<DishDto[]> {
  return http.get<DishDto[]>('/master/dishes', { params })
}

export function createDish(data: DishSaveRequest): Promise<DishDto> {
  return http.post<DishDto>('/master/dishes', data)
}

export function updateDish(dishId: number, data: DishSaveRequest): Promise<DishDto> {
  return http.put<DishDto>(`/master/dishes/${dishId}`, data)
}

export function getBom(dishId: number): Promise<BomDto> {
  return http.get<BomDto>('/master/boms', { params: { dishId } })
}

export function saveBom(dishId: number, data: BomLineRequest[]): Promise<BomLineDto[]> {
  return http.put<BomLineDto[]>(`/master/boms/${dishId}`, data)
}

export function getSuppliers(params: { status?: string } = {}): Promise<SupplierResponse[]> {
  return http.get<SupplierResponse[]>('/master/suppliers', { params })
}

export function createSupplier(data: SupplierSaveRequest): Promise<SupplierResponse> {
  return http.post<SupplierResponse>('/master/suppliers', data)
}

export function updateSupplier(supplierId: number, data: SupplierSaveRequest): Promise<SupplierResponse> {
  return http.put<SupplierResponse>(`/master/suppliers/${supplierId}`, data)
}

export function getCalendar(storeId: number, from?: string, to?: string): Promise<CalendarEventDto[]> {
  return http.get<CalendarEventDto[]>('/master/calendar', { params: { storeId, from, to } })
}

export function createCalendar(data: CalendarSaveRequest): Promise<CalendarEventDto> {
  return http.post<CalendarEventDto>('/master/calendar', data)
}

export function updateCalendar(calendarId: number, data: CalendarSaveRequest): Promise<CalendarEventDto> {
  return http.put<CalendarEventDto>(`/master/calendar/${calendarId}`, data)
}

export function deleteCalendar(calendarId: number): Promise<void> {
  return http.delete<void>(`/master/calendar/${calendarId}`)
}

export function getSalesDaily(params: {
  storeId: number
  skuId?: number
  from: string
  to: string
}): Promise<SalesDailyDto[]> {
  return http.get<SalesDailyDto[]>('/master/sales-daily', { params })
}

export function getAssortment(storeId: number, date?: string): Promise<number[]> {
  return http.get<number[]>('/master/assortment', { params: { storeId, date } })
}

export function importSales(
  file: File,
  batchNo: string,
  storeId: number,
  saleDate: string,
): Promise<ImportResult> {
  const form = new FormData()
  form.append('file', file)
  form.append('batchNo', batchNo)
  form.append('storeId', String(storeId))
  form.append('saleDate', saleDate)
  return http.post<ImportResult>('/master/sales-daily/import', form, { timeout: 60000 })
}

export function reimportSales(batchNo: string): Promise<ImportResult> {
  return http.post<ImportResult>(`/master/sales-daily/import/${encodeURIComponent(batchNo)}/reimport`)
}

export function getImportExceptions(params: { batchNo?: string; rowStatus?: string } = {}): Promise<
  ImportExceptionDto[]
> {
  return http.get<ImportExceptionDto[]>('/master/import-exceptions', { params })
}

export function fixImportException(
  exceptionId: number,
  correctedPayload: Record<string, unknown>,
): Promise<ImportExceptionDto> {
  return http.put<ImportExceptionDto>(`/master/import-exceptions/${exceptionId}`, { correctedPayload })
}

export function discardImportException(exceptionId: number): Promise<void> {
  return http.put<void>(`/master/import-exceptions/${exceptionId}/discard`)
}
