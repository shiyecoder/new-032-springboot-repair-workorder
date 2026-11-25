<template>
  <div class="card">
    <div class="card-head">
      <h3>工单派单</h3>
      <div class="row wrap">
        <el-select v-model="query.status" class="filter-select" clearable placeholder="全部状态" @change="search">
          <el-option v-for="(v, k) in ORDER_STATUS" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-select v-model="query.priority" class="filter-select" clearable placeholder="全部优先级" @change="search">
          <el-option v-for="(v, k) in PRIORITY" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-select v-model="query.applianceType" class="filter-select" clearable placeholder="全部设备" @change="search">
          <el-option v-for="a in APPLIANCES" :key="a" :label="a" :value="a" />
        </el-select>
        <el-input v-model="query.keyword" class="filter-input" placeholder="工单号 / 客户 / 地址" clearable @keyup.enter="search" />
        <el-button type="primary" size="small" @click="search">查询</el-button>
        <el-button size="small" @click="reset">重置</el-button>
      </div>
    </div>

    <el-table :data="rows" v-loading="loading" empty-text="暂无工单" @row-dblclick="openDetail">
      <el-table-column label="照片" width="76">
        <template #default="{ row }">
          <img v-if="row.images && row.images.length" :src="row.images[0]" class="tb-img" alt="故障照片" />
          <span v-else class="tiny muted">无</span>
        </template>
      </el-table-column>
      <el-table-column label="工单号" min-width="176">
        <template #default="{ row }">
          <div class="mono tiny">{{ row.orderNo }}</div>
          <div class="tiny muted">{{ formatMinute(row.createTime) }}</div>
        </template>
      </el-table-column>
      <el-table-column label="设备 / 故障" min-width="240">
        <template #default="{ row }">
          <div style="font-size: 13px">{{ row.applianceType }} · {{ row.faultDesc.slice(0, 20) }}…</div>
          <div class="tiny muted">{{ row.address }}</div>
        </template>
      </el-table-column>
      <el-table-column prop="contactName" label="客户" width="92" />
      <el-table-column label="优先级" width="86">
        <template #default="{ row }">
          <el-tag size="small" :type="pType(row.priority)" effect="plain">{{ pText(row.priority) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag size="small" :type="sType(row.status)">{{ sText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="师傅" width="96">
        <template #default="{ row }">
          <span :class="row.technicianName === '待分配' ? 'muted' : ''">{{ row.technicianName }}</span>
        </template>
      </el-table-column>
      <el-table-column label="报价" width="96" align="right">
        <template #default="{ row }">
          <span v-if="row.quoteTotal" class="mono">¥{{ money(row.quoteTotal) }}</span>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="132" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
          <el-button v-if="row.status === 0 || row.status === 1" link type="warning" size="small" @click="openAssign(row)">
            派单
          </el-button>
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

  <!-- 派单：按技能匹配 + 在手单量排序 -->
  <el-dialog v-model="assignVisible" title="调度派单" width="560px">
    <div class="tiny muted" style="margin-bottom: 10px">
      工单：{{ current.orderNo }} · {{ current.applianceType }} · {{ current.address }}
    </div>
    <el-radio-group v-model="pickedTech" style="display: block">
      <div v-for="t in candidates" :key="t.id" class="cand">
        <el-radio :label="t.id" style="margin-right: 10px">
          <span style="font-weight: 600">{{ t.name }}</span>
          <span class="tiny muted" style="margin-left: 8px">{{ t.skills }} · {{ t.serviceArea }}</span>
        </el-radio>
        <div class="row" style="gap: 12px">
          <span class="tiny muted">在手 {{ t.inHandCount }} 单</span>
          <span class="tiny" style="color: #e07b39">★ {{ t.rating }}</span>
          <el-tag size="small" :type="t.onDuty === 1 ? 'success' : 'info'" effect="plain">
            {{ t.onDuty === 1 ? '在岗' : '休假' }}
          </el-tag>
        </div>
      </div>
    </el-radio-group>
    <el-alert
      v-if="!candidates.length"
      type="warning"
      :closable="false"
      title="该设备类型暂无在岗师傅，请先调整师傅排班"
    />
    <template #footer>
      <el-button @click="assignVisible = false">取消</el-button>
      <el-button type="primary" :disabled="!pickedTech" @click="submitAssign">确认派单</el-button>
    </template>
  </el-dialog>

  <!-- 详情抽屉 -->
  <el-drawer v-model="detailVisible" title="工单详情" size="640px">
    <div v-loading="detailLoading">
      <div class="between" style="margin-bottom: 10px">
        <div>
          <div class="mono small">{{ detail.orderNo }}</div>
          <div class="tiny muted">报修于 {{ formatTime(detail.createTime) }}</div>
        </div>
        <div class="row">
          <el-tag :type="pType(detail.priority)" effect="plain">{{ pText(detail.priority) }}</el-tag>
          <el-tag :type="sType(detail.status)">{{ sText(detail.status) }}</el-tag>
        </div>
      </div>

      <div class="steps">
        <div class="s" :class="stepCls(0, detail.status)"><i>1</i>待派</div>
        <span class="bar"></span>
        <div class="s" :class="stepCls(1, detail.status)"><i>2</i>已派</div>
        <span class="bar"></span>
        <div class="s" :class="stepCls(2, detail.status)"><i>3</i>上门</div>
        <span class="bar"></span>
        <div class="s" :class="stepCls(3, detail.status)"><i>4</i>报价</div>
        <span class="bar"></span>
        <div class="s" :class="stepCls(5, detail.status)"><i>5</i>完成</div>
      </div>

      <div class="info-row"><span class="k">设备类型</span><span class="v">{{ detail.applianceType }}</span></div>
      <div class="info-row"><span class="k">故障描述</span><span class="v">{{ detail.faultDesc }}</span></div>
      <div class="info-row"><span class="k">上门地址</span><span class="v">{{ detail.address }}</span></div>
      <div class="info-row">
        <span class="k">联系人</span>
        <span class="v">{{ detail.contactName }} · {{ detail.contactPhone }}</span>
      </div>
      <div class="info-row"><span class="k">负责师傅</span><span class="v">{{ detail.technicianName }}</span></div>
      <div class="info-row">
        <span class="k">上门签到</span>
        <span class="v">{{ detail.arriveTime ? formatTime(detail.arriveTime) + ' · ' + detail.arriveLocation : '未签到' }}</span>
      </div>
      <div v-if="detail.reworkFlag === 1" class="info-row">
        <span class="k">返修单</span><span class="v">7 天内同故障返修，免收上门费</span>
      </div>
      <div v-if="detail.cancelReason" class="info-row">
        <span class="k">取消原因</span><span class="v">{{ detail.cancelReason }}</span>
      </div>

      <div v-if="detail.images && detail.images.length" style="margin: 12px 0">
        <div class="tiny muted" style="margin-bottom: 6px">故障照片</div>
        <div class="row wrap" style="gap: 8px">
          <el-image
            v-for="img in detail.images"
            :key="img"
            :src="img"
            :preview-src-list="detail.images"
            fit="cover"
            style="width: 104px; height: 78px; border-radius: 8px"
          />
        </div>
      </div>

      <div v-if="detail.quote" class="card" style="margin-top: 12px; box-shadow: none">
        <div class="card-head">
          <h3>维修报价</h3>
          <el-tag size="small" :type="qType(detail.quote.confirmStatus)">
            {{ qText(detail.quote.confirmStatus) }}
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
          <div class="info-row"><span class="k">报价说明</span><span class="v">{{ detail.quote.remark || '—' }}</span></div>
        </div>
      </div>

      <div v-if="detail.usages && detail.usages.length" class="card" style="margin-top: 12px; box-shadow: none">
        <div class="card-head"><h3>备件领用</h3><span class="tiny muted">{{ detail.usages.length }} 项</span></div>
        <el-table :data="detail.usages" size="small">
          <el-table-column prop="partName" label="备件" min-width="150" />
          <el-table-column prop="model" label="型号" width="110" />
          <el-table-column prop="quantity" label="数量" width="70" align="center" />
          <el-table-column label="金额" width="90" align="right">
            <template #default="{ row }">¥{{ money(row.amount) }}</template>
          </el-table-column>
        </el-table>
      </div>

      <div style="margin-top: 18px" class="row">
        <el-button v-if="detail.status === 0 || detail.status === 1" type="primary" @click="openAssign(detail)">
          派单 / 改派
        </el-button>
        <el-button v-if="detail.status !== 5 && detail.status !== 6" type="danger" plain @click="onCancel">
          取消工单
        </el-button>
        <el-button v-if="detail.status === 5 && detail.revisitStatus === 0" type="warning" @click="openRevisit">
          登记回访
        </el-button>
      </div>
    </div>
  </el-drawer>

  <el-dialog v-model="revisitVisible" title="工单回访" width="440px">
    <el-form label-width="70px">
      <el-form-item label="评分">
        <el-rate v-model="revisitForm.score" />
      </el-form-item>
      <el-form-item label="备注">
        <el-input v-model="revisitForm.remark" type="textarea" :rows="3" placeholder="记录客户反馈与后续处理" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="revisitVisible = false">取消</el-button>
      <el-button type="primary" @click="submitRevisit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrders, getOrder, getCandidates, assignOrder, cancelOrder, revisitOrder } from '@/api'
import {
  formatTime, formatMinute, money, ORDER_STATUS, PRIORITY, QUOTE_STATUS, APPLIANCES
} from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(10)
const total = ref(0)
const query = reactive({ status: null, priority: null, applianceType: null, keyword: '' })

const assignVisible = ref(false)
const candidates = ref([])
const pickedTech = ref(null)
const current = ref({})

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref({})

const revisitVisible = ref(false)
const revisitForm = reactive({ score: 5, remark: '' })

const sText = (s) => (ORDER_STATUS[s] || {}).text || '—'
const sType = (s) => (ORDER_STATUS[s] || {}).type || 'info'
const pText = (p) => (PRIORITY[p] || {}).text || '普通'
const pType = (p) => (PRIORITY[p] || {}).type || 'info'
const qText = (q) => (QUOTE_STATUS[q] || {}).text || '—'
const qType = (q) => (QUOTE_STATUS[q] || {}).type || 'info'

/** 流程节点状态：已完成 / 当前 / 未到 */
function stepCls(node, status) {
  if (status === 6) return ''
  const order = [0, 1, 2, 3, 4, 5]
  const cur = order.indexOf(status)
  const idx = order.indexOf(node)
  if (node === 5) return status === 5 ? 'done' : ''
  if (status === 5) return 'done'
  if (idx === cur) return 'on'
  if (idx < cur) return 'done'
  return ''
}

async function load() {
  loading.value = true
  try {
    const res = await getOrders({ page: page.value, size: size.value, ...query })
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

function reset() {
  Object.assign(query, { status: null, priority: null, applianceType: null, keyword: '' })
  search()
}

async function openAssign(row) {
  current.value = row
  pickedTech.value = row.technicianId || null
  assignVisible.value = true
  candidates.value = (await getCandidates(row.applianceType)) || []
}

async function submitAssign() {
  await assignOrder(current.value.id, pickedTech.value)
  ElMessage.success('派单成功，师傅端已可见')
  assignVisible.value = false
  detailVisible.value && openDetail(current.value)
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

async function onCancel() {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因（客户改约 / 重复报修 / 信息有误）', '取消工单', {
      inputPlaceholder: '取消原因'
    })
    await cancelOrder(detail.value.id, value)
    ElMessage.success('工单已取消')
    detailVisible.value = false
    load()
  } catch (e) {
    /* 取消输入 */
  }
}

function openRevisit() {
  revisitForm.score = 5
  revisitForm.remark = ''
  revisitVisible.value = true
}

async function submitRevisit() {
  await revisitOrder(detail.value.id, { ...revisitForm })
  ElMessage.success('回访已记录，师傅评分已更新')
  revisitVisible.value = false
  detailVisible.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.cand {
  display: flex; align-items: center; justify-content: space-between;
  border: 1px solid var(--border); border-radius: 8px; padding: 9px 12px; margin-bottom: 8px;
}
.cand:hover { border-color: var(--primary); background: #f8fafc; }
</style>
