import http from './request'

export function getDashboardApi() {
  return http.get('/replenishment/dashboard')
}

export function getSuggestionsApi(params) {
  return http.get('/replenishment/suggestions', { params })
}

export function getSuggestionApi(id) {
  return http.get(`/replenishment/suggestions/${id}`)
}

export function generateSuggestionsApi(data = {}) {
  return http.post('/replenishment/suggestions/generate', data)
}

export function adjustSuggestionApi(id, data) {
  return http.post(`/replenishment/suggestions/${id}/adjustments`, data)
}

export function getAdjustmentsApi(params) {
  return http.get('/replenishment/adjustments', { params })
}

export function reviewAdjustmentApi(id, data) {
  return http.post(`/replenishment/adjustments/${id}/review`, data)
}
