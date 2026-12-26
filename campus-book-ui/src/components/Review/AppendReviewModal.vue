<template>
  <el-dialog
      v-model="visible"
      title="追加评价与图片编辑"
      width="450px"
      center
      destroy-on-close
  >
    <div class="append-modal-content">
      <el-alert
          title="追评发布后不可修改。你可以补充或修改最多 3 张图片。"
          type="info"
          show-icon
          :closable="false"
          style="margin-bottom: 20px;"
      />

      <el-form :model="form" :rules="rules" ref="formRef">
        <!-- 文字追加区 -->
        <el-form-item prop="appendContent">
          <el-input
              v-model="form.appendContent"
              type="textarea"
              :rows="4"
              resize="vertical"
              placeholder="使用一段时间后，感觉怎么样？（最多200字）"
              maxlength="200"
              show-word-limit
          />
        </el-form-item>

        <el-form-item>
          <el-upload
              class="review-uploader"
              action="/system/file/upload?module=review"
              :headers="uploadHeaders"
              list-type="picture-card"
              :limit="3"
              :file-list="existingFileList"
              :on-success="handleImageSuccess"
              :on-remove="handleImageRemove"
              :before-upload="beforeImageUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div style="font-size: 12px; color: #909399; margin-top: 5px; line-height: 1.2;">
            最多保留 3 张图片。保存后，移除的图片将不再显示。
          </div>
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <span class="dialog-footer">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" @click="submit" :loading="submitLoading">提交追评</el-button>
      </span>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { appendReviewApi } from '@/api/review'

const visible = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

const currentReviewId = ref(null)

const form = reactive({
  appendContent: ''
})

const rules = {
  appendContent: [
    { required: true, message: '追评内容不能为空', trigger: 'blur' },
    { min: 5, message: '多写一点吧，至少5个字', trigger: 'blur' }
  ]
}

// 状态：存放现有图片和最终拼接的 URL
const existingFileList = ref([])
const finalImageUrls = ref([])

// 动态获取 Token
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': token.startsWith('Bearer') ? token : `Bearer ${token}` } : {}
})

// open 方法大升级：现在接收整个 reviewData 对象，而不仅仅是 ID
const open = (reviewData) => {
  currentReviewId.value = reviewData.id
  form.appendContent = ''

  // 清空历史状态
  existingFileList.value = []
  finalImageUrls.value = []

  // 回显旧图片
  if (reviewData.images) {
    const urls = reviewData.images.split(',')
    finalImageUrls.value = [...urls]

    // 组装 el-upload 需要的回显格式
    existingFileList.value = urls.map((url, index) => {
      return {
        name: `image_${index}.jpg`,
        url: url,
        response: { data: url } // 伪装 response，方便删除时能取到相对路径
      }
    })
  }

  visible.value = true
}

// 图片上传成功
const handleImageSuccess = (res) => {
  if (res.code === 200) {
    finalImageUrls.value.push(res.data)
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

// 这里只改待提交的图片列表，取消编辑时要保留原图。
const handleImageRemove = (uploadFile) => {
  const targetUrl = uploadFile.response?.data
  if (targetUrl) {
    finalImageUrls.value = finalImageUrls.value.filter(url => url !== targetUrl)
  }
}

const beforeImageUpload = (file) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/webp'
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) ElMessage.error('只能上传 JPG/PNG/WEBP 格式图片!')
  if (!isLt2M) ElMessage.error('图片大小不能超过 2MB!')
  return isImage && isLt2M
}

const emit = defineEmits(['success'])

const submit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitLoading.value = true
    try {
      await appendReviewApi({
        reviewId: currentReviewId.value,
        appendContent: form.appendContent,
        images: finalImageUrls.value.join(',') // 保留原图与新上传图片的顺序
      })
      ElMessage.success('追评发布成功！')
      visible.value = false
      emit('success')
    } catch (error) {
      ElMessage.error(error.response?.data?.msg || '追评失败')
    } finally {
      submitLoading.value = false
    }
  })
}

defineExpose({ open })
</script>

<style scoped>
/* 压缩上传框尺寸 */
:deep(.el-upload--picture-card) {
  width: 80px;
  height: 80px;
  line-height: 80px;
}
:deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 80px;
  height: 80px;
}
</style>
