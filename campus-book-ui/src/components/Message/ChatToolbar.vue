<template>
  <div class="toolbar" style="display: flex; justify-content: space-between; align-items: center; width: 100%; margin-bottom: 8px;">

    <div class="left-tools" style="display: flex; align-items: center;">
      <el-upload
          class="tool-uploader"
          action="/system/file/upload"
          :headers="uploadHeaders"
          :data="{ module: 'message' }"
          :show-file-list="false"
          accept="image/*"
          :disabled="isChatDisabled"
          :on-success="(res, file) => handleMediaSuccess(res, file, 4)"
          :before-upload="beforeImageUpload"
      >
        <el-icon class="tool-icon" :class="{'is-disabled': isChatDisabled}" title="发送图片"><Picture /></el-icon>
      </el-upload>

      <el-upload
          class="tool-uploader"
          action="/system/file/upload"
          :headers="uploadHeaders"
          :data="{ module: 'message' }"
          :show-file-list="false"
          accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.zip"
          :disabled="isChatDisabled"
          :on-success="(res, file) => handleMediaSuccess(res, file, 5)"
          :before-upload="beforeFileUpload"
      >
        <el-icon class="tool-icon" :class="{'is-disabled': isChatDisabled}" title="发送文件"><Goods /></el-icon>
      </el-upload>
    </div>

    <div class="right-tools">
      <el-button
          v-if="currentContact?.contactId === 0"
          type="danger" plain size="small"
          :disabled="isChatDisabled || isHumanServiceActive"
          @click="$emit('transfer-human')">
        <el-icon><Service /></el-icon>
        {{ isHumanServiceActive ? '人工服务排队中...' : '转人工服务' }}
      </el-button>
      <el-button type="primary" plain size="small" :disabled="!canSendDiscountCard || isChatDisabled" @click="openExclusiveDialog">
        <el-icon><PriceTag /></el-icon> 专属降价
      </el-button>
      <el-button type="warning" plain size="small" :disabled="!canSendFreightCard || isChatDisabled" @click="openFreightDialog">
        <el-icon><Van /></el-icon> 补充邮费
      </el-button>
    </div>
  </div>

  <el-dialog v-model="exclusiveDialogVisible" title="🏷️ 发起专属购买卡片" width="500px" destroy-on-close append-to-body>
    <el-form label-width="90px" label-position="left">
      <el-form-item label="选择商品" required>
        <el-select v-model="exclusiveForm.bookId" placeholder="请选择我发布的在售商品" style="width: 100%;">
          <el-option v-for="book in myBooks" :key="book.id" :label="`《${book.title}》- 标价: ￥${book.price}`" :value="book.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="专属敲定价" required>
        <el-input-number v-model="exclusiveForm.customPrice" :min="0" :precision="2" :step="1" style="width: 200px;" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="exclusiveDialogVisible = false">取消</el-button>
      <el-button type="primary" @click="submitExclusiveCard">发送专属卡片</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="freightDialogVisible" title="🚚 发起补充运费" width="500px" destroy-on-close append-to-body>
    <el-form label-width="90px" label-position="left">
      <el-form-item label="选择订单" required>
        <el-select v-model="freightForm.orderId" placeholder="请选择需要补邮的订单" style="width: 100%;">
          <el-option
              v-for="order in mySellingOrders"
              :key="order.id"
              :label="`《${order.bookTitle}》- 订单号后四位: ${order.orderSn.slice(-4)}`"
              :value="order.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="补充运费" required>
        <div style="display: flex; flex-direction: column; width: 100%;">
          <el-input-number v-model="freightForm.freightFee" :min="0.01" :precision="2" :step="1" style="width: 200px;" />
          <div style="color: #e6a23c; font-size: 12px; margin-top: 8px; line-height: 1.4;">
            <el-icon><Warning /></el-icon> 注意：此金额将在订单现有运费基础上<strong>累加</strong>。<br/>
            (适用于偏远地区补差价、超重补邮、或结清待谈运费等场景)
          </div>
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="freightDialogVisible = false">取消</el-button>
      <el-button type="warning" @click="submitFreightCard">发送补邮请求</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { Picture, Goods, Service, PriceTag, Van, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'
import { sendMessage } from '@/api/message'

const props = defineProps({
  currentContact: { type: Object, default: null },
  myUserId: { type: [Number, String], required: true },
  myUserInfo: { type: Object, required: true },
  activeOrders: { type: Array, default: () => [] },
  isChatDisabled: { type: Boolean, default: false },
  isHumanServiceActive: { type: Boolean, default: false }
})

// 工具栏负责发消息，发完后把消息体传给父组件让它渲染在列表里
const emit = defineEmits(['message-sent', 'transfer-human'])

const myBooks = ref([])
const exclusiveDialogVisible = ref(false)
const exclusiveForm = ref({ bookId: null, customPrice: 0 })

const freightDialogVisible = ref(false)
const freightForm = ref({ orderId: null, freightFee: 0 })

const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': token.startsWith('Bearer') ? token : `Bearer ${token}` } : {}
})

const beforeImageUpload = (file) => {
  if (props.isChatDisabled) { ElMessage.error('当前状态受限，无法发送图片'); return false }
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isLt5M) ElMessage.error('图片大小不能超过 5MB!')
  return isLt5M
}

const beforeFileUpload = (file) => {
  if (props.isChatDisabled) { ElMessage.error('当前状态受限，无法发送文件'); return false }
  const isLt20M = file.size / 1024 / 1024 < 20
  if (!isLt20M) ElMessage.error('文件大小不能超过 20MB!')
  return isLt20M
}

const fetchMyBooks = async () => {
  if (!props.myUserId) return
  try {
    const res = await request({
      url: `/system/book/user/${props.myUserId}`,
      method: 'get',
      params: { pageNum: 1, pageSize: 100 }
    })
    let rawBooks = res.data.records || res.data || []
    myBooks.value = rawBooks.filter(book => book.status === 1)
  } catch (error) {
    console.warn('拉取书仓失败')
  }
}

const availableDiscountBooks = computed(() => {
  return myBooks.value.filter(book => book.status === 1 && book.stock > 0)
})

const canSendDiscountCard = computed(() => {
  return props.currentContact &&
      props.currentContact.contactId !== 0 &&
      props.myUserInfo.userType !== 1 &&
      availableDiscountBooks.value.length > 0
})

const mySellingOrders = computed(() => {
  return props.activeOrders.filter(order =>
      Number(order.sellerId) === Number(props.myUserId) &&
      order.orderStatus === 0 &&
      order.payStatus === 1 &&
      order.deliveryMethod !== 1
  )
})

const canSendFreightCard = computed(() => mySellingOrders.value.length > 0)

// 商品报价。
const openExclusiveDialog = () => {
  exclusiveForm.value = { bookId: null, customPrice: 0 }
  exclusiveDialogVisible.value = true
}

const submitExclusiveCard = async () => {
  const selectedBook = myBooks.value.find(b => b.id === exclusiveForm.value.bookId)
  if (!selectedBook || exclusiveForm.value.customPrice <= 0) return ElMessage.warning('请选择商品并填写有效价格')

  const payload = {
    toUserId: props.currentContact.contactId,
    content: '[专属特价卡]',
    msgType: 2,
    extData: JSON.stringify({
      bookId: selectedBook.id, bookTitle: selectedBook.title,
      coverImage: selectedBook.coverImage, originalPrice: selectedBook.price,
      customPrice: exclusiveForm.value.customPrice,
      createTime: Date.now(), expireTime: Date.now() + 5 * 60 * 1000, status: 0
    })
  }

  try {
    const res = await sendMessage(payload)
    emit('message-sent', res.data)
    exclusiveDialogVisible.value = false
    ElMessage.success('特价卡已发出')
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

// 运费协商。
const openFreightDialog = () => {
  if (!canSendFreightCard.value) return ElMessage.warning('当前没有卖出的活跃订单，无法发起补交')
  freightForm.value = { orderId: null, freightFee: 0 }
  freightDialogVisible.value = true
}

const submitFreightCard = async () => {
  const selectedOrder = mySellingOrders.value.find(o => o.id === freightForm.value.orderId)
  if (!selectedOrder || freightForm.value.freightFee <= 0) return ElMessage.warning('请选择订单并填写有效邮费')

  const payload = {
    toUserId: props.currentContact.contactId,
    content: '[补充运费卡]',
    msgType: 3,
    extData: JSON.stringify({
      orderId: selectedOrder.id, orderSn: selectedOrder.orderSn,
      bookTitle: selectedOrder.bookTitle, freightFee: freightForm.value.freightFee,
      createTime: Date.now(), expireTime: Date.now() + 5 * 60 * 1000, status: 0
    })
  }

  try {
    const res = await sendMessage(payload)
    emit('message-sent', res.data)
    freightDialogVisible.value = false
    ElMessage.success('邮费补充请求已发出')
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

const handleMediaSuccess = async (res, file, msgType) => {
  if (res.code === 200) {
    try {
      const payload = {
        toUserId: props.currentContact.contactId,
        content: msgType === 4 ? '[图片]' : '[文件]',
        msgType: msgType,
        extData: JSON.stringify({ url: res.data, fileName: file.name })
      }
      const sendRes = await sendMessage(payload)
      emit('message-sent', sendRes.data)
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '消息发送被拦截')
    }
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

onMounted(() => {
  fetchMyBooks()
})
</script>

<style scoped>
.tool-uploader { display: inline-block; margin-right: 10px; }
.tool-icon { font-size: 20px; color: #606266; cursor: pointer; transition: 0.2s; }
.tool-icon:hover { color: #409EFF; }
.tool-icon.is-disabled { color: #c0c4cc; cursor: not-allowed; }
</style>
