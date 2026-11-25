<template>
  <div class="uploader">
    <div class="list">
      <div v-for="(url, i) in urls" :key="url + i" class="thumb">
        <img :src="url" alt="" />
        <span class="del" @click="remove(i)">×</span>
      </div>
      <div v-if="urls.length < max" class="add" @click="pick">
        <el-icon><Plus /></el-icon>
        <span>上传</span>
      </div>
    </div>
    <input ref="fileRef" type="file" accept="image/*" :multiple="multiple" style="display: none" @change="onFile" />
    <div class="tiny muted" style="margin-top: 6px">
      支持 jpg / png / webp，单张不超过 20MB；上传后地址保存为 /uploads/ 相对路径
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { uploadFile } from '@/api'

/**
 * 图片上传组件：所有图片字段都走这里，禁止外链
 * v-model 可以是字符串（单图）或数组（多图），由 multiple 决定
 */
const props = defineProps({
  modelValue: { type: [String, Array], default: '' },
  multiple: { type: Boolean, default: true },
  max: { type: Number, default: 6 },
  bizType: { type: String, default: 'goods' }
})
const emit = defineEmits(['update:modelValue'])

const fileRef = ref(null)
const uploading = ref(false)

const urls = computed(() => {
  if (Array.isArray(props.modelValue)) return props.modelValue.filter(Boolean)
  return props.modelValue ? [props.modelValue] : []
})

function pick() {
  fileRef.value && fileRef.value.click()
}

async function onFile(e) {
  const files = Array.from(e.target.files || [])
  if (!files.length) return
  uploading.value = true
  try {
    const next = [...urls.value]
    for (const f of files) {
      if (next.length >= props.max) break
      const fd = new FormData()
      fd.append('file', f)
      fd.append('bizType', props.bizType)
      const res = await uploadFile(fd)
      next.push(res.url)
    }
    emit('update:modelValue', props.multiple ? next : next[0] || '')
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

function remove(i) {
  const next = [...urls.value]
  next.splice(i, 1)
  emit('update:modelValue', props.multiple ? next : '')
  ElMessage.success('已移除')
}
</script>

<style scoped>
.list { display: flex; flex-wrap: wrap; gap: 8px; }
.thumb { position: relative; width: 84px; height: 64px; border-radius: 8px; overflow: hidden; border: 1px solid var(--border); }
.thumb img { width: 100%; height: 100%; object-fit: cover; display: block; }
.thumb .del {
  position: absolute; right: 2px; top: 2px; width: 16px; height: 16px; border-radius: 50%;
  background: rgba(0, 0, 0, 0.55); color: #fff; font-size: 12px; line-height: 15px; text-align: center; cursor: pointer;
}
.add {
  width: 84px; height: 64px; border: 1px dashed var(--border); border-radius: 8px;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  gap: 2px; color: var(--muted); font-size: 12px; cursor: pointer; background: #fdfaf5;
}
.add:hover { border-color: var(--primary); color: var(--primary); }
</style>
