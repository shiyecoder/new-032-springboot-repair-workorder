<template>
  <div class="wrap">
    <div class="between" style="margin-bottom: 14px">
      <div>
        <h2 style="margin: 0; font-size: 20px">服务公告</h2>
        <div class="tiny muted" style="margin-top: 4px">价格调整、值班安排与返修规则，都会在这里同步</div>
      </div>
      <el-button size="small" @click="load">刷新</el-button>
    </div>

    <div v-loading="loading">
      <div v-if="!rows.length" class="card" style="padding: 40px; text-align: center">
        <div class="muted">暂无公告</div>
      </div>

      <div v-for="n in rows" :key="n.id" class="card" style="margin-bottom: 14px">
        <div class="card-head">
          <div class="row" style="gap: 10px">
            <el-icon style="color: #e07b39"><Bell /></el-icon>
            <h3>{{ n.title }}</h3>
          </div>
          <span class="tiny muted">{{ formatTime(n.publishAt, 'YYYY-MM-DD') }}</span>
        </div>
        <div class="card-body">
          <p v-for="(p, i) in paragraphs(n.content)" :key="i" class="para">{{ p }}</p>
        </div>
      </div>
    </div>

    <div class="pager-wrap" style="background: transparent">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="load"
      />
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import { getNoticeList } from '@/api'
import { formatTime } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(5)
const total = ref(0)

/** 公告正文按换行拆段，避免整段挤成一块 */
function paragraphs(text) {
  return String(text || '').split(/\n+/).filter((s) => s.trim())
}

async function load() {
  loading.value = true
  try {
    const res = await getNoticeList({ page: page.value, size: size.value })
    rows.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.para { margin: 0 0 10px; line-height: 26px; font-size: 13.5px; color: #41505f; }
.para:last-child { margin-bottom: 0; }
</style>
