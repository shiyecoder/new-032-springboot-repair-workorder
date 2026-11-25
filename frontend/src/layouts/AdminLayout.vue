<template>
  <div class="app">
    <aside class="side" :style="{ background: theme.bg }">
      <div class="brand">
        <span class="dot">{{ theme.mark }}</span>{{ theme.title }}
      </div>
      <template v-for="group in groups" :key="group.label">
        <div class="grp">{{ group.label }}</div>
        <router-link
          v-for="item in group.items"
          :key="item.path"
          :to="item.path"
          class="item"
          :class="{ on: route.path === item.path }"
        >
          <el-icon><component :is="item.icon" /></el-icon>{{ item.name }}
        </router-link>
      </template>
      <div class="foot">
        <router-link to="/account" class="item">
          <el-icon><User /></el-icon>个人信息
        </router-link>
      </div>
    </aside>

    <div class="main">
      <div class="topbar">
        <div class="crumb">{{ currentGroup }} / {{ currentName }}</div>
        <div class="row">
          <el-tag size="small" :type="theme.tagType" effect="plain">{{ roleName }}</el-tag>
          <el-avatar :size="30" :src="avatar">
            {{ (state.userInfo && state.userInfo.realName ? state.userInfo.realName[0] : '用') }}
          </el-avatar>
          <span class="small">{{ (state.userInfo && state.userInfo.realName) || '' }}</span>
          <el-button link size="small" @click="onLogout">退出</el-button>
        </div>
      </div>
      <div class="content" :class="{ fit: route.meta.fit }">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox } from 'element-plus'
import {
  User, Grid, Setting, Box, Document, Tickets, Warning, Bell, List,
  Postcard, Phone, DataAnalysis, Goods, Plus, Star, Van, Tools
} from '@element-plus/icons-vue'
import { state, clearSession, ROLE_NAME } from '@/store/user'

const route = useRoute()
const router = useRouter()

/** 四个后台角色的侧栏底色，一眼区分角色（需求 15：按角色区分 UI） */
const THEME = {
  ADMIN: { bg: '#1b2734', mark: '管', title: '速修 · 平台管理', tagType: 'primary' },
  DISPATCHER: { bg: '#22303f', mark: '调', title: '速修 · 调度中心', tagType: 'warning' },
  TECHNICIAN: { bg: '#23313a', mark: '师', title: '速修 · 师傅工作台', tagType: 'success' },
  WAREHOUSE: { bg: '#2b2c26', mark: '仓', title: '速修 · 备件仓库', tagType: 'info' }
}

const role = computed(() => (state.userInfo && state.userInfo.roleCode) || 'DISPATCHER')
const theme = computed(() => THEME[role.value] || THEME.DISPATCHER)
const roleName = computed(() => ROLE_NAME[role.value] || '用户')
const avatar = computed(() => (state.userInfo && state.userInfo.avatar) || undefined)

/** 后端 sys_menu.icon 的标识 → Element Plus 图标组件 */
const ICONS = {
  grid: Grid, setting: Setting, user: User, role: Postcard, menu: List, notice: Bell,
  log: Tickets, list: List, team: Van, phone: Phone, chart: DataAnalysis,
  box: Box, goods: Goods, doc: Document, plus: Plus, star: Star, tools: Tools,
  warn: Warning
}

/**
 * 后端按角色下发的菜单 → 侧栏分组
 * 「菜单管理」按需求隐藏，不进入侧栏，也不进入分配菜单树
 */
const HIDDEN = ['/account', '/admin/menus']

const groups = computed(() => {
  const menus = state.menus || []
  if (!menus.length) return fallbackGroups()
  const result = []
  const singles = []
  menus.forEach((m) => {
    if (HIDDEN.includes(m.path)) return
    const kids = (m.children || []).filter((c) => c.path && !HIDDEN.includes(c.path))
    if (kids.length) {
      result.push({
        label: m.name,
        items: kids.map((c) => ({ name: c.name, path: c.path, icon: ICONS[c.icon] || Grid }))
      })
    } else if (m.path && !HIDDEN.includes(m.path)) {
      singles.push({ name: m.name, path: m.path, icon: ICONS[m.icon] || Grid })
    }
  })
  if (singles.length) result.unshift({ label: '工作台', items: singles })
  return result
})

function fallbackGroups() {
  if (role.value === 'ADMIN') {
    return [
      { label: '工作台', items: [{ name: '平台总览', path: '/admin/dashboard', icon: Grid }] },
      {
        label: '系统设置',
        items: [
          { name: '用户管理', path: '/admin/users', icon: User },
          { name: '角色管理', path: '/admin/roles', icon: Postcard },
          { name: '公告管理', path: '/admin/notices', icon: Bell },
          { name: '操作日志', path: '/admin/logs', icon: Tickets }
        ]
      }
    ]
  }
  if (role.value === 'TECHNICIAN') {
    return [
      { label: '工作台', items: [{ name: '我的工作台', path: '/technician/board', icon: Grid }] },
      {
        label: '现场作业',
        items: [
          { name: '我的工单', path: '/technician/tasks', icon: List },
          { name: '备件领用', path: '/technician/parts', icon: Box }
        ]
      }
    ]
  }
  if (role.value === 'WAREHOUSE') {
    return [
      { label: '工作台', items: [{ name: '库存看板', path: '/warehouse/board', icon: Grid }] },
      {
        label: '备件',
        items: [
          { name: '备件管理', path: '/warehouse/parts', icon: Goods },
          { name: '出入库流水', path: '/warehouse/logs', icon: Document }
        ]
      }
    ]
  }
  return [
    { label: '工作台', items: [{ name: '调度看板', path: '/dispatcher/board', icon: Grid }] },
    {
      label: '派单',
      items: [
        { name: '工单派单', path: '/dispatcher/orders', icon: List },
        { name: '师傅管理', path: '/dispatcher/technicians', icon: Van }
      ]
    },
    { label: '售后', items: [{ name: '服务回访', path: '/dispatcher/revisit', icon: Phone }] },
    { label: '分析', items: [{ name: '调度报表', path: '/dispatcher/reports', icon: DataAnalysis }] }
  ]
}

const currentName = computed(() => {
  for (const g of groups.value) {
    const hit = g.items.find((i) => i.path === route.path)
    if (hit) return hit.name
  }
  return '工作台'
})
const currentGroup = computed(() => {
  for (const g of groups.value) {
    if (g.items.some((i) => i.path === route.path)) return g.label
  }
  return '工作台'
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

<style scoped>
.side .item .el-icon { font-size: 16px; opacity: 0.9; }
</style>
