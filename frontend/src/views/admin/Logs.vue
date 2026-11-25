<template>
  <div class="card">
    <div class="card-head">
      <h3>操作日志</h3>
      <div class="row">
        <el-select v-model="module" class="filter-select" clearable placeholder="全部模块" @change="search">
          <el-option v-for="m in modules" :key="m" :label="m" :value="m" />
        </el-select>
        <el-input v-model="keyword" class="filter-input" placeholder="操作 / 路径" clearable @keyup.enter="search" />
        <el-button type="primary" size="small" @click="search">查询</el-button>
      </div>
    </div>
    <el-table :data="rows" v-loading="loading" empty-text="暂无日志">
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ formatTime(row.createTime, 'MM-DD HH:mm:ss') }}</template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" width="110" />
      <el-table-column prop="module" label="模块" width="100">
        <template #default="{ row }"><el-tag size="small" effect="plain">{{ row.module }}</el-tag></template>
      </el-table-column>
      <el-table-column prop="action" label="操作" min-width="160" />
      <el-table-column label="请求" min-width="260">
        <template #default="{ row }">
          <span class="mono tiny">{{ row.requestMethod }} {{ row.requestUri }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="ip" label="IP" width="120" />
      <el-table-column label="耗时" width="90">
        <template #default="{ row }">
          <span :class="row.costMs > 200 ? 'low' : ''">{{ row.costMs }} ms</span>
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
import { getLogs } from '@/api'
import { formatTime } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const module = ref(null)
const keyword = ref('')
const modules = ['报修', '派单', '现场作业', '报价', '备件', '回访', '返修', '用户', '角色', '菜单', '公告', '师傅']

async function load() {
  loading.value = true
  try {
    const res = await getLogs({ page: page.value, size: size.value, module: module.value, keyword: keyword.value })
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

onMounted(load)
</script>
