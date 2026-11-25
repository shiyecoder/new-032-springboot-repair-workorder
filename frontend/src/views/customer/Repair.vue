<template>
  <div class="wrap">
    <div class="card" style="max-width: 900px; margin: 0 auto">
      <div class="card-head">
        <h3>在线报修</h3>
        <span class="tiny muted">带 * 为必填，故障照片最多 4 张</span>
      </div>
      <div class="card-body">
        <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
          <el-form-item label="设备类型" prop="applianceType">
            <el-radio-group v-model="form.applianceType">
              <el-radio-button v-for="a in APPLIANCES" :key="a" :label="a">{{ a }}</el-radio-button>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="故障描述" prop="faultDesc">
            <el-input
              v-model="form.faultDesc"
              type="textarea"
              :rows="4"
              maxlength="500"
              show-word-limit
              placeholder="例：空调开机半小时仍不降温，外机风扇转速偏慢，去年加过氟"
            />
            <div class="tiny muted" style="margin-top: 4px">
              写清现象、发生时间和已尝试的处理，师傅可提前判断带哪些备件
            </div>
          </el-form-item>

          <el-form-item label="故障照片">
            <ImgUploader v-model="form.images" :max="4" biz-type="repair" />
          </el-form-item>

          <el-form-item label="上门地址" prop="address">
            <el-input v-model="form.address" placeholder="小区 / 楼栋 / 门牌号" />
          </el-form-item>

          <el-form-item label="联系人">
            <el-input v-model="form.contactName" style="width: 200px" />
            <el-input v-model="form.contactPhone" style="width: 220px; margin-left: 10px" placeholder="联系电话" />
          </el-form-item>

          <el-form-item label="期望时间">
            <el-radio-group v-model="form.priority">
              <el-radio :label="1">普通（24 小时内上门）</el-radio>
              <el-radio :label="2">加急（当天上门）</el-radio>
              <el-radio :label="3">紧急（2 小时内响应）</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="费用说明">
            <div class="tiny muted" style="line-height: 22px">
              上门费 30 元，维修项目按标准价目表计价，备件按实际领用计费。
              师傅上门检测后会先出报价，<b style="color: #c05a4a">你确认后才开始施工</b>；
              7 天内同一设备同故障返修免上门费。
            </div>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" size="large" :loading="submitting" @click="submit">提交报修</el-button>
            <el-button size="large" @click="$router.push('/customer/orders')">查看我的工单</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ImgUploader from '@/components/ImgUploader.vue'
import { createRepair, getProfile } from '@/api'
import { APPLIANCES } from '@/utils/format'

const router = useRouter()
const formRef = ref(null)
const submitting = ref(false)

const form = reactive({
  applianceType: '空调',
  faultDesc: '',
  images: [],
  address: '',
  contactName: '',
  contactPhone: '',
  priority: 1
})

const rules = {
  applianceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }],
  faultDesc: [{ required: true, min: 5, message: '故障描述至少 5 个字', trigger: 'blur' }],
  address: [{ required: true, message: '请填写上门地址', trigger: 'blur' }]
}

async function submit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  if (!form.images.length) {
    ElMessage.warning('请至少上传一张故障照片')
    return
  }
  submitting.value = true
  try {
    const res = await createRepair({ ...form })
    ElMessage.success('报修已提交，工单号 ' + res.orderNo)
    router.push('/customer/orders')
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  const p = (await getProfile()) || {}
  form.contactName = p.realName || ''
  form.contactPhone = p.phone || ''
})
</script>
