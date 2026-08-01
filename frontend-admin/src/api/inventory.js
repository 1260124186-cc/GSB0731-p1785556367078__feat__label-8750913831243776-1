import request from '@/utils/request'

// 库存查询
export function getInventory(params) {
  return request.get('/inventory', { params })
}

export function getMaterialInventory() {
  return request.get('/inventory/material')
}

export function getProductInventory() {
  return request.get('/inventory/product')
}

export function getWarehouseInventory(warehouseId) {
  return request.get(`/inventory/warehouse/${warehouseId}`)
}

export function getInventoryByWarehouse(warehouseId) {
  return request.get(`/inventory/warehouse/${warehouseId}`)
}

export function getInventoryStatistics() {
  return request.get('/inventory/statistics')
}

// 手动调整库存
export function adjustStock(data) {
  return request.post('/inventory/adjust', data)
}

// 批次追踪
export function getBatchTrace(params) {
  return request.get('/inventory/batch-trace', { params })
}

// 修改批次状态
export function updateBatchStatus(id, batchStatus) {
  return request.put(`/inventory/${id}/batch-status`, { batchStatus })
}

// 库存异动
export function getInventoryTransactions(params) {
  return request.get('/inventory/transactions', { params })
}

// 库存异动操作人列表
export function getTransactionOperators() {
  return request.get('/inventory/transactions/operators')
}

export function exportInventoryTransactions(params) {
  return request.get('/inventory/transactions/export/excel', {
    params,
    responseType: 'blob'
  })
}

// 仓库
export function getWarehouses(params) {
  return request.get('/warehouses', { params })
}

export function getAllWarehouses() {
  return request.get('/warehouses/all')
}

export function getWarehouse(id) {
  return request.get(`/warehouses/${id}`)
}

export function createWarehouse(data) {
  return request.post('/warehouses', data)
}

export function updateWarehouse(id, data) {
  return request.put(`/warehouses/${id}`, data)
}

export function deleteWarehouse(id) {
  return request.delete(`/warehouses/${id}`)
}

export function getWarehouseLocations(warehouseId) {
  return request.get(`/warehouses/${warehouseId}/locations`)
}

export function createWarehouseLocation(warehouseId, data) {
  return request.post(`/warehouses/${warehouseId}/locations`, data)
}

// 库位管理
export function getStorageLocations(params) {
  return request.get('/storage-locations', { params })
}

export function createStorageLocation(data) {
  return request.post('/storage-locations', data)
}

export function updateStorageLocation(id, data) {
  return request.put(`/storage-locations/${id}`, data)
}

export function deleteStorageLocation(id) {
  return request.delete(`/storage-locations/${id}`)
}

// 库存预警
export function getInventoryAlerts(params) {
  return request.get('/inventory-alerts', { params })
}

export function handleInventoryAlert(id, data) {
  return request.put(`/inventory-alerts/${id}/handle`, data)
}

export function getAlertRecords(id) {
  return request.get(`/inventory-alerts/${id}/records`)
}

export function checkInventoryAlerts() {
  return request.post('/inventory-alerts/check')
}

export function exportInventoryAlerts(params) {
  return request.get('/inventory-alerts/export/excel', {
    params,
    responseType: 'blob'
  })
}

// 库存盘点
export function getInventoryChecks(params) {
  return request.get('/inventory-checks', { params })
}

export function createInventoryCheck(data) {
  return request.post('/inventory-checks', data)
}

export function deleteInventoryCheck(id) {
  return request.delete(`/inventory-checks/${id}`)
}

export function completeInventoryCheck(id) {
  return request.put(`/inventory-checks/${id}/complete`)
}

export function getCheckDetails(checkId) {
  return request.get(`/inventory-checks/${checkId}/details`)
}

export function saveCheckDetails(checkId, data) {
  return request.put(`/inventory-checks/${checkId}/details`, data)
}
