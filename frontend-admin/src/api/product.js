import request from '@/utils/request'

// 产品品类
export function getProductCategories() {
  return request.get('/product-categories')
}

export function createProductCategory(data) {
  return request.post('/product-categories', data)
}

export function updateProductCategory(id, data) {
  return request.put(`/product-categories/${id}`, data)
}

export function deleteProductCategory(id) {
  return request.delete(`/product-categories/${id}`)
}

// 产品
export function getProducts(params) {
  return request.get('/products', { params })
}

export function getAllProducts() {
  return request.get('/products/all')
}

export function getProduct(id) {
  return request.get(`/products/${id}`)
}

export function createProduct(data) {
  return request.post('/products', data)
}

export function updateProduct(id, data) {
  return request.put(`/products/${id}`, data)
}

export function deleteProduct(id) {
  return request.delete(`/products/${id}`)
}

// 产品出库
export function getProductOutbounds(params) {
  return request.get('/product-outbounds', { params })
}

export function getProductOutbound(id) {
  return request.get(`/product-outbounds/${id}`)
}

export function createProductOutbound(data) {
  return request.post('/product-outbounds', data)
}

export function updateProductOutbound(id, data) {
  return request.put(`/product-outbounds/${id}`, data)
}

export function deleteProductOutbound(id) {
  return request.delete(`/product-outbounds/${id}`)
}

// 出库导出
export function exportProductOutboundsToExcel(params) {
  return request.get('/product-outbounds/export/excel', { 
    params, 
    responseType: 'blob' 
  })
}

export function exportProductOutboundsToPdf(params) {
  return request.get('/product-outbounds/export/pdf', { 
    params, 
    responseType: 'blob' 
  })
}

export function printProductOutbound(id) {
  return request.get(`/product-outbounds/${id}/print`, { 
    responseType: 'blob' 
  })
}

// 客户
export function getCustomers(params) {
  return request.get('/customers', { params })
}

export function getAllCustomers() {
  return request.get('/customers/all')
}

export function getCustomer(id) {
  return request.get(`/customers/${id}`)
}

export function createCustomer(data) {
  return request.post('/customers', data)
}

export function updateCustomer(id, data) {
  return request.put(`/customers/${id}`, data)
}

export function deleteCustomer(id) {
  return request.delete(`/customers/${id}`)
}
