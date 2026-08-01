/**
 * 键盘快捷键管理
 * 使用 Shift+字母 组合键，兼容 Windows/Mac
 */

const shortcuts = new Map()
let initialized = false

/**
 * 初始化全局快捷键
 */
export function initShortcuts(router) {
  if (initialized) return
  initialized = true

  document.addEventListener('keydown', (e) => {
    const key = getKeyString(e)
    const handler = shortcuts.get(key)
    
    if (handler) {
      // 不在输入框中触发（除了 Escape 和帮助快捷键）
      const activeElement = document.activeElement
      const isInput = activeElement && (
        activeElement.tagName === 'INPUT' ||
        activeElement.tagName === 'TEXTAREA' ||
        activeElement.isContentEditable
      )
      
      // 某些快捷键在输入框中也生效
      const globalKeys = ['Escape', 'F1', 'Shift+?']
      if (isInput && !globalKeys.includes(key)) {
        return
      }
      
      e.preventDefault()
      e.stopPropagation()
      handler(e, router)
    }
  })

  // 注册默认快捷键
  registerDefaultShortcuts(router)
}

/**
 * 获取按键字符串
 */
function getKeyString(e) {
  const parts = []
  if (e.ctrlKey) parts.push('Ctrl')
  if (e.metaKey) parts.push('Cmd')
  if (e.altKey) parts.push('Alt')
  if (e.shiftKey) parts.push('Shift')
  
  let key = e.key
  if (key === ' ') key = 'Space'
  // 不转换已经是大写或特殊字符的键
  if (key.length === 1 && !e.shiftKey) key = key.toUpperCase()
  
  parts.push(key)
  return parts.join('+')
}

/**
 * 注册快捷键
 */
export function registerShortcut(keys, handler) {
  shortcuts.set(keys, handler)
}

/**
 * 注销快捷键
 */
export function unregisterShortcut(keys) {
  shortcuts.delete(keys)
}

/**
 * 注册默认快捷键
 * 使用功能键 F1-F4 和 Escape，兼容所有平台
 */
function registerDefaultShortcuts(router) {
  // F1 打开帮助中心
  registerShortcut('F1', (e, r) => {
    r.push('/help')
  })

  // Shift+? 打开帮助中心（备用）
  registerShortcut('Shift+?', (e, r) => {
    r.push('/help')
  })

  // Escape 关闭弹窗
  registerShortcut('Escape', () => {
    const closeButtons = document.querySelectorAll('.el-dialog__headerbtn')
    if (closeButtons.length > 0) {
      closeButtons[closeButtons.length - 1].click()
    }
  })

  // F2 聚焦搜索框
  registerShortcut('F2', () => {
    const searchInput = document.querySelector('.search-form input')
    if (searchInput) {
      searchInput.focus()
    }
  })

  // F3 新建（点击新增按钮）
  registerShortcut('F3', () => {
    const addButton = document.querySelector('.btn-add')
    if (addButton) {
      addButton.click()
    }
  })

  // F4 导出
  registerShortcut('F4', () => {
    const exportButton = document.querySelector('.el-dropdown .el-button')
    if (exportButton) {
      exportButton.click()
    }
  })
}

/**
 * 页面级快捷键hooks
 */
export function usePageShortcuts() {
  const handlers = new Map()

  const register = (keys, handler) => {
    handlers.set(keys, handler)
    registerShortcut(keys, handler)
  }

  const cleanup = () => {
    handlers.forEach((_, keys) => {
      unregisterShortcut(keys)
    })
    handlers.clear()
  }

  // 组件卸载时清理
  onUnmounted(cleanup)

  return { register, cleanup }
}
