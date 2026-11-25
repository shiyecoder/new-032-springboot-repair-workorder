<template>
  <div>
    <div class="hero">
      <div>
        <h1>家电坏了不用等<br />报修后 2 小时内有师傅接单</h1>
        <p>
          空调不制冷、冰箱结冰、洗衣机不脱水、热水器漏水，在线提交故障与照片即可。
          平台按区域与技能派单，师傅带件上门，报价经你确认后才施工，完工验收后再付款。
        </p>
        <div class="row" style="gap: 12px; margin-top: 24px">
          <el-button type="warning" size="large" @click="$router.push('/customer/repair')">
            立即报修
          </el-button>
          <el-button size="large" plain style="background: transparent; color: #fff; border-color: rgba(255,255,255,0.5)" @click="$router.push('/customer/orders')">
            查看我的工单
          </el-button>
        </div>
      </div>
    </div>

    <div class="wrap">
      <div class="entry">
        <router-link to="/customer/repair" class="e">
          <span class="ic"><el-icon><Plus /></el-icon></span>
          <div><b>在线报修</b><span class="sub">选设备、传照片、约时间</span></div>
        </router-link>
        <router-link to="/customer/orders" class="e">
          <span class="ic"><el-icon><Tickets /></el-icon></span>
          <div><b>我的工单</b><span class="sub">进度、报价、支付</span></div>
        </router-link>
        <router-link to="/customer/reviews" class="e">
          <span class="ic"><el-icon><Star /></el-icon></span>
          <div><b>服务评价</b><span class="sub">回访记录与返修</span></div>
        </router-link>
        <router-link to="/customer/notices" class="e">
          <span class="ic"><el-icon><Bell /></el-icon></span>
          <div><b>服务公告</b><span class="sub">价格调整与值班安排</span></div>
        </router-link>
      </div>

      <div class="grid g4" style="margin-top: 22px">
        <div class="kpi">
          <div class="t">我的报修</div>
          <div class="v">{{ d.myTotal || 0 }}<span>单</span></div>
        </div>
        <div class="kpi warn">
          <div class="t">进行中</div>
          <div class="v">{{ d.running || 0 }}<span>单</span></div>
        </div>
        <div class="kpi danger">
          <div class="t">待支付</div>
          <div class="v">{{ d.waitPay || 0 }}<span>单</span></div>
        </div>
        <div class="kpi ok">
          <div class="t">已完成</div>
          <div class="v">{{ d.finished || 0 }}<span>单</span></div>
        </div>
      </div>

      <div class="grid g2" style="margin-top: 18px">
        <div class="card">
          <div class="card-head">
            <h3>最近工单</h3>
            <router-link to="/customer/orders" class="tiny">全部 →</router-link>
          </div>
          <div class="card-body" style="padding: 12px 16px">
            <div v-if="!(d.recent || []).length" class="muted tiny" style="padding: 14px 0">
              还没有报修记录，点「立即报修」开始第一单。
            </div>
            <div
              v-for="o in d.recent || []"
              :key="o.id"
              class="recent"
              @click="$router.push('/customer/orders')"
            >
              <div style="flex: 1">
                <div class="row" style="gap: 8px">
                  <b style="font-size: 13.5px">{{ o.applianceType }}</b>
                  <el-tag size="small" :type="(ORDER_STATUS[o.status] || {}).type">
                    {{ (ORDER_STATUS[o.status] || {}).text }}
                  </el-tag>
                </div>
                <div class="tiny muted" style="margin-top: 4px">{{ o.faultDesc.slice(0, 26) }}…</div>
              </div>
              <div style="text-align: right">
                <div class="tiny muted">{{ formatMinute(o.createTime) }}</div>
                <div class="mono tiny" style="margin-top: 4px">{{ o.orderNo }}</div>
              </div>
            </div>
          </div>
        </div>

        <div class="card">
          <div class="card-head"><h3>服务流程</h3><span class="tiny muted">每步可查</span></div>
          <div class="card-body">
            <div v-for="(s, i) in flow" :key="s.t" class="fstep">
              <span class="idx">{{ i + 1 }}</span>
              <div>
                <b style="font-size: 13.5px">{{ s.t }}</b>
                <div class="tiny muted" style="margin-top: 2px">{{ s.d }}</div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Plus, Tickets, Star, Bell } from '@element-plus/icons-vue'
import { getCustomerHome } from '@/api'
import { formatMinute, ORDER_STATUS } from '@/utils/format'

const d = ref({})

const flow = [
  { t: '提交报修', d: '选设备类型、描述故障、上传照片，越清楚越容易一次修好' },
  { t: '调度派单', d: '按区域与技能匹配师傅，紧急工单置顶，2 小时未接单自动改派' },
  { t: '上门检测', d: '师傅签到后检测，按标准价目表出报价，你确认后才施工' },
  { t: '维修与验收', d: '领用备件维修，完工上传照片，你签字确认并支付' },
  { t: '回访与返修', d: '48 小时内回访，7 天内同故障返修免上门费' }
]

onMounted(async () => {
  d.value = (await getCustomerHome()) || {}
})
</script>

<style scoped>
.recent { display: flex; align-items: center; gap: 12px; padding: 10px 0; border-bottom: 1px dashed #edf1f6; cursor: pointer; }
.recent:last-child { border-bottom: none; }
.recent:hover { background: #f8fafc; }
.fstep { display: flex; gap: 10px; padding: 8px 0; }
.fstep .idx {
  width: 22px; height: 22px; border-radius: 50%; flex-shrink: 0;
  background: var(--primary-soft); color: var(--primary);
  display: grid; place-items: center; font-size: 12px; font-weight: 600;
}
</style>
