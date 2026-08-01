import request from '@/utils/request'

export function getBatches(params) {
  return request.get('/batches', { params })
}

export function getBatchDetail(batchNo) {
  return request.get(`/batches/${batchNo}`)
}

export function getBatchTransactions(batchNo) {
  return request.get(`/batches/${batchNo}/transactions`)
}

export function getBatchesByItem(params) {
  return request.get('/batches/by-item', { params })
}

export function updateBatchStatus(id, data) {
  return request.put(`/batches/${id}/status`, data)
}

export function getInventoryTransactions(params) {
  return request.get('/inventory-transactions', { params })
}

export function getTransactionStatistics(params) {
  return request.get('/inventory-transactions/statistics', { params })
}

export function getDailyTrend(params) {
  return request.get('/inventory-transactions/daily-trend', { params })
}

export function getTypeDistribution(params) {
  return request.get('/inventory-transactions/type-distribution', { params })
}

export function getItemBatches(params) {
  return request.get('/inventory/item-batches', { params })
}

export function getInventoryAlerts(params) {
  return request.get('/inventory-alerts', { params })
}

export function getInventoryAlertDetail(id) {
  return request.get(`/inventory-alerts/${id}`)
}

export function getAlertHandleRecords(id) {
  return request.get(`/inventory-alerts/${id}/handle-records`)
}

export function handleInventoryAlert(id, data) {
  return request.put(`/inventory-alerts/${id}/handle`, data)
}

export function triggerAlertCheck() {
  return request.post('/inventory-alerts/check')
}

export function getAlertStatistics() {
  return request.get('/inventory-alerts/statistics')
}

export function exportTransactions(params) {
  return request.get('/inventory-transactions/export', { params, responseType: 'blob' })
}

export function getTransactionReport(params) {
  return request.get('/reports/transactions', { params })
}
