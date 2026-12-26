<template>
  <div class="admin-banner">
    <el-card shadow="never">
      <template #header>
        <el-button type="primary" @click="openAddDialog">
          <el-icon style="margin-right: 5px;"><Plus /></el-icon> 挂载新轮播
        </el-button>
      </template>

      <el-table :data="bannerList" v-loading="loading" border stripe max-height="620">
        <el-table-column prop="id" label="配置ID" width="80" align="center" />
        <el-table-column prop="bookId" label="关联书籍ID" width="120" align="center" />

        <el-table-column label="轮播图片预览" min-width="200" align="center">
          <template #default="{ row }">
            <el-image
                style="height: 60px; border-radius: 4px;"
                :src="(row.customImage || row.bookCover)"
                :preview-src-list="[(row.customImage || row.bookCover)]"
                preview-teleported
            />
            <div v-if="!row.customImage" style="font-size: 12px; color: #909399;">(默认书籍封面)</div>
          </template>
        </el-table-column>

        <el-table-column prop="sortOrder" label="播放排序" width="100" align="center" />

        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
            <el-button type="danger" size="small" @click="handleDelete(row.id)">下线</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑轮播' : '新增轮播'" width="500px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="关联书籍ID" prop="bookId">
          <el-input-number v-model="form.bookId" :min="1" style="width: 100%;" />
        </el-form-item>

        <el-form-item label="自定义图片" prop="customImage">
          <el-upload
              action="/system/file/upload"
              :data="{ module: 'banner' }"
              :headers="uploadHeaders"
              :show-file-list="false"
              :on-success="handleUploadSuccess"
              class="avatar-uploader"
          >
            <img v-if="form.customImage" :src="form.customImage" class="uploaded-img" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="el-upload__tip">格式支持 jpg/png，留空则自动提取原书封面</div>
        </el-form-item>

        <el-form-item label="排序权重" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAdd" :loading="submitLoading">确认保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const bannerList = ref([])
const formRef = ref(null)

const uploadHeaders = {
  Authorization: 'Bearer ' + localStorage.getItem('token')
}

const form = ref({
  id: null,
  bookId: null,
  customImage: '',
  sortOrder: 0
})

const rules = {
  bookId: [{ required: true, message: '请填写书籍ID', trigger: 'blur' }]
}

const fetchBanners = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/banner/list')
    bannerList.value = res.data
  } finally {
    loading.value = false
  }
}

const openAddDialog = () => {
  dialogVisible.value = true
}

const openEditDialog = (row) => {
  form.value = {
    id: row.id,
    bookId: row.bookId,
    customImage: row.customImage,
    sortOrder: row.sortOrder
  }
  dialogVisible.value = true
}

const handleUploadSuccess = (res) => {
  if (res.code === 200) {
    form.value.customImage = res.data
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(res.msg || '上传失败')
  }
}

const submitAdd = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await request.post('/system/admin/config/banner', form.value)
      ElMessage.success('操作成功')
      dialogVisible.value = false
      fetchBanners()
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '操作失败')
    } finally {
      submitLoading.value = false
    }
  })
}

const handleDelete = async (id) => {
  await ElMessageBox.confirm('确定要将该轮播图下线吗？', '下线确认', { type: 'warning' })
  try {
    await request.delete(`/system/admin/config/banner/${id}`)
    ElMessage.success('已下线')
    fetchBanners()
  } catch (e) { ElMessage.error('操作失败') }
}

const resetForm = () => {
  if (formRef.value) formRef.value.resetFields()
  form.value.id = null
  form.value.customImage = ''
}

onMounted(fetchBanners)
</script>

<style scoped>
.avatar-uploader .el-upload {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
}
.avatar-uploader .el-upload:hover {
  border-color: #409EFF;
}
.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 100px;
  line-height: 100px;
  text-align: center;
}
.uploaded-img {
  width: 178px;
  height: 100px;
  display: block;
  object-fit: cover;
}
</style>
