import { defineStore } from 'pinia'
import { login, logout, getUserInfo } from '@/api/auth'
import { setToken, removeToken, getToken } from '@/utils/auth'
import router, { getAccessibleRoutes, resetRouter, resetRouteFlag } from '@/router'

// 从localStorage获取用户信息
const getUserInfoFromStorage = () => {
  try {
    const userInfo = localStorage.getItem('userInfo')
    return userInfo ? JSON.parse(userInfo) : null
  } catch {
    return null
  }
}

// 保存用户信息到localStorage
const saveUserInfoToStorage = (userInfo) => {
  if (userInfo) {
    localStorage.setItem('userInfo', JSON.stringify(userInfo))
  } else {
    localStorage.removeItem('userInfo')
  }
}

// 从localStorage获取角色编码
const getRolesFromStorage = () => {
  try {
    const roles = localStorage.getItem('userRoles')
    return roles ? JSON.parse(roles) : []
  } catch {
    return []
  }
}

// 保存角色编码到localStorage
const saveRolesToStorage = (roles) => {
  if (roles && roles.length) {
    localStorage.setItem('userRoles', JSON.stringify(roles))
  } else {
    localStorage.removeItem('userRoles')
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: getToken() || '',
    userInfo: getUserInfoFromStorage(),
    roles: getRolesFromStorage(),
    roleCodes: getRolesFromStorage(),
    permissions: [],
    accessibleRoutes: []
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    username: (state) => state.userInfo?.username || '',
    realName: (state) => state.userInfo?.realName || state.userInfo?.username || '',
    isAdmin: (state) => state.roleCodes.includes('ADMIN')
  },

  actions: {
    async login(loginForm) {
      try {
        const res = await login(loginForm)
        this.token = res.token
        this.userInfo = res.user
        this.roles = res.user?.roles || []
        this.roleCodes = this.roles.map(r => r.roleCode)
        this.permissions = res.user?.permissions || []
        setToken(res.token)
        saveUserInfoToStorage(res.user)
        saveRolesToStorage(this.roleCodes)

        // 设置动态路由
        this.generateRoutes()

        return res
      } catch (error) {
        throw error
      }
    },

    async getUserInfo() {
      try {
        const res = await getUserInfo()
        this.userInfo = res
        this.roles = res?.roles || []
        this.roleCodes = this.roles.map(r => r.roleCode)
        this.permissions = res?.permissions || []
        saveUserInfoToStorage(res)
        saveRolesToStorage(this.roleCodes)

        // 设置动态路由
        this.generateRoutes()

        return res
      } catch (error) {
        throw error
      }
    },

    generateRoutes() {
      // 根据角色生成可访问路由（用于菜单渲染）
      this.accessibleRoutes = getAccessibleRoutes(this.roleCodes)
      return this.accessibleRoutes
    },

    async logout() {
      try {
        await logout()
      } catch (error) {
        console.error('Logout error:', error)
      } finally {
        this.resetState()
        removeToken()
        saveUserInfoToStorage(null)
        saveRolesToStorage(null)
        resetRouter()
        resetRouteFlag()
        router.push('/login')
      }
    },

    resetState() {
      this.token = ''
      this.userInfo = null
      this.roles = []
      this.roleCodes = []
      this.permissions = []
      this.accessibleRoutes = []
    },

    hasPermission(permission) {
      if (this.isAdmin) return true
      return this.permissions.includes(permission)
    },

    hasRole(role) {
      return this.roleCodes.includes(role)
    }
  }
})
