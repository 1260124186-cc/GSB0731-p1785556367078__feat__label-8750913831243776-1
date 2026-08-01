import request from '@/utils/request'

// ==================== 批次档案 ====================

export function getBatches(params) {
  return request.get('/batches', { params })
}

export function getBatch(id) {
  return request.get(`/batches/${id}`)
}

export function getBatchDistribution(params) {
  return request.get('/batches/distribution', { params })
}

export function getBatchTrace(params) {
  return request.get('/batches/trace', { params })
}

export function updateBatchStatus(id, batchStatus) {
  return request.put(`/batches/${id}/status`, null, { params: { batchStatus } })
}

// ==================== 库存异动 ====================

export function getMovements(params) {
  return request.get('/inventory-movements', { params })
}

export function getMovementAnalysis(params) {
  return request.get('/inventory-movements/analysis', { params })
}

export function getMovementTrend(params) {
  return request.get('/inventory-movements/trend', { params })
}

export function getMovementsByBatch(params) {
  return request.get('/inventory-movements/batch', { params })
}

export function getMovementOperators() {
  return request.get('/inventory-movements/operators')
}

export function exportMovements(params) {
  return request.get('/inventory-movements/export/excel', { params, responseType: 'blob' })
}

// ==================== 库存预警扩展 ====================

export function getAlertStatistics() {
  return request.get('/inventory-alerts/statistics')
}

// ==================== 库存批次分布 ====================

export function getInventoryBatches(params) {
  return request.get('/inventory/batches', { params })
}
