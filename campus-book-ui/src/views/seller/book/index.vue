<template>
  <div class="seller-book-container">
    <el-card shadow="never" class="filter-card">
      <div style="display: flex; justify-content: space-between; align-items: center;">
        <el-form :inline="true" :model="queryParams" class="filter-form">
          <el-form-item label="商品名称">
            <el-input v-model="queryParams.title" placeholder="模糊检索书籍" clearable @keyup.enter="fetchBookList" />
          </el-form-item>
          <el-form-item label="在售状态">
            <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 130px;">
              <el-option label="售卖中" :value="1" />
              <el-option label="已售罄" :value="2" />
              <el-option label="已下架" :value="0" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="fetchBookList">
              <el-icon><Search /></el-icon> 检索
            </el-button>
          </el-form-item>
        </el-form>

        <div>
          <el-button type="success" @click="openPublishDialog">
            <el-icon><Plus /></el-icon> 发布新商品
          </el-button>
        </div>
      </div>
    </el-card>

    <el-card shadow="never" class="table-card" style="margin-top: 15px;">
      <el-table :data="bookList" v-loading="loading" border stripe>
        <el-table-column label="商品封面" width="100" align="center">
          <template #default="{ row }">
            <el-image
                style="width: 50px; height: 65px; border-radius: 4px;"
                :src="row.coverImage ? (row.coverImage) : ''"
                :preview-src-list="[row.coverImage ? (row.coverImage) : '']"
                preview-teleported
                fit="cover"
            >
              <template #error>
                <div class="image-slot"><el-icon><Picture /></el-icon></div>
              </template>
            </el-image>
          </template>
        </el-table-column>

        <el-table-column prop="title" label="书籍名称" min-width="180" show-overflow-tooltip />

        <el-table-column prop="price" label="价格(元)" width="100" align="center">
          <template #default="{ row }">
            <span style="color: #f56c6c; font-weight: bold;">￥{{ row.price }}</span>
          </template>
        </el-table-column>

        <el-table-column label="库存" width="90" align="center">
          <template #default="{ row }">{{ row.isElectronic === 1 ? '—' : row.stock }}</template>
        </el-table-column>

        <el-table-column label="商品类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isElectronic === 1 ? 'success' : 'primary'" effect="plain">
              {{ row.isElectronic === 1 ? '电子资料' : '实体书籍' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="当前状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isDeleted === 1" type="danger" effect="dark">系统封锁</el-tag>
            <el-tag v-else-if="row.status === 1" type="success">售卖中</el-tag>
            <el-tag v-else-if="row.status === 2" type="info">已售罄</el-tag>
            <el-tag v-else type="warning" effect="plain">已下架</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作台" width="220" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)" :disabled="row.isDeleted === 1">
              商品详情
            </el-button>

            <el-button v-if="row.status === 1" link type="warning" @click="handleOffline(row)">
              下架
            </el-button>

            <el-button v-else-if="row.stock <= 0 && row.sellerType === 'official'" link type="success" @click="openEditDialog(row)">补货</el-button>
            <el-button v-else link type="success" @click="handleOnline(row)" :disabled="row.isDeleted === 1">
              重新上架
            </el-button>

            <el-button link type="danger" @click="handleDelete(row)">
              移除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="queryParams.pageSize"
            v-model:current-page="queryParams.pageNum"
            @current-change="fetchBookList"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑商品信息' : '发布全新商品'" width="850px" top="5vh" destroy-on-close @closed="resetForm">
      <div style="max-height: 65vh; overflow-y: auto; padding-right: 15px;">
        <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">

          <el-form-item label="商品ID" v-if="isEdit">
            <el-input v-model="form.id" disabled />
          </el-form-item>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="书籍名称" prop="title">
                <el-input v-model="form.title" placeholder="请输入商品名称" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="作者" prop="author">
                <el-input v-model="form.author" placeholder="请输入作者" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="现价(元)" prop="price">
                <el-input-number v-model="form.price" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="原价(元)" prop="originalPrice">
                <el-input-number v-model="form.originalPrice" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="运费设置" prop="shippingType" v-if="form.isElectronic === 0 && form.deliverySupport !== 1">
            <el-radio-group v-model="form.shippingType" @change="handleShippingChange">
              <el-radio :value="0">包邮</el-radio>
              <el-radio :value="1">固定运费</el-radio>
              <el-radio :value="2">运费待谈</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="运费金额" prop="freightFee" v-if="form.shippingType === 1 && form.isElectronic === 0 && form.deliverySupport !== 1">
            <el-input-number v-model="form.freightFee" :min="0.01" :precision="2" style="width: 200px" />
          </el-form-item>

          <el-row :gutter="20">
            <el-col :span="12" v-if="form.isElectronic !== 1 && (!isEdit || form.sellerType === 'official')">
              <el-form-item label="库存余量" prop="stock">
                <el-input-number v-model="form.stock" :min="isEdit ? 0 : 1" :max="99999" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="书籍分类" prop="categoryId">
                <el-select v-model="form.categoryId" style="width: 100%" placeholder="选择分类">
                  <el-option v-for="item in categoryList" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="商品属性" prop="isElectronic">
            <el-radio-group v-model="form.isElectronic" :disabled="isEdit">
              <el-radio :value="0">📦 实体书</el-radio>
              <el-radio :value="1">📥 电子资料</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="交付方式" prop="deliverySupport" v-if="form.isElectronic === 0">
            <el-radio-group v-model="form.deliverySupport">
              <el-radio :value="0">仅邮寄</el-radio>
              <el-radio :value="1">仅面交</el-radio>
              <el-radio :value="2">均可</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="资源文件" prop="fileUrl" v-if="form.isElectronic === 1">
            <div style="display: flex; flex-direction: column; gap: 10px; width: 100%;">
              <el-input v-model="form.fileUrl" placeholder="网盘链接或服务器内部地址" type="textarea" :rows="2" />
              <el-upload
                  action="/system/file/upload"
                  :data="{ module: 'ebook' }"
                  :headers="uploadHeaders"
                  :show-file-list="false"
                  :on-success="handleEbookSuccess"
                  :before-upload="beforeEbookUpload"
              >
                <el-button type="success" plain size="small">
                  <el-icon style="margin-right: 5px;"><Upload /></el-icon> 上传本地资料文件
                </el-button>
              </el-upload>
            </div>
          </el-form-item>

          <el-form-item label="书籍封面" prop="coverImage">
            <el-upload
                class="avatar-uploader"
                action="/system/file/upload"
                :data="{ module: 'book' }"
                :headers="uploadHeaders"
                :show-file-list="false"
                :on-success="handleCoverSuccess"
            >
              <img v-if="form.coverImage" :src="form.coverImage" style="width: 100px; height: 120px; border-radius: 4px; object-fit: cover;" />
              <el-icon v-else style="font-size: 28px; color: #8c939d; border: 1px dashed #d9d9d9; width: 100px; height: 120px; line-height: 120px; text-align: center;"><Plus /></el-icon>
            </el-upload>
          </el-form-item>

          <el-form-item label="实拍图集" prop="detailImages">
            <el-upload
                action="/system/file/upload"
                :data="{ module: 'book' }"
                :headers="uploadHeaders"
                list-type="picture-card"
                :limit="5"
                :file-list="detailFileList"
                :on-success="handleDetailSuccess"
                :on-remove="handleDetailRemove"
            >
              <el-icon><Plus /></el-icon>
            </el-upload>
          </el-form-item>

          <el-form-item label="图文描述">
            <el-input v-model="form.description" type="textarea" :rows="5" placeholder="详细介绍商品的新旧程度、笔记情况等..." />
          </el-form-item>

        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitForm" :loading="submitLoading">
            {{ isEdit ? '保存修改' : '确认发布' }}
          </el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus, Picture, Upload } from '@element-plus/icons-vue'

const queryParams = ref({ title: '', status: null, pageNum: 1, pageSize: 10 })
const bookList = ref([])
const total = ref(0)
const loading = ref(false)

const dialogVisible = ref(false)
const isEdit = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)

const categoryList = ref([])
const detailFileList = ref([])
const finalDetailUrls = ref([]) // 提交时只使用图片路径

const uploadHeaders = { Authorization: 'Bearer ' + localStorage.getItem('token') }

const initForm = {
  id: null,
  title: '',
  author: '',
  price: undefined,
  originalPrice: undefined,
  stock: 1,
  categoryId: null,
  isElectronic: 0,
  shippingType: 0,
  freightFee: 0,
  deliverySupport: 2,
  fileUrl: '',
  coverImage: '',
  detailImages: '',
  description: ''
}
const form = ref({ ...initForm })

const rules = {
  title: [{ required: true, message: '书籍名称不能为空', trigger: 'blur' }],
  price: [{ required: true, message: '请设置商品价格', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择书籍分类', trigger: 'change' }]
}

const fetchBookList = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/seller/book/list', { params: queryParams.value })
    if (res.code === 200) {
      bookList.value = res.data.records || res.data
      total.value = res.data.total || 0
    }
  } finally {
    loading.value = false
  }
}

const fetchCategories = async () => {
  try {
    const res = await request.get('/system/category/list')
    if (res.code === 200) categoryList.value = res.data || res.data.records
  } catch(e) {}
}

const handleOffline = async (row) => {
  try {
    await request.put(`/system/seller/book/offline/${row.id}`)
    ElMessage.success('已下架')
    fetchBookList()
  } catch (e) {}
}

const handleOnline = async (row) => {
  try {
    await request.put(`/system/seller/book/online/${row.id}`)
    ElMessage.success('已恢复售卖')
    fetchBookList()
  } catch (e) {}
}

const handleDelete = (row) => {
  ElMessageBox.confirm('移入回收站后将不在您的店铺展示，确定删除吗？', '系统提示', { type: 'warning' }).then(async () => {
    await request.put(`/system/seller/book/softDelete/${row.id}`)
    ElMessage.success('已移出商品库')
    fetchBookList()
  }).catch(() => {})
}

const openPublishDialog = () => {
  isEdit.value = false
  form.value = { ...initForm }
  detailFileList.value = []
  finalDetailUrls.value = []
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  isEdit.value = true
  form.value = { ...row, originalStock: row.stock }

  if (form.value.detailImages) {
    const urls = form.value.detailImages.split(',')
    finalDetailUrls.value = [...urls]
    detailFileList.value = urls.map((url, index) => ({
      name: `detail_${index}.jpg`,
      url: url,
      response: { data: url }
    }))
  } else {
    detailFileList.value = []
    finalDetailUrls.value = []
  }

  dialogVisible.value = true
}

const handleShippingChange = (val) => {
  if (val !== 1) form.value.freightFee = 0
}

const handleCoverSuccess = (res) => {
  if (res.code === 200) {
    form.value.coverImage = res.data
    ElMessage.success('封面上传成功')
  }
}

const handleDetailSuccess = (res) => {
  if (res.code === 200) finalDetailUrls.value.push(res.data)
}

const handleDetailRemove = async (uploadFile) => {
  const targetUrl = uploadFile.response?.data || uploadFile.url
  if (!targetUrl) return
  finalDetailUrls.value = finalDetailUrls.value.filter(url => !url.includes(targetUrl))
}

const beforeEbookUpload = (file) => {
  const isAllowed = /\.(pdf|zip|rar|doc|docx)$/i.test(file.name)
  const isLt50M = file.size / 1024 / 1024 < 50
  if (!isAllowed) ElMessage.error('仅支持 PDF/ZIP/RAR/DOC 格式资料!')
  if (!isLt50M) ElMessage.error('文件大小不可超过 50MB!')
  return isAllowed && isLt50M
}

const handleEbookSuccess = (res) => {
  if (res.code === 200) {
    form.value.fileUrl = res.data
    ElMessage.success('资料文件上传成功')
  } else {
    ElMessage.error(res.msg || '资源上传失败')
  }
}

const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      form.value.detailImages = finalDetailUrls.value.join(',')

      const url = isEdit.value ? '/system/seller/book/update' : '/system/seller/book/publish'
      const method = isEdit.value ? 'put' : 'post'

      const res = await request[method](url, form.value)
      if (res.code === 200) {
        ElMessage.success(isEdit.value ? '商品信息修改成功' : '新商品已发布至店铺')
        dialogVisible.value = false
        fetchBookList()
      }
    } finally {
      submitLoading.value = false
    }
  })
}

const resetForm = () => {
  if (formRef.value) formRef.value.resetFields()
  detailFileList.value = []
  finalDetailUrls.value = []
}

watch(() => form.value.isElectronic, (newVal) => {
  if (isEdit.value) return
  if (newVal === 1) {
    form.value.deliverySupport = null
    form.value.shippingType = 0
    form.value.freightFee = 0
    form.value.stock = 99999
  } else {
    // 切回实体书时重置库存，避免沿用电子书的数量。
    form.value.deliverySupport = 2
    form.value.stock = 1
  }
})

onMounted(() => {
  fetchBookList()
  fetchCategories()
})

</script>

<style scoped>
.filter-form {
  margin-bottom: -18px;
}

.image-slot {
  display: flex;
  justify-content: center;
  align-items: center;
  width: 100%;
  height: 100%;
  background: #f5f7fa;
  color: #909399;
  font-size: 20px;
}

:deep(.el-upload-list--text) {
  display: none;
}
</style>
