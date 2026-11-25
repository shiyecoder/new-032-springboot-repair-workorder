<template>
  <div class="card">
    <div class="card-head">
      <h3>服务回访</h3>
      <div class="row">
        <el-radio-group v-model="tab" size="small" @change="page = 1">
          <el-radio-button label="wait">待回访（{{ waitCount }}）</el-radio-button>
          <el-radio-button label="done">已回访（{{ doneCount }}）</el-radio-button>
        </el-radio-group>
        <el-input v-model="keyword" class="filter-input" placeholder="工单号 / 客户" clearable />
      </div>
    </div>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="完工后 48 小时内回访，评分会按 0.8/0.2 权重滚动更新师傅评分（需求 3.3）"
      style="margin: 12px 18px 0"
    />

    <el-table :data="paged" v-loading="loading" empty-text="暂无工单">
      <el-table-column label="工单号" min-width="176">
        <template #default="{ row }"><span class="mono tiny">{{ row.orderNo }}</span></template>
      </el-table-column>
      <el-table-column label="设备 / 故障" min-width="230">
        <template #default="{ row }">
          <div style="font-size: 13px">{{ row.applianceType }} · {{ row.faultDesc.slice(0, 18) }}…</div>
          <div class="tiny muted">{{ row.address }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="technicianName" label="师傅" width="96" />
      <el-table-column label="实收" width="100" align="right">
        <template #default="{ row }"><span class="mono">¥{{ money(row.payAmount) }}</span></template>
      </el-table-column>
      <el-table-column label="完工时间" width="140">
        <template #default="{ row }">{{ formatTime(row.finishTime, 'MM-DD HH:mm') }}</template>
      </el-table-column>
      <el-table-column label="回访" width="150">
        <template #default="{ row }">
          <template v-if="row.revisitStatus === 1">
            <el-rate :model-value="row.revisitScore || 5" disabled size="small" />
          </template>
          <span v-else class="tiny muted">待回访</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.revisitStatus !== 1" link type="primary" size="small" @click="open(row)">
            登记回访
          </el-button>
          <span v-else class="tiny muted">{{ formatTime(row.revisitTime, 'MM-DD HH:mm') }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager-wrap">
      <el-pagination
        v-model:current-page="page"
        :page-size="size"
        :total="filtered.length"
        layout="total, prev, pager, next"
      />
    </div>
  </div>

  <el-dialog v-model="visible" title="登记回访" width="460px">
    <div class="tiny muted" style="margin-bottom: 12px">
      {{ current.orderNo }} · {{ current.applianceType }} · 师傅 {{ current.technicianName }}
    </div>
    <el-form label-width="70px">
      <el-form-item label="满意度">
        <el-rate v-model="form.score" show-text :texts="['很不满意', '不满意', '一般', '满意', '非常满意']" />
      </el-form-item>
      <el-form-item label="回访记录">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="3"
          placeholder="例：客户确认故障已排除，收费与报价一致；或记录返修意向"
        />
      </el-form-item>
      <el-form-item label="快捷语">
        <div class="row wrap" style="gap: 6px">
          <el-tag
            v-for="q in quick"
            :key="q"
            size="small"
            effect="plain"
            style="cursor: pointer"
            @click="form.remark = q"
          >{{ q }}</el-tag>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">提交回访</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getOrders, revisitOrder } from '@/api'
import { formatTime, money } from '@/utils/format'

const all = ref([])
const loading = ref(false)
const tab = ref('wait')
const keyword = ref('')
const page = ref(1)
const size = 8
const visible = ref(false)
const current = ref({})
const form = reactive({ score: 5, remark: '' })

const quick = [
  '客户确认故障已排除，收费与报价一致',
  '客户反馈噪音仍偏大，已约二次上门检查',
  '客户对上门时效满意，愿意再次下单'
]

/**
 * 后端列表接口未提供 revisitStatus 过滤，这里取全部已完成工单后前端分组。
 * 演示数据只有十几条已完成工单，不影响性能；真实项目应在 SQL 层加条件。
 */
const filtered = computed(() => {
  const kw = keyword.value.trim()
  return all.value
    .filter((o) => (tab.value === 'wait' ? o.revisitStatus !== 1 : o.revisitStatus === 1))
    .filter((o) => !kw || o.orderNo.includes(kw) || (o.contactName || '').includes(kw))
})

const paged = computed(() => filtered.value.slice((page.value - 1) * size, page.value * size))
const waitCount = computed(() => all.value.filter((o) => o.revisitStatus !== 1).length)
const doneCount = computed(() => all.value.filter((o) => o.revisitStatus === 1).length)

async function load() {
  loading.value = true
  try {
    const res = await getOrders({ page: 1, size: 100, status: 5 })
    all.value = res.records || []
  } finally {
    loading.value = false
  }
}

function open(row) {
  current.value = row
  form.score = 5
  form.remark = ''
  visible.value = true
}

async function submit() {
  await revisitOrder(current.value.id, { ...form })
  ElMessage.success('回访已记录')
  visible.value = false
  load()
}

onMounted(load)
</script>
