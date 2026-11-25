<template>
  <div class="card">
    <div class="card-head">
      <h3>备件管理</h3>
      <div class="row">
        <el-select v-model="applianceType" class="filter-select" clearable placeholder="全部设备" @change="search">
          <el-option v-for="a in APPLIANCES" :key="a" :label="a" :value="a" />
        </el-select>
        <el-input v-model="keyword" class="filter-input" placeholder="备件名 / 型号" clearable @keyup.enter="search" />
        <el-checkbox v-model="lowOnly" @change="search">只看低库存</el-checkbox>
        <el-button type="primary" size="small" @click="search">查询</el-button>
        <el-button type="success" size="small" @click="openAdd">新增备件</el-button>
      </div>
    </div>

    <el-table :data="rows" v-loading="loading" empty-text="暂无备件">
      <el-table-column label="图片" width="80">
        <template #default="{ row }">
          <img v-if="row.image" :src="row.image" class="tb-img" alt="" />
          <span v-else class="tiny muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="备件" min-width="200">
        <template #default="{ row }">
          <div style="font-size: 13.5px">{{ row.name }}</div>
          <div class="tiny muted mono">{{ row.model }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="applianceType" label="适配设备" width="100" />
      <el-table-column label="售价" width="100" align="right">
        <template #default="{ row }"><span class="mono">¥{{ money(row.price) }}</span></template>
      </el-table-column>
      <el-table-column label="库存" width="110" align="center">
        <template #default="{ row }">
          <span class="mono" :class="row.lowStock ? 'low' : ''">{{ row.stock }}</span>
          <span class="tiny muted"> {{ row.unit }}</span>
        </template>
      </el-table-column>
      <el-table-column label="安全库存" width="100" align="center">
        <template #default="{ row }">{{ row.safetyStock }}</template>
      </el-table-column>
      <el-table-column label="库存金额" width="110" align="right">
        <template #default="{ row }"><span class="mono">¥{{ money(row.stockValue) }}</span></template>
      </el-table-column>
      <el-table-column prop="location" label="库位" width="100" />
      <el-table-column label="状态" width="104">
        <template #default="{ row }">
          <el-tag size="small" :type="row.lowStock ? 'danger' : 'success'" effect="plain">
            {{ row.lowStock ? '需补货' : '充足' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openIn(row)">入库</el-button>
          <el-button link type="warning" size="small" @click="openTake(row)">盘点</el-button>
          <el-button link size="small" @click="openEdit(row)">编辑</el-button>
        </template>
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

  <!-- 入库 -->
  <el-dialog v-model="inVisible" title="备件入库" width="440px">
    <div class="tiny muted" style="margin-bottom: 12px">{{ current.name }} · 当前库存 {{ current.stock }} {{ current.unit }}</div>
    <el-form label-width="80px">
      <el-form-item label="入库数量">
        <el-input-number v-model="inForm.quantity" :min="1" :max="999" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="inForm.remark" placeholder="供应商 / 批次，便于对账" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="inVisible = false">取消</el-button>
      <el-button type="primary" @click="submitIn">确认入库</el-button>
    </template>
  </el-dialog>

  <!-- 盘点 -->
  <el-dialog v-model="takeVisible" title="库存盘点" width="440px">
    <div class="tiny muted" style="margin-bottom: 12px">
      {{ current.name }} · 账面库存 {{ current.stock }} {{ current.unit }}，填写实盘数量后系统记录差异
    </div>
    <el-form label-width="80px">
      <el-form-item label="实盘数量">
        <el-input-number v-model="takeForm.stock" :min="0" :max="9999" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="takeForm.remark" placeholder="差异原因，如破损报废" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="takeVisible = false">取消</el-button>
      <el-button type="primary" @click="submitTake">提交盘点</el-button>
    </template>
  </el-dialog>

  <!-- 新增 / 编辑 -->
  <el-dialog v-model="editVisible" :title="form.id ? '编辑备件' : '新增备件'" width="540px">
    <el-form :model="form" label-width="88px">
      <el-form-item label="备件名"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="型号"><el-input v-model="form.model" /></el-form-item>
      <el-form-item label="适配设备">
        <el-select v-model="form.applianceType" style="width: 100%">
          <el-option v-for="a in APPLIANCES" :key="a" :label="a" :value="a" />
        </el-select>
      </el-form-item>
      <el-form-item label="单位"><el-input v-model="form.unit" placeholder="只 / 套 / 根" /></el-form-item>
      <el-form-item label="售价"><el-input-number v-model="form.price" :min="0" :precision="2" /></el-form-item>
      <el-form-item label="安全库存"><el-input-number v-model="form.safetyStock" :min="0" /></el-form-item>
      <el-form-item label="库位"><el-input v-model="form.location" placeholder="A-01-03" /></el-form-item>
      <el-form-item label="图片">
        <ImgUploader v-model="form.image" :multiple="false" :max="1" biz-type="part" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="editVisible = false">取消</el-button>
      <el-button type="primary" @click="submitPart">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import ImgUploader from '@/components/ImgUploader.vue'
import { getParts, savePart, stockIn, stocktake } from '@/api'
import { APPLIANCES, money } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const keyword = ref('')
const applianceType = ref(null)
const lowOnly = ref(false)

const current = ref({})
const inVisible = ref(false)
const inForm = reactive({ quantity: 10, remark: '' })
const takeVisible = ref(false)
const takeForm = reactive({ stock: 0, remark: '' })

const editVisible = ref(false)
const form = reactive({
  id: null, name: '', model: '', applianceType: '空调', unit: '只',
  price: 0, safetyStock: 5, location: '', image: ''
})

async function load() {
  loading.value = true
  try {
    const res = await getParts({
      page: page.value,
      size: size.value,
      keyword: keyword.value,
      applianceType: applianceType.value,
      lowOnly: lowOnly.value || undefined
    })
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

function openIn(row) {
  current.value = row
  inForm.quantity = 10
  inForm.remark = ''
  inVisible.value = true
}

async function submitIn() {
  const res = await stockIn({ partId: current.value.id, quantity: inForm.quantity, remark: inForm.remark })
  ElMessage.success(`入库成功，现有库存 ${res.stock}`)
  inVisible.value = false
  load()
}

function openTake(row) {
  current.value = row
  takeForm.stock = row.stock
  takeForm.remark = ''
  takeVisible.value = true
}

async function submitTake() {
  const res = await stocktake({ partId: current.value.id, stock: takeForm.stock, remark: takeForm.remark })
  ElMessage.success(`盘点完成，差异 ${res.diff > 0 ? '+' : ''}${res.diff}`)
  takeVisible.value = false
  load()
}

function openAdd() {
  Object.assign(form, {
    id: null, name: '', model: '', applianceType: '空调', unit: '只',
    price: 0, safetyStock: 5, location: '', image: ''
  })
  editVisible.value = true
}

function openEdit(row) {
  Object.assign(form, row)
  editVisible.value = true
}

async function submitPart() {
  if (!form.name || !form.model) {
    ElMessage.warning('备件名与型号不能为空')
    return
  }
  await savePart({ ...form, stock: undefined })
  ElMessage.success('已保存')
  editVisible.value = false
  load()
}

onMounted(load)
</script>
