<template>
  <div class="card">
    <div class="card-head">
      <h3>备件领用记录</h3>
      <span class="tiny muted">领用即扣库存，完工时按实际用量计入备件费</span>
    </div>
    <el-table :data="rows" v-loading="loading" empty-text="暂无领用记录">
      <el-table-column label="时间" width="150">
        <template #default="{ row }">{{ formatTime(row.useTime, 'MM-DD HH:mm') }}</template>
      </el-table-column>
      <el-table-column label="工单号" min-width="172">
        <template #default="{ row }"><span class="mono tiny">{{ row.orderNo }}</span></template>
      </el-table-column>
      <el-table-column prop="applianceType" label="设备" width="90" />
      <el-table-column prop="partName" label="备件" min-width="190" />
      <el-table-column prop="model" label="型号" width="130" />
      <el-table-column label="数量" width="90" align="center">
        <template #default="{ row }"><span class="mono">{{ row.quantity }} {{ row.unit }}</span></template>
      </el-table-column>
      <el-table-column label="金额" width="110" align="right">
        <template #default="{ row }"><span class="mono">¥{{ money(row.amount) }}</span></template>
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

  <div class="card">
    <div class="card-head"><h3>常用备件库存</h3><span class="tiny muted">领用前先看库存，避免空跑</span></div>
    <el-table :data="parts" size="small">
      <el-table-column prop="name" label="备件" min-width="190" />
      <el-table-column prop="model" label="型号" width="140" />
      <el-table-column label="库存" width="100" align="center">
        <template #default="{ row }">
          <span class="mono" :class="row.lowStock ? 'low' : ''">{{ row.stock }}</span>
        </template>
      </el-table-column>
      <el-table-column label="安全库存" width="100" align="center">
        <template #default="{ row }">{{ row.safetyStock }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="row.lowStock ? 'danger' : 'success'" effect="plain">
            {{ row.lowStock ? '库存偏低' : '充足' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="location" label="库位" width="110" />
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getPartUsages, getParts, getMyTech } from '@/api'
import { formatTime, money } from '@/utils/format'

const rows = ref([])
const parts = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)

async function load() {
  loading.value = true
  try {
    const me = (await getMyTech()) || {}
    const res = await getPartUsages({ page: page.value, size: size.value, technicianId: me.id })
    rows.value = res.records || []
    total.value = res.total || 0
    const ps = await getParts({ page: 1, size: 50 })
    parts.value = ps.records || []
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>
