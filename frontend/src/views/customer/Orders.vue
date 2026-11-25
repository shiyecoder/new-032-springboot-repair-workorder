<template>
  <div class="wrap">
    <div class="between" style="margin-bottom: 14px">
      <div>
        <h2 style="margin: 0; font-size: 20px">我的工单</h2>
        <div class="tiny muted" style="margin-top: 4px">报价需你确认后师傅才会施工，完工验收后再支付</div>
      </div>
      <div class="row">
        <el-select v-model="status" class="filter-select" clearable placeholder="全部状态" @change="search">
          <el-option v-for="(v, k) in ORDER_STATUS" :key="k" :label="v.text" :value="Number(k)" />
        </el-select>
        <el-button type="primary" @click="$router.push('/customer/repair')">我要报修</el-button>
      </div>
    </div>

    <div v-loading="loading">
      <div v-if="!rows.length" class="card" style="padding: 40px; text-align: center">
        <div class="muted">暂无工单</div>
      </div>

      <div v-for="o in rows" :key="o.id" class="ocard" :class="{ urgent: o.priority === 3 }" style="margin-bottom: 12px">
        <div class="between">
          <div class="row" style="gap: 10px">
            <el-tag size="small" :type="(PRIORITY[o.priority] || {}).type" effect="plain">
              {{ (PRIORITY[o.priority] || {}).text }}
            </el-tag>
            <b style="font-size: 14.5px">{{ o.applianceType }}</b>
            <span class="no">{{ o.orderNo }}</span>
          </div>
          <el-tag :type="(ORDER_STATUS[o.status] || {}).type">{{ (ORDER_STATUS[o.status] || {}).text }}</el-tag>
        </div>

        <div class="tt">{{ o.faultDesc }}</div>
        <div class="tiny muted">
          {{ o.address }} · 师傅 {{ o.technicianName }} · 报修 {{ formatTime(o.createTime, 'MM-DD HH:mm') }}
        </div>

        <div class="flow" style="margin: 10px 0 8px">
          <span
            v-for="(n, i) in 5"
            :key="i"
            class="st"
            :class="flowCls(i, o.status)"
          ></span>
        </div>

        <div class="between">
          <div class="row" style="gap: 14px">
            <span v-if="o.quoteTotal" class="small">
              报价 <b class="mono" style="color: #c05a4a">¥{{ money(o.quoteTotal) }}</b>
              <span v-if="o.quoteStatus === 0" class="tiny" style="color: #d99a2b">（待你确认）</span>
            </span>
            <span v-if="o.status === 5" class="small">
              {{ o.payStatus === 1 ? '已支付' : '待支付' }}
              <span class="mono">¥{{ money(o.payAmount) }}</span>
            </span>
          </div>
          <div class="row">
            <el-button v-if="o.status === 3 && o.quoteStatus === 0" type="warning" size="small" @click="openDetail(o)">
              去确认报价
            </el-button>
            <el-button v-if="o.status === 5 && o.payStatus === 0" type="primary" size="small" @click="onPay(o)">
              立即支付
            </el-button>
            <el-button size="small" @click="openDetail(o)">详情</el-button>
          </div>
        </div>
      </div>
    </div>

    <div class="pager-wrap" style="background: transparent; padding-right: 0">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :page-sizes="[5, 10, 20]"
        :total="total"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="load"
      />
    </div>
  </div>

  <el-drawer v-model="visible" title="工单详情" size="620px">
    <div v-loading="detailLoading">
      <div class="between" style="margin-bottom: 10px">
        <div>
          <div class="mono small">{{ detail.orderNo }}</div>
          <div class="tiny muted">报修于 {{ formatTime(detail.createTime) }}</div>
        </div>
        <el-tag :type="(ORDER_STATUS[detail.status] || {}).type">
          {{ (ORDER_STATUS[detail.status] || {}).text }}
        </el-tag>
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
      <div class="info-row"><span class="k">负责师傅</span><span class="v">{{ detail.technicianName }}</span></div>
      <div class="info-row">
        <span class="k">上门签到</span>
        <span class="v">{{ detail.arriveTime ? formatTime(detail.arriveTime) : '师傅还未签到' }}</span>
      </div>
      <div v-if="detail.reworkFlag === 1" class="info-row">
        <span class="k">返修单</span><span class="v">7 天内同故障返修，已免收上门费</span>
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
            <span class="v mono" style="color: #c05a4a; font-size: 18px">¥{{ money(detail.quote.total) }}</span>
          </div>
          <div class="info-row"><span class="k">检测说明</span><span class="v">{{ detail.quote.remark || '—' }}</span></div>

          <div v-if="detail.quote.confirmStatus === 0" class="row" style="margin-top: 12px">
            <el-button type="primary" @click="confirm(true)">确认报价，开始维修</el-button>
            <el-button type="danger" plain @click="confirm(false)">拒绝，让师傅重新报价</el-button>
          </div>
        </div>
      </div>

      <div v-if="detail.status === 5" class="card" style="margin-top: 12px; box-shadow: none">
        <div class="card-head"><h3>验收与支付</h3></div>
        <div class="card-body">
          <div class="info-row">
            <span class="k">完工时间</span><span class="v">{{ formatTime(detail.finishTime) }}</span>
          </div>
          <div class="info-row"><span class="k">客户签字</span><span class="v">{{ detail.signature || '—' }}</span></div>
          <div class="info-row">
            <span class="k">应付金额</span>
            <span class="v mono" style="color: #c05a4a; font-size: 18px">¥{{ money(detail.payAmount) }}</span>
          </div>
          <div v-if="detail.finishImages && detail.finishImages.length" style="margin-top: 8px">
            <div class="tiny muted" style="margin-bottom: 6px">完工照片</div>
            <div class="row wrap" style="gap: 8px">
              <el-image
                v-for="img in detail.finishImages"
                :key="img"
                :src="img"
                :preview-src-list="detail.finishImages"
                fit="cover"
                style="width: 96px; height: 72px; border-radius: 8px"
              />
            </div>
          </div>
          <div class="row" style="margin-top: 12px">
            <el-button v-if="detail.payStatus === 0" type="primary" @click="onPay(detail)">立即支付</el-button>
            <el-button plain @click="onRework">申请返修（7 天内同故障免上门费）</el-button>
          </div>
        </div>
      </div>

      <div style="margin-top: 16px">
        <el-button v-if="detail.status !== 5 && detail.status !== 6" type="danger" plain @click="onCancel">
          取消工单
        </el-button>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrders, getOrder, confirmQuote, payOrder, cancelOrder, reworkOrder } from '@/api'
import {
  formatTime, money, ORDER_STATUS, QUOTE_STATUS, PRIORITY
} from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const page = ref(1)
const size = ref(5)
const total = ref(0)
const status = ref(null)

const visible = ref(false)
const detail = ref({})
const detailLoading = ref(false)

function flowCls(i, s) {
  const map = { 0: 0, 1: 1, 2: 2, 3: 3, 4: 3, 5: 5, 6: 0 }
  const cur = map[s] === undefined ? 0 : map[s]
  if (s === 5) return 'done'
  if (i < cur) return 'done'
  if (i === cur && s !== 0) return 'on'
  return ''
}

function stepCls(node, s) {
  if (s === 6) return ''
  const order = [0, 1, 2, 3, 4, 5]
  const cur = order.indexOf(s)
  const idx = order.indexOf(node)
  if (node === 5) return s === 5 ? 'done' : ''
  if (s === 5) return 'done'
  if (idx === cur) return 'on'
  if (idx < cur) return 'done'
  return ''
}

async function load() {
  loading.value = true
  try {
    const res = await getOrders({ page: page.value, size: size.value, status: status.value, scope: 'mine' })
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

async function openDetail(o) {
  visible.value = true
  detailLoading.value = true
  try {
    detail.value = (await getOrder(o.id)) || {}
  } finally {
    detailLoading.value = false
  }
}

async function confirm(pass) {
  const tip = pass
    ? '确认后师傅将开始维修并领用备件，费用以本次报价为准。'
    : '拒绝后工单退回报价环节，师傅会重新检测并报价。'
  try {
    await ElMessageBox.confirm(tip, pass ? '确认报价' : '拒绝报价', {
      type: pass ? 'info' : 'warning'
    })
  } catch (e) {
    return
  }
  await confirmQuote(detail.value.quote.id, pass)
  ElMessage.success(pass ? '已确认，师傅可以开始维修' : '已拒绝，等待重新报价')
  visible.value = false
  load()
}

async function onPay(o) {
  try {
    await ElMessageBox.confirm(`确认支付 ¥${money(o.payAmount)}？演示环境直接完成支付。`, '支付确认', { type: 'info' })
  } catch (e) {
    return
  }
  await payOrder(o.id)
  ElMessage.success('支付成功，感谢使用')
  visible.value = false
  load()
}

async function onCancel() {
  try {
    const { value } = await ElMessageBox.prompt('请填写取消原因', '取消工单', { inputPlaceholder: '如：临时出差，改约下周' })
    await cancelOrder(detail.value.id, value)
    ElMessage.success('工单已取消')
    visible.value = false
    load()
  } catch (e) {
    /* 取消输入 */
  }
}

async function onRework() {
  try {
    await ElMessageBox.confirm('返修将按同一设备、同一故障新建工单，免收上门费。确认申请？', '申请返修', { type: 'info' })
  } catch (e) {
    return
  }
  const res = await reworkOrder(detail.value.id)
  ElMessage.success('返修工单已提交：' + res.orderNo)
  visible.value = false
  load()
}

onMounted(load)
</script>
