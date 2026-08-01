import { createRouter, createWebHistory } from 'vue-router'
import NProgress from 'nprogress'
import { getToken } from '@/utils/auth'

const Layout = () => import('@/components/Layout/index.vue')

// 公共路由 - 所有角色都可访问
const constantRoutes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/index.vue'),
    meta: { title: '登录', hidden: true }
  },
  {
    path: '/',
    component: Layout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/index.vue'),
        meta: { title: '工作台', icon: 'Monitor' }
      }
    ]
  }
]

// 404路由 - 需要在动态路由添加后再添加
const notFoundRoute = {
  path: '/:pathMatch(.*)*',
  name: 'NotFound',
  component: () => import('@/views/error/404.vue'),
  meta: { title: '404', hidden: true }
}

// 动态路由 - 根据角色权限加载
const asyncRoutes = [
  {
    path: '/material',
    component: Layout,
    redirect: '/material/entry',
    meta: { title: '原料管理', icon: 'Box', roles: ['ADMIN', 'WAREHOUSE'] },
    children: [
      {
        path: 'entry',
        name: 'MaterialEntry',
        component: () => import('@/views/material/entry/index.vue'),
        meta: { title: '原料入库', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'list',
        name: 'MaterialList',
        component: () => import('@/views/material/list/index.vue'),
        meta: { title: '原料信息', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'category',
        name: 'MaterialCategory',
        component: () => import('@/views/material/category/index.vue'),
        meta: { title: '原料品类', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'supplier',
        name: 'Supplier',
        component: () => import('@/views/material/supplier/index.vue'),
        meta: { title: '供应商管理', roles: ['ADMIN', 'WAREHOUSE'] }
      }
    ]
  },
  {
    path: '/product',
    component: Layout,
    redirect: '/product/outbound',
    meta: { title: '产品管理', icon: 'ShoppingCart', roles: ['ADMIN', 'WAREHOUSE'] },
    children: [
      {
        path: 'outbound',
        name: 'ProductOutbound',
        component: () => import('@/views/product/outbound/index.vue'),
        meta: { title: '产品出库', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'list',
        name: 'ProductList',
        component: () => import('@/views/product/list/index.vue'),
        meta: { title: '产品信息', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'category',
        name: 'ProductCategory',
        component: () => import('@/views/product/category/index.vue'),
        meta: { title: '产品品类', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'customer',
        name: 'Customer',
        component: () => import('@/views/product/customer/index.vue'),
        meta: { title: '客户管理', roles: ['ADMIN', 'WAREHOUSE'] }
      }
    ]
  },
  {
    path: '/inventory',
    component: Layout,
    redirect: '/inventory/list',
    meta: { title: '库存管理', icon: 'Files', roles: ['ADMIN', 'WAREHOUSE', 'USER'] },
    children: [
      {
        path: 'list',
        name: 'InventoryList',
        component: () => import('@/views/inventory/list/index.vue'),
        meta: { title: '库存查询', roles: ['ADMIN', 'WAREHOUSE', 'USER'] }
      },
      {
        path: 'batch',
        name: 'BatchTracking',
        component: () => import('@/views/inventory/batch/index.vue'),
        meta: { title: '批次追踪', roles: ['ADMIN', 'WAREHOUSE', 'USER'] }
      },
      {
        path: 'transaction',
        name: 'InventoryTransaction',
        component: () => import('@/views/inventory/transaction/index.vue'),
        meta: { title: '库存异动', roles: ['ADMIN', 'WAREHOUSE', 'USER'] }
      },
      {
        path: 'alert',
        name: 'InventoryAlert',
        component: () => import('@/views/inventory/alert/index.vue'),
        meta: { title: '库存预警', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'check',
        name: 'InventoryCheck',
        component: () => import('@/views/inventory/check/index.vue'),
        meta: { title: '库存盘点', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'warehouse',
        name: 'Warehouse',
        component: () => import('@/views/inventory/warehouse/index.vue'),
        meta: { title: '仓库管理', roles: ['ADMIN', 'WAREHOUSE'] }
      },
      {
        path: 'location',
        name: 'StorageLocation',
        component: () => import('@/views/inventory/location/index.vue'),
        meta: { title: '库位管理', roles: ['ADMIN', 'WAREHOUSE'] }
      }
    ]
  },
  {
    path: '/report',
    component: Layout,
    redirect: '/report/index',
    meta: { roles: ['ADMIN', 'WAREHOUSE', 'USER'] },
    children: [
      {
        path: 'index',
        name: 'Report',
        component: () => import('@/views/report/index.vue'),
        meta: { title: '统计报表', icon: 'DataAnalysis', roles: ['ADMIN', 'WAREHOUSE', 'USER'] }
      }
    ]
  },
  {
    path: '/system',
    component: Layout,
    redirect: '/system/user',
    meta: { title: '系统管理', icon: 'Setting', roles: ['ADMIN'] },
    children: [
      {
        path: 'user',
        name: 'User',
        component: () => import('@/views/system/user/index.vue'),
        meta: { title: '用户管理', roles: ['ADMIN'] }
      },
      {
        path: 'log',
        name: 'OperationLog',
        component: () => import('@/views/system/log/index.vue'),
        meta: { title: '操作日志', roles: ['ADMIN'] }
      },
      {
        path: 'backup',
        name: 'Backup',
        component: () => import('@/views/system/backup/index.vue'),
        meta: { title: '数据备份', roles: ['ADMIN'] }
      }
    ]
  },
  {
    path: '/help',
    component: Layout,
    redirect: '/help/index',
    meta: { roles: ['ADMIN', 'WAREHOUSE', 'USER'] },
    children: [
      {
        path: 'index',
        name: 'Help',
        component: () => import('@/views/help/index.vue'),
        meta: { title: '帮助中心', icon: 'QuestionFilled', roles: ['ADMIN', 'WAREHOUSE', 'USER'] }
      }
    ]
  }
]

// 根据角色过滤路由
function filterAsyncRoutes(routes, roles) {
  const res = []
  routes.forEach(route => {
    const tmp = { ...route }
    if (hasPermission(roles, tmp)) {
      if (tmp.children) {
        tmp.children = filterAsyncRoutes(tmp.children, roles)
      }
      // 只添加有子路由或者是叶子节点的路由
      if (!tmp.children || tmp.children.length > 0) {
        res.push(tmp)
      }
    }
  })
  return res
}

// 检查是否有权限
function hasPermission(roles, route) {
  if (route.meta && route.meta.roles) {
    return roles.some(role => route.meta.roles.includes(role))
  }
  return true
}

const router = createRouter({
  history: createWebHistory(),
  routes: constantRoutes
})

// 动态添加路由的方法
export function setupAsyncRoutes(roles) {
  const accessedRoutes = filterAsyncRoutes(asyncRoutes, roles)
  accessedRoutes.forEach(route => {
    router.addRoute(route)
  })
  // 最后添加404路由
  router.addRoute(notFoundRoute)
  return accessedRoutes
}

// 重置路由
export function resetRouter() {
  const newRouter = createRouter({
    history: createWebHistory(),
    routes: constantRoutes
  })
  router.matcher = newRouter.matcher
}

// 获取所有可访问的路由（用于菜单渲染）
export function getAccessibleRoutes(roles) {
  return [...constantRoutes.filter(r => !r.meta?.hidden), ...filterAsyncRoutes(asyncRoutes, roles)]
}

const whiteList = ['/login', '/404']

// 标记是否已添加动态路由
let hasAddedRoutes = false

// 重置路由添加标记
export function resetRouteFlag() {
  hasAddedRoutes = false
}

router.beforeEach(async (to, from, next) => {
  NProgress.start()
  document.title = to.meta.title ? `${to.meta.title} - 橡胶出入库管理系统` : '橡胶出入库管理系统'
  const token = getToken()

  if (token) {
    if (to.path === '/login') {
      next({ path: '/' })
    } else {
      // 如果还没有添加动态路由，需要先添加
      if (!hasAddedRoutes) {
        try {
          // 从localStorage获取角色
          const rolesStr = localStorage.getItem('userRoles')
          const roles = rolesStr ? JSON.parse(rolesStr) : []

          // 添加动态路由（即使没有角色也标记为已添加，避免重复检查）
          hasAddedRoutes = true

          if (roles.length > 0) {
            setupAsyncRoutes(roles)
            // 重新导航到目标路由，确保新添加的路由生效
            next({ ...to, replace: true })
            return
          }
        } catch (error) {
          console.error('Failed to setup routes:', error)
          hasAddedRoutes = true
        }
      }
      next()
    }
  } else {
    if (whiteList.includes(to.path)) {
      next()
    } else {
      next(`/login?redirect=${to.path}`)
    }
  }
})

router.afterEach(() => { NProgress.done() })

export default router
