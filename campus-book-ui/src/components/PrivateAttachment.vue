<template>
  <div v-if="isFile" class="attachment">
    <el-icon size="24" color="#909399"><Document /></el-icon>
    <div class="file-info">
      <div class="file-name" :title="name">{{ name }}</div>
      <el-button link type="primary" size="small" :loading="busy" @click="download">点击下载</el-button>
    </div>
  </div>
  <el-image v-else-if="preview" :src="preview" :preview-src-list="[preview]"
            preview-teleported fit="cover" :class="feedbackId ? 'evidence' : 'chat-image'" />
  <span v-else>{{ error ? '图片不可用' : '读取图片中…' }}</span>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Document } from '@element-plus/icons-vue'

const props = defineProps({
  message: Object,
  feedbackId: Number,
  index: { type: Number, default: 0 }
})
const preview = ref('')
const busy = ref(false)
const error = ref(false)
const isFile = computed(() => props.message?.msgType === 5)
const url = computed(() => props.feedbackId
  ? `/system/file/feedback/${props.feedbackId}/${props.index}`
  : `/system/file/message/${props.message.id}`)
const name = computed(() => {
  try {
    const ext = props.message.extData
    return (typeof ext === 'string' ? JSON.parse(ext) : ext)?.fileName || '文件'
  } catch { return '文件' }
})

async function load(path, signal) {
  const token = localStorage.getItem('token')
  if (!token) throw new Error('请先登录')
  const response = await fetch(path, { headers: { Authorization: `Bearer ${token}` }, signal })
  if (!response.ok || response.headers.get('Content-Type')?.includes('application/json')) {
    throw new Error('附件已失效或无权访问')
  }
  return response
}

// 私信和申诉附件按业务编号读取，切换会话时释放上一个预览地址。
watch([url, isFile], async ([path, file], _, onCleanup) => {
  if (file) return
  const controller = new AbortController()
  error.value = false
  onCleanup(() => {
    controller.abort()
    if (preview.value) URL.revokeObjectURL(preview.value)
    preview.value = ''
  })
  try {
    const response = await load(path, controller.signal)
    const blob = await response.blob()
    if (!controller.signal.aborted) preview.value = URL.createObjectURL(blob)
  } catch {
    if (!controller.signal.aborted) error.value = true
  }
}, { immediate: true })

async function download() {
  busy.value = true
  try {
    const response = await load(url.value)
    const suffix = response.headers.get('Content-Disposition')?.match(/\.([a-z0-9]+)"?$/i)?.[1]
    const anchor = document.createElement('a')
    anchor.href = URL.createObjectURL(await response.blob())
    anchor.download = suffix ? `${name.value.replace(/\.[^.]+$/, '')}.${suffix}` : '附件'
    anchor.click()
    setTimeout(() => URL.revokeObjectURL(anchor.href), 30000)
  } catch (e) {
    ElMessage.error(e.message || '附件下载失败')
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
.attachment { display: flex; align-items: center; gap: 10px; padding: 10px; background: #fff; border-radius: 8px; }
.file-info { display: flex; align-items: flex-start; flex-direction: column; min-width: 0; }
.file-name { max-width: 180px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; color: #303133; font-size: 13px; margin-bottom: 4px; }
.chat-image { max-width: 200px; border-radius: 8px; }
.evidence { width: 40px; height: 40px; border-radius: 4px; }
</style>
