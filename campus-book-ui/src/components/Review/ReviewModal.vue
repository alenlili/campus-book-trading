<template>
  <el-dialog
      v-model="visible"
      :title="dialogTitle"
      width="500px"
      center
      destroy-on-close
  >
    <div class="review-modal-content">
      <el-alert
          :title="orderContext.singleSidedReview ? '提交后立即公开。' : '双方互评后立即公开，单方评价满 7 天自动公开。'"
          type="warning"
          show-icon
          :closable="false"
          style="margin-bottom: 20px;"
      />

      <el-form :model="form" :rules="rules" ref="formRef" label-width="90px">

        <!-- 综合星级评分(必填) -->
        <el-form-item label="综合评分" prop="score">
          <el-rate
              v-model="form.score"
              :colors="['#99A9BF', '#F7BA2A', '#FF9900']"
              allow-half
              show-text
              :texts="['极差', '较差', '一般', '良好', '极好']"
          />
        </el-form-item>

        <!-- 物流评分(按需渲染：只有买家评价且卖家是一手商家时才显示) -->
        <el-form-item
            v-if="orderContext.sellerType === 'official' && orderContext.evaluateRole === 1"
            label="物流速度"
            prop="logisticsScore"
        >
          <el-rate v-model="form.logisticsScore" allow-half show-score />
        </el-form-item>

        <!-- 文字内容输入区 -->
        <el-form-item label="文字评价" prop="content">
          <el-input
              v-model="form.content"
              type="textarea"
              :rows="4"
              placeholder="说说您的交易体验，为其他同学提供参考..."
              maxlength="200"
              show-word-limit
          />
        </el-form-item>

        <el-form-item label="晒个图吧">
          <el-upload
              class="review-uploader"
              action="/system/file/upload"
              :data="{ module: 'review' }"
              :headers="uploadHeaders"
              list-type="picture-card"
              :limit="3"
              :on-success="handleImageSuccess"
              :before-upload="beforeImageUpload"
              :on-remove="handleImageRemove"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">最多上传 3 张图片，单张不超过 2MB</div>
        </el-form-item>

      </el-form>
    </div>

    <!-- 底部操作区 -->
    <template #footer>
      <div class="dialog-footer">
        <el-button @click="visible = false">暂时不评</el-button>
        <el-button type="primary" @click="submit" :loading="submitLoading">提交评价</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { submitReviewApi } from '@/api/review'

// 控制弹窗显示隐藏的内部状态
const visible = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

// 缓存父组件传进来的订单上下文数据
const orderContext = ref({
  orderId: null,
  evaluateRole: 1, // 1: 买家评卖家, 2: 卖家评买家
  sellerType: 'c2c',
  singleSidedReview: false
})

// 存放已经上传成功的图片相对路径数组
const uploadedImageList = ref([])

// 评价表单的数据模型
const form = reactive({
  score: 5,
  logisticsScore: 5,
  content: '',
  images: '' // 最终提交给后端的是逗号拼接的字符串
})

// 表单前端校验规则
const rules = {
  score: [{ required: true, message: '请打出综合评分', trigger: 'change' }]
}

// 动态计算弹窗标题
const dialogTitle = computed(() => {
  return orderContext.value.evaluateRole === 1 ? '评价卖家与商品' : '评价买家'
})

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': token.startsWith('Bearer') ? token : `Bearer ${token}` } : {}
})

const open = (context) => {
  // 弹窗由不同订单共用，每次打开都要清空上一单的评分和图片。
  orderContext.value = { ...context }
  form.score = 5
  form.logisticsScore = 5
  form.content = ''
  form.images = ''
  uploadedImageList.value = []

  // 唤起弹窗
  visible.value = true
}

// 图片上传前的尺寸与格式校验
const beforeImageUpload = (file) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/webp'
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) ElMessage.error('只能上传 JPG/PNG/WEBP 格式的图片!')
  if (!isLt2M) ElMessage.error('图片大小不能超过 2MB!')
  return isImage && isLt2M
}

// 图片上传成功后的回调处理
const handleImageSuccess = (res, file) => {
  if (res.code === 200) {
    uploadedImageList.value.push(res.data)
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

// 删除已选图片的回调处理
const handleImageRemove = (uploadFile) => {
  // 从本地数组中剥离被删除的图片路径
  if (uploadFile.response && uploadFile.response.data) {
    uploadedImageList.value = uploadedImageList.value.filter(url => url !== uploadFile.response.data)
  }
}

const emit = defineEmits(['success'])

// 执行最终提交
const submit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return

    submitLoading.value = true
    try {
      // 组装最终发给后端的数据
      const payload = {
        orderId: orderContext.value.orderId,
        score: form.score,
        // 只有在卖家为一手商家且当前视角为买家时，才传递物流评分
        logisticsScore: (orderContext.value.sellerType === 'official' && orderContext.value.evaluateRole === 1) ? form.logisticsScore : null,
        content: form.content,
        // 将图片数组转化为逗号拼接的字符串
        images: uploadedImageList.value.join(',')
      }

      await submitReviewApi(payload)
      ElMessage.success('评价提交成功！')
      visible.value = false // 关闭弹窗
      emit('success') // 通知父组件刷新订单列表状态
    } catch (error) {
      ElMessage.error(error.response?.data?.msg || '评价失败')
    } finally {
      submitLoading.value = false
    }
  })
}

// 暴露 open 方法使其对外可见
defineExpose({
  open
})
</script>

<style scoped>
.review-modal-content {
  padding: 0 10px;
}
.upload-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.2;
  margin-top: 5px;
}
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
