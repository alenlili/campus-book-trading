<template>
  <div class="admin-interact-container">
    <el-card shadow="never">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="留言管控" name="comment" />
        <el-tab-pane label="评价管控" name="review" />
        <el-tab-pane label="动态管控" name="post" />
      </el-tabs>

      <el-form :inline="true" :model="queryParams" style="margin-top: 15px;">
        <el-form-item label="内容检索">
          <el-input v-model="queryParams.content" placeholder="关键字匹配" clearable />
        </el-form-item>
        <el-form-item label="当前状态" v-if="activeTab !== 'post'">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 120px;">
            <el-option label="正常展示" :value="0" />
            <el-option label="违规封禁" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="fetchData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table v-if="activeTab === 'comment'" :data="dataList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="留言ID" width="80" align="center" />
        <el-table-column prop="userId" label="发布者ID" width="100" align="center" />
        <el-table-column label="归属模块" width="120" align="center">
          <template #default="{ row }">
            <div style="display: flex; flex-direction: column; align-items: center; gap: 4px;">
              <el-tag :type="row.targetType === 1 ? 'primary' : 'warning'" size="small" effect="plain">
                {{ row.targetType === 1 ? '商品留言' : '社区动态' }}
              </el-tag>
              <span style="font-family: monospace; font-size: 12px; color: #909399;">ID: {{ row.targetId }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="留言内容" min-width="250" show-overflow-tooltip />

        <el-table-column label="操作" width="280" fixed="right" align="center">
          <template #default="{ row }">
            <div style="display: flex; gap: 10px; justify-content: center; align-items: center;">
              <el-button size="small" type="primary" plain @click="openThreadModal(row.id)">
                对话详情
              </el-button>

              <el-switch
                  v-model="row.status"
                  :active-value="0"
                  :inactive-value="1"
                  active-text="正常"
                  inactive-text="封禁"
                  inline-prompt
                  style="--el-switch-on-color: #13ce66; --el-switch-off-color: #ff4949"
                  @change="(val) => handleStatusChange('comment', row.id, val)"
              />

              <el-button size="small" type="danger" @click="handleHardDelete('comment', row.id)">
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="160" />
      </el-table>

      <el-table v-if="activeTab === 'review'" :data="dataList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="评价ID" width="80" align="center" />
        <el-table-column prop="reviewerId" label="评价人ID" width="100" align="center" />
        <el-table-column prop="orderId" label="关联订单ID" width="100" align="center" />
        <el-table-column prop="score" label="星级" width="120" align="center">
          <template #default="{ row }">
            <el-rate :model-value="Number(row.score || 0)" disabled size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="评价主内容" min-width="200" show-overflow-tooltip />
        <el-table-column label="附带材料" width="100" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.images" type="success" size="small">有图</el-tag>
            <span v-else style="color: #909399; font-size: 12px;">无</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <div style="display: flex; gap: 10px; justify-content: center; align-items: center;">
              <el-button size="small" type="primary" plain @click="openReviewModal(row)">查看详情</el-button>
              <el-switch
                  v-model="row.status"
                  :active-value="0"
                  :inactive-value="1"
                  active-text="正常"
                  inactive-text="封禁"
                  inline-prompt
                  style="--el-switch-on-color: #13ce66; --el-switch-off-color: #ff4949"
                  @change="(val) => handleStatusChange('review', row.id, val)"
              />
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="160" />
      </el-table>

      <el-table v-if="activeTab === 'post'" :data="dataList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="动态ID" width="80" align="center" />
        <el-table-column prop="userId" label="发布者ID" width="100" align="center" />
        <el-table-column prop="title" label="标题" width="180" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.title || '（无标题）' }}
          </template>
        </el-table-column>
        <el-table-column prop="content" label="动态内容" min-width="250" show-overflow-tooltip />
        <el-table-column label="材料" width="80" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.images" type="success" size="small">有图</el-tag>
            <span v-else style="color: #909399; font-size: 12px;">无</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <div style="display: flex; gap: 10px; justify-content: center; align-items: center;">
              <el-button size="small" type="primary" plain @click="openPostModal(row.id)">
                审阅详情
              </el-button>

              <el-button size="small" type="danger" @click="handleHardDelete('post', row.id)">
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发布时间" width="160" />
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
            background
            layout="prev, pager, next, total"
            :total="total"
            v-model:current-page="queryParams.pageNum"
            @current-change="fetchData"
        />
      </div>
    </el-card>

    <CommentThreadModal ref="threadModalRef" />
    <LightReviewModal ref="lightReviewRef" />
    <AdminPostDetailModal ref="postModalRef" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import LightReviewModal from "@/components/LightReviewModal.vue"
import CommentThreadModal from "@/components/CommentThreadModal.vue"
import AdminPostDetailModal from "@/components/AdminPostDetailModal.vue"

const activeTab = ref('comment')
const loading = ref(false)
const dataList = ref([])
const total = ref(0)
const queryParams = ref({ content: '', status: null, pageNum: 1, pageSize: 10 })

const handleTabChange = () => {
  // 各页签的数据结构不同，切换时先清空旧行。
  dataList.value = []
  total.value = 0

  queryParams.value = { content: '', status: null, pageNum: 1, pageSize: 10 }
  fetchData()
}

const getValidParams = () => {
  const params = {}
  for (const key in queryParams.value) {
    if (queryParams.value[key] !== '' && queryParams.value[key] !== null) {
      params[key] = queryParams.value[key]
    }
  }
  return params
}

const fetchData = async () => {
  loading.value = true
  try {
    let url = ''
    if (activeTab.value === 'comment') {
      url = '/system/admin/interact/comments'
    } else if (activeTab.value === 'review') {
      url = '/system/admin/interact/reviews'
    } else if (activeTab.value === 'post') {
      url = '/system/admin/interact/posts'
    }

    const res = await request.get(url, { params: getValidParams() })
    dataList.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    ElMessage.error('内容加载失败')
  } finally {
    loading.value = false
  }
}

const handleStatusChange = async (type, id, newStatus) => {
  try {
    const url = `/system/admin/interact/${type}/status/${id}`
    await request.put(url, null, { params: { status: newStatus } })
    ElMessage.success(newStatus === 1 ? '已隐藏' : '已恢复展示')
  } catch (e) {
    ElMessage.error('状态更新失败')
    fetchData() // 以服务端状态还原开关
  }
}

const handleHardDelete = (type, id) => {
  const targetName = type === 'comment' ? '留言' : '动态'

  ElMessageBox.confirm(
      `永久删除这条${targetName}及其关联的评论和互动记录？删除后无法恢复。`,
      '确认删除',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'error',
        confirmButtonClass: 'el-button--danger'
      }
  ).then(async () => {
    try {
      await request.delete(`/system/admin/interact/${type}/${id}`)
      ElMessage.success(`${targetName}已删除`)
      fetchData()
    } catch (e) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

const lightReviewRef = ref(null)
const openReviewModal = (row) => {
  if (lightReviewRef.value) lightReviewRef.value.open(row)
}

const threadModalRef = ref(null)
const openThreadModal = (commentId) => {
  if (threadModalRef.value) threadModalRef.value.open(commentId)
}

const postModalRef = ref(null)
const openPostModal = (postId) => {
  if (postModalRef.value) {
    postModalRef.value.open(postId)
  }
}

onMounted(() => {
  fetchData()
})
</script>
