<template>
  <div class="grid g2" style="max-width: 980px">
    <div class="card">
      <div class="card-head"><h3>个人资料</h3><span class="tiny muted">{{ roleName }}</span></div>
      <div class="card-body">
        <div class="row" style="gap: 18px; margin-bottom: 18px">
          <el-avatar :size="64" :src="form.avatar">
            {{ (form.realName || '用')[0] }}
          </el-avatar>
          <div>
            <div style="font-size: 15px; font-weight: 600">{{ form.realName || '—' }}</div>
            <div class="tiny muted">{{ form.username }} · 注册于 {{ formatDate(form.createTime) }}</div>
          </div>
        </div>
        <el-form :model="form" label-width="80px">
          <el-form-item label="姓名">
            <el-input v-model="form.realName" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="form.phone" />
          </el-form-item>
          <el-form-item label="头像">
            <ImgUploader v-model="form.avatar" :multiple="false" :max="1" biz-type="avatar" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveProfile">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>

    <div class="card">
      <div class="card-head"><h3>修改密码</h3><span class="tiny muted">修改后下次登录生效</span></div>
      <div class="card-body">
        <el-form :model="pwd" label-width="80px">
          <el-form-item label="原密码">
            <el-input v-model="pwd.oldPassword" type="password" show-password />
          </el-form-item>
          <el-form-item label="新密码">
            <el-input v-model="pwd.newPassword" type="password" show-password placeholder="至少 6 位" />
          </el-form-item>
          <el-form-item label="确认密码">
            <el-input v-model="pwd.confirm" type="password" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="savePassword">修改密码</el-button>
          </el-form-item>
        </el-form>

        <div class="card" style="box-shadow: none; background: #f8fafc">
          <div class="card-body">
            <div class="tiny muted" style="line-height: 22px">
              账号由平台统一开通，角色与数据范围由管理员在「角色管理」中配置。
              如需调整服务区域或技能标签，请联系调度在「师傅管理」中修改档案。
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import ImgUploader from '@/components/ImgUploader.vue'
import { getProfile, updateProfile, changePassword } from '@/api'
import { refreshProfile, state } from '@/store/user'
import { formatDate, ROLE_LABEL } from '@/utils/format'

const form = reactive({ username: '', realName: '', phone: '', avatar: '', createTime: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const roleName = ROLE_LABEL[(state.userInfo && state.userInfo.roleCode) || ''] || ''

async function load() {
  const d = (await getProfile()) || {}
  Object.assign(form, {
    username: d.username, realName: d.realName, phone: d.phone,
    avatar: d.avatar, createTime: d.createTime
  })
}

async function saveProfile() {
  await updateProfile({ realName: form.realName, phone: form.phone, avatar: form.avatar })
  await refreshProfile()
  ElMessage.success('资料已更新，右上角头像已同步')
}

async function savePassword() {
  if (!pwd.newPassword || pwd.newPassword.length < 6) {
    ElMessage.warning('新密码至少 6 位')
    return
  }
  if (pwd.newPassword !== pwd.confirm) {
    ElMessage.warning('两次输入的新密码不一致')
    return
  }
  await changePassword({ oldPassword: pwd.oldPassword, newPassword: pwd.newPassword })
  ElMessage.success('密码已修改')
  pwd.oldPassword = ''
  pwd.newPassword = ''
  pwd.confirm = ''
}

onMounted(load)
</script>
