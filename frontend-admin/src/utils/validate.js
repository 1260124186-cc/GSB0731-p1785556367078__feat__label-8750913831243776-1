/**
 * 手机号验证正则
 */
export const phoneRegex = /^1[3-9]\d{9}$/

/**
 * 验证手机号
 */
export function isPhone(value) {
  return phoneRegex.test(value)
}

/**
 * 手机号验证器（用于 el-form rules）
 */
export function validatePhone(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  if (!phoneRegex.test(value)) {
    callback(new Error('请输入正确的手机号码'))
  } else {
    callback()
  }
}

/**
 * 邮箱验证
 */
export function validateEmail(rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
  if (!emailRegex.test(value)) {
    callback(new Error('请输入正确的邮箱地址'))
  } else {
    callback()
  }
}

/**
 * 必填验证
 */
export function required(message = '此项为必填项') {
  return { required: true, message, trigger: 'blur' }
}

/**
 * 手机号规则
 */
export const phoneRule = { validator: validatePhone, trigger: 'blur' }

/**
 * 邮箱规则
 */
export const emailRule = { validator: validateEmail, trigger: 'blur' }
