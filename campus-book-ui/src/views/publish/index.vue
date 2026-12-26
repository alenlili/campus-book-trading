<template>
  <div class="publish-container">
    <div class="page-top-bar">
      <el-button link @click="handleSmartBack" class="back-btn">
        <el-icon size="18"><ArrowLeft /></el-icon> <span style="font-size: 15px; margin-left: 5px;">返回</span>
      </el-button>
    </div>

    <el-card class="publish-card" shadow="hover">
      <template #header>
        <div class="card-header">
          <span style="font-size: 18px; font-weight: bold;">📚 {{ isEditMode ? '编辑商品' : '发布我的闲置 / 教材' }}</span>
        </div>
      </template>

      <div v-if="myStatus === 1" style="margin-bottom: 20px;">
        <el-alert title="账号异常：您的账号处于封禁状态，无法发布或编辑商品" type="error" show-icon :closable="false" />
      </div>

      <el-form :model="bookForm" :rules="rules" ref="publishForm" label-width="100px">

        <el-form-item label="ISBN 编号" prop="isbn">
          <div style="display: flex; gap: 10px; width: 100%;">
            <el-input v-model="bookForm.isbn" placeholder="输入书籍背面13位ISBN码，例如: 9787115545635" :disabled="myStatus === 1" />
            <el-button type="warning" plain @click="handleIsbnRecognize" :loading="isbnLoading" :disabled="!bookForm.isbn || myStatus === 1">
              🔍 智能识别
            </el-button>
          </div>
          <div class="el-upload__tip" style="margin-top: 0;">一键填入书名、作者与封面，省时省力！</div>
        </el-form-item>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="书籍名称" prop="title">
              <el-input v-model="bookForm.title" placeholder="例如：高等数学（第七版）" :disabled="myStatus === 1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="作者" prop="author">
              <el-input v-model="bookForm.author" placeholder="例如：同济大学数学系" :disabled="myStatus === 1" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="现价 (元)" prop="price">
              <el-input-number v-model="bookForm.price" :min="0" :precision="2" :step="1" style="width: 100%" :disabled="myStatus === 1" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="原价 (元)" prop="originalPrice">
              <el-input-number v-model="bookForm.originalPrice" :min="0" :precision="2" :step="1" style="width: 100%" :disabled="myStatus === 1" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="运费设置" prop="shippingType" v-if="bookForm.isElectronic === 0 && bookForm.deliverySupport !== 1">
          <el-radio-group v-model="bookForm.shippingType" @change="handleShippingChange" :disabled="myStatus === 1">
            <el-radio :value="0">包邮</el-radio>
            <el-radio :value="1">固定运费</el-radio>
            <el-radio :value="2" :disabled="isOfficialSeller">运费待谈</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="运费金额" prop="freightFee" v-if="bookForm.shippingType === 1 && bookForm.deliverySupport !== 1">
          <el-input-number v-model="bookForm.freightFee" :min="0.01" :precision="2" :step="1" placeholder="请输入运费金额" :disabled="myStatus === 1" />
        </el-form-item>

        <el-form-item v-if="isOfficialSeller && bookForm.isElectronic === 0" label="库存数量" prop="stock">
          <el-input-number v-model="bookForm.stock" :min="isEditMode ? 0 : 1" :max="99999" :disabled="myStatus === 1" />
        </el-form-item>

        <el-form-item v-if="isOfficialSeller" label="商品类型" prop="isElectronic" required>
          <el-radio-group v-model="bookForm.isElectronic" :disabled="myStatus === 1 || isEditMode">
            <el-radio :value="0">实体书</el-radio>
            <el-radio :value="1">电子书/资料</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="交付方式" prop="deliverySupport" v-if="bookForm.isElectronic === 0" required>
          <el-radio-group v-model="bookForm.deliverySupport" :disabled="myStatus === 1">
            <el-radio :value="0">仅邮寄</el-radio>
            <el-radio :value="1">仅面交</el-radio>
            <el-radio :value="2">均可</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="资源/资料" prop="fileUrl" v-if="bookForm.isElectronic === 1" required>
          <div style="display: flex; flex-direction: column; gap: 10px; width: 100%;">
            <el-input v-model="bookForm.fileUrl" placeholder="可填入网盘链接及提取码，或使用下方按钮直接上传文件..." type="textarea" :rows="2" :disabled="myStatus === 1" />

            <el-upload
                action="/system/file/upload"
                :data="{ module: 'ebook' }"
                :headers="uploadHeaders"
                :show-file-list="false"
                :disabled="myStatus === 1"
                :on-success="handleEbookSuccess"
                :before-upload="beforeEbookUpload"
            >
              <el-button type="success" plain size="small" :disabled="myStatus === 1">
                <el-icon style="margin-right: 5px;"><Upload /></el-icon> 直传文件至服务器
              </el-button>
              <template #tip>
                <div class="el-upload__tip" style="line-height: 1.2;">支持 PDF/ZIP/DOC 格式，最大 50MB。<br/>上传成功后将自动覆写上方输入框作为发货凭证。</div>
              </template>
            </el-upload>
          </div>
        </el-form-item>

        <el-form-item label="书籍分类" prop="categoryId">
          <el-select v-model="bookForm.categoryId" placeholder="请等待分类加载..." style="width: 100%" :loading="categoryLoading" :disabled="myStatus === 1">
            <el-option v-for="item in categoryList" :key="item.id" :label="item.name" :value="item.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="书籍封面" prop="coverImage">
          <el-upload
              class="avatar-uploader"
              action="/system/file/upload"
              :data="{ module: 'book' }"
              :headers="uploadHeaders"
              :show-file-list="false"
              :disabled="myStatus === 1"
              :on-success="handleCoverSuccess"
              :before-upload="beforeUpload"
          >
            <img v-if="bookForm.coverImage" :src="fullImageUrl" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="el-upload__tip" style="line-height: 1.2;">只能上传1张作为封面。<br/>修改将自动覆盖原图。</div>
        </el-form-item>

        <el-form-item label="书籍详情" prop="description">
          <el-input
              v-model="bookForm.description"
              type="textarea"
              :rows="4"
              :disabled="myStatus === 1"
              placeholder="请详细描述书籍的新旧程度、是否有笔记折痕等，增加买家信任度哦！"
          />
        </el-form-item>

        <el-form-item label="书籍实拍" prop="detailImages">
          <el-upload
              action="/system/file/upload"
              :data="{ module: 'book' }"
              :headers="uploadHeaders"
              list-type="picture-card"
              :limit="5"
              :file-list="detailFileList"
              :disabled="myStatus === 1"
              :on-success="handleDetailSuccess"
              :on-remove="handleDetailRemove"
              :before-upload="beforeUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="el-upload__tip" style="line-height: 1.2;">最多上传5张。<br/>（展示目录、笔记、折损等）</div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="submitPublish" :loading="loading" size="large" style="width: 200px" :disabled="myStatus === 1">
            {{ isEditMode ? '保 存 修 改' : '立 即 发 布' }}
          </el-button>
          <el-button size="large" @click="resetForm" :disabled="myStatus === 1">清 空</el-button>
        </el-form-item>

      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted ,watch} from 'vue'
import {ArrowLeft, Plus, Upload} from '@element-plus/icons-vue'
import { publishBook, getBookDetail } from '@/api/book'
import { getCategoryList } from '@/api/category'
import { ElMessage } from 'element-plus'
import { useRouter, useRoute } from 'vue-router'
import request from '@/utils/request'
import { destroyFileApi } from '@/api/file'
import { getUserInfo } from '@/api/user'

const router = useRouter()
const route = useRoute()

const publishForm = ref(null)
const loading = ref(false)
const categoryLoading = ref(false)
const categoryList = ref([])
const isEditMode = ref(false)
const detailFileList = ref([])
const finalDetailUrls = ref([]) // 提交时只使用图片路径
const myStatus = ref(0)
const isbnLoading = ref(false)

const isOfficialSeller = computed(() => {
  const infoStr = localStorage.getItem('userInfo')
  if (!infoStr) return false
  try {
    const user = JSON.parse(infoStr)
    return Number(user.userType) === 1
  } catch (e) { return false }
})

const bookForm = ref({
  id: null,
  isbn: '',
  title: '',
  author: '',
  categoryId: null,
  price: 0,
  originalPrice: 0,
  description: '',
  coverImage: '',
  detailImages: '',
  stock: 1,
  isElectronic: 0,
  deliverySupport: isOfficialSeller.value ? 0 : 2, // 官方卖家默认快递，个人卖家默认支持快递和面交
  fileUrl: '',
  shippingType: 0,
  freightFee: 0.00
})

const token = localStorage.getItem('token')
const uploadHeaders = {
  Authorization: 'Bearer ' + token
}

const fullImageUrl = computed(() => {
  if (bookForm.value.coverImage) {
    if (bookForm.value.coverImage.startsWith('http')) {
      return bookForm.value.coverImage
    }
    return bookForm.value.coverImage
  }
  return ''
})

const rules = {
  title: [{ required: true, message: '请输入书籍名称', trigger: 'blur' }],
  price: [{ required: true, message: '请设置价格', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择书籍分类', trigger: 'change' }],
  freightFee: [
    {
      validator: (rule, value, callback) => {
        if (bookForm.value.shippingType === 1 && (!value || value <= 0)) {
          callback(new Error('选择固定运费时，金额必须大于 0'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

onMounted(async () => {
  let currentUserId = null
  const infoStr = localStorage.getItem('userInfo')
  if (infoStr) {
    try { currentUserId = JSON.parse(infoStr).userId } catch (e) {}
  }
  categoryLoading.value = true
  try {
    const catRes = await getCategoryList()
    categoryList.value = catRes.data
  } catch (error) {F
    ElMessage.error('分类加载失败')
  } finally {
    categoryLoading.value = false
  }

  const bookId = route.query.id
  if (bookId) {
    isEditMode.value = true
    try {
      const res = await getBookDetail(bookId)
      const data = res.data
      bookForm.value.id = data.id
      bookForm.value.isbn = data.isbn || ''
      bookForm.value.title = data.title
      bookForm.value.author = data.author
      bookForm.value.categoryId = data.categoryId
      bookForm.value.price = data.price
      bookForm.value.originalPrice = data.originalPrice
      bookForm.value.description = data.description
      bookForm.value.coverImage = data.coverImage
      bookForm.value.detailImages = data.detailImages || ''
      bookForm.value.shippingType = data.shippingType || 0
      bookForm.value.freightFee = data.freightFee || 0

      if (data.detailImages) {
        const urls = data.detailImages.split(',')
        finalDetailUrls.value = [...urls]
        detailFileList.value = urls.map((url, index) => ({
          name: `detail_${index}.jpg`,
          url: url,
          response: { data: url } // 与新上传的图片共用删除逻辑
        }))
      }
      bookForm.value.originalStock = data.stock
      bookForm.value.stock = data.stock ?? 0
      bookForm.value.deliverySupport = data.deliverySupport ?? 2
      bookForm.value.isElectronic = data.isElectronic ?? 0
      bookForm.value.fileUrl = data.fileUrl || ''
    } catch (e) {
      ElMessage.error('获取商品信息失败')
    }
  }
})

watch(() => bookForm.value.isElectronic, (newVal) => {
  if (isEditMode.value) return
  if (newVal === 1) {
    bookForm.value.deliverySupport = null
    bookForm.value.shippingType = 0
    bookForm.value.freightFee = 0
    bookForm.value.stock = 99999
  } else {
    bookForm.value.deliverySupport = isOfficialSeller.value ? 0 : 2
    // 切回实体书时重置库存，避免沿用电子书的数量。
    bookForm.value.stock = 1
  }
})

const handleIsbnRecognize = async () => {
  const isbn = bookForm.value.isbn.trim()
  if (!isbn) return ElMessage.warning('请输入ISBN码')

  isbnLoading.value = true
  try {
    const res = await request.get(`/system/book/isbn/${isbn}`)
    if (res.code === 200 && res.data) {
      const bookData = res.data

      bookForm.value.title = bookData.title || bookForm.value.title
      bookForm.value.author = bookData.author || bookForm.value.author
      bookForm.value.description = bookData.description || bookForm.value.description

      if (bookData.originalPrice) {
        bookForm.value.originalPrice = bookData.originalPrice
      }

      if (bookData.coverImage && !bookForm.value.coverImage) {
        bookForm.value.coverImage = bookData.coverImage
      }

      ElMessage.success('识别成功！已为您自动填入基础信息')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.msg || '未匹配到书籍信息，请手动填写')
  } finally {
    isbnLoading.value = false
  }
}

const beforeUpload = (file) => {
  if (myStatus.value === 1) {
  ElMessage.error('账号异常，无法上传图片')
  return false
}
  const isJPGOrPNG = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt5M = file.size / 1024 / 1024 < 5
  if (!isJPGOrPNG) ElMessage.error('只能是 JPG/PNG 格式!')
  if (!isLt5M) ElMessage.error('图片大小不能超过 5MB!')
  return isJPGOrPNG && isLt5M
}

const handleCoverSuccess = async (res) => {
  if (res.code === 200) {
    const oldCover = bookForm.value.coverImage
    bookForm.value.coverImage = res.data
    ElMessage.success('封面上传成功')
    if (oldCover) {
      try { await destroyFileApi(oldCover) } catch (e) {}
    }
  } else {
    ElMessage.error(res.msg || '封面上传失败')
  }
}

const handleDetailSuccess = (res) => {
  if (res.code === 200) {
    finalDetailUrls.value.push(res.data)
  } else {
    ElMessage.error(res.msg || '实拍图上传失败')
  }
}

const handleDetailRemove = async (uploadFile) => {
  const targetUrl = uploadFile.response?.data || uploadFile.url
  if (!targetUrl) return

  finalDetailUrls.value = finalDetailUrls.value.filter(url => !url.includes(targetUrl))

  try {
    await destroyFileApi(targetUrl)
  } catch (e) {}
}

const submitPublish = () => {
  if (myStatus.value === 1) {
    return ElMessage.error('您的账号处于封禁状态，无法发布或保存商品')
  }
  publishForm.value.validate(async (valid) => {
    if (!valid) {
      ElMessage.warning('请检查必填项')
      return
    }

    loading.value = true
    try {
      bookForm.value.detailImages = finalDetailUrls.value.join(',')

      if (isEditMode.value) {
        await request.put('/system/book/update', bookForm.value)
        ElMessage.success('商品修改成功！')
      } else {
        await publishBook(bookForm.value)
        ElMessage.success('🎉 书籍发布成功！')
      }
      resetForm()
      router.push('/profile')
    } finally {
      loading.value = false
    }
  })
}

const resetForm = () => {
  if (publishForm.value) {
    publishForm.value.resetFields()
    bookForm.value.coverImage = ''

    detailFileList.value = []
    finalDetailUrls.value = []
  }
}

const handleSmartBack = () => {
  if (window.history.state && window.history.state.back) {
    router.back()
  } else {
    if (window.opener) {
      window.close()
    } else {
      router.push('/mall')
    }
  }
}

// 切换运费类型后清除不再适用的运费金额。
const handleShippingChange = (val) => {
  if (val !== 1) {
    bookForm.value.freightFee = 0
  }
}

const beforeEbookUpload = (file) => {
  if (myStatus.value === 1) {
    ElMessage.error('账号异常，无法上传文件')
    return false
  }
  const isAllowed = /\.(pdf|zip|rar|doc|docx)$/i.test(file.name)
  const isLt50M = file.size / 1024 / 1024 < 50
  if (!isAllowed) {
    ElMessage.error('仅支持 PDF/ZIP/RAR/DOC 格式资料!')
  }
  if (!isLt50M) {
    ElMessage.error('文件大小不可超过 50MB!')
  }
  return isAllowed && isLt50M
}

const handleEbookSuccess = (res) => {
  if (res.code === 200) {
    bookForm.value.fileUrl = res.data
    ElMessage.success('资料上传成功')
  } else {
    ElMessage.error(res.msg || '资源上传失败')
  }
}

</script>

<style scoped>
.publish-container {
  max-width: 900px;
  margin: 0 auto;
}
.publish-card {
  border-radius: 8px;
}
.avatar-uploader .el-upload {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}
.avatar-uploader .el-upload:hover {
  border-color: var(--el-color-primary);
}
.el-icon.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  text-align: center;
}
.avatar {
  width: 178px;
  height: 178px;
  display: block;
  object-fit: cover;
}

.page-top-bar {
  margin-bottom: 15px;
  display: flex;
  align-items: center;
}
.back-btn {
  color: #606266;
}
.back-btn:hover {
  color: #409EFF;
}

</style>
