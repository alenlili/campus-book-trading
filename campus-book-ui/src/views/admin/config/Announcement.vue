<template>
  <div class="admin-announcement">
    <el-card shadow="never" style="margin-bottom: 20px;">
      <template #header>
        <span style="font-weight: bold;">发布新公告</span>
      </template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" style="max-width: 800px;">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="form.title" placeholder="例如：平台维护通知" maxlength="100" />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="4" placeholder="详细内容..." />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitAnnouncement" :loading="submitLoading">
            <el-icon style="margin-right: 5px;"><Position /></el-icon> 立即全站广播
          </el-button>
          <el-button @click="resetForm">清空</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <span style="font-weight: bold;">历史公告列表</span>
      </template>
      <el-table :data="pagedHistoryList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="title" label="标题" width="200" show-overflow-tooltip />
        <el-table-column prop="content" label="详细内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="createTime" label="发布时间" width="180" align="center" />
        <el-table-column label="操作" width="100" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="danger" size="small" @click="handleDelete(row.id)">撤回</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-pagination" v-if="historyList.length > historyPageSize">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="historyList.length"
            :page-size="historyPageSize"
            v-model:current-page="historyCurrentPage"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Position } from '@element-plus/icons-vue'
import { useClientPagination } from '@/composables/useListWindow'

const formRef = ref(null)
const submitLoading = ref(false)
const loading = ref(false)
const historyList = ref([])
const {
  currentPage: historyCurrentPage,
  pageSize: historyPageSize,
  pageList: pagedHistoryList
} = useClientPagination(historyList, { pageSize: 10 })

const form = ref({
  title: '',
  content: ''
})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
}

const fetchHistory = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/admin/config/announcement/list')
    historyList.value = res.data
  } finally {
    loading.value = false
  }
}

const submitAnnouncement = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await request.post('/system/admin/config/announcement', form.value)
      ElMessage.success('公告发布成功！')
      resetForm()
      fetchHistory()
    } catch (e) {
      ElMessage.error('发布异常')
    } finally {
      submitLoading.value = false
    }
  })
}

const handleDelete = async (id) => {
  await ElMessageBox.confirm('确定要撤销并删除这条公告吗？用户端将不再显示。', '撤回确认', { type: 'warning' })
  try {
    await request.delete(`/system/admin/config/announcement/${id}`)
    ElMessage.success('撤回成功')
    fetchHistory()
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

const resetForm = () => {
  if (formRef.value) formRef.value.resetFields()
}

onMounted(() => {
  fetchHistory()
})
</script>

<style scoped>
.table-pagination { display: flex; justify-content: flex-end; margin-top: 18px; }
</style>
