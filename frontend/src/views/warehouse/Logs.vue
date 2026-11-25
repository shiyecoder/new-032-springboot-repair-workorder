<template>
  <div class="card">
    <div class="card-head">
      <h3>出入库流水</h3>
      <div class="row">
        <el-select v-model="type" class="filter-select" clearable placeholder="全部类型" @change="search">
          <el-option label="入库" :value="1" />
          <el-option label="领用出库" :value="2" />
          <el-option label="盘点调整" :value="3" />
        </el-select>
        <span class="tiny muted">每条流水都满足「变动后 = 变动前 + 数量」，可与库存直接对账</span>
      </div>
    </div>

    <el-table :data="rows" v-loading="loading" empty-text="暂无流水">
      <el-table-column label="时间" width="160">
        <template #default="{ row }">{{ formatTime(row.createTime, 'YYYY-MM-DD HH:mm') }}</template>
      </el-table-column>
      <el-table-column prop="partName" label="备件" min-width="200">
        <template #default="{ row }">
          <div style="font-size: 13.5px">{{ row.partName }}</div>
          <div class="tiny muted mono">{{ row.model }}</div>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag size="small" :type="(STOCK_TYPE[row.type] || {}).type" effect="plain">
            {{ (STOCK_TYPE[row.type] || {}).text }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="变动" width="90" align="center">
        <template #default="{ row }">
          <span class="mono" :style="{ color: row.quantity > 0 ? '#2f8f6b' : '#c05a4a' }">
            {{ row.quantity > 0 ? '+' : '' }}{{ row.quantity }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="变动前" width="90" align="center">
        <template #default="{ row }"><span class="mono">{{ row.beforeStock }}</span></template>
      </el-table-column>
      <el-table-column label="变动后" width="90" align="center">
        <template #default="{ row }"><span class="mono">{{ row.afterStock }}</span></template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="240" show-overflow-tooltip />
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
import { getStockLogs } from '@/api'
import { formatTime, STOCK_TYPE } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const type = ref(null)

async function load() {
  loading.value = true
  try {
    const res = await getStockLogs({ page: page.value, size: size.value, type: type.value })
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
