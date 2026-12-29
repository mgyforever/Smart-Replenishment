import http from './request'

export function getStoresApi() {
  return http.get('/stores')
}

export function createStoreApi(data) {
  return http.post('/stores', data)
}

export function updateStoreApi(id, data) {
  return http.put(`/stores/${id}`, data)
}

export function getIngredientsApi(params) {
  return http.get('/ingredients', { params })
}

export function createIngredientApi(data) {
  return http.post('/ingredients', data)
}

export function updateIngredientApi(id, data) {
  return http.put(`/ingredients/${id}`, data)
}

export function getSuppliersApi() {
  return http.get('/suppliers')
}
