<template>
  <div class="card">
    <div class="card-head">
      <h3>菜单管理</h3>
      <div class="row">
        <span class="tiny muted">菜单由后端下发，改完需重新登录生效</span>
        <el-button type="primary" size="small" @click="openAdd(0)">新增一级菜单</el-button>
      </div>
    </div>
    <el-table :data="tree" row-key="id" default-expand-all v-loading="loading" empty-text="暂无菜单">
      <el-table-column prop="name" label="菜单名称" min-width="200" />
      <el-table-column prop="path" label="路由" min-width="200">
        <template #default="{ row }"><span class="mono tiny">{{ row.path || '—' }}</span></template>
      </el-table-column>
      <el-table-column prop="icon" label="图标" width="110" />
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column label="显示" width="90">
        <template #default="{ row }">
          <el-tag size="small" :type="row.visible === 1 ? 'success' : 'info'">
            {{ row.visible === 1 ? '显示' : '隐藏' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openAdd(row.id)">加子项</el-button>
          <el-button link size="small" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" size="small" @click="onDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <el-dialog v-model="visible" :title="form.id ? '编辑菜单' : '新增菜单'" width="480px">
    <el-form :model="form" label-width="88px">
      <el-form-item label="上级菜单">
        <el-select v-model="form.parentId" style="width: 100%">
          <el-option label="（一级菜单）" :value="0" />
          <el-option v-for="m in flat" :key="m.id" :label="m.name" :value="m.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="名称"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="路由"><el-input v-model="form.path" placeholder="/dispatcher/orders" /></el-form-item>
      <el-form-item label="图标">
        <el-input v-model="form.icon" placeholder="grid / list / box / chart" />
      </el-form-item>
      <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" /></el-form-item>
      <el-form-item label="显示">
        <el-switch v-model="form.visible" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMenuTree, saveMenu, deleteMenu } from '@/api'

const tree = ref([])
const loading = ref(false)
const visible = ref(false)
const form = reactive({ id: null, parentId: 0, name: '', path: '', icon: 'list', sort: 0, visible: 1 })

const flat = computed(() => {
  const out = []
  const walk = (nodes) => nodes.forEach((n) => { out.push(n); walk(n.children || []) })
  walk(tree.value)
  return out
})

async function load() {
  loading.value = true
  try {
    tree.value = (await getMenuTree()) || []
  } finally {
    loading.value = false
  }
}

function openAdd(parentId) {
  Object.assign(form, { id: null, parentId, name: '', path: '', icon: 'list', sort: 0, visible: 1 })
  visible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id, parentId: row.parentId, name: row.name, path: row.path,
    icon: row.icon, sort: row.sort, visible: row.visible
  })
  visible.value = true
}

async function submit() {
  if (!form.name) {
    ElMessage.warning('请填写菜单名称')
    return
  }
  await saveMenu({ ...form })
  ElMessage.success('已保存')
  visible.value = false
  load()
}

async function onDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除菜单「${row.name}」？`, '提示', { type: 'warning' })
  } catch (e) {
    return
  }
  await deleteMenu(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
