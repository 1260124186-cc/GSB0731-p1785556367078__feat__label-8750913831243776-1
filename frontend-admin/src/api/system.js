import request from '@/utils/request'

// 用户管理
export function getUsers(params) {
  return request.get('/users', { params })
}

export function getUser(id) {
  return request.get(`/users/${id}`)
}

export function createUser(data) {
  return request.post('/users', data)
}

export function updateUser(id, data) {
  return request.put(`/users/${id}`, data)
}

export function deleteUser(id) {
  return request.delete(`/users/${id}`)
}

export function updateUserStatus(id, status) {
  return request.put(`/users/${id}/status`, null, { params: { status } })
}

// 操作日志
export function getOperationLogs(params) {
  return request.get('/operation-logs', { params })
}

// 系统配置
export function getSystemConfigs(params) {
  return request.get('/system-configs', { params })
}

export function createSystemConfig(data) {
  return request.post('/system-configs', data)
}

export function updateSystemConfig(id, data) {
  return request.put(`/system-configs/${id}`, data)
}

export function deleteSystemConfig(id) {
  return request.delete(`/system-configs/${id}`)
}

// 统计报表
export function getPurchaseReport(params) {
  return request.get('/reports/purchase', { params })
}

export function getSalesReport(params) {
  return request.get('/reports/sales', { params })
}

export function getTurnoverReport(params) {
  return request.get('/reports/turnover', { params })
}

export function getProfitReport(params) {
  return request.get('/reports/profit', { params })
}

export function getStockMovementReport(params) {
  return request.get('/reports/stock-movement', { params })
}

export function exportStockMovementReport(params) {
  return request.get('/reports/stock-movement/export/excel', {
    params,
    responseType: 'blob'
  })
}

// 数据备份
export function getBackups() {
  return request.get('/backup')
}

export function createBackup() {
  return request.post('/backup')
}

export function restoreBackup(backupName) {
  return request.post(`/backup/restore/${backupName}`)
}

export function restoreFromFile(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/backup/restore/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function downloadBackup(backupName) {
  return request.get(`/backup/download/${backupName}`, { 
    responseType: 'blob' 
  })
}

export function deleteBackup(backupName) {
  return request.delete(`/backup/${backupName}`)
}
