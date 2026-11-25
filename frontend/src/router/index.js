import { createRouter, createWebHistory } from 'vue-router'
import { state, homePath, loadMenus } from '@/store/user'

/**
 * 路由按角色分区，路径与后端 sys_menu.path 完全一致，
 * 侧栏由后端按下发的菜单渲染，这里只做兜底与权限拦截。
 */
const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: () => import('@/views/Login.vue'), meta: { public: true } },

  /* ---------------- 平台管理员 ---------------- */
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'ADMIN' },
    children: [
      { path: '', redirect: '/admin/dashboard' },
      { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { fit: true } },
      { path: 'users', component: () => import('@/views/admin/Users.vue') },
      { path: 'roles', component: () => import('@/views/admin/Roles.vue') },
      { path: 'menus', component: () => import('@/views/admin/Menus.vue') },
      { path: 'notices', component: () => import('@/views/admin/Notices.vue') },
      { path: 'logs', component: () => import('@/views/admin/Logs.vue') }
    ]
  },

  /* ---------------- 调度员 ---------------- */
  {
    path: '/dispatcher',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'DISPATCHER' },
    children: [
      { path: '', redirect: '/dispatcher/board' },
      { path: 'board', component: () => import('@/views/dispatcher/Board.vue'), meta: { fit: true } },
      { path: 'orders', component: () => import('@/views/dispatcher/Orders.vue') },
      { path: 'technicians', component: () => import('@/views/dispatcher/Technicians.vue') },
      { path: 'revisit', component: () => import('@/views/dispatcher/Revisit.vue') },
      { path: 'reports', component: () => import('@/views/dispatcher/Reports.vue') }
    ]
  },

  /* ---------------- 维修师傅 ---------------- */
  {
    path: '/technician',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'TECHNICIAN' },
    children: [
      { path: '', redirect: '/technician/board' },
      { path: 'board', component: () => import('@/views/technician/Board.vue'), meta: { fit: true } },
      { path: 'tasks', component: () => import('@/views/technician/Tasks.vue') },
      { path: 'parts', component: () => import('@/views/technician/Parts.vue') }
    ]
  },

  /* ---------------- 仓库 ---------------- */
  {
    path: '/warehouse',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { role: 'WAREHOUSE' },
    children: [
      { path: '', redirect: '/warehouse/board' },
      { path: 'board', component: () => import('@/views/warehouse/Board.vue'), meta: { fit: true } },
      { path: 'parts', component: () => import('@/views/warehouse/Parts.vue') },
      { path: 'logs', component: () => import('@/views/warehouse/Logs.vue') }
    ]
  },

  /* ---------------- 客户 ---------------- */
  {
    path: '/customer',
    component: () => import('@/layouts/PortalLayout.vue'),
    meta: { role: 'CUSTOMER' },
    children: [
      { path: '', redirect: '/customer/home' },
      { path: 'home', component: () => import('@/views/customer/Home.vue') },
      { path: 'repair', component: () => import('@/views/customer/Repair.vue') },
      { path: 'orders', component: () => import('@/views/customer/Orders.vue') },
      { path: 'reviews', component: () => import('@/views/customer/Reviews.vue') },
      { path: 'notices', component: () => import('@/views/customer/Notices.vue') }
    ]
  },

  /* ---------------- 个人信息（所有角色） ---------------- */
  { path: '/account', component: () => import('@/views/common/Account.vue') },
  { path: '/:pathMatch(.*)*', redirect: '/login' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach(async (to) => {
  if (to.meta.public) return true
  if (!state.token) return '/login'
  const role = state.userInfo && state.userInfo.roleCode
  const need = to.matched.find((r) => r.meta && r.meta.role)
  if (need && need.meta.role !== role) {
    return homePath(role)
  }
  if (!state.loaded) {
    try {
      await loadMenus()
      state.loaded = true
    } catch (e) {
      /* 菜单加载失败不阻塞页面，布局里有兜底菜单 */
    }
  }
  return true
})

export default router
