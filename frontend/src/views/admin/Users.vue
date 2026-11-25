<template>
  <div class="card">
    <div class="card-head">
      <h3>用户管理</h3>
      <div class="row">
        <el-select v-model="roleCode" class="filter-select" clearable placeholder="全部角色" @change="search">
          <el-option v-for="r in roles" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
        <el-input v-model="keyword" class="filter-input" placeholder="账号 / 姓名" clearable @keyup.enter="search" />
        <el-button type="primary" size="small" @click="search">查询</el-button>
      </div>
    </div>
    <el-table :data="rows" v-loading="loading" empty-text="暂无用户">
      <el-table-column label="头像" width="66">
        <template #default="{ row }">
          <el-avatar :size="28" :src="row.avatar">{{ (row.realName || row.username)[0] }}</el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="username" label="账号" min-width="120">
        <template #default="{ row }"><span class="mono">{{ row.username }}</span></template>
      </el-table-column>
      <el-table-column prop="realName" label="姓名" min-width="100" />
      <el-table-column prop="phone" label="手机号" min-width="130" />
      <el-table-column label="角色" min-width="120">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ roleName(row.roleCode) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 1 ? 'success' : 'danger'">
            {{ row.status === 1 ? '正常' : '已禁用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="最后登录" min-width="140">
        <template #default="{ row }">
          {{ row.lastLoginAt ? formatTime(row.lastLoginAt, 'MM-DD HH:mm') : '从未登录' }}
        </template>
      </el-table-column>
      <el-table-column label="创建时间" min-width="120">
        <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <template v-if="row.roleCode !== 'ADMIN'">
            <el-button link type="primary" size="small" @click="onReset(row)">重置密码</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'danger' : 'success'"
              size="small"
              @click="onToggle(row)"
            >{{ row.status === 1 ? '禁用' : '启用' }}</el-button>
          </template>
          <span v-else class="tiny muted">不可操作</span>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager-wrap">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :page-sizes="[10, 20, 50]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUsers, toggleUser, resetPassword, getRoles } from '@/api'
import { formatTime, formatDate, ROLE_LABEL } from '@/utils/format'

const rows = ref([])
const roles = ref([])
const loading = ref(false)
const roleCode = ref(null)
const keyword = ref('')
const page = ref(1)
const size = ref(10)
const total = ref(0)

function roleName(code) {
  const r = roles.value.find((x) => x.code === code)
  return r ? r.name : ROLE_LABEL[code] || code
}

async function load() {
  loading.value = true
  try {
    const res = await getUsers({ page: page.value, size: size.value, roleCode: roleCode.value, keyword: keyword.value })
    rows.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  load()
}

async function onToggle(row) {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确认${action}账号「${row.username}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  await toggleUser(row.id)
  ElMessage.success(`已${action}`)
  load()
}

async function onReset(row) {
  try {
    await ElMessageBox.confirm(`确认将「${row.username}」的密码重置为 123456？`, '重置密码', { type: 'warning' })
  } catch (e) {
    return
  }
  await resetPassword(row.id)
  ElMessage.success('已重置为 123456')
}

onMounted(async () => {
  roles.value = (await getRoles()) || []
  load()
})
</script>
