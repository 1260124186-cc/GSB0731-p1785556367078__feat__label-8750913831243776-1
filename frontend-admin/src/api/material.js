import request from '@/utils/request'

// 原料品类
export function getMaterialCategories() {
  return request.get('/material-categories')
}

export function createMaterialCategory(data) {
  return request.post('/material-categories', data)
}

export function updateMaterialCategory(id, data) {
  return request.put(`/material-categories/${id}`, data)
}

export function deleteMaterialCategory(id) {
  return request.delete(`/material-categories/${id}`)
}

// 原料
export function getMaterials(params) {
  return request.get('/materials', { params })
}

export function getAllMaterials() {
  return request.get('/materials/all')
}

export function getMaterial(id) {
  return request.get(`/materials/${id}`)
}

export function createMaterial(data) {
  return request.post('/materials', data)
}

export function updateMaterial(id, data) {
  return request.put(`/materials/${id}`, data)
}

export function deleteMaterial(id) {
  return request.delete(`/materials/${id}`)
}

// 原料入库
export function getMaterialEntries(params) {
  return request.get('/material-entries', { params })
}

export function getMaterialEntry(id) {
  return request.get(`/material-entries/${id}`)
}

export function createMaterialEntry(data) {
  return request.post('/material-entries', data)
}

export function updateMaterialEntry(id, data) {
  return request.put(`/material-entries/${id}`, data)
}

export function deleteMaterialEntry(id) {
  return request.delete(`/material-entries/${id}`)
}

// 入库导出
export function exportMaterialEntriesToExcel(params) {
  return request.get('/material-entries/export/excel', { 
    params, 
    responseType: 'blob' 
  })
}

export function exportMaterialEntriesToPdf(params) {
  return request.get('/material-entries/export/pdf', { 
    params, 
    responseType: 'blob' 
  })
}

export function printMaterialEntry(id) {
  return request.get(`/material-entries/${id}/print`, { 
    responseType: 'blob' 
  })
}

// 供应商
export function getSuppliers(params) {
  return request.get('/suppliers', { params })
}

export function getAllSuppliers() {
  return request.get('/suppliers/all')
}

export function getSupplier(id) {
  return request.get(`/suppliers/${id}`)
}

export function createSupplier(data) {
  return request.post('/suppliers', data)
}

export function updateSupplier(id, data) {
  return request.put(`/suppliers/${id}`, data)
}

export function deleteSupplier(id) {
  return request.delete(`/suppliers/${id}`)
}
