import dayjs from 'dayjs'

/**
 * 格式化日期
 */
export function formatDate(date, format = 'YYYY-MM-DD') {
  if (!date) return ''
  return dayjs(date).format(format)
}

/**
 * 格式化日期时间
 */
export function formatDateTime(date, format = 'YYYY-MM-DD HH:mm:ss') {
  if (!date) return ''
  return dayjs(date).format(format)
}

/**
 * 格式化金额
 */
export function formatMoney(value, decimals = 2) {
  if (value === null || value === undefined) return '--'
  const num = Number(value)
  if (isNaN(num)) return '--'
  return num.toLocaleString('zh-CN', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals
  })
}

/**
 * 格式化数量
 */
export function formatQuantity(value) {
  if (value === null || value === undefined) return '--'
  const num = Number(value)
  if (isNaN(num)) return '--'
  return num.toLocaleString('zh-CN')
}

/**
 * 深拷贝
 */
export function deepClone(obj) {
  if (obj === null || typeof obj !== 'object') return obj
  return JSON.parse(JSON.stringify(obj))
}

/**
 * 防抖
 */
export function debounce(fn, delay = 300) {
  let timer = null
  return function (...args) {
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => {
      fn.apply(this, args)
    }, delay)
  }
}

/**
 * 节流
 */
export function throttle(fn, delay = 300) {
  let lastTime = 0
  return function (...args) {
    const now = Date.now()
    if (now - lastTime >= delay) {
      lastTime = now
      fn.apply(this, args)
    }
  }
}

/**
 * 下载文件
 */
export function downloadFile(blob, filename) {
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

// 别名
export const downloadBlob = downloadFile

/**
 * 生成随机字符串
 */
export function randomString(length = 8) {
  const chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789'
  let result = ''
  for (let i = 0; i < length; i++) {
    result += chars.charAt(Math.floor(Math.random() * chars.length))
  }
  return result
}

// ============== 枚举名称与标签映射（与后端 Constants、数据库注释保持一致） ==============

/** 物料类型：MATERIAL-原料，PRODUCT-产品 */
export const itemTypeName = (t) => ({ MATERIAL: '原料', PRODUCT: '产品' }[t] || t || '--')

/** 预警类型：LOW_STOCK-库存不足，OVER_STOCK-库存超限，EXPIRING-即将过期 */
export const alertTypeName = (t) => ({ LOW_STOCK: '库存不足', OVER_STOCK: '库存超限', EXPIRING: '即将过期' }[t] || t || '--')
export const alertTypeTagType = (t) => ({ LOW_STOCK: 'danger', OVER_STOCK: 'warning', EXPIRING: 'warning' }[t] || 'info')

/** 预警级别：HIGH-高，MEDIUM-中，LOW-低 */
export const alertLevelName = (t) => ({ HIGH: '高', MEDIUM: '中', LOW: '低' }[t] || t || '--')
export const alertLevelTagType = (t) => ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'info' }[t] || 'info')

/** 预警来源：SCHEDULED-定时检测，REALTIME-实时触发，MANUAL-手动检测 */
export const alertSourceName = (t) => ({ SCHEDULED: '定时检测', REALTIME: '实时触发', MANUAL: '手动检测' }[t] || t || '--')

/** 异动类型：IN-入库，OUT-出库，ADJUST-人工调整 */
export const changeTypeName = (t) => ({ IN: '入库', OUT: '出库', ADJUST: '人工调整' }[t] || t || '--')
export const changeTypeTagType = (t) => ({ IN: 'success', OUT: 'danger', ADJUST: 'warning' }[t] || 'info')

/** 异动数量符号：IN 为正，OUT 为负，ADJUST 按数量符号（正-增，负-减） */
export const transQtySign = (row) => row.changeType === 'IN' ? 1 : row.changeType === 'OUT' ? -1 : (Number(row.changeQuantity) >= 0 ? 1 : -1)

/** 库存来源：MATERIAL_ENTRY-原料入库，PRODUCT_OUTBOUND-产品出库，MANUAL_ADJUST-手动调整 */
export const bizTypeName = (t) => ({ MATERIAL_ENTRY: '原料入库', PRODUCT_OUTBOUND: '产品出库', MANUAL_ADJUST: '手动调整' }[t] || t || '--')

/** 异常类型：NORMAL-正常出入库，MANUAL_ADJUST-人工调整，ABNORMAL-异常波动，REPEAT-重复操作 */
export const anomalyTypeName = (t) => ({ NORMAL: '正常出入库', MANUAL_ADJUST: '人工调整', ABNORMAL: '异常波动', REPEAT: '重复操作' }[t] || t || '--')
export const anomalyTypeTagType = (t) => ({ NORMAL: 'success', MANUAL_ADJUST: 'warning', ABNORMAL: 'danger', REPEAT: 'info' }[t] || 'info')

/** 批次状态：NORMAL-正常，FROZEN-冻结 */
export const batchStatusName = (t) => ({ NORMAL: '正常', FROZEN: '冻结' }[t] || t || '--')
export const batchStatusTagType = (t) => ({ NORMAL: 'success', FROZEN: 'danger' }[t] || 'info')
