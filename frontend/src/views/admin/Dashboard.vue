<template>
  <div class="dash">
    <div class="kpis">
      <div class="kpi">
        <div class="t">累计工单</div>
        <div class="v">{{ d.orderTotal || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><Tickets /></el-icon></div>
      </div>
      <div class="kpi warn">
        <div class="t">待派 / 进行中</div>
        <div class="v">{{ d.pendingTotal || 0 }}<span>/ {{ d.runningTotal || 0 }} 单</span></div>
        <div class="ic"><el-icon><Warning /></el-icon></div>
      </div>
      <div class="kpi ok">
        <div class="t">已完成</div>
        <div class="v">{{ d.finishedTotal || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><CircleCheck /></el-icon></div>
      </div>
      <div class="kpi accent">
        <div class="t">累计营收</div>
        <div class="v">{{ moneyShort(d.revenue) }}<span>元</span></div>
        <div class="ic"><el-icon><Money /></el-icon></div>
      </div>
    </div>

    <div class="charts">
      <div class="card">
        <div class="card-head"><h3>工单状态分布</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="statusOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>设备类型报修量</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="applianceOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>近 6 个月报修趋势</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="trendOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>师傅完工量 TOP5</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="techOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>工单完结率</h3><span class="tiny muted">%</span></div>
        <div class="card-body"><EChart :option="finishOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head">
          <h3>服务与资源</h3><span class="tiny muted">回访均分 {{ (d.revisitAvg || 0).toFixed ? (d.revisitAvg || 0).toFixed(2) : d.revisitAvg }} · 返修率 {{ d.reworkRate || 0 }}%</span>
        </div>
        <div class="card-body"><EChart :option="resOpt" /></div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Tickets, Warning, CircleCheck, Money } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { getOverview } from '@/api'
import { moneyShort, ORDER_STATUS } from '@/utils/format'

const d = ref({})

const axis = {
  axisLine: { lineStyle: { color: '#e2e8ef' } },
  axisLabel: { color: '#7b8797', fontSize: 11 }
}

/** 状态分布：把 tinyint 翻成中文，颜色与状态字典一致 */
const statusOpt = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
  series: [
    {
      type: 'pie',
      radius: ['40%', '64%'],
      center: ['50%', '42%'],
      label: { show: false },
      data: (d.value.statusDist || []).map((x) => ({
        name: (ORDER_STATUS[x.name] || {}).text || '状态 ' + x.name,
        value: x.value,
        itemStyle: { color: (ORDER_STATUS[x.name] || {}).color }
      }))
    }
  ]
}))

const applianceOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 8, right: 18, top: 12, bottom: 4, containLabel: true },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  yAxis: { type: 'category', data: (d.value.applianceDist || []).map((x) => x.name), ...axis },
  series: [
    {
      type: 'bar',
      barWidth: 11,
      itemStyle: { borderRadius: [0, 4, 4, 0], color: '#27507c' },
      label: { show: true, position: 'right', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.applianceDist || []).map((x) => x.value)
    }
  ]
}))

const trendOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 8, right: 16, top: 16, bottom: 4, containLabel: true },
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

const techOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 8, right: 16, top: 22, bottom: 4, containLabel: true },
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

const finishOpt = computed(() => {
  const done = Number(d.value.finishedTotal || 0)
  const total = Number(d.value.orderTotal || 0)
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
    series: [
      {
        type: 'pie',
        radius: ['54%', '72%'],
        center: ['50%', '44%'],
        label: {
          show: true,
          position: 'center',
          formatter: total ? Math.round((done / total) * 100) + '%' : '0%',
          fontSize: 20,
          fontWeight: 600,
          color: '#1f2733'
        },
        labelLine: { show: false },
        data: [
          { name: '已完成', value: done, itemStyle: { color: '#2f8f6b' } },
          { name: '未完成', value: Math.max(total - done, 0), itemStyle: { color: '#dfe7ef' } }
        ]
      }
    ]
  }
})

const resOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 8, right: 16, top: 22, bottom: 4, containLabel: true },
  xAxis: { type: 'category', data: ['在岗师傅', '备件种类', '低库存', '待回访'], ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 20,
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: [
        { value: d.value.technicianTotal || 0, itemStyle: { color: '#27507c', borderRadius: [4, 4, 0, 0] } },
        { value: d.value.partTotal || 0, itemStyle: { color: '#5b6b7f', borderRadius: [4, 4, 0, 0] } },
        { value: d.value.lowStockTotal || 0, itemStyle: { color: '#c05a4a', borderRadius: [4, 4, 0, 0] } },
        {
          value: (d.value.recentOrders || []).filter((o) => o.status === 5 && o.revisitStatus === 0).length,
          itemStyle: { color: '#d99a2b', borderRadius: [4, 4, 0, 0] }
        }
      ]
    }
  ]
}))

onMounted(async () => {
  d.value = (await getOverview()) || {}
})
</script>
