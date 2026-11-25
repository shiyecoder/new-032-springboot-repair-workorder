<template>
  <div class="dash">
    <div class="kpis">
      <div class="kpi">
        <div class="t">今日在手</div>
        <div class="v">{{ d.todayTasks || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><Van /></el-icon></div>
      </div>
      <div class="kpi accent">
        <div class="t">紧急工单</div>
        <div class="v">{{ d.urgentCount || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><AlarmClock /></el-icon></div>
      </div>
      <div class="kpi ok">
        <div class="t">本月完工</div>
        <div class="v">{{ d.monthFinish || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><CircleCheck /></el-icon></div>
      </div>
      <div class="kpi warn">
        <div class="t">累计评分</div>
        <div class="v">{{ (d.tech && d.tech.rating) || '5.00' }}<span>分</span></div>
        <div class="ic"><el-icon><Star /></el-icon></div>
      </div>
    </div>

    <div class="charts">
      <div class="card">
        <div class="card-head"><h3>我的工单状态</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="statusOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>近 3 个月完工</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="monthOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>常用备件 TOP5</h3><span class="tiny muted">件</span></div>
        <div class="card-body"><EChart :option="partOpt" /></div>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <h3>今日待办</h3>
        <router-link to="/technician/tasks" class="tiny">全部工单 →</router-link>
      </div>
      <el-table :data="d.myOrders || []" size="small" height="100%">
        <el-table-column label="工单号" min-width="170">
          <template #default="{ row }"><span class="mono tiny">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column label="设备 / 故障" min-width="230">
          <template #default="{ row }">
            <div class="tiny">{{ row.applianceType }} · {{ row.faultDesc.slice(0, 16) }}…</div>
            <div class="tiny muted">{{ row.address }}</div>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="82">
          <template #default="{ row }">
            <el-tag size="small" :type="pType(row.priority)" effect="plain">{{ pText(row.priority) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-tag size="small" :type="(ORDER_STATUS[row.status] || {}).type">
              {{ (ORDER_STATUS[row.status] || {}).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="报修时间" width="120">
          <template #default="{ row }"><span class="tiny">{{ formatMinute(row.createTime) }}</span></template>
        </el-table-column>
        <el-table-column width="80" align="right">
          <template #default>
            <router-link to="/technician/tasks" class="tiny">处理</router-link>
          </template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Van, AlarmClock, CircleCheck, Star } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { getTechnicianBoard } from '@/api'
import { formatMinute, ORDER_STATUS, PRIORITY } from '@/utils/format'

const d = ref({})

const axis = {
  axisLine: { lineStyle: { color: '#e2e8ef' } },
  axisLabel: { color: '#7b8797', fontSize: 11 }
}

const pText = (p) => (PRIORITY[p] || {}).text || '普通'
const pType = (p) => (PRIORITY[p] || {}).type || 'info'

const statusOpt = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
  series: [
    {
      type: 'pie',
      radius: ['42%', '66%'],
      center: ['50%', '43%'],
      label: { show: false },
      data: (d.value.statusDist || []).map((x) => ({
        name: (ORDER_STATUS[x.name] || {}).text || x.name,
        value: x.value,
        itemStyle: { color: (ORDER_STATUS[x.name] || {}).color }
      }))
    }
  ]
}))

const monthOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 6, right: 12, top: 16, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.monthTrend || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 22,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#27507c' },
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.monthTrend || []).map((x) => x.value)
    }
  ]
}))

const partOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 16, top: 12, bottom: 2, containLabel: true },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  yAxis: {
    type: 'category',
    data: (d.value.topParts || []).map((x) => x.name.length > 8 ? x.name.slice(0, 8) + '…' : x.name),
    ...axis
  },
  series: [
    {
      type: 'bar',
      barWidth: 11,
      itemStyle: { borderRadius: [0, 4, 4, 0], color: '#27507c' },
      label: { show: true, position: 'right', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.topParts || []).map((x) => x.qty)
    }
  ]
}))

onMounted(async () => {
  d.value = (await getTechnicianBoard()) || {}
})
</script>

<style scoped>
.dash { display: grid; grid-template-rows: auto 1fr 1.05fr; }
.dash .card:last-child { display: flex; flex-direction: column; min-height: 0; }
.dash .card:last-child :deep(.el-table) { flex: 1; min-height: 0; }
</style>
