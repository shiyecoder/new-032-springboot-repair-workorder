<template>
  <div class="card">
    <div class="card-head">
      <h3>角色管理</h3>
      <span class="tiny muted">角色决定侧栏菜单与接口访问范围，分配菜单后该角色重新登录即可生效</span>
    </div>
    <el-table :data="roles" v-loading="loading" empty-text="暂无角色">
      <el-table-column prop="code" label="角色编码" width="140">
        <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
      </el-table-column>
      <el-table-column prop="name" label="角色名称" width="140" />
      <el-table-column label="权限点" min-width="320">
        <template #default="{ row }">
          <el-tag v-for="p in parse(row.permissions)" :key="p" size="small" effect="plain" style="margin: 2px 4px 2px 0">
            {{ p }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="说明" min-width="200" />
      <el-table-column label="操作" width="170" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openAssign(row)">分配菜单</el-button>
          <el-button link size="small" @click="openEdit(row)">编辑</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <!-- 分配菜单：菜单管理项按需求从树里剔除 -->
  <el-dialog v-model="assignVisible" :title="`为「${current.name || ''}」分配菜单`" width="520px">
    <div class="tiny muted" style="margin-bottom: 8px">
      勾选后该角色登录即可看到对应菜单；「菜单管理」不对外分配（需求硬性要求隐藏）。
    </div>
    <el-tree
      ref="treeRef"
      :data="menuTree"
      node-key="id"
      show-checkbox
      default-expand-all
      :props="{ label: 'name', children: 'children' }"
      :check-strictly="false"
    />
    <template #footer>
      <el-button @click="assignVisible = false">取消</el-button>
      <el-button type="primary" @click="submitAssign">保存</el-button>
    </template>
  </el-dialog>

  <!-- 编辑角色 -->
  <el-dialog v-model="editVisible" title="编辑角色" width="480px">
    <el-form :model="form" label-width="88px">
      <el-form-item label="角色编码">
        <el-input v-model="form.code" disabled />
      </el-form-item>
      <el-form-item label="角色名称">
        <el-input v-model="form.name" />
      </el-form-item>
      <el-form-item label="权限点">
        <el-input v-model="form.permissions" type="textarea" :rows="3" placeholder='JSON 数组，如 ["order:read"]' />
      </el-form-item>
      <el-form-item label="说明">
        <el-input v-model="form.remark" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="editVisible = false">取消</el-button>
      <el-button type="primary" @click="submitRole">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getRoles, getMenuTree, getRoleMenus, assignMenus, saveRole } from '@/api'

const roles = ref([])
const loading = ref(false)
const menuTree = ref([])
const treeRef = ref(null)
const assignVisible = ref(false)
const editVisible = ref(false)
const current = ref({})
const form = reactive({ id: null, code: '', name: '', permissions: '', remark: '' })

/** 「菜单管理」不出现在分配树里（需求 12） */
const HIDDEN_PATH = '/admin/menus'

function parse(raw) {
  if (!raw) return []
  try {
    const arr = JSON.parse(raw)
    return Array.isArray(arr) ? arr : []
  } catch (e) {
    return String(raw).replace(/[[\]"]/g, '').split(',').filter(Boolean)
  }
}

function prune(nodes) {
  return (nodes || [])
    .filter((n) => n.path !== HIDDEN_PATH && n.name !== '菜单管理')
    .map((n) => ({ ...n, children: prune(n.children) }))
}

async function load() {
  loading.value = true
  try {
    roles.value = (await getRoles()) || []
    menuTree.value = prune((await getMenuTree()) || [])
  } finally {
    loading.value = false
  }
}

async function openAssign(row) {
  current.value = row
  assignVisible.value = true
  await nextTick()
  const ids = (await getRoleMenus(row.id)) || []
  // 只勾选叶子，父节点由 el-tree 自动推导，避免半选状态被提交
  const leaves = []
  const walk = (nodes) => {
    nodes.forEach((n) => {
      const kids = n.children || []
      if (!kids.length && ids.includes(n.id)) leaves.push(n.id)
      walk(kids)
    })
  }
  walk(menuTree.value)
  treeRef.value && treeRef.value.setCheckedKeys(leaves)
}

async function submitAssign() {
  const checked = treeRef.value.getCheckedKeys()
  const half = treeRef.value.getHalfCheckedKeys()
  await assignMenus(current.value.id, [...checked, ...half])
  ElMessage.success('已保存，该角色重新登录后生效')
  assignVisible.value = false
}

function openEdit(row) {
  Object.assign(form, { id: row.id, code: row.code, name: row.name, permissions: row.permissions, remark: row.remark })
  editVisible.value = true
}

async function submitRole() {
  await saveRole({ ...form })
  ElMessage.success('已保存')
  editVisible.value = false
  load()
}

onMounted(load)
</script>
