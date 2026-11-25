<template>
  <div>
    <div class="grid g4" style="margin-bottom: 16px">
      <div class="kpi">
        <div class="t">工单总量</div>
        <div class="v">{{ d.orderTotal || 0 }}<span>单</span></div>
      </div>
      <div class="kpi ok">
        <div class="t">完结率</div>
        <div class="v">{{ finishRate }}<span>%</span></div>
      </div>
      <div class="kpi warn">
        <div class="t">回访均分</div>
        <div class="v">{{ revisitAvg }}<span>分</span></div>
      </div>
      <div class="kpi danger">
        <div class="t">返修率</div>
        <div class="v">{{ d.reworkRate || 0 }}<span>%</span></div>
      </div>
    </div>

    <div class="grid g2">
      <div class="card">
        <div class="card-head"><h3>设备类型报修量</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="applianceOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>近 6 个月趋势</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="trendOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>工单状态结构</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="statusOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>师傅完工量 TOP5</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="techOpt" /></div>
      </div>
    </div>

    <div class="card">
      <div class="card-head"><h3>最近工单</h3><span class="tiny muted">用于核对派单时效</span></div>
      <el-table :data="d.recentOrders || []" size="small">
        <el-table-column label="工单号" min-width="170">
          <template #default="{ row }"><span class="mono tiny">{{ row.orderNo }}</span></template>
        </el-table-column>
        <el-table-column prop="applianceType" label="设备" width="90" />
        <el-table-column prop="technicianName" label="师傅" width="96" />
        <el-table-column label="状态" width="96">
          <template #default="{ row }">
            <el-tag size="small" :type="(ORDER_STATUS[row.status] || {}).type">
              {{ (ORDER_STATUS[row.status] || {}).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="报价" width="100" align="right">
          <template #default="{ row }">
            <span class="mono">{{ row.quoteTotal ? '¥' + money(row.quoteTotal) : '—' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="报修时间" width="150">
          <template #default="{ row }">{{ formatTime(row.createTime, 'MM-DD HH:mm') }}</template>
        </el-table-column>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EChart from '@/components/EChart.vue'
import { getOverview } from '@/api'
import { formatTime, money, ORDER_STATUS } from '@/utils/format'

const d = ref({})

const finishRate = computed(() => {
  const total = Number(d.value.orderTotal || 0)
  if (!total) return 0
  return Math.round((Number(d.value.finishedTotal || 0) / total) * 100)
})

const revisitAvg = computed(() => {
  const v = Number(d.value.revisitAvg || 0)
  return v ? v.toFixed(2) : '0.00'
})

const axis = {
  axisLine: { lineStyle: { color: '#e2e8ef' } },
  axisLabel: { color: '#7b8797', fontSize: 11 }
}

const applianceOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 10, right: 26, top: 10, bottom: 4, containLabel: true },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  yAxis: { type: 'category', data: (d.value.applianceDist || []).map((x) => x.name), ...axis },
  series: [
    {
      type: 'bar',
      barWidth: 12,
      itemStyle: { borderRadius: [0, 4, 4, 0], color: '#27507c' },
      label: { show: true, position: 'right', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.applianceDist || []).map((x) => x.value)
    }
  ]
}))

const trendOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 10, right: 16, top: 16, bottom: 4, containLabel: true },
  xAxis: { type: 'category', data: (d.value.monthTrend || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'line',
      smooth: true,
      symbolSize: 5,
      lineStyle: { width: 2.5, color: '#e07b39' },
      itemStyle: { color: '#e07b39' },
      areaStyle: { color: 'rgba(224,123,57,0.12)' },
      data: (d.value.monthTrend || []).map((x) => x.value)
    }
  ]
}))

const statusOpt = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 11 } },
  series: [
    {
      type: 'pie',
      roseType: 'radius',
      radius: ['26%', '66%'],
      center: ['50%', '44%'],
      label: { fontSize: 10 },
      data: (d.value.statusDist || []).map((x) => ({
        name: (ORDER_STATUS[x.name] || {}).text || x.name,
        value: x.value,
        itemStyle: { color: (ORDER_STATUS[x.name] || {}).color }
      }))
    }
  ]
}))

const techOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 10, right: 16, top: 22, bottom: 4, containLabel: true },
  xAxis: { type: 'category', data: (d.value.topTechnicians || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 18,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#27507c' },
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.topTechnicians || []).map((x) => x.value)
    }
  ]
}))

onMounted(async () => {
  d.value = (await getOverview()) || {}
})
</script>
