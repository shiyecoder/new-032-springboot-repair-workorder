<template>
  <div class="card">
    <div class="card-head">
      <h3>我的工单</h3>
      <div class="row">
        <el-select v-model="status" class="filter-select" clearable placeholder="全部状态" @change="search">
          <el-option label="已派单" :value="1" />
          <el-option label="已上门" :value="2" />
          <el-option label="已报价" :value="3" />
          <el-option label="维修中" :value="4" />
          <el-option label="已完成" :value="5" />
        </el-select>
        <el-input v-model="keyword" class="filter-input" placeholder="工单号 / 客户 / 地址" clearable @keyup.enter="search" />
        <el-button type="primary" size="small" @click="search">查询</el-button>
      </div>
    </div>

    <el-table :data="rows" v-loading="loading" empty-text="暂无派给你的工单">
      <el-table-column label="照片" width="76">
        <template #default="{ row }">
          <img v-if="row.images && row.images.length" :src="row.images[0]" class="tb-img" alt="" />
        </template>
      </el-table-column>
      <el-table-column label="工单号" min-width="172">
        <template #default="{ row }">
          <div class="mono tiny">{{ row.orderNo }}</div>
          <div class="tiny muted">{{ formatMinute(row.createTime) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="设备 / 故障" min-width="240">
        <template #default="{ row }">
          <div style="font-size: 13px">{{ row.applianceType }} · {{ row.faultDesc.slice(0, 18) }}…</div>
          <div class="tiny muted">{{ row.address }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="contactName" label="客户" width="90" />
      <el-table-column label="优先级" width="86">
        <template #default="{ row }">
          <el-tag size="small" :type="pType(row.priority)" effect="plain">{{ pText(row.priority) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag size="small" :type="(ORDER_STATUS[row.status] || {}).type">
            {{ (ORDER_STATUS[row.status] || {}).text }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="报价" width="96" align="right">
        <template #default="{ row }">
          <span class="mono">{{ row.quoteTotal ? '¥' + money(row.quoteTotal) : '—' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="196" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 1" link type="primary" size="small" @click="onArrive(row)">上门签到</el-button>
          <el-button v-if="row.status === 2" link type="warning" size="small" @click="openQuote(row)">提交报价</el-button>
          <el-button v-if="row.status === 4" link type="success" size="small" @click="openUse(row)">领用备件</el-button>
          <el-button v-if="row.status === 4" link type="success" size="small" @click="openFinish(row)">完工</el-button>
          <el-button link size="small" @click="openDetail(row)">详情</el-button>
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

  <!-- 详情 -->
  <el-drawer v-model="detailVisible" title="工单详情" size="600px">
    <div v-loading="detailLoading">
      <div class="between" style="margin-bottom: 10px">
        <div>
          <div class="mono small">{{ detail.orderNo }}</div>
          <div class="tiny muted">{{ formatTime(detail.createTime) }} 报修</div>
        </div>
        <el-tag :type="(ORDER_STATUS[detail.status] || {}).type">
          {{ (ORDER_STATUS[detail.status] || {}).text }}
        </el-tag>
      </div>

      <div class="info-row"><span class="k">设备类型</span><span class="v">{{ detail.applianceType }}</span></div>
      <div class="info-row"><span class="k">故障描述</span><span class="v">{{ detail.faultDesc }}</span></div>
      <div class="info-row"><span class="k">上门地址</span><span class="v">{{ detail.address }}</span></div>
      <div class="info-row"><span class="k">联系人</span><span class="v">{{ detail.contactName }} · {{ detail.contactPhone }}</span></div>
      <div class="info-row">
        <span class="k">签到</span>
        <span class="v">{{ detail.arriveTime ? formatTime(detail.arriveTime) + ' · ' + detail.arriveLocation : '未签到' }}</span>
      </div>

      <div v-if="detail.quote" class="card" style="margin-top: 12px; box-shadow: none">
        <div class="card-head">
          <h3>报价单</h3>
          <el-tag size="small" :type="(QUOTE_STATUS[detail.quote.confirmStatus] || {}).type">
            {{ (QUOTE_STATUS[detail.quote.confirmStatus] || {}).text }}
          </el-tag>
        </div>
        <div class="card-body">
          <div class="info-row"><span class="k">上门费</span><span class="v">¥{{ money(detail.quote.visitFee) }}</span></div>
          <div class="info-row"><span class="k">人工费</span><span class="v">¥{{ money(detail.quote.laborFee) }}</span></div>
          <div class="info-row"><span class="k">备件费</span><span class="v">¥{{ money(detail.quote.partsFee) }}</span></div>
          <div class="info-row">
            <span class="k">合计</span>
            <span class="v mono" style="color: #c05a4a; font-size: 16px">¥{{ money(detail.quote.total) }}</span>
          </div>
        </div>
      </div>

      <div v-if="detail.usages && detail.usages.length" class="card" style="margin-top: 12px; box-shadow: none">
        <div class="card-head"><h3>已领备件</h3><span class="tiny muted">{{ detail.usages.length }} 项</span></div>
        <el-table :data="detail.usages" size="small">
          <el-table-column prop="partName" label="备件" min-width="150" />
          <el-table-column prop="quantity" label="数量" width="70" align="center" />
          <el-table-column label="金额" width="90" align="right">
            <template #default="{ row }">¥{{ money(row.amount) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div style="margin-top: 16px" class="row">
        <el-button v-if="detail.status === 1" type="primary" @click="onArrive(detail)">上门签到</el-button>
        <el-button v-if="detail.status === 2" type="warning" @click="openQuote(detail); detailVisible = false">提交报价</el-button>
        <el-button v-if="detail.status === 4" type="success" @click="openUse(detail); detailVisible = false">领用备件</el-button>
        <el-button v-if="detail.status === 4" type="success" plain @click="openFinish(detail); detailVisible = false">完工</el-button>
      </div>
    </div>
  </el-drawer>

  <!-- 报价：标准价目表勾选 + 预计备件 -->
  <el-dialog v-model="quoteVisible" title="提交报价" width="680px">
    <div class="tiny muted" style="margin-bottom: 10px">
      {{ current.orderNo }} · {{ current.applianceType }} · 报价提交后需客户确认，确认前不可领料施工
    </div>
    <el-form label-width="92px">
      <el-form-item label="标准价目">
        <el-checkbox-group v-model="quoteForm.items">
          <el-checkbox
            v-for="p in priceItems"
            :key="p.id"
            :label="p.id"
            style="display: block; margin-bottom: 2px"
          >
            {{ p.name }}
            <span class="tiny" style="color: #c05a4a; margin-left: 6px">¥{{ money(p.price) }}</span>
          </el-checkbox>
        </el-checkbox-group>
      </el-form-item>
      <el-form-item label="额外人工">
        <el-input-number v-model="quoteForm.extra" :min="0" :step="10" />
        <span class="tiny muted" style="margin-left: 8px">特殊情况补充，如高空作业</span>
      </el-form-item>
      <el-form-item label="预计备件">
        <div style="width: 100%">
          <div v-for="(p, i) in quoteForm.parts" :key="i" class="row" style="margin-bottom: 6px">
            <el-select v-model="p.partId" placeholder="选择备件" style="width: 300px">
              <el-option
                v-for="part in partOptions"
                :key="part.id"
                :label="`${part.name}（库存 ${part.stock}）`"
                :value="part.id"
              />
            </el-select>
            <el-input-number v-model="p.quantity" :min="1" :max="9" size="small" />
            <el-button link type="danger" size="small" @click="quoteForm.parts.splice(i, 1)">移除</el-button>
          </div>
          <el-button size="small" @click="quoteForm.parts.push({ partId: null, quantity: 1 })">+ 添加备件</el-button>
        </div>
      </el-form-item>
      <el-form-item label="检测说明">
        <el-input v-model="quoteForm.remark" type="textarea" :rows="2" placeholder="检测结论与更换建议，客户确认时会看到" />
      </el-form-item>
      <el-form-item label="报价合计">
        <span class="mono" style="font-size: 20px; color: #c05a4a">¥{{ money(quoteTotal) }}</span>
        <span class="tiny muted" style="margin-left: 10px">
          = 上门费 ¥30 + 人工 ¥{{ money(laborSum) }} + 备件 ¥{{ money(partsSum) }}
        </span>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="quoteVisible = false">取消</el-button>
      <el-button type="primary" @click="submitQuoteForm">提交报价</el-button>
    </template>
  </el-dialog>

  <!-- 领用备件 -->
  <el-dialog v-model="useVisible" title="领用备件" width="480px">
    <div class="tiny muted" style="margin-bottom: 12px">领用即扣减库存，请如实登记实际用量</div>
    <el-form label-width="76px">
      <el-form-item label="备件">
        <el-select v-model="useForm.partId" filterable placeholder="按名称 / 型号搜索" style="width: 100%">
          <el-option
            v-for="p in partOptions"
            :key="p.id"
            :label="`${p.name}（${p.model}）库存 ${p.stock}`"
            :value="p.id"
            :disabled="p.stock <= 0"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="数量">
        <el-input-number v-model="useForm.quantity" :min="1" :max="20" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="useVisible = false">取消</el-button>
      <el-button type="primary" @click="submitUse">确认领用</el-button>
    </template>
  </el-dialog>

  <!-- 完工 -->
  <el-dialog v-model="finishVisible" title="工单完工" width="560px">
    <el-form label-width="92px">
      <el-form-item label="完工照片">
        <ImgUploader v-model="finishForm.images" :max="4" biz-type="finish" />
      </el-form-item>
      <el-form-item label="客户签字">
        <el-input v-model="finishForm.signature" placeholder="请客户在平板签字，或填写确认人姓名" />
      </el-form-item>
      <el-form-item label="提示">
        <span class="tiny muted">
          完工后系统按实际领用备件重算备件费，并生成待支付账单；48 小时内调度会回访。
        </span>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="finishVisible = false">取消</el-button>
      <el-button type="primary" @click="submitFinish">确认完工</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import ImgUploader from '@/components/ImgUploader.vue'
import {
  getOrders, getOrder, arriveOrder, submitQuote, usePart, finishOrder, getAllParts
} from '@/api'
import {
  formatTime, formatMinute, money, ORDER_STATUS, QUOTE_STATUS, PRIORITY
} from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const status = ref(null)
const keyword = ref('')

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref({})
const current = ref({})
const priceItems = ref([])
const partOptions = ref([])

const quoteVisible = ref(false)
const quoteForm = reactive({ items: [], extra: 0, parts: [], remark: '' })

const useVisible = ref(false)
const useForm = reactive({ partId: null, quantity: 1 })

const finishVisible = ref(false)
const finishForm = reactive({ images: [], signature: '' })

const pText = (p) => (PRIORITY[p] || {}).text || '普通'
const pType = (p) => (PRIORITY[p] || {}).type || 'info'

/** 报价合计实时预览，与后端计算口径一致：30 上门费 + 勾选价目 + 额外人工 + 备件预估 */
const laborSum = computed(() => {
  const base = quoteForm.items.reduce((sum, id) => {
    const hit = priceItems.value.find((p) => p.id === id)
    return sum + Number(hit ? hit.price : 0)
  }, 0)
  return base + Number(quoteForm.extra || 0)
})

const partsSum = computed(() =>
  quoteForm.parts.reduce((sum, row) => {
    const hit = partOptions.value.find((p) => p.id === row.partId)
    return sum + Number(hit ? hit.price : 0) * Number(row.quantity || 1)
  }, 0)
)

const quoteTotal = computed(() => {
  const visit = current.value.reworkFlag === 1 ? 0 : 30
  return visit + laborSum.value + partsSum.value
})

async function load() {
  loading.value = true
  try {
    const res = await getOrders({ page: page.value, size: size.value, status: status.value, keyword: keyword.value, scope: 'tech' })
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

async function onArrive(row) {
  try {
    await ElMessageBox.confirm(
      `确认已到达「${row.address}」并签到？签到时间会记录到工单，超时会被调度关注。`,
      '上门签到',
      { type: 'info', confirmButtonText: '已到达，签到' }
    )
  } catch (e) {
    return
  }
  await arriveOrder(row.id, '城东·望江路 88 号（演示定位）')
  ElMessage.success('签到成功，可以开始检测')
  detailVisible.value = false
  load()
}

async function openQuote(row) {
  current.value = row
  quoteForm.items = []
  quoteForm.extra = 0
  quoteForm.parts = []
  quoteForm.remark = ''
  quoteVisible.value = true
  const d = (await getOrder(row.id)) || {}
  priceItems.value = d.priceItems || []
  partOptions.value = (await getAllParts()) || []
}

async function submitQuoteForm() {
  const parts = quoteForm.parts.filter((p) => p.partId)
  await submitQuote({
    orderId: current.value.id,
    items: quoteForm.items,
    laborFee: quoteForm.extra,
    parts,
    remark: quoteForm.remark
  })
  ElMessage.success('报价已提交，等待客户确认')
  quoteVisible.value = false
  load()
}

async function openUse(row) {
  current.value = row
  useForm.partId = null
  useForm.quantity = 1
  useVisible.value = true
  partOptions.value = (await getAllParts()) || []
}

async function submitUse() {
  if (!useForm.partId) {
    ElMessage.warning('请选择要领用的备件')
    return
  }
  const res = await usePart({ orderId: current.value.id, partId: useForm.partId, quantity: useForm.quantity })
  ElMessage.success(`已领用，剩余库存 ${res.stock}`)
  useVisible.value = false
  load()
}

async function openFinish(row) {
  current.value = row
  const d = (await getOrder(row.id)) || {}
  if (!d.quote || d.quote.confirmStatus !== 1) {
    ElMessage.warning('客户尚未确认报价，不能完工')
    return
  }
  finishForm.images = []
  finishForm.signature = d.contactName || ''
  finishVisible.value = true
}

async function submitFinish() {
  if (!finishForm.images.length) {
    ElMessage.warning('请上传完工照片')
    return
  }
  if (!finishForm.signature) {
    ElMessage.warning('请填写客户签字')
    return
  }
  await finishOrder(current.value.id, { ...finishForm })
  ElMessage.success('已完工，账单已生成')
  finishVisible.value = false
  load()
}

async function openDetail(row) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = (await getOrder(row.id)) || {}
  } finally {
    detailLoading.value = false
  }
}

onMounted(() => {
  load()
  getAllParts().then((r) => (partOptions.value = r || []))
})
</script>
