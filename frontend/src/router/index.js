import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/Login.vue'),
    meta: { requiresAuth: false }
  },
  {
    path: '/',
    redirect: '/inbound'
  },
  {
    path: '/inbound',
    name: 'InboundScan',
    component: () => import('@/views/InboundScan.vue'),
    meta: { requiresAuth: true, permission: 'INBOUND_EXECUTE' }
  },
  {
    path: '/outbound',
    name: 'OutboundScan',
    component: () => import('@/views/OutboundScan.vue'),
    meta: { requiresAuth: true, permission: 'OUTBOUND_EXECUTE' }
  },
  {
    path: '/stocktaking',
    name: 'Stocktaking',
    component: () => import('@/views/Stocktaking.vue'),
    meta: { requiresAuth: true, permission: 'STOCKTAKING_EXECUTE' }
  },
  {
    path: '/inventory',
    name: 'InventoryList',
    component: () => import('@/views/InventoryList.vue'),
    meta: { requiresAuth: true, permission: 'INVENTORY_READ' }
  },
  {
    path: '/admin/products',
    name: 'ProductManage',
    component: () => import('@/views/admin/ProductManage.vue'),
    meta: { requiresAuth: true, permission: 'PRODUCT_READ' }
  },
  {
    path: '/admin/warehouses',
    name: 'WarehouseManage',
    component: () => import('@/views/admin/WarehouseManage.vue'),
    meta: { requiresAuth: true, permission: 'WAREHOUSE_READ' }
  },
  {
    path: '/admin/locations',
    name: 'LocationManage',
    component: () => import('@/views/admin/LocationManage.vue'),
    meta: { requiresAuth: true, permission: 'LOCATION_READ' }
  },
  {
    path: '/admin/users',
    name: 'UserManage',
    component: () => import('@/views/admin/UserManage.vue'),
    meta: { requiresAuth: true, permission: 'USER_READ' }
  },
  {
    path: '/admin/roles',
    name: 'RoleManage',
    component: () => import('@/views/admin/RoleManage.vue'),
    meta: { requiresAuth: true, permission: 'ROLE_MANAGE' }
  },
  {
    path: '/admin/audit',
    name: 'AuditLog',
    component: () => import('@/views/admin/AuditLog.vue'),
    meta: { requiresAuth: true, permission: 'AUDIT_READ' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    next('/login')
  } else if (to.meta.permission && !authStore.hasPermission(to.meta.permission)) {
    alert('您沒有權限訪問此頁面')
    next(false)
  } else {
    next()
  }
})

export default router
