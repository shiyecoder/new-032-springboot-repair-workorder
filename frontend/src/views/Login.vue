<template>
  <div class="login">
    <div class="left" :style="{ backgroundImage: `url(${bg})` }">
      <div class="row" style="gap: 10px">
        <span
          style="width: 34px; height: 34px; border-radius: 10px; background: rgba(224, 123, 57, 0.26); color: #f5b47f; display: grid; place-items: center; font-size: 15px"
        >速</span>
        <b style="font-size: 15px; letter-spacing: 0.12em">速修 · 上门维修工单与备件管理</b>
      </div>

      <div>
        <h1>一台设备报修之后<br />每一步都有人接住</h1>
        <p>
          客户在线报修并上传故障照片，调度按区域与技能派单，师傅上门签到、按标准价目表报价，
          客户确认后领用备件施工，完工上传照片并签字，48 小时内回访。备件库存与工单联动扣减，低库存自动提醒。
        </p>
        <div class="row" style="gap: 26px; margin-top: 30px; color: rgba(255, 255, 255, 0.7); font-size: 13px">
          <span>工单全流程留痕</span>
          <span style="opacity: 0.45">·</span>
          <span>报价与领料联动</span>
          <span style="opacity: 0.45">·</span>
          <span>库存实时预警</span>
        </div>
      </div>

      <div class="tiny" style="color: rgba(255, 255, 255, 0.45); letter-spacing: 0.06em">
        © 2026 速修家庭服务平台 · NEW-032
      </div>
    </div>

    <div class="right">
      <div class="form">
        <h2>{{ mode === 'login' ? '账号登录' : '客户注册' }}</h2>
        <div class="sub">
          {{ mode === 'login' ? '客户 / 师傅 / 调度 / 仓库 统一入口' : '注册后可在线报修、确认报价与评价，师傅与调度由公司开通' }}
        </div>

        <el-form :model="form" :rules="rules" ref="formRef" label-position="top" @submit.prevent>
          <el-form-item label="账号" prop="username">
            <el-input v-model="form.username" placeholder="请输入账号" :prefix-icon="User" />
          </el-form-item>
          <template v-if="mode === 'register'">
            <el-form-item label="姓名">
              <el-input v-model="form.realName" placeholder="请输入称呼，师傅上门会用到" />
            </el-form-item>
            <el-form-item label="手机号">
              <el-input v-model="form.phone" placeholder="用于接收派单与上门通知" />
            </el-form-item>
          </template>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="onSubmit"
            />
          </el-form-item>

          <div class="between" style="margin: 2px 0 14px">
            <el-checkbox v-model="remember" size="small">记住账号</el-checkbox>
            <el-button link size="small" @click="switchMode">
              {{ mode === 'login' ? '注册客户账号' : '返回登录' }}
            </el-button>
          </div>

          <el-button class="submit" type="primary" :loading="loading" @click="onSubmit">
            {{ mode === 'login' ? '登 录' : '注册并登录' }}
          </el-button>
        </el-form>

        <div v-if="mode === 'login'" class="demo">
          <div v-for="d in demos" :key="d.username" @click="fill(d)">
            <b>{{ d.username }} / {{ d.password }}</b>{{ d.label }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import bg from '@/assets/login-bg.jpg'
import { doLogin, homePath, state } from '@/store/user'
import { register } from '@/api'

const router = useRouter()
const mode = ref('login')
const loading = ref(false)
const remember = ref(true)
const formRef = ref(null)

const form = reactive({ username: '', password: '', realName: '', phone: '' })
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demos = [
  { username: 'admin', password: 'admin123', label: '平台管理员' },
  { username: 'dispatcher01', password: '123456', label: '调度员 · 郑维' },
  { username: 'tech01', password: '123456', label: '师傅 · 陈志强' },
  { username: 'warehouse01', password: '123456', label: '仓库 · 何美玲' },
  { username: 'customer01', password: '123456', label: '客户 · 沈佳' },
  { username: 'customer02', password: '123456', label: '客户 · 邵远' }
]

function fill(d) {
  form.username = d.username
  form.password = d.password
}

function switchMode() {
  mode.value = mode.value === 'login' ? 'register' : 'login'
}

async function onSubmit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    let data
    if (mode.value === 'login') {
      data = await doLogin(form.username.trim(), form.password)
    } else {
      data = await register({
        username: form.username.trim(),
        password: form.password,
        realName: form.realName,
        phone: form.phone
      })
      localStorage.setItem('token', data.token)
      localStorage.setItem('userInfo', JSON.stringify(data.userInfo))
      state.token = data.token
      state.userInfo = data.userInfo
      state.menus = data.menus || []
      state.loaded = true
    }
    if (remember.value) {
      localStorage.setItem('lastUser', form.username.trim())
    }
    ElMessage.success('欢迎回来，' + (data.userInfo.realName || data.userInfo.username))
    router.push(homePath(data.userInfo.roleCode))
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (state.token && state.userInfo) {
    router.replace(homePath(state.userInfo.roleCode))
  }
  form.username = localStorage.getItem('lastUser') || 'customer01'
  const hit = demos.find((d) => d.username === form.username)
  form.password = hit ? hit.password : ''
})
</script>
