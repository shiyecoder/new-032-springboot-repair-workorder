<template>
  <div class="dash">
    <div class="kpis">
      <div class="kpi">
        <div class="t">备件种类</div>
        <div class="v">{{ d.skuTotal || 0 }}<span>种</span></div>
        <div class="ic"><el-icon><Box /></el-icon></div>
      </div>
      <div class="kpi warn">
        <div class="t">库存总量</div>
        <div class="v">{{ d.totalStock || 0 }}<span>件</span></div>
        <div class="ic"><el-icon><Goods /></el-icon></div>
      </div>
      <div class="kpi danger">
        <div class="t">低库存</div>
        <div class="v">{{ d.lowStockTotal || 0 }}<span>种</span></div>
        <div class="ic"><el-icon><Warning /></el-icon></div>
      </div>
      <div class="kpi ok">
        <div class="t">库存金额</div>
        <div class="v">{{ moneyShort(d.stockValue) }}<span>元</span></div>
        <div class="ic"><el-icon><Money /></el-icon></div>
      </div>
    </div>

    <div class="charts">
      <div class="card">
        <div class="card-head"><h3>各设备备件库存</h3><span class="tiny muted">件</span></div>
        <div class="card-body"><EChart :option="stockOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head">
          <h3>本月出入库</h3>
          <span class="tiny muted">入 {{ d.monthIn || 0 }} / 出 {{ d.monthOut || 0 }}</span>
        </div>
        <div class="card-body"><EChart :option="inoutOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>近 30 天领用 TOP6</h3><span class="tiny muted">件</span></div>
        <div class="card-body"><EChart :option="usedOpt" /></div>
      </div>
    </div>

    <div class="card">
      <div class="card-head">
        <h3>低库存预警</h3>
        <router-link to="/warehouse/parts" class="tiny">去补货 →</router-link>
      </div>
      <el-table :data="d.lowStockList || []" size="small" height="100%">
        <el-table-column prop="name" label="备件" min-width="220" />
        <el-table-column prop="model" label="型号" width="150" />
        <el-table-column label="库存 / 安全" width="140" align="center">
          <template #default="{ row }">
            <span class="low mono">{{ row.stock }}</span>
            <span class="muted mono"> / {{ row.safetyStock }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="unit" label="单位" width="90" align="center" />
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Box, Goods, Warning, Money } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { getWarehouseBoard } from '@/api'
import { moneyShort } from '@/utils/format'

const d = ref({})

const axis = {
  axisLine: { lineStyle: { color: '#e2e8ef' } },
  axisLabel: { color: '#7b8797', fontSize: 11 }
}

const stockOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 14, top: 14, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.applianceStock || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 16,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#27507c' },
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.applianceStock || []).map((x) => x.value)
    }
  ]
}))

const inoutOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
  grid: { left: 8, right: 14, top: 14, bottom: 22, containLabel: true },
  xAxis: { type: 'category', data: ['入库', '领用出库'], ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 26,
      label: { show: true, position: 'top', fontSize: 11, color: '#5b6b7f' },
      data: [
        { value: d.value.monthIn || 0, itemStyle: { color: '#2f8f6b', borderRadius: [4, 4, 0, 0] } },
        { value: d.value.monthOut || 0, itemStyle: { color: '#e07b39', borderRadius: [4, 4, 0, 0] } }
      ]
    }
  ]
}))

const usedOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 18, top: 12, bottom: 2, containLabel: true },
  xAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  yAxis: {
    type: 'category',
    data: (d.value.topUsed || []).map((x) => (x.name.length > 9 ? x.name.slice(0, 9) + '…' : x.name)),
    ...axis
  },
  series: [
    {
      type: 'bar',
      barWidth: 11,
      itemStyle: { borderRadius: [0, 4, 4, 0], color: '#27507c' },
      label: { show: true, position: 'right', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.topUsed || []).map((x) => x.qty)
    }
  ]
}))

onMounted(async () => {
  d.value = (await getWarehouseBoard()) || {}
})
</script>

<style scoped>
.dash { display: grid; grid-template-rows: auto 1fr 1fr; }
.dash .card:last-child { display: flex; flex-direction: column; min-height: 0; }
.dash .card:last-child :deep(.el-table) { flex: 1; min-height: 0; }
</style>
