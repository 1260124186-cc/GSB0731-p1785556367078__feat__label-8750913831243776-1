import { defineStore } from 'pinia'

export const useAppStore = defineStore('app', {
  state: () => ({
    sidebarCollapsed: false,
    loading: false,
    // 缓存的下拉数据
    cachedData: {
      materials: [],
      products: [],
      suppliers: [],
      customers: [],
      warehouses: [],
      materialCategories: [],
      productCategories: []
    }
  }),

  getters: {
    isSidebarCollapsed: (state) => state.sidebarCollapsed
  },

  actions: {
    toggleSidebar() {
      this.sidebarCollapsed = !this.sidebarCollapsed
    },

    setSidebarCollapsed(collapsed) {
      this.sidebarCollapsed = collapsed
    },

    setLoading(loading) {
      this.loading = loading
    },

    setCachedData(key, data) {
      if (this.cachedData.hasOwnProperty(key)) {
        this.cachedData[key] = data
      }
    },

    getCachedData(key) {
      return this.cachedData[key] || []
    },

    clearCache() {
      Object.keys(this.cachedData).forEach(key => {
        this.cachedData[key] = []
      })
    }
  },

  persist: {
    key: 'app-store',
    paths: ['sidebarCollapsed']
  }
})
