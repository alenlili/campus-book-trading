<template>
  <el-dialog
      v-model="dialogVisible"
      :title="dialogConfig.title"
      width="500px"
      destroy-on-close
      append-to-body  @closed="handleClosed"
  >
    <!-- 动态提示栏 -->
    <el-alert
        v-if="dialogConfig.alert"
        :title="dialogConfig.alert"
        type="warning"
        :closable="false"
        style="margin-bottom: 15px;"
    />

    <el-form ref="formRef" :model="formData" :rules="rules" label-width="80px" label-position="top">

      <!-- 仅在申诉时显示关联订单 -->
      <el-form-item v-if="type === 2" label="关联订单号">
        <el-input :value="targetId" disabled />
      </el-form-item>

      <el-form-item :label="dialogConfig.contentLabel" prop="content">
        <el-input
            v-model="formData.content"
            type="textarea"
            :rows="4"
            :placeholder="dialogConfig.placeholder"
        />
      </el-form-item>

      <el-form-item :label="dialogConfig.imageLabel" :prop="type === 1 ? 'images' : ''">
        <el-upload
            action="/system/file/upload"
            :data="{ module: 'feedback' }"
            :headers="uploadHeaders"
            list-type="picture-card"
            :limit="type === 1 ? 2 : 3"
            :file-list="fileList"
            :on-success="handleUploadSuccess"
            :on-remove="handleUploadRemove"
        >
          <el-icon><Plus /></el-icon>
        </el-upload>
        <div class="el-upload__tip">{{ dialogConfig.uploadTip }}</div>
      </el-form-item>

    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" @click="submitForm" :loading="loading">
          {{ dialogConfig.btnText }}
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  // 驱动：0-普通建议, 1-商家申请, 2-订单申诉
  type: { type: Number, required: true },
  targetId: { type: [Number, String], default: null } // 订单ID
})

const emit = defineEmits(['update:modelValue', 'success'])

const dialogVisible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const formRef = ref(null)
const loading = ref(false)
const fileList = ref([])
const finalImageUrls = ref([])

const formData = ref({
  content: '',
  images: ''
})

const uploadHeaders = {
  Authorization: 'Bearer ' + localStorage.getItem('token')
}

const dialogConfig = computed(() => {
  switch (props.type) {
    case 1:
      return {
        title: '🏬 商家入驻申请',
        alert: '认证商家享有发布全新/电子书籍、专享物流包邮等特权。请如实填写信息。',
        contentLabel: '主营类目与资质说明',
        placeholder: '请简述您计划售卖的书籍类型（如：教辅、小说等），以及您的供货渠道优势...',
        imageLabel: '资质材料 (必传)',
        uploadTip: '请上传学生证、进货凭证或授权书（最多2张）',
        btnText: '提交入驻申请'
      }
    case 2:
      return {
        title: '⚖️ 交易申诉',
        alert: '提交申诉后，平台客服将介入调查。期间请保持联系方式畅通。',
        contentLabel: '申诉事由与诉求',
        placeholder: '请详细描述交易过程中遇到的问题（如：实物与描述严重不符、恶意拒收等）...',
        imageLabel: '相关凭证 (选填)',
        uploadTip: '聊天截图或商品照片，最多 3 张',
        btnText: '提交申诉'
      }
      case 3:
      return {
        title: '🚨 违规举报',
        alert: '请客观描述违规情况，恶意举报将影响您的账号信誉。',
        contentLabel: '举报理由',
        placeholder: '请具体说明该条留言存在什么违规行为（如：辱骂、广告、涉黄等）...',
        imageLabel: '截图证据 (选填)',
        uploadTip: '可上传相关截图以便管理员快速核实（最多3张）',
        btnText: '提交举报'
      }
    default:
      return {
        title: '💡 建议与反馈',
        alert: null,
        contentLabel: '问题描述 / 建议内容',
        placeholder: '请详细描述您遇到的Bug或对平台的期望...',
        imageLabel: '截图补充 (选填)',
        uploadTip: '上传报错页面或相关截图有助于我们更快定位问题',
        btnText: '提交反馈'
      }
    case 4:
      return {
        title: '🚨 评价举报',
        alert: '若发现恶意差评、广告引流、泄露隐私或污言秽语，请提交举报。',
        contentLabel: '举报凭证与说明',
        placeholder: '请详细说明该评价的违规点，平台客服将结合订单记录进行核实...',
        imageLabel: '截图补充 (选填)',
        uploadTip: '可上传聊天截图等证明恶意差评的截图（最多3张）',
        btnText: '提交举报'
      }
    case 5:
      return {
        title: '🚨 动态举报',
        alert: '平台严厉打击违规动态，一旦核实将直接删除该动态及所有回复，并惩罚发帖人。',
        contentLabel: '举报理由',
        placeholder: '请详细说明该动态的违规内容（如：引战、涉黄、诈骗广告等）...',
        imageLabel: '截图证据 (选填)',
        uploadTip: '可上传相关截图以便管理员快速定性（最多3张）',
        btnText: '提交举报'
      }
  }
})

// 动态表单校验
const rules = computed(() => {
  return {
    content: [{ required: true, message: '请填写描述内容', trigger: 'blur' }],
    // 商家申请需要上传资质图片。
    images: props.type === 1
        ? [{ required: true, message: '必须上传资质证明材料', trigger: 'change' }]
        : []
  }
})

// 图片上传状态管理
const handleUploadSuccess = (res) => {
  if (res.code === 200) {
    finalImageUrls.value.push(res.data)
    formData.value.images = finalImageUrls.value.join(',')
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

const handleUploadRemove = (uploadFile) => {
  const targetUrl = uploadFile.response?.data || uploadFile.url
  if (!targetUrl) return
  finalImageUrls.value = finalImageUrls.value.filter(url => !url.includes(targetUrl))
  formData.value.images = finalImageUrls.value.join(',')
}

// 提交总线
const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return

    loading.value = true
    try {
      await request.post('/system/feedback/submit', {
        type: props.type,
        targetId: props.targetId,
        content: formData.value.content,
        images: formData.value.images
      })

      ElMessage.success('提交成功！')
      emit('success') // 通知父组件
      dialogVisible.value = false
    } catch (e) {
      ElMessage.error('提交异常')
    } finally {
      loading.value = false
    }
  })
}

// 清理沙盒
const handleClosed = () => {
  if (formRef.value) formRef.value.resetFields()
  formData.value.content = ''
  formData.value.images = ''
  fileList.value = []
  finalImageUrls.value = []
}
</script>
