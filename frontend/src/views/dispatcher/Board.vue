<template>
  <div class="dash">
    <div class="kpis">
      <div class="kpi">
        <div class="t">待派单</div>
        <div class="v">{{ d.poolTotal || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><Bell /></el-icon></div>
      </div>
      <div class="kpi danger">
        <div class="t">紧急工单</div>
        <div class="v">{{ d.urgentTotal || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><AlarmClock /></el-icon></div>
      </div>
      <div class="kpi warn">
        <div class="t">进行中</div>
        <div class="v">{{ d.runningTotal || 0 }}<span>单</span></div>
        <div class="ic"><el-icon><Van /></el-icon></div>
      </div>
      <div class="kpi ok">
        <div class="t">今日完工 / 待回访</div>
        <div class="v">{{ d.finishToday || 0 }}<span>/ {{ d.waitRevisit || 0 }} 单</span></div>
        <div class="ic"><el-icon><Phone /></el-icon></div>
      </div>
    </div>

    <div class="charts">
      <div class="card">
        <div class="card-head"><h3>近 7 天报修量</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="weekOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>设备类型分布</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="applianceOpt" /></div>
      </div>
      <div class="card">
        <div class="card-head"><h3>优先级结构</h3><span class="tiny muted">单</span></div>
        <div class="card-body"><EChart :option="priorityOpt" /></div>
      </div>
    </div>

    <div class="bottom">
      <div class="card">
        <div class="card-head">
          <h3>待派工单</h3>
          <router-link to="/dispatcher/orders" class="tiny">全部工单 →</router-link>
        </div>
        <el-table :data="d.poolOrders || []" size="small" :show-header="false" height="100%">
          <el-table-column min-width="150">
            <template #default="{ row }">
              <div class="row" style="gap: 6px">
                <el-tag size="small" :type="priorityType(row.priority)" effect="dark">
                  {{ priorityText(row.priority) }}
                </el-tag>
                <span class="mono tiny">{{ row.orderNo }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column min-width="170">
            <template #default="{ row }">
              <div style="font-size: 13px">{{ row.applianceType }} · {{ row.faultDesc.slice(0, 14) }}…</div>
              <div class="tiny muted">{{ row.address }}</div>
            </template>
          </el-table-column>
          <el-table-column width="96">
            <template #default="{ row }">
              <span class="tiny muted">{{ formatMinute(row.createTime) }}</span>
            </template>
          </el-table-column>
          <el-table-column width="72" align="right">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="goAssign(row)">派单</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="card">
        <div class="card-head"><h3>师傅负载</h3><span class="tiny muted">在手 / 评分</span></div>
        <div class="loads">
          <div v-for="t in (d.technicians || []).slice(0, 6)" :key="t.id" class="load">
            <span class="nm">{{ t.name }}</span>
            <span class="tiny muted">{{ t.skills }}</span>
            <el-progress
              :percentage="Math.min((t.inHand || 0) * 20, 100)"
              :show-text="false"
              :stroke-width="6"
              :color="t.onDuty === 1 ? '#27507c' : '#c0c8d2'"
              style="width: 70px"
            />
            <span class="mono tiny">{{ t.inHand || 0 }}</span>
            <el-tag size="small" :type="t.onDuty === 1 ? 'success' : 'info'" effect="plain">
              {{ t.onDuty === 1 ? '在岗' : '休假' }}
            </el-tag>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, AlarmClock, Van, Phone } from '@element-plus/icons-vue'
import EChart from '@/components/EChart.vue'
import { getDispatcherBoard } from '@/api'
import { formatMinute, PRIORITY } from '@/utils/format'

const router = useRouter()
const d = ref({})

const axis = {
  axisLine: { lineStyle: { color: '#e2e8ef' } },
  axisLabel: { color: '#7b8797', fontSize: 11 }
}

const weekOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  grid: { left: 6, right: 14, top: 14, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.weekTrend || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 14,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#27507c' },
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.weekTrend || []).map((x) => x.value)
    }
  ]
}))

const applianceOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 14, top: 14, bottom: 2, containLabel: true },
  xAxis: { type: 'category', data: (d.value.applianceDist || []).map((x) => x.name), ...axis },
  yAxis: { type: 'value', splitLine: { lineStyle: { color: '#f0f4f8' } }, axisLabel: axis.axisLabel },
  series: [
    {
      type: 'bar',
      barWidth: 14,
      itemStyle: { borderRadius: [4, 4, 0, 0], color: '#27507c' },
      label: { show: true, position: 'top', fontSize: 10, color: '#5b6b7f' },
      data: (d.value.applianceDist || []).map((x) => x.value)
    }
  ]
}))

const priorityOpt = computed(() => {
  const names = { 1: '普通', 2: '加急', 3: '紧急' }
  const colors = { 1: '#7e98b3', 2: '#d99a2b', 3: '#c05a4a' }
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0, itemWidth: 8, itemHeight: 8, textStyle: { fontSize: 10 } },
    series: [
      {
        type: 'pie',
        radius: ['44%', '66%'],
        center: ['50%', '43%'],
        label: { show: false },
        data: (d.value.priorityDist || []).map((x) => ({
          name: names[x.name] || x.name,
          value: x.value,
          itemStyle: { color: colors[x.name] }
        }))
      }
    ]
  }
})

function priorityText(p) {
  return (PRIORITY[p] || {}).text || '普通'
}

function priorityType(p) {
  return p === 3 ? 'danger' : p === 2 ? 'warning' : 'info'
}

function goAssign(row) {
  ElMessage.info(`请在「工单派单」中处理 ${row.orderNo}`)
  router.push('/dispatcher/orders')
}

onMounted(async () => {
  d.value = (await getDispatcherBoard()) || {}
})
</script>

<style scoped>
.dash { display: grid; grid-template-rows: auto 1.15fr 1.1fr; }
.bottom { display: grid; grid-template-columns: 2fr 1fr; gap: 14px; min-height: 0; }
.bottom .card { display: flex; flex-direction: column; min-height: 0; }
.bottom .card :deep(.el-table) { flex: 1; min-height: 0; }
.loads { flex: 1; min-height: 0; overflow: auto; padding: 4px 14px; }
.load { display: flex; align-items: center; gap: 8px; padding: 7px 0; border-bottom: 1px dashed #edf1f6; }
.load .nm { width: 52px; font-size: 13px; font-weight: 600; }
</style>
