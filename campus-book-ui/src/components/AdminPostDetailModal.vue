<template>
  <el-dialog
      v-model="visible"
      title="动态上下文审阅 "
      width="700px"
      destroy-on-close
      align-center
  >
    <div class="readonly-detail-container" v-loading="loading">

      <div class="main-post" v-if="postInfo">
        <div class="user-info">
          <el-avatar :size="40" :src="postInfo.authorAvatar ? (postInfo.authorAvatar) : '/avatar.svg'" />
          <div class="meta">
            <div class="name">{{ postInfo.authorName }} <el-tag size="small" type="primary">楼主</el-tag></div>
            <div class="time">{{ postInfo.createTime }} · 浏览 {{ postInfo.viewCount || 0 }}</div>
          </div>
        </div>

        <h3 v-if="postInfo.title" class="title">{{ postInfo.title }}</h3>
        <div class="content">{{ postInfo.content }}</div>

        <div class="images" v-if="postInfo.images">
          <el-image
              v-for="(img, idx) in postInfo.images.split(',')"
              :key="idx"
              :src="img"
              :preview-src-list="postInfo.images.split(',').map(i => i)"
              :initial-index="idx"
              preview-teleported
              fit="cover"
              class="post-img"
          />
        </div>
      </div>
      <el-empty v-else-if="!loading" description="该动态已被删除" />

      <el-divider border-style="dashed">评论区</el-divider>

      <div class="comments-area" v-if="commentList.length > 0">
        <div class="comment-item" v-for="(item, index) in pagedCommentList" :key="item.id">
          <el-avatar :size="36" :src="item.authorAvatar ? (item.authorAvatar) : '/avatar.svg'" />
          <div class="comment-body">
            <div class="meta">
              <span class="name">{{ item.authorName }}</span>
              <el-tag size="small" v-if="item.userId === postInfo?.userId" class="mini-tag">楼主</el-tag>
              <span class="floor">{{ commentFloorOffset + index + 2 }}楼 · {{ item.createTime }}</span>
            </div>

            <div v-if="item.status !== 0" class="blocked-text">🚫 该评论已被屏蔽</div>
            <div v-else>
              <div class="text">{{ item.content }}</div>
              <div class="images" v-if="item.images">
                <el-image
                    v-for="(img, idx) in item.images.split(',')"
                    :key="idx"
                    :src="img"
                    :preview-src-list="item.images.split(',').map(i => i)"
                    :initial-index="idx"
                    preview-teleported
                    fit="cover"
                    class="comment-img"
                />
              </div>
            </div>

            <div class="sub-comments" v-if="item.children && item.children.length > 0">
              <div class="sub-item" v-for="child in item.children" :key="child.id">
                <span class="sub-name">{{ child.authorName }}</span>
                <span v-if="child.replyToUserName" class="reply-to"> 回复 <span>@{{ child.replyToUserName }}</span></span>
                <span class="colon">:</span>
                <span v-if="child.status !== 0" class="blocked-text">🚫屏蔽</span>
                <span v-else class="sub-text">{{ child.content }}</span>
              </div>
            </div>

          </div>
        </div>
      </div>
      <div v-else style="text-align: center; color: #909399; font-size: 13px;">暂无评论</div>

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
  </el-dialog>
</template>

<script setup>
import { computed, ref } from 'vue'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'
import { useClientPagination } from '@/composables/useListWindow'

const visible = ref(false)
const loading = ref(false)
const postInfo = ref(null)
const commentList = ref([])
const {
  currentPage: commentCurrentPage,
  pageSize: commentPageSize,
  pageList: pagedCommentList,
  resetPage: resetCommentPage
} = useClientPagination(commentList, { pageSize: 8 })
const commentFloorOffset = computed(() => (commentCurrentPage.value - 1) * commentPageSize.value)

const open = async (postId) => {
  visible.value = true
  loading.value = true
  postInfo.value = null
  commentList.value = []
  resetCommentPage()

  try {
    // 复用已有的普通端查询接口
    const [pRes, cRes] = await Promise.all([
      request.get(`/system/post/detail?id=${postId}`),
      request.get(`/system/comment/list?targetType=2&targetId=${postId}`)
    ])
    postInfo.value = pRes.data
    commentList.value = cRes.data || []
  } catch (e) {
    ElMessage.error('无法拉取完整上下文，可能已被删除')
  } finally {
    loading.value = false
  }
}

defineExpose({ open })
</script>

<style scoped>
.readonly-detail-container { max-height: 60vh; overflow-y: auto; padding-right: 10px; }

/* 主楼 */
.main-post .user-info { display: flex; align-items: center; margin-bottom: 15px; }
.main-post .meta { margin-left: 10px; }
.main-post .name { font-weight: bold; font-size: 15px; color: #303133; }
.main-post .time { font-size: 12px; color: #909399; margin-top: 4px; }
.main-post .title { font-size: 18px; margin: 0 0 10px 0; color: #303133; }
.main-post .content { font-size: 15px; line-height: 1.6; white-space: pre-wrap; color: #303133; }
.post-img { width: 120px; height: 120px; border-radius: 6px; margin: 10px 10px 0 0; }

/* 评论区 */
.comment-item { display: flex; margin-bottom: 20px; }
.comment-body { margin-left: 12px; flex: 1; }
.comment-body .meta { display: flex; align-items: center; margin-bottom: 6px; }
.comment-body .name { font-weight: bold; font-size: 14px; color: #303133; margin-right: 8px; }
.comment-body .floor { font-size: 12px; color: #909399; margin-left: auto; }
.mini-tag { transform: scale(0.8); }
.comment-body .text { font-size: 14px; color: #303133; }
.comment-img { width: 80px; height: 80px; border-radius: 4px; margin: 8px 8px 0 0; }
.blocked-text { color: #f56c6c; font-size: 13px; font-style: italic; background: #fdf2f2; padding: 2px 6px; border-radius: 4px; display: inline-block; }

/* 楼中楼 */
.sub-comments { background: #f4f4f5; padding: 10px; border-radius: 6px; margin-top: 10px; }
.sub-item { font-size: 13px; margin-bottom: 6px; line-height: 1.5; }
.sub-item:last-child { margin-bottom: 0; }
.sub-name { color: #409EFF; font-weight: bold; }
.reply-to { color: #909399; }
.reply-to span { color: #409EFF; }
.colon { font-weight: bold; margin: 0 4px; }
.sub-text { color: #303133; }
.comment-pagination { display: flex; justify-content: center; margin-top: 16px; }
</style>
