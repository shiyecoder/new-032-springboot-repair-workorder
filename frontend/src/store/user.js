import { reactive } from 'vue'
import * as api from '@/api'

/**
 * 轻量全局登录态（不引入 Pinia，减少依赖）
 * 五个角色的首页映射供路由守卫使用
 */
const HOME_BY_ROLE = {
  ADMIN: '/admin/dashboard',
  DISPATCHER: '/dispatcher/board',
  TECHNICIAN: '/technician/board',
  WAREHOUSE: '/warehouse/board',
  CUSTOMER: '/customer/home'
}

export const ROLE_NAME = {
  ADMIN: '平台管理员',
  DISPATCHER: '调度员',
  TECHNICIAN: '维修师傅',
  WAREHOUSE: '仓库',
  CUSTOMER: '客户'
}

export const state = reactive({
  token: localStorage.getItem('token') || '',
  userInfo: JSON.parse(localStorage.getItem('userInfo') || 'null'),
  menus: [],
  loaded: false
})

export function homePath(role) {
  return HOME_BY_ROLE[role] || '/customer/home'
}

export function setSession(token, userInfo) {
  state.token = token
  state.userInfo = userInfo
  localStorage.setItem('token', token)
  localStorage.setItem('userInfo', JSON.stringify(userInfo))
}

export async function doLogin(username, password) {
  const data = await api.login({ username, password })
  setSession(data.token, data.userInfo)
  state.menus = data.menus || []
  state.loaded = true
  return data
}

export async function loadMenus() {
  if (state.menus.length) return state.menus
  state.menus = (await api.getMenus()) || []
  return state.menus
}

/** 资料修改后同步顶栏头像与姓名 */
export async function refreshProfile() {
  const info = await api.getProfile()
  state.userInfo = info
  localStorage.setItem('userInfo', JSON.stringify(info))
  return info
}

export function clearSession() {
  state.token = ''
  state.userInfo = null
  state.menus = []
  state.loaded = false
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
}
