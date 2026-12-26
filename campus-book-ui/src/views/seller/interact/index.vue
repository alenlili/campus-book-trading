<template>
  <div class="seller-interact-container">
    <el-card shadow="never">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 5px;">
        <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="custom-tabs" style="margin-bottom: 0;">
          <el-tab-pane label="客户评价" name="review" />
          <el-tab-pane label="留言与回复" name="comment" />
          <el-tab-pane label="我的动态" name="post" /> </el-tabs>
        <el-button v-if="activeTab === 'post'" type="primary" @click="openPublishDialog">
          <el-icon style="margin-right: 4px;"><Edit /></el-icon> 发布新动态
        </el-button>
      </div>

      <div v-if="activeTab === 'review'">
        <el-table :data="reviewList" v-loading="reviewLoading" border stripe style="margin-top: 15px;">
          <el-table-column label="商品快照" min-width="180">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 10px;">
                <el-image :src="row.bookCover ? (row.bookCover) : ''" style="width: 40px; height: 50px; border-radius: 4px;" fit="cover" />
                <span style="font-weight: bold; font-size: 13px;">{{ row.bookTitle || '商品失效' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="买家身份" width="150" align="center">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; justify-content: center; gap: 8px;">
                <el-avatar :size="28" :src="row.reviewerAvatar ? (row.reviewerAvatar) : '/avatar.svg'" />
                <span style="font-size: 13px;">{{ row.reviewerNickname || '匿名买家' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="score" label="综合评分" width="140" align="center">
            <template #default="{ row }">
              <el-rate :model-value="Number(row.score || 0)" disabled text-color="#ff9900" size="small" />
            </template>
          </el-table-column>
          <el-table-column prop="content" label="评价内容" min-width="200" show-overflow-tooltip />
          <el-table-column label="附带材料" width="100" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.images" type="success" size="small">有图</el-tag>
              <el-tag v-if="row.appendContent" type="warning" size="small" style="margin-top: 4px;">追评</el-tag>
              <span v-if="!row.images && !row.appendContent" style="color: #909399; font-size: 12px;">无</span>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="120" fixed="right" align="center">
            <template #default="{ row }">
              <el-button link type="primary" @click="openReviewDetail(row)">查看详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
          <el-pagination background layout="total, prev, pager, next" :total="reviewTotal" v-model:current-page="reviewPage" @current-change="fetchReviewList" />
        </div>
      </div>

      <div v-if="activeTab === 'comment'">
        <el-table :data="commentList" v-loading="commentLoading" border stripe style="margin-top: 15px;">
          <el-table-column label="商品/动态" width="180">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 10px;">
                <el-image :src="row.bookCover ? (row.bookCover) : ''" style="width: 40px; height: 50px; border-radius: 4px;" fit="cover" />
                <span style="font-size: 13px;">{{ row.bookTitle || '未关联书本' }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="留言者" width="150" align="center">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; justify-content: center; gap: 8px;">
                <el-avatar :size="28" :src="row.commenterAvatar ? (row.commenterAvatar) : '/avatar.svg'" />
                <span style="font-size: 13px; font-weight: bold; color: #409EFF;">{{ row.commenterNickname }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="留言内容" min-width="250" show-overflow-tooltip>
            <template #default="{ row }">
              <div style="font-size: 14px; color: #303133;">{{ row.content }}</div>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="时间" width="160" align="center" />
          <el-table-column label="操作台" width="220" fixed="right" align="center">
            <template #default="{ row }">
              <div style="display: flex; gap: 10px; justify-content: center; align-items: center;">
                <el-button size="small" type="info" plain @click="openThreadModal(row.id)">对话详情</el-button>
                <el-button size="small" type="primary" plain @click="openReplyDialog(row)" :disabled="row.status === 1">快捷回复</el-button>
                <el-button size="small" type="danger" plain @click="handleDeleteComment(row.id)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
          <el-pagination background layout="total, prev, pager, next" :total="commentTotal" v-model:current-page="commentPage" @current-change="fetchCommentList" />
        </div>
      </div>

      <div v-if="activeTab === 'post'">
        <el-table :data="postList" v-loading="postLoading" border stripe style="margin-top: 15px;">
          <el-table-column prop="id" label="动态ID" width="80" align="center" />
          <el-table-column prop="title" label="标题" width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ row.title || '（无标题）' }}</template>
          </el-table-column>
          <el-table-column prop="content" label="动态内容" min-width="250" show-overflow-tooltip />
          <el-table-column label="材料" width="80" align="center">
            <template #default="{ row }">
              <el-tag v-if="row.images" type="success" size="small">有图</el-tag>
              <span v-else style="color: #909399; font-size: 12px;">无</span>
            </template>
          </el-table-column>
          <el-table-column label="互动数据" width="150" align="center">
            <template #default="{ row }">
              <span style="font-size: 12px; color: #909399;">
                <el-icon><View /></el-icon> {{ row.viewCount || 0 }} &nbsp;
                <el-icon><Pointer /></el-icon> {{ row.likeCount || 0 }}
              </span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="发布时间" width="160" align="center" />
          <el-table-column label="操作" width="180" fixed="right" align="center">
            <template #default="{ row }">
              <div style="display: flex; gap: 10px; justify-content: center; align-items: center;">
                <el-button size="small" type="primary" plain @click="openPostDetail(row.id)">查看详情</el-button>
                <el-button size="small" type="danger" @click="handleDeletePost(row.id)">删除</el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
          <el-pagination background layout="total, prev, pager, next" :total="postTotal" v-model:current-page="postPage" @current-change="fetchPostList" />
        </div>
      </div>
    </el-card>

    <el-dialog v-model="replyDialogVisible" title="快捷回复" width="500px" destroy-on-close>
      <div class="reply-target-box" v-if="currentReplyTarget">
        <div class="label">正在回复 @{{ currentReplyTarget.commenterNickname }}：</div>
        <div class="content">"{{ currentReplyTarget.content }}"</div>
      </div>
      <el-input
          v-model="replyContent"
          type="textarea"
          :rows="4"
          placeholder="写下你的回复内容，友善沟通能提升转化率哦~"
          maxlength="200"
          show-word-limit
          style="margin-top: 15px;"
      />
      <template #footer>
        <el-button @click="replyDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitReply" :loading="replyLoading">发送回复</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="publishDialogVisible" title="发布新动态" width="550px" destroy-on-close @closed="resetPublishForm">
      <el-form label-width="60px" style="margin-top: 10px;">
        <el-form-item label="标题">
          <el-input v-model="postForm.title" placeholder="一句话概括你的动态 (选填)" maxlength="50" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input
              v-model="postForm.content"
              type="textarea"
              :rows="5"
              placeholder="在这里分享商品上新、促销活动或生活日常..."
              maxlength="500"
              show-word-limit
          />
        </el-form-item>
        <el-form-item label="配图">
          <el-upload
              ref="uploadRef"
              action="/system/file/upload"
              list-type="picture-card"
              :data="{ module: 'post' }"
              :before-upload="beforeImageUpload"
              :on-success="handleImageSuccess"
              :on-remove="handleImageRemove"
              :limit="9"
              multiple
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="publishDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPost" :loading="publishLoading">立即发布</el-button>
      </template>
    </el-dialog>

    <CommentThreadModal ref="threadModalRef" apiPrefix="/system/seller/interact/comment/thread/" />
    <ReviewDetailModal ref="reviewDetailRef" />

    <AdminPostDetailModal ref="postDetailRef" />

  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Edit, View, Pointer, Plus } from '@element-plus/icons-vue'

import ReviewDetailModal from '@/components/Review/ReviewDetailModal.vue'
import CommentThreadModal from "@/components/CommentThreadModal.vue"
import AdminPostDetailModal from "@/components/AdminPostDetailModal.vue"

const activeTab = ref('review')
const currentUser = JSON.parse(localStorage.getItem('userInfo') || '{}')

const reviewList = ref([])
const reviewTotal = ref(0)
const reviewPage = ref(1)
const reviewLoading = ref(false)
const reviewDetailRef = ref(null)

const commentList = ref([])
const commentTotal = ref(0)
const commentPage = ref(1)
const commentLoading = ref(false)

const postList = ref([])
const postTotal = ref(0)
const postPage = ref(1)
const postLoading = ref(false)
const postDetailRef = ref(null)

const replyDialogVisible = ref(false)
const replyContent = ref('')
const currentReplyTarget = ref(null)
const replyLoading = ref(false)

const publishDialogVisible = ref(false)
const publishLoading = ref(false)
const postForm = ref({ title: '', content: '' })
const uploadedImageList = ref([])
const uploadRef = ref(null)

const handleTabChange = () => {
  if (activeTab.value === 'review' && reviewList.value.length === 0) fetchReviewList()
  else if (activeTab.value === 'comment' && commentList.value.length === 0) fetchCommentList()
  else if (activeTab.value === 'post' && postList.value.length === 0) fetchPostList()
}

const fetchReviewList = async () => {
  reviewLoading.value = true
  try {
    const res = await request.get('/system/review/list/user', {
      params: { userId: currentUser.userId || currentUser.id, type: 'received', pageNum: reviewPage.value, pageSize: 10 }
    })
    reviewList.value = res.data.records || []
    reviewTotal.value = res.data.total || 0
  } finally { reviewLoading.value = false }
}
const openReviewDetail = (row) => reviewDetailRef.value.open(row)

const fetchCommentList = async () => {
  commentLoading.value = true
  try {
    const res = await request.get('/system/seller/interact/comments', {
      params: { pageNum: commentPage.value, pageSize: 10 }
    })
    commentList.value = res.data.records || []
    commentTotal.value = res.data.total || 0
  } finally { commentLoading.value = false }
}

const openReplyDialog = (row) => {
  currentReplyTarget.value = row
  replyContent.value = ''
  replyDialogVisible.value = true
}

const submitReply = async () => {
  if (!replyContent.value.trim()) return ElMessage.warning('回复内容不能为空')
  replyLoading.value = true

  try {
    // 商品留言和动态评论分别使用类型 1 和 2。
    const type = currentReplyTarget.value.targetType || 1

    const payload = {
      targetType: type,
      targetId: currentReplyTarget.value.targetId,
      parentId: currentReplyTarget.value.id,
      replyToUserId: currentReplyTarget.value.userId,
      content: replyContent.value
    }

    const apiUrl = type === 2 ? '/system/comment/addPost' : '/system/comment/add'

    await request.post(apiUrl, payload)

    ElMessage.success('回复成功！')
    replyDialogVisible.value = false
    fetchCommentList()
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '回复失败')
  } finally {
    replyLoading.value = false
  }
}

const threadModalRef = ref(null)
const openThreadModal = (commentId) => threadModalRef.value?.open(commentId)

const handleDeleteComment = (id) => {
  ElMessageBox.confirm('确定要彻底删除该留言吗？其子回复也会被一并清理！', '警告', { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' })
      .then(async () => {
        await request.delete(`/system/seller/interact/comment/${id}`)
        ElMessage.success('留言清理成功')
        fetchCommentList()
      }).catch(() => {})
}

const fetchPostList = async () => {
  postLoading.value = true
  try {
    const res = await request.get('/system/seller/interact/posts', {
      params: { pageNum: postPage.value, pageSize: 10 }
    })
    postList.value = res.data.records || []
    postTotal.value = res.data.total || 0
  } finally { postLoading.value = false }
}

const openPostDetail = (postId) => postDetailRef.value?.open(postId)

const openPublishDialog = () => {
  publishDialogVisible.value = true
}

const submitPost = async () => {
  if (!postForm.value.content.trim()) return ElMessage.warning('动态内容不能为空')
  publishLoading.value = true
  try {
    const payload = {
      title: postForm.value.title.trim(),
      content: postForm.value.content.trim(),
      images: uploadedImageList.value.join(',')
    }
    await request.post('/system/seller/interact/post/publish', payload)
    ElMessage.success('动态发布成功！')
    publishDialogVisible.value = false
    fetchPostList()
  } finally { publishLoading.value = false }
}

const handleDeletePost = (id) => {
  ElMessageBox.confirm('确定要删除这条动态吗？包含的图片和评论将被永久清理！', '警告', { type: 'error', confirmButtonText: '确认删除', cancelButtonText: '取消' })
      .then(async () => {
        await request.delete(`/system/seller/interact/post/${id}`)
        ElMessage.success('动态删除成功')
        fetchPostList()
      }).catch(() => {})
}

const beforeImageUpload = (file) => {
  const isImg = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!isImg) ElMessage.error('仅支持 JPG/PNG/WEBP 格式')
  return isImg
}
const handleImageSuccess = (res) => {
  if (res.code === 200) uploadedImageList.value.push(res.data)
}
const handleImageRemove = (file) => {
  if (file.response && file.response.data) {
    uploadedImageList.value = uploadedImageList.value.filter(u => u !== file.response.data)
  }
}
const resetPublishForm = () => {
  postForm.value = { title: '', content: '' }
  uploadedImageList.value = []
  if (uploadRef.value) uploadRef.value.clearFiles()
}

onMounted(() => {
  fetchReviewList()
})
</script>

<style scoped>
.custom-tabs { margin-bottom: 5px; }

.reply-target-box { background-color: #fdf6ec; border: 1px dashed #f3d19e; padding: 10px 15px; border-radius: 4px; }
.reply-target-box .label { font-size: 12px; color: #e6a23c; font-weight: bold; margin-bottom: 5px; }
.reply-target-box .content { font-size: 13px; color: #606266; font-style: italic; }
</style>
