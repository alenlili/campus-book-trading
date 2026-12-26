<template>
  <el-card class="publisher-card" shadow="never">
    <el-input
        v-model="postForm.title"
        placeholder="给你的动态起个标题吧..."
        maxlength="50"
        style="margin-bottom: 10px;"
        input-style="font-weight: bold; border: none; font-size: 16px;"
    />
    <el-input
        v-model="postForm.content"
        type="textarea"
        :rows="3"
        placeholder="分享此刻的想法..."
        maxlength="1000"
        show-word-limit
        resize="none"
        input-style="border: none;"
    />

    <div class="image-uploader-wrapper" style="margin-top: 15px;">
      <el-upload
          ref="uploadRef"
          action="/system/file/upload"
          list-type="picture-card"
          :data="{ module: 'post' }"
          :headers="uploadHeaders"  :before-upload="beforeImageUpload"
          :on-success="handleImageSuccess"
          :on-remove="handleImageRemove"
          multiple
      >
        <el-icon><Plus /></el-icon>
      </el-upload>
    </div>

    <div style="display: flex; justify-content: flex-end; margin-top: 15px;">
      <el-button type="primary" round :loading="submitting" @click="submitPost" style="padding: 0 30px;">
        发布动态
      </el-button>
    </div>
  </el-card>
</template>

<script setup>
import {ref, reactive, computed} from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const emit = defineEmits(['refresh'])

const submitting = ref(false)
const uploadRef = ref(null) // 用于清空组件内的图片缩略图
const uploadedImageList = ref([]) // 本地维护的图片数组

const postForm = reactive({
  title: '',
  content: '',
  images: ''
})

const beforeImageUpload = (file) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/webp'
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) ElMessage.error('只能上传 JPG/PNG/WEBP 格式的图片!')
  if (!isLt2M) ElMessage.error('图片大小不能超过 2MB!')
  return isImage && isLt2M
}

const handleImageSuccess = (res, file) => {
  if (res.code === 200) {
    uploadedImageList.value.push(res.data)
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

const handleImageRemove = (uploadFile) => {
  // 从本地数组中剥离被删除的图片路径
  if (uploadFile.response && uploadFile.response.data) {
    uploadedImageList.value = uploadedImageList.value.filter(url => url !== uploadFile.response.data)
  }
}

const props = defineProps({
  communityId: { type: [Number, String], required: true }
})

const submitPost = async () => {
  if (!postForm.title.trim() || !postForm.content.trim()) {
    return ElMessage.warning('标题和内容都要写哦')
  }

  submitting.value = true

  postForm.communityId = props.communityId
  postForm.images = uploadedImageList.value.join(',')

  try {
    await request.post('/system/post/add', postForm)
    ElMessage.success('发布成功！')

    postForm.title = ''
    postForm.content = ''
    postForm.images = ''
    uploadedImageList.value = []
    if (uploadRef.value) uploadRef.value.clearFiles()

    emit('refresh')
  } catch (e) {
    ElMessage.error('发布失败')
  } finally {
    submitting.value = false
  }
}

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': token.startsWith('Bearer') ? token : `Bearer ${token}` } : {}
})
</script>

<style scoped>
.publisher-card { border-radius: 12px; margin-bottom: 20px; border: 1px solid #ebeef5; }
:deep(.el-textarea__inner), :deep(.el-input__inner) { box-shadow: none !important; padding: 0; }
</style>
