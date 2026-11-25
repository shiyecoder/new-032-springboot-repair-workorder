<template>
  <div class="card">
    <div class="card-head">
      <h3>师傅管理</h3>
      <div class="row">
        <el-select v-model="applianceType" class="filter-select" clearable placeholder="按技能筛选" @change="load">
          <el-option v-for="a in APPLIANCES" :key="a" :label="a" :value="a" />
        </el-select>
        <el-input v-model="keyword" class="filter-input" placeholder="姓名 / 电话" clearable @keyup.enter="load" />
        <el-button type="primary" size="small" @click="load">查询</el-button>
        <el-button type="success" size="small" @click="openAdd">新增师傅</el-button>
      </div>
    </div>

    <el-table :data="rows" v-loading="loading" empty-text="暂无师傅">
      <el-table-column label="师傅" min-width="150">
        <template #default="{ row }">
          <div class="row" style="gap: 8px">
            <span class="avatar-ini">{{ row.name[0] }}</span>
            <div>
              <div style="font-size: 13.5px; font-weight: 600">{{ row.name }}</div>
              <div class="tiny muted mono">{{ row.phone }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="技能" min-width="180">
        <template #default="{ row }">
          <el-tag v-for="s in row.skills.split(',')" :key="s" size="small" effect="plain" style="margin-right: 4px">
            {{ s }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="服务区域" min-width="160">
        <template #default="{ row }">
          <span class="tiny">{{ row.serviceArea }}</span>
        </template>
      </el-table-column>
      <el-table-column label="在手单量" width="104" align="center">
        <template #default="{ row }">
          <span class="mono" :class="row.inHandCount >= 3 ? 'low' : ''">{{ row.inHandCount }}</span>
        </template>
      </el-table-column>
      <el-table-column label="累计完成" width="104" align="center">
        <template #default="{ row }"><span class="mono">{{ row.finishCount }}</span></template>
      </el-table-column>
      <el-table-column label="评分" width="122">
        <template #default="{ row }">
          <el-rate :model-value="Number(row.rating)" disabled size="small" allow-half />
        </template>
      </el-table-column>
      <el-table-column label="状态" width="96">
        <template #default="{ row }">
          <el-tag size="small" :type="row.onDuty === 1 ? 'success' : 'info'">
            {{ row.onDuty === 1 ? '在岗' : '休假' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button
            link
            :type="row.onDuty === 1 ? 'warning' : 'success'"
            size="small"
            @click="onDuty(row)"
          >{{ row.onDuty === 1 ? '安排休假' : '恢复在岗' }}</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <el-dialog v-model="visible" :title="form.id ? '编辑师傅' : '新增师傅'" width="520px">
    <el-form :model="form" label-width="88px">
      <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
      <el-form-item label="电话"><el-input v-model="form.phone" /></el-form-item>
      <el-form-item label="技能">
        <el-select v-model="skillList" multiple style="width: 100%" placeholder="可多选，派单按技能匹配">
          <el-option v-for="a in APPLIANCES" :key="a" :label="a" :value="a" />
        </el-select>
      </el-form-item>
      <el-form-item label="服务区域">
        <el-select v-model="areaList" multiple style="width: 100%">
          <el-option v-for="a in AREAS" :key="a" :label="a" :value="a" />
        </el-select>
      </el-form-item>
      <el-form-item label="在岗">
        <el-switch v-model="form.onDuty" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTechnicians, saveTechnician, toggleDuty } from '@/api'
import { APPLIANCES, AREAS } from '@/utils/format'

const rows = ref([])
const loading = ref(false)
const keyword = ref('')
const applianceType = ref(null)
const visible = ref(false)
const skillList = ref([])
const areaList = ref([])
const form = reactive({ id: null, name: '', phone: '', onDuty: 1 })

async function load() {
  loading.value = true
  try {
    rows.value = (await getTechnicians({ keyword: keyword.value, applianceType: applianceType.value })) || []
  } finally {
    loading.value = false
  }
}

function openAdd() {
  Object.assign(form, { id: null, name: '', phone: '', onDuty: 1 })
  skillList.value = []
  areaList.value = []
  visible.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, name: row.name, phone: row.phone, onDuty: row.onDuty })
  skillList.value = row.skills ? row.skills.split(',') : []
  areaList.value = row.serviceArea ? row.serviceArea.split(',') : []
  visible.value = true
}

async function submit() {
  if (!form.name || !skillList.value.length) {
    ElMessage.warning('姓名与技能不能为空')
    return
  }
  await saveTechnician({
    ...form,
    skills: skillList.value.join(','),
    serviceArea: areaList.value.join(','),
    rating: undefined,
    finishCount: undefined
  })
  ElMessage.success('已保存')
  visible.value = false
  load()
}

async function onDuty(row) {
  try {
    await ElMessageBox.confirm(
      row.onDuty === 1 ? `确认安排「${row.name}」休假？派单时将不再推荐。` : `确认「${row.name}」恢复在岗？`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  await toggleDuty(row.id)
  ElMessage.success('已更新')
  load()
}

onMounted(load)
</script>

<style scoped>
.avatar-ini {
  width: 32px; height: 32px; border-radius: 50%; display: grid; place-items: center;
  background: var(--primary-soft); color: var(--primary); font-size: 13px; font-weight: 600;
}
</style>
