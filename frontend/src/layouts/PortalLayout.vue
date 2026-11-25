<template>
  <div>
    <div class="pnav">
      <div class="row" style="gap: 12px">
        <span
          style="width: 30px; height: 30px; border-radius: 9px; background: rgba(224, 123, 57, 0.24); color: #f0a76d; display: grid; place-items: center; font-size: 14px"
        >速</span>
        <div>
          <b style="font-size: 15px; letter-spacing: 0.08em">速修 · 上门维修服务</b>
          <span class="tiny" style="color: rgba(238, 243, 248, 0.55); margin-left: 10px">报修 · 派单 · 报价 · 维修 · 回访</span>
        </div>
      </div>
      <div class="links">
        <router-link
          v-for="item in links"
          :key="item.path"
          :to="item.path"
          :class="{ on: route.path === item.path }"
        >{{ item.name }}</router-link>
      </div>
      <div class="row">
        <span class="tiny" style="color: rgba(238, 243, 248, 0.66)">
          {{ (state.userInfo && state.userInfo.realName) || '' }} · {{ roleName }}
        </span>
        <el-avatar :size="28" :src="avatar" style="border: 1px solid rgba(224, 123, 57, 0.5)">
          {{ (state.userInfo && state.userInfo.realName ? state.userInfo.realName[0] : '客') }}
        </el-avatar>
        <el-button link size="small" style="color: rgba(238, 243, 248, 0.8)" @click="onLogout">
          退出
        </el-button>
      </div>
    </div>
    <router-view />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import { state, clearSession, ROLE_NAME } from '@/store/user'

const route = useRoute()
const router = useRouter()
const avatar = computed(() => (state.userInfo && state.userInfo.avatar) || undefined)
const role = computed(() => (state.userInfo && state.userInfo.roleCode) || 'CUSTOMER')
const roleName = computed(() => ROLE_NAME[role.value] || '客户')

const FIXED_LINKS = [
  { name: '报修首页', path: '/customer/home' },
  { name: '在线报修', path: '/customer/repair' },
  { name: '我的工单', path: '/customer/orders' },
  { name: '服务评价', path: '/customer/reviews' },
  { name: '服务公告', path: '/customer/notices' }
]

/** 导航优先用后端按角色下发的菜单，取不到时用固定项 */
const links = computed(() => {
  const menus = state.menus || []
  const flat = []
  menus.forEach((m) => {
    if (m.path && m.path.startsWith('/customer')) flat.push({ name: m.name, path: m.path, sort: m.sort })
    ;(m.children || []).forEach((c) => {
      if (c.path && c.path.startsWith('/customer')) flat.push({ name: c.name, path: c.path, sort: c.sort })
    })
  })
  if (!flat.length) return FIXED_LINKS
  const sorted = flat.sort((a, b) => (a.sort || 0) - (b.sort || 0))
  sorted.forEach((s) => {
    if (s.path.endsWith('/home')) s.name = '报修首页'
  })
  return sorted
})

async function onLogout() {
  try {
    await ElMessageBox.confirm('确认退出登录？', '提示', { type: 'warning' })
    clearSession()
    router.push('/login')
  } catch (e) {
    /* 取消 */
  }
}
</script>
