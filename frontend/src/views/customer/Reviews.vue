<template>
  <div class="wrap">
    <div class="between" style="margin-bottom: 14px">
      <div>
        <h2 style="margin: 0; font-size: 20px">服务评价</h2>
        <div class="tiny muted" style="margin-top: 4px">
          完工后 48 小时内调度会电话回访，评分会同步到师傅档案；7 天内同故障可申请返修
        </div>
      </div>
      <el-tag type="success" effect="plain">平均 {{ avgScore }} 分</el-tag>
    </div>

    <div v-if="!rows.length" class="card" style="padding: 40px; text-align: center">
      <div class="muted">还没有已完工的工单</div>
    </div>

    <div v-for="o in rows" :key="o.id" class="card" style="margin-bottom: 12px">
      <div class="card-body">
        <div class="between">
          <div class="row" style="gap: 10px">
            <b style="font-size: 14.5px">{{ o.applianceType }}</b>
            <span class="mono tiny muted">{{ o.orderNo }}</span>
            <el-tag size="small" type="success" effect="plain">已完成</el-tag>
          </div>
          <span class="tiny muted">完工 {{ formatTime(o.finishTime, 'YYYY-MM-DD HH:mm') }}</span>
        </div>

        <div class="tiny muted" style="margin: 8px 0 10px">{{ o.faultDesc }}</div>

        <div class="between">
          <div class="row" style="gap: 18px">
            <div>
              <div class="tiny muted">服务师傅</div>
              <div style="font-size: 13.5px; margin-top: 2px">{{ o.technicianName }}</div>
            </div>
            <div>
              <div class="tiny muted">实付金额</div>
              <div class="mono" style="margin-top: 2px; color: #c05a4a">¥{{ money(o.payAmount) }}</div>
            </div>
            <div>
              <div class="tiny muted">回访评分</div>
              <div style="margin-top: 2px">
                <el-rate v-if="o.revisitStatus === 1" :model-value="o.revisitScore || 5" disabled size="small" />
                <span v-else class="tiny muted">待回访</span>
              </div>
            </div>
          </div>
          <div class="row">
            <el-tag v-if="o.revisitStatus === 1" size="small" effect="plain" style="max-width: 300px">
              {{ o.revisitRemark || '客户确认故障已排除' }}
            </el-tag>
            <el-button size="small" @click="openRework(o)">申请返修</el-button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrders, reworkOrder } from '@/api'
import { formatTime, money } from '@/utils/format'

const rows = ref([])

const avgScore = computed(() => {
  const scored = rows.value.filter((o) => o.revisitStatus === 1)
  if (!scored.length) return '—'
  const sum = scored.reduce((s, o) => s + Number(o.revisitScore || 0), 0)
  return (sum / scored.length).toFixed(1)
})

async function load() {
  const res = await getOrders({ page: 1, size: 100, status: 5, scope: 'mine' })
  rows.value = res.records || []
}

async function openRework(o) {
  try {
    await ElMessageBox.confirm(
      '同一设备 7 天内同一故障返修免收上门费，将新建一张返修工单。确认申请？',
      `申请返修 · ${o.orderNo}`,
      { type: 'info' }
    )
  } catch (e) {
    return
  }
  const res = await reworkOrder(o.id)
  ElMessage.success('返修工单已提交：' + res.orderNo)
  load()
}

onMounted(load)
</script>
