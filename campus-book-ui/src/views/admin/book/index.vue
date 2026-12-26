<template>
  <div class="admin-book-container">
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="书籍名称">
          <el-input v-model="queryParams.title" placeholder="关键字检索" clearable />
        </el-form-item>
        <el-form-item label="商品类型">
          <el-select v-model="queryParams.isElectronic" placeholder="全部" clearable style="width: 120px;">
            <el-option label="实体书" :value="0" />
            <el-option label="电子书" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部" clearable style="width: 120px;">
            <el-option label="被锁定/下架" :value="0" />
            <el-option label="正常售卖" :value="1" />
            <el-option label="已售罄" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchBookList">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card" style="margin-top: 15px;">
      <el-table :data="bookList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="商品ID" width="80" align="center" />

        <el-table-column label="封面" width="80" align="center">
          <template #default="{ row }">
            <el-image
                style="width: 40px; height: 50px; border-radius: 4px;"
                :src="row.coverImage"
                :preview-src-list="[row.coverImage]"
                preview-teleported
            />
          </template>
        </el-table-column>

        <el-table-column prop="title" label="书籍名称" min-width="150" show-overflow-tooltip />

        <el-table-column prop="sellerName" label="发布者" width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag
                type="info"
                effect="plain"
                style="display: inline-flex; align-items: center; max-width: 100%;"
            >
              <span style="overflow: hidden; text-overflow: ellipsis; white-space: nowrap;">
        {{ row.sellerName || '未知' }}
      </span>
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="sellerType" label="商户类型" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.sellerType === 'official' ? 'warning' : 'info'">
              {{ row.sellerType === 'official' ? '官方优选' : 'C2C 个人' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="price" label="现价(元)" width="100" align="center">
          <template #default="{ row }">
            <span style="color: #f56c6c; font-weight: bold;">￥{{ row.price }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="stock" label="库存" width="90" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.stock > 0 ? '#67C23A' : '#909399', fontWeight: 'bold', fontFamily: 'monospace' }">
              {{ row.isElectronic === 1 ? '—' : row.stock }}
            </span>
          </template>
        </el-table-column>

        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isElectronic === 1" type="success" effect="dark">电子/资料</el-tag>
            <el-tag v-else type="primary" effect="plain">实体书</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <!-- 违规封锁优先于商品的销售状态。 -->
            <el-tag v-if="row.isDeleted === 1" type="danger" effect="dark">违规封锁</el-tag>
            <el-tag v-else-if="row.status === 1" type="success">售卖中</el-tag>
            <el-tag v-else-if="row.status === 2" type="info">已售罄</el-tag>
            <el-tag v-else type="warning" effect="plain">手动下架</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="260" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
                size="small"
                type="primary"
                plain
                @click="handleEditBook(row)"
            >详情/编辑</el-button>

            <el-button
                v-if="row.isDeleted === 1"
                size="small"
                type="success"
                @click="handleUnlockBook(row)"
            >解除封锁</el-button>

            <el-button
                v-else
                size="small"
                type="warning"
                @click="handleLockBook(row)"
            >违规封锁</el-button>

            <el-button
                v-if="row.isDeleted === 1 || row.status === 0"
                size="small"
                type="danger"
                plain
                @click="handleDeleteBook(row)"
            >永久删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination background layout="prev, pager, next" :total="total" @current-change="handlePageChange" />
      </div>
    </el-card>

    <el-dialog v-model="editDialogVisible" title="编辑商品" width="850px" top="5vh" destroy-on-close @closed="resetForm">
      <div style="max-height: 65vh; overflow-y: auto; padding-right: 15px;">
        <el-form :model="editForm" :rules="rules" ref="publishForm" label-width="100px">

          <el-form-item label="商品ID">
            <el-input v-model="editForm.id" disabled />
          </el-form-item>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="书籍名称" prop="title">
                <el-input v-model="editForm.title" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="作者" prop="author">
                <el-input v-model="editForm.author" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-row :gutter="20">
            <el-col :span="12">
              <el-form-item label="现价(元)" prop="price">
                <el-input-number v-model="editForm.price" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="原价(元)" prop="originalPrice">
                <el-input-number v-model="editForm.originalPrice" :precision="2" :step="0.1" :min="0" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="运费设置" prop="shippingType" v-if="editForm.isElectronic === 0">
            <el-radio-group v-model="editForm.shippingType" @change="handleShippingChange">
              <el-radio :value="0">包邮</el-radio>
              <el-radio :value="1">固定运费</el-radio>
              <el-radio :value="2">运费待谈</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="运费金额" prop="freightFee" v-if="editForm.shippingType === 1">
            <el-input-number v-model="editForm.freightFee" :min="0.01" :precision="2" style="width: 200px" />
          </el-form-item>

          <el-row :gutter="20">
            <el-col :span="12" v-if="editForm.isElectronic !== 1 && editForm.sellerType === 'official'">
              <el-form-item label="库存余量" prop="stock">
                <el-input-number v-model="editForm.stock" :min="0" :max="99999" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="书籍分类" prop="categoryId">
                <el-select v-model="editForm.categoryId" style="width: 100%" placeholder="选择分类">
                  <el-option v-for="item in categoryList" :key="item.id" :label="item.name" :value="item.id" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="商品属性" prop="isElectronic">
            <el-radio-group v-model="editForm.isElectronic" disabled>
              <el-radio :value="0">实体书</el-radio>
              <el-radio :value="1">电子资料</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="交付方式" prop="deliverySupport" v-if="editForm.isElectronic === 0">
            <el-radio-group v-model="editForm.deliverySupport">
              <el-radio :value="0">仅邮寄</el-radio>
              <el-radio :value="1">仅面交</el-radio>
              <el-radio :value="2">均可</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="资源文件" prop="fileUrl" v-if="editForm.isElectronic === 1">
            <div style="display: flex; flex-direction: column; gap: 10px; width: 100%;">
              <el-input v-model="editForm.fileUrl" placeholder="网盘链接或服务器内部地址" type="textarea" :rows="2" />
              <el-upload
                  action="/system/file/upload"
                  :data="{ module: 'ebook' }"
                  :headers="uploadHeaders"
                  :show-file-list="false"
                  :on-success="handleEbookSuccess"
                  :before-upload="beforeEbookUpload"
              >
                <el-button type="success" plain size="small">
                  <el-icon style="margin-right: 5px;"><Upload /></el-icon> 替换资源文件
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
              <img v-if="editForm.coverImage" :src="editForm.coverImage" style="width: 100px; height: 120px; border-radius: 4px; object-fit: cover;" />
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
            <el-input v-model="editForm.description" type="textarea" :rows="5" />
          </el-form-item>

        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitEdit" :loading="submitLoading">保存修改</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Upload, User } from '@element-plus/icons-vue'

import { getCategoryList } from '@/api/category'
import { destroyFileApi } from '@/api/file'

const queryParams = ref({ title: '', isElectronic: null, status: null, pageNum: 1, pageSize: 10 })
const bookList = ref([])
const loading = ref(false)
const total = ref(0)
const categoryList = ref([])

const editDialogVisible = ref(false)
const submitLoading = ref(false)
const publishForm = ref(null)
const editForm = ref({})

const detailFileList = ref([])
const finalDetailUrls = ref([])
const token = localStorage.getItem('token')
const uploadHeaders = { Authorization: 'Bearer ' + token }

const rules = {
  title: [{ required: true, message: '请输入书籍名称', trigger: 'blur' }],
  price: [{ required: true, message: '请设置价格', trigger: 'blur' }]
}

const fetchBookList = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/admin/book/list', { params: queryParams.value })
    bookList.value = res.data.records
    total.value = res.data.total
  } finally {
    loading.value = false
  }
}

// 电子书不保留实体书的配送方式和运费。
watch(() => editForm.value.isElectronic, (newVal) => {
  if (newVal === 1) {
    editForm.value.deliverySupport = null
    editForm.value.shippingType = 0
    editForm.value.freightFee = 0
  }
})

const handlePageChange = (val) => {
  queryParams.value.pageNum = val
  fetchBookList()
}

const handleEditBook = (row) => {
  editForm.value = { ...row, originalStock: row.stock }

  if (editForm.value.detailImages) {
    const urls = editForm.value.detailImages.split(',')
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

  editDialogVisible.value = true
}

const handleCoverSuccess = (res) => {
  if (res.code === 200) {
    editForm.value.coverImage = res.data
    ElMessage.success('封面已成功替换')
  }
}

const handleDetailSuccess = (res) => {
  if (res.code === 200) finalDetailUrls.value.push(res.data)
}

const handleDetailRemove = async (uploadFile) => {
  const targetUrl = uploadFile.response?.data || uploadFile.url
  if (!targetUrl) return
  finalDetailUrls.value = finalDetailUrls.value.filter(url => !url.includes(targetUrl))
  try {
    let cleanUrl = targetUrl.replace('', '')
    await destroyFileApi(cleanUrl)
  } catch (e) {}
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
    editForm.value.fileUrl = res.data
    ElMessage.success('资料上传成功')
  } else {
    ElMessage.error(res.msg || '资源上传失败')
  }
}

const handleShippingChange = (val) => {
  if (val !== 1) editForm.value.freightFee = 0
}

const submitEdit = () => {
  publishForm.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      // 图集按原顺序保存为逗号分隔的路径。
      editForm.value.detailImages = finalDetailUrls.value.join(',')
      await request.put('/system/admin/book/update', editForm.value)
      ElMessage.success('图书资料已更新')
      editDialogVisible.value = false
      fetchBookList()
    } finally {
      submitLoading.value = false
    }
  })
}

const resetForm = () => {
  if (publishForm.value) publishForm.value.resetFields()
  detailFileList.value = []
  finalDetailUrls.value = []
}

const handleLockBook = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt(
        `请填写《${row.title}》的下架原因，卖家将收到通知。`,
        '违规下架',
        {
          confirmButtonText: '确认下架',
          cancelButtonText: '暂不处理',
          type: 'warning',
          inputPattern: /\S+/,
          inputErrorMessage: '请填写下架原因'
        }
    )

    await request.put(`/system/admin/book/lock/${row.id}`, { reason: value })
    ElMessage.success('已下架并通知卖家')
    fetchBookList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error('下架失败')
  }
}

const handleDeleteBook = async (row) => {
  await ElMessageBox.confirm(`永久删除《${row.title}》？已有交易记录的商品不能删除。`, '永久删除确认', { type: 'error' })
  try {
    const res = await request.delete(`/system/admin/book/delete/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('永久删除成功')
      fetchBookList()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (e) {
    ElMessage.error('删除失败')
  }
}

const handleUnlockBook = async (row) => {
  await ElMessageBox.confirm(`确定要解除《${row.title}》的违规封锁状态吗？解封后卖家可重新上架。`, '确认解封', { type: 'success' })
  try {
    const res = await request.put(`/system/admin/book/unlock/${row.id}`)
    if (res.code === 200) {
      ElMessage.success('解封成功，已通知卖家')
      fetchBookList()
    } else {
      ElMessage.error(res.msg)
    }
  } catch (e) {
    ElMessage.error('解封操作异常')
  }
}

onMounted(async () => {
  fetchBookList()
  try {
    const catRes = await getCategoryList()
    categoryList.value = catRes.data
  } catch (e) {
    console.error('分类加载失败')
  }
})
</script>

<style scoped>
.el-dialog__body {
  padding-top: 10px;
}
</style>
