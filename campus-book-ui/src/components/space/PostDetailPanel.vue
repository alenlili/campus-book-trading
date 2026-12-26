<template>
  <el-card class="detail-panel-card" shadow="never" v-loading="loading">

    <div class="panel-header">
      <div class="header-left">
        <span class="header-title">动态详情</span>
        <el-tag size="small" type="info" v-if="postInfo" class="header-tag">
          {{ commentList.length }} 条回复
        </el-tag>
      </div>
      <el-button circle text @click="$emit('close')">
        <el-icon><Close /></el-icon>
      </el-button>
    </div>

    <div class="detail-scroll-container">

      <div class="floor-item main-post-floor" v-if="postInfo">
        <div class="floor-header">
          <el-avatar
              :size="45"
              :src="postInfo.authorAvatar ? (postInfo.authorAvatar) : '/avatar.svg'"
              @click="goToUserProfile(postInfo.userId)"
              class="clickable"
          />
          <div class="user-meta">
            <div class="name-row">
              <span class="author-name" @click="goToUserProfile(postInfo.userId)">{{ postInfo.authorName || '热心用户' }}</span>
              <el-tag size="small" type="primary" effect="dark" class="role-tag">楼主</el-tag>
            </div>
            <div class="time-row">
              <span>1楼</span>
              <span class="dot-sep">·</span>
              <span>{{ postInfo.createTime || '刚刚' }}</span>
              <span class="dot-sep">·</span>
              <span><el-icon><View /></el-icon> {{ postInfo.viewCount || 0 }}</span>
            </div>
          </div>
        </div>

        <div class="floor-content">
          <h2 class="post-title" v-if="postInfo.title">{{ postInfo.title }}</h2>
          <p class="post-text">{{ postInfo.content }}</p>

          <div class="post-images" v-if="postInfo.images">
            <el-image
                v-for="(img, idx) in postInfo.images.split(',')"
                :key="idx"
                :src="img"
                :preview-src-list="postInfo.images.split(',').map(i => i)"
                :initial-index="idx"
                :preview-teleported="true"
                :z-index="9999"
                fit="cover"
                class="content-img"
                lazy
            />
          </div>

          <div class="main-post-actions">
            <div class="action-item" :class="{'is-liked': postInfo.isLiked}" @click="handleLike(postInfo, 2)">
              <el-icon><Pointer /></el-icon>
              <span>{{ postInfo.likeCount || 0 }}</span>
            </div>

            <div class="action-item" :class="{'is-disliked': postInfo.isDisliked}" @click="handleDislike(postInfo, 2)">
              <el-icon><Bottom /></el-icon>
              <span>{{ postInfo.dislikeCount || 0 }}</span>
            </div>
            <div class="action-item" :class="{'is-collected': postInfo.isCollected}" @click="handleCollect(postInfo)">
              <el-icon><Star /></el-icon>
              <span>{{ postInfo.isCollected ? '已收藏' : '收藏' }}</span>
            </div>
            <div class="action-item" v-if="postInfo.userId !== currentUser.userId" @click="openPostReport">
              <el-icon><Warning /></el-icon> <span>举报</span>
            </div>
          </div>
        </div>
      </div>

      <el-divider border-style="dashed" />

      <div class="comments-area" v-if="commentList.length > 0">
        <div class="floor-item root-comment" v-for="(item, index) in pagedCommentList" :key="item.id">

          <div class="floor-header">
            <el-avatar
                :size="40"
                :src="item.authorAvatar ? (item.authorAvatar) : '/avatar.svg'"
                @click="goToUserProfile(item.userId)"
                class="clickable"
            />
            <div class="user-meta">
              <div class="name-row">
                <span class="author-name" @click="goToUserProfile(item.userId)">{{ item.authorName }}</span>
                <el-tag size="small" type="primary" effect="plain" v-if="item.userId === postInfo?.userId" class="role-tag">楼主</el-tag>
              </div>
              <div class="time-row">
                <span>{{ commentFloorOffset + index + 2 }}楼</span>
                <span class="dot-sep">·</span>
                <span>{{ item.createTime || '刚刚' }}</span>
              </div>
            </div>
          </div>

          <div class="floor-content">
            <div class="comment-status-box" v-if="item.status !== 0 || item.relationStatus === 3">
              <el-icon><Warning v-if="item.status !== 0" /><Lock v-else /></el-icon>
              {{ item.status !== 0 ? '该内容因违规已被屏蔽' : '由于隐私设置，该内容已折叠' }}
            </div>

            <template v-else>
              <div class="comment-text">{{ item.content }}</div>
              <div class="comment-images" v-if="item.images">
                <el-image
                    v-for="(img, idx) in item.images.split(',')"
                    :key="idx"
                    :src="img"
                    :preview-src-list="item.images.split(',').map(i => i)"
                    :initial-index="idx"
                    :preview-teleported="true"
                    :z-index="9999"
                    fit="cover"
                    class="comment-img"
                    lazy
                />
              </div>
            </template>

            <div class="comment-actions">
              <template v-if="item.status === 0 && item.relationStatus !== 3">
                <span class="btn" :class="{'is-liked': item.isLiked}" @click="handleLike(item, 1)">
                  <el-icon><Pointer /></el-icon> {{ item.likeCount || 0 }}
                </span>
                <span class="btn" :class="{'is-disliked': item.isDisliked}" @click="handleDislike(item, 1)">
                  <el-icon><Bottom /></el-icon> {{ item.dislikeCount || 0 }}
                </span>
                <span class="btn" @click="openReply(item)">回复</span>
              </template>
              <span class="btn delete" v-if="currentUser.userId === item.userId" @click="handleDelete(item.id)">删除</span>
              <span class="btn report" v-else @click="openReport(item.id)">举报</span>
            </div>

            <div class="sub-comments-wrapper" v-if="item.children && item.children.length > 0">
              <div class="child-item" v-for="child in item.children" :key="child.id">
                <span class="child-author" @click="goToUserProfile(child.userId)">
                  {{ child.authorName }}
                  <el-tag v-if="child.userId === postInfo?.userId" size="small" class="mini-tag">楼主</el-tag>
                </span>
                <span class="child-status" v-if="child.status !== 0 || child.relationStatus === 3">
                  <el-icon><Warning v-if="child.status !== 0" /><Lock v-else /></el-icon>
                  {{ child.status !== 0 ? '该回复因违规已被屏蔽' : '由于隐私设置，该回复已折叠' }}
                </span>
                <template v-else>
                  <span v-if="child.replyToUserName" class="reply-to">
                    回复 <span class="at">@{{ child.replyToUserName }}</span>
                  </span>
                  <span class="colon">:</span>
                  <span class="child-content">{{ child.content }}</span>
                </template>

                <div class="child-footer">
                  <span class="time">{{ child.createTime || '刚刚' }}</span>
                  <template v-if="child.status === 0 && child.relationStatus !== 3">
                    <span class="btn action-btn" :class="{'is-liked': child.isLiked}" @click="handleLike(child, 1)">
                      <el-icon><Pointer /></el-icon> {{ child.likeCount || 0 }}
                    </span>
                    <span class="btn action-btn" :class="{'is-disliked': child.isDisliked}" @click="handleDislike(child, 1)">
                      <el-icon><Bottom /></el-icon> {{ child.dislikeCount || 0 }}
                    </span>
                    <span class="btn" @click="openReply(child, item.id)">回复</span>
                  </template>
                  <span class="btn delete" v-if="currentUser.userId === child.userId" @click="handleDelete(child.id)">删除</span>
                  <span class="btn report" v-else @click="openReport(child.id)">举报</span>
                </div>
              </div>
            </div>

          </div>
        </div>

        <div class="comment-pagination" v-if="commentList.length > commentPageSize">
          <el-pagination
              background
              layout="total, prev, pager, next"
              :total="commentList.length"
              :page-size="commentPageSize"
              v-model:current-page="commentCurrentPage"
          />
        </div>
      </div>
      <el-empty v-else description="暂无回复，快来抢沙发" :image-size="60" />

      <div style="height: 140px;"></div>
    </div>

    <div class="bottom-publisher">
      <div class="reply-info-bar" v-if="activeReplyId">
        <span>正在回复 @{{ replyTargetName }}</span>
        <el-icon class="close-btn" @click="cancelReply"><Close /></el-icon>
      </div>

      <div class="input-row">
        <el-input
            v-model="replyContent"
            type="textarea"
            :autosize="{ minRows: 1, maxRows: 4 }"
            :placeholder="activeReplyId ? '写下你的回复...' : '发表你的看法...'"
            resize="none"
            @keyup.enter.exact="submitReply"
        />
        <el-button type="primary" round :loading="submitting" @click="submitReply">发送</el-button>
      </div>

      <div class="image-uploader-row" v-if="!activeReplyId">
        <el-upload
            ref="uploadRef"
            action="/system/file/upload"
            list-type="picture-card"
            :data="{ module: 'comment' }"
            :before-upload="beforeImageUpload"
            :on-success="handleImageSuccess"
            :on-remove="handleImageRemove"
            :limit="3"
            class="mini-uploader"
        >
          <el-icon><Picture /></el-icon>
        </el-upload>
      </div>
    </div>

    <FeedbackDialog v-model="reportVisible" :type="reportType" :target-id="reportTargetId" />
  </el-card>
</template>

<script setup>
import { ref, computed, watch, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {Close, View, Pointer, Bottom, Warning, Lock, Picture, Star} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { usePostActions } from '@/composables/usePostActions'
import FeedbackDialog from "@/components/FeedbackDialog.vue"
import { useClientPagination } from '@/composables/useListWindow'

const props = defineProps({
  postId: { type: [Number, String], required: true } // 接收外部传入的帖子 ID
})
const emit = defineEmits(['close', 'require-login'])
const router = useRouter()

const loading = ref(false)
const postInfo = ref(null) // 存储主贴详情数据
const commentList = ref([]) // 存储评论树状列表数据
const currentUser = JSON.parse(localStorage.getItem('userInfo') || '{}')

const {
  currentPage: commentCurrentPage,
  pageSize: commentPageSize,
  pageList: pagedCommentList,
  resetPage: resetCommentPage
} = useClientPagination(commentList, { pageSize: 8 })

const commentFloorOffset = computed(() => (commentCurrentPage.value - 1) * commentPageSize.value)

watch(commentList, resetCommentPage)

// 回复与上传状态变量
const replyContent = ref('') // 回复框的文本内容
const activeReplyId = ref(null) // 正在回复的具体评论 ID（null 为直通主贴）
const activeRootId = ref(null)  // 同一条根评论下的回复平铺展示。
const replyTargetName = ref('') // 正在回复的用户名
const submitting = ref(false) // 提交按钮状态
const uploadedImageList = ref([]) // 上传成功的图片路径数组
const uploadRef = ref(null)

// 举报状态变量
const reportVisible = ref(false) // 举报弹窗开关
const reportTargetId = ref(null) // 要举报的目标 ID
const reportType = ref(3) // 举报目标类型：默认为 3 (评论)

/**
 * 拉取数据方法
 * 包含详情获取与评论列表获取，处理了兜底逻辑防止页面 NaN 报错
 */
const fetchDetailAndComments = async () => {
  loading.value = true
  try {
    // 聚合查询：一次发出请求提高加载速度
    const [pRes, cRes] = await Promise.all([
      request.get(`/system/post/detail?id=${props.postId}`),
      request.get(`/system/comment/list?targetType=2&targetId=${props.postId}`)
    ])

    // 尚未发生互动时，计数可能为空。
    if (pRes.data) {
      pRes.data.isLiked = pRes.data.isLiked || false;
      pRes.data.likeCount = pRes.data.likeCount || 0;
      pRes.data.dislikeCount = pRes.data.dislikeCount || 0;
    }

    // 更新页面响应式数据
    postInfo.value = pRes.data
    commentList.value = cRes.data || []

    // 切换动态时从正文开头显示。
    nextTick(() => {
      const container = document.querySelector('.detail-scroll-container')
      if (container) container.scrollTop = 0
    })
  } catch (e) {
    ElMessage.error('加载详情失败')
  } finally {
    loading.value = false
  }
}

// 跳转用户个人主页
const goToUserProfile = (uid) => window.open(router.resolve(`/user/${uid}`).href, '_blank')

// 点击“回复”按钮唤出回复目标状态
const openReply = (comment, rootId = null) => {
  activeReplyId.value = comment.id
  activeRootId.value = rootId || comment.id // 如果传了 rootId 说明是在回复子评论
  replyTargetName.value = comment.authorName
}

// 取消回复状态（恢复到直接评论帖子）
const cancelReply = () => {
  activeReplyId.value = null
  activeRootId.value = null
  replyTargetName.value = ''
  replyContent.value = ''
}

// 提交评论/回复的接口调用
const submitReply = async () => {
  if (!replyContent.value.trim()) return ElMessage.warning('内容不能为空')
  submitting.value = true
  try {
    // 回复帖子使用独立的评论接口
    await request.post('/system/comment/addPost', {
      targetType: 2,
      targetId: props.postId,
      content: replyContent.value.trim(),
      parentId: activeReplyId.value || 0,
      images: !activeReplyId.value ? uploadedImageList.value.join(',') : ''
    })
    ElMessage.success('发布成功')

    // 重新拉取一次最新数据
    fetchDetailAndComments()

    // 清理前端状态与图片组件
    cancelReply()
    uploadedImageList.value = []
    if (uploadRef.value) uploadRef.value.clearFiles()
  } catch (e) {
    ElMessage.error('发布失败')
  } finally {
    submitting.value = false
  }
}

const { handleLike, handleDislike, handleCollect } = usePostActions(
  id => postInfo.value?.id === id ? postInfo.value : null
)

// 打开评论举报弹窗
const openReport = (id) => {
  reportType.value = 3
  reportTargetId.value = id
  reportVisible.value = true
}

// 打开主楼帖子举报弹窗
const openPostReport = () => {
  if (!currentUser.userId) return emit('require-login')
  reportType.value = 5 // 定义 5 为举报社区帖子的类别
  reportTargetId.value = postInfo.value.id
  reportVisible.value = true
}

// 图片上传相关限制方法
const beforeImageUpload = (file) => {
  const isImg = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!isImg) ElMessage.error('格式不支持')
  return isImg
}

const handleImageSuccess = (res) => {
  if (res.code === 200) uploadedImageList.value.push(res.data)
}

const handleImageRemove = (file) => {
  if (file.response) {
    uploadedImageList.value = uploadedImageList.value.filter(u => u !== file.response.data)
  }
}

// 删除留言逻辑
const handleDelete = (id) => {
  ElMessageBox.confirm('确定要删除吗？', '提示', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    try {
      await request.delete(`/system/comment/delete/${id}`)
      ElMessage.success('删除成功')
      // 成功后重新拉取渲染列表
      fetchDetailAndComments()
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '删除失败')
    }
  }).catch(() => {})
}

// 左侧切换帖子时，详情面板会复用同一组件。
watch(() => props.postId, (newId) => {
  if (newId) {
    fetchDetailAndComments();
  }
}, { immediate: true }) // immediate 表示组件刚挂载时立即执行一次
</script>

<style scoped>
/* 面板级布局控制 */
.detail-panel-card {
  position: sticky; /* 使面板固定在右边视口位置 */
  top: 10px;
  height: calc(100vh - 100px);
  display: flex;
  flex-direction: column;
  border-radius: 12px;
}
:deep(.el-card__body) { padding: 0; display: flex; flex-direction: column; height: 100%; }

/* 头部布局控制 */
.panel-header {
  padding: 15px 20px;
  background: #f8f9fa;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.header-left { display: flex; align-items: center; gap: 10px; }
.header-title { font-weight: bold; font-size: 16px; color: #303133; }

/* 中间区域滚动控制 */
.detail-scroll-container { flex: 1; overflow-y: auto; padding: 20px; }

/* 贴吧式楼层通用样式 */
.floor-item { margin-bottom: 25px; }
.floor-header { display: flex; gap: 12px; align-items: flex-start; }
.user-meta { flex: 1; }
.name-row { display: flex; align-items: center; gap: 8px; font-weight: bold; font-size: 14px; }
.time-row { font-size: 12px; color: #909399; margin-top: 4px; }
.dot-sep { margin: 0 6px; }

/* 内容缩进对齐控制 */
.floor-content { padding-left: 57px; margin-top: 10px; }
.main-post-floor .floor-content { padding-left: 0; } /* 主楼不缩进，更有张力 */
.post-title { font-size: 18px; margin-bottom: 12px; }
.post-text { line-height: 1.6; white-space: pre-wrap; font-size: 15px; }
.content-img { width: 150px; height: 150px; margin: 10px 8px 0 0; border-radius: 8px; }

/* 底部动作栏样式控制 */
.main-post-actions { display: flex; gap: 20px; margin-top: 15px; }
.action-item {
  display: flex; align-items: center; gap: 5px; color: #909399; cursor: pointer; font-size: 14px;
}
/* 状态反转颜色反馈 */
.is-liked { color: #f56c6c !important; }
.is-disliked { color: #909399 !important; font-weight: bold; }

.comment-text { font-size: 14px; color: #303133; }
.comment-images { margin-top: 10px; display: flex; gap: 5px; }
.comment-img { width: 80px; height: 80px; border-radius: 4px; }
.comment-actions { margin-top: 8px; display: flex; gap: 15px; font-size: 12px; color: #909399; }
.comment-actions .btn { cursor: pointer; display: inline-flex; align-items: center; gap: 3px; }
.comment-actions .btn:hover { color: #409eff; }

/* 楼中楼样式控制 */
.sub-comments-wrapper {
  background: #f7f8fa; padding: 10px 15px; border-radius: 8px; margin-top: 12px;
}
.child-item { font-size: 13px; margin-bottom: 8px; padding-bottom: 8px; border-bottom: 1px dashed #eee; }
.child-author { color: #409eff; font-weight: bold; cursor: pointer; }
.reply-to .at { color: #409eff; }
.child-status { display: inline-flex; align-items: center; gap: 4px; margin-left: 8px; color: #909399; font-style: italic; }

.child-footer { display: flex; gap: 12px; font-size: 11px; color: #999; margin-top: 6px; }
.child-footer .btn { cursor: pointer; display: inline-flex; align-items: center; gap: 3px; }
.child-footer .btn:hover { color: #409eff; }

/* 吸底组件固定定位与布局 */
.bottom-publisher {
  background: #fff; border-top: 1px solid #ebeef5; padding: 15px 20px;
  position: absolute; bottom: 0; left: 0; right: 0; box-shadow: 0 -2px 10px rgba(0,0,0,0.05);
}
.input-row { display: flex; gap: 12px; align-items: flex-end; }
.reply-info-bar {
  display: flex; justify-content: space-between; background: #f0f9eb;
  padding: 4px 10px; border-radius: 4px; font-size: 12px; color: #67c23a; margin-bottom: 10px;
}
.mini-uploader :deep(.el-upload--picture-card) { width: 50px; height: 50px; line-height: 50px; }
.mini-uploader :deep(.el-upload-list__item) { width: 50px; height: 50px; }

/* 鼠标交互样式增强 */
.clickable {
  cursor: pointer;
  transition: opacity 0.2s;
}
.clickable:hover {
  opacity: 0.8;
}

.is-collected { color: #E6A23C !important; font-weight: bold; }
.comment-pagination { display: flex; justify-content: center; margin: 18px 0 6px; }
</style>
