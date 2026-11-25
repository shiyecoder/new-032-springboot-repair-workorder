<template>
  <div class="card">
    <div class="card-head">
      <h3>公告管理</h3>
      <div class="row">
        <el-select v-model="status" class="filter-select" clearable placeholder="全部状态" @change="search">
          <el-option label="草稿" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已下线" :value="2" />
        </el-select>
        <el-button type="primary" size="small" @click="openAdd">发布公告</el-button>
      </div>
    </div>
    <el-table :data="rows" v-loading="loading" empty-text="暂无公告">
      <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
      <el-table-column label="推送范围" width="130">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ row.targetRole ? roleLabel(row.targetRole) : '全体用户' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag size="small" :type="statusType(row.publishStatus)">{{ statusText(row.publishStatus) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发布时间" min-width="150">
        <template #default="{ row }">{{ row.publishAt ? formatTime(row.publishAt, 'YYYY-MM-DD HH:mm') : '未发布' }}</template>
      </el-table-column>
      <el-table-column label="创建时间" min-width="120">
        <template #default="{ row }">{{ formatDate(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button
            v-if="row.publishStatus !== 1"
            link
            type="success"
            size="small"
            @click="change(row, 1)"
          >发布</el-button>
          <el-button v-else link type="danger" size="small" @click="change(row, 2)">下线</el-button>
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

  <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" width="620px">
    <el-form :model="form" label-width="88px">
      <el-form-item label="标题"><el-input v-model="form.title" maxlength="200" show-word-limit /></el-form-item>
      <el-form-item label="推送角色">
        <el-select v-model="form.targetRole" clearable placeholder="不选表示全体用户" style="width: 100%">
          <el-option v-for="r in roleOptions" :key="r.code" :label="r.name" :value="r.code" />
        </el-select>
      </el-form-item>
      <el-form-item label="正文">
        <el-input v-model="form.content" type="textarea" :rows="7" placeholder="支持换行，前端按段落渲染" />
      </el-form-item>
      <el-form-item label="立即发布">
        <el-switch v-model="publishNow" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getNotices, saveNotice, changeNoticeStatus } from '@/api'
import { formatDate, formatTime, ROLE_LABEL } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const status = ref(null)
const visible = ref(false)
const publishNow = ref(true)
const form = reactive({ id: null, title: '', content: '', targetRole: '', publishStatus: 0 })

const roleOptions = Object.keys(ROLE_LABEL).map((code) => ({ code, name: ROLE_LABEL[code] }))

function roleLabel(code) {
  return ROLE_LABEL[code] || code
}

function statusText(s) {
  return s === 1 ? '已发布' : s === 2 ? '已下线' : '草稿'
}

function statusType(s) {
  return s === 1 ? 'success' : s === 2 ? 'danger' : 'info'
}

async function load() {
  loading.value = true
  try {
    const res = await getNotices({ page: page.value, size: size.value, status: status.value })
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

function openAdd() {
  Object.assign(form, { id: null, title: '', content: '', targetRole: '', publishStatus: 0 })
  publishNow.value = true
  visible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id, title: row.title, content: row.content,
    targetRole: row.targetRole || '', publishStatus: row.publishStatus
  })
  publishNow.value = row.publishStatus === 1
  visible.value = true
}

async function submit() {
  if (!form.title || !form.content) {
    ElMessage.warning('标题与正文不能为空')
    return
  }
  await saveNotice({ ...form, publishStatus: publishNow.value ? 1 : 0 })
  ElMessage.success('已保存')
  visible.value = false
  load()
}

async function change(row, st) {
  await changeNoticeStatus(row.id, st)
  ElMessage.success(st === 1 ? '已发布' : '已下线')
  load()
}

onMounted(load)
</script>
