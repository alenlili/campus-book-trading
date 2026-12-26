<template>
  <div class="post-feed-container" v-loading="loading">

    <el-empty v-if="!loading && postList.length === 0" description="这里空空如也~" />

    <div class="feed-list" v-else>
      <div class="tieba-post-card" v-for="post in postList" :key="post.id" @click="handleOpenDetail(post.id)">

        <div class="post-header">
          <el-avatar
              :size="36"
              :src="post.authorAvatar ? (post.authorAvatar) : '/avatar.svg'"
              class="clickable-avatar"
              @click.stop="goToUserProfile(post.userId)"
          />
          <div class="header-info">
            <div class="nickname" @click.stop="goToUserProfile(post.userId)">
              {{ post.authorName || '热心用户' }}
            </div>
            <div class="time">{{ post.createTime || '刚刚' }}</div>
          </div>

          <el-button v-if="isMyPost(post.userId)" type="danger" text size="small" @click.stop="deletePost(post.id)">
            删除
          </el-button>
        </div>

        <div class="post-body">
          <h3 class="post-title" v-if="post.title">{{ post.title }}</h3>
          <p class="post-content snippet-text">{{ post.content }}</p>
        </div>

        <div class="post-media" v-if="post.images">
          <el-image
              v-for="(img, index) in getPreviewImages(post.images)"
              :key="index"
              :src="img"
              fit="cover"
              class="preview-img"
              lazy
          />
          <div class="more-img-mask" v-if="getImageCount(post.images) > 3">
            +{{ getImageCount(post.images) - 3 }}
          </div>
        </div>

        <div class="post-footer">
          <span class="stat-item"><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
          <div class="right-stats">
            <span class="stat-item clickable-stat" :class="{ 'is-collected': post.isCollected }" @click.stop="handleCollect(post)">
              <el-icon><Star /></el-icon> {{ post.collectCount || 0 }}
            </span>
            <span class="stat-item clickable-stat" :class="{ 'is-liked': post.isLiked }" @click.stop="handleLike(post)">
              <el-icon><Pointer /></el-icon> {{ post.likeCount || 0 }}
            </span>
            <span class="stat-item clickable-stat" :class="{ 'is-disliked': post.isDisliked }" @click.stop="handleDislike(post)">
              <el-icon><Bottom /></el-icon> {{ post.dislikeCount || 0 }}
            </span>
            <span class="stat-item">
              <el-icon><ChatDotSquare /></el-icon> {{ post.commentCount || 0 }}
            </span>
          </div>
        </div>

      </div>
    </div>

    <div class="pagination-box" v-if="total > 0">
      <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          layout="prev, pager, next"
          :total="total"
          @current-change="fetchData"
      />
    </div>

  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {View, ChatDotSquare, Pointer, Bottom, Star} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { usePostActions } from '@/composables/usePostActions'

const props = defineProps({
  feedType: { type: String, required: true }, // 'my-feed' 或 'following-feed'
  communityId: { type: [Number, String], default: null } // 用于查询个人空间
})

const router = useRouter()

const loading = ref(false)
const postList = ref([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(10)


const currentUser = JSON.parse(localStorage.getItem('userInfo') || '{}')

const fetchData = async () => {
  loading.value = true
  try {
    const params = {
      page: currentPage.value,
      size: pageSize.value,
      feedType: props.feedType === 'following-feed' ? 1 : 0
    }

    // 如果是看“我的动态”，才传 communityId
    if (props.feedType === 'my-feed') {
      params.communityId = props.communityId
    }

    const res = await request.get('/system/post/list', { params })
    postList.value = res.data.records || res.data.rows || []
    total.value = res.data.total || 0
  } catch (e) {
    ElMessage.error('获取动态失败')
  } finally {
    loading.value = false
  }
}

// 发布完成后回到第一页，按发布时间查看新动态。
defineExpose({
  refresh() {
    currentPage.value = 1
    return fetchData()
  }
})

// 监听 Tab 切换，重置页码并刷新
watch(() => props.feedType, () => {
  currentPage.value = 1
  fetchData()
})

onMounted(fetchData)


const goToUserProfile = (userId) => {
  if (!userId) return
  window.open(router.resolve(`/user/${userId}`).href, '_blank')
}

const isMyPost = (postUserId) => {
  return String(postUserId) === String(currentUser.userId)
}

const deletePost = (postId) => {
  ElMessageBox.confirm('确定要删除这条动态吗？删除后不可恢复', '提示', { type: 'warning' })
      .then(async () => {
        await request.post('/system/post/delete', `id=${postId}`, {
          headers: { 'Content-Type': 'application/x-www-form-urlencoded' }
        })
        ElMessage.success('删除成功')
        fetchData() // 删完立刻刷新列表
      }).catch(() => {})
}

// 图片处理逻辑
const getPreviewImages = (imagesStr) => {
  if (!imagesStr) return []
  return imagesStr.split(',').slice(0, 3) // 最多切出3张预览
}
const getImageCount = (imagesStr) => {
  if (!imagesStr) return 0
  return imagesStr.split(',').length
}

const emit = defineEmits(['open-detail'])

const handleOpenDetail = (postId) => {
  emit('open-detail', postId);
}

const { handleLike, handleDislike, handleCollect } = usePostActions(
  id => postList.value.find(post => post.id === id)
)
</script>

<style scoped>
.post-feed-container {
  width: 100%;
}

/* 贴吧风格的扁平化卡片 */
.tieba-post-card {
  padding: 16px 20px;
  border-bottom: 1px solid #f0f2f5;
  cursor: pointer;
  transition: background-color 0.2s;
}
.tieba-post-card:hover {
  background-color: #fafafa;
}

/* 头部：头像与昵称 */
.post-header {
  display: flex;
  align-items: center;
  margin-bottom: 12px;
}
.clickable-avatar {
  cursor: pointer;
  border: 1px solid #ebeef5;
}
.header-info {
  margin-left: 10px;
  flex: 1;
}
.header-info .nickname {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.header-info .nickname:hover {
  color: #409EFF;
}
.header-info .time {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

/* 主体内容 */
.post-body {
  margin-bottom: 12px;
}
.post-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin: 0 0 8px 0;
}
.snippet-text {
  font-size: 14px;
  color: #606266;
  line-height: 1.5;
  margin: 0;
  /* 文字最多显示 3 行，超出省略号 */
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
  overflow: hidden;
}

/* 图片九宫格（最多3张同行） */
.post-media {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  position: relative;
}
.preview-img {
  width: 110px;
  height: 110px;
  border-radius: 6px;
  border: 1px solid #ebeef5;
}
.more-img-mask {
  position: absolute;
  left: 236px; /* 第三张图的位置 (110*2 + 8*2) */
  width: 110px;
  height: 110px;
  background: rgba(0,0,0,0.5);
  color: #fff;
  font-size: 24px;
  font-weight: bold;
  display: flex;
  justify-content: center;
  align-items: center;
  border-radius: 6px;
  pointer-events: none;
}

/* 底部数据条 */
.post-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #909399;
  font-size: 13px;
  margin-top: 8px;
}
.right-stats {
  display: flex;
  gap: 16px;
}
.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
}
.is-collected { color: #e6a23c; }
.is-disliked { color: #606266; font-weight: bold; }
.is-liked {
  color: #F56C6C;
}

/* 分页器 */
.pagination-box {
  display: flex;
  justify-content: center;
  padding: 20px 0;
}

.detail-placeholder-box {
  min-height: 200px;
  padding: 20px;
}
</style>
