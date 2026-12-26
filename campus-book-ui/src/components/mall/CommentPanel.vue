<template>
  <el-card shadow="never" style="border-radius: 12px; width: 100%;">
    <template #header>
      <div style="font-weight: bold; font-size: 16px;">💬 去留言</div>
    </template>

    <div class="comment-input-box" style="display: flex; gap: 15px; margin-bottom: 25px;">
      <el-avatar :size="40" :src="currentUser.avatar ? (currentUser.avatar) : '/avatar.svg'" />
      <el-input
          v-model="newComment"
          :placeholder="currentUser.status === 1 ? '您的账号已被封禁，无法留言' : '看对眼了？问问卖家细节吧...'"
          :disabled="currentUser.status === 1"
          maxlength="200"
          show-word-limit
          @keyup.enter="submitComment"
      />
      <el-button type="primary" :disabled="currentUser.status === 1" @click="submitComment">发送留言</el-button>
    </div>

    <div class="comment-list" v-if="commentList.length > 0">
      <div class="comment-item root-comment" v-for="item in pagedComments" :key="item.id">
        <el-avatar :size="40" :src="item.authorAvatar ? (item.authorAvatar) : '/avatar.svg'" style="cursor: pointer;" @click="goToUserProfile(item.userId)" />

        <div class="comment-content-wrapper" style="flex: 1;">
          <div class="comment-header">
            <span class="author-name" @click="goToUserProfile(item.userId)">{{ item.authorName }}</span>
            <el-tag size="small" type="danger" effect="plain" v-if="item.userId === sellerId" class="role-tag">卖家</el-tag>
            <el-tag size="small" type="info" effect="dark" v-if="item.userStatus === 1" class="role-tag" style="margin-left: 5px;">已封禁</el-tag>
          </div>

          <div class="comment-text" v-if="item.status !== 0" style="color: #F56C6C; font-style: italic; background: #fdf2f2; padding: 4px 8px; border-radius: 4px;">
            <el-icon><Warning /></el-icon> 该内容因违规已被系统折叠/屏蔽
          </div>
          <div class="comment-text" v-else>{{ item.content }}</div>

          <div class="comment-footer">
            <span class="time">{{ item.createTime || '刚刚' }}</span>
            <span class="action-btn" v-if="item.userStatus !== 1 && item.status === 0" @click="openReply(item)">回复</span>
            <span class="action-btn delete-btn" v-if="currentUser.userId === item.userId" @click="handleDeleteComment(item.id)">删除</span>
            <span class="action-btn" style="color: #F56C6C;" v-if="currentUser.status !== 1 && currentUser.userId !== item.userId" @click="openReport(item.id)">举报</span>
          </div>

          <div class="children-list" v-if="item.children && item.children.length > 0">
            <div class="child-item" v-for="child in item.children" :key="child.id">
              <el-avatar :size="28" :src="child.authorAvatar ? (child.authorAvatar) : '/avatar.svg'" style="cursor: pointer;" @click="goToUserProfile(child.userId)" />

              <div class="child-content-wrapper" style="flex: 1;">
                <div class="comment-header">
                  <span class="author-name" @click="goToUserProfile(child.userId)">{{ child.authorName }}</span>
                  <el-tag size="small" type="danger" effect="plain" v-if="child.userId === sellerId" class="role-tag">卖家</el-tag>
                  <el-tag size="small" type="info" effect="dark" v-if="child.userStatus === 1" class="role-tag" style="margin-left: 5px;">已封禁</el-tag>
                  <span class="reply-target-text" v-if="child.replyToUserName">
                      回复 <span class="target-name">@{{ child.replyToUserName }}</span>
                  </span>
                </div>

                <div class="comment-text" v-if="child.status !== 0" style="color: #F56C6C; font-style: italic; background: #fdf2f2; padding: 4px 8px; border-radius: 4px;">
                  <el-icon><Warning /></el-icon> 该内容因违规已被系统折叠/屏蔽
                </div>
                <div class="comment-text" v-else>{{ child.content }}</div>

                <div class="comment-footer">
                  <span class="time">{{ child.createTime || '刚刚' }}</span>
                  <span class="action-btn" v-if="child.userStatus !== 1 && child.status === 0" @click="openReply(child)">回复</span>
                  <span class="action-btn delete-btn" v-if="currentUser.userId === child.userId" @click="handleDeleteComment(child.id)">删除</span>
                  <span class="action-btn" style="color: #F56C6C;" v-if="currentUser.status !== 1 && currentUser.userId !== child.userId" @click="openReport(child.id)">举报</span>
                </div>
              </div>
            </div>
          </div>

          <div class="inline-reply-box" v-if="activeRootId === item.id">
            <el-input
                v-model="replyContent"
                :placeholder="currentUser.status === 1 ? '您的账号已被封禁，无法回复' : '回复 @' + replyTargetName + ' :'"
                :disabled="currentUser.status === 1"
                size="small"
                ref="replyInputRef"
                @keyup.enter="submitReply"
            >
              <template #append>
                <el-button type="primary" :disabled="currentUser.status === 1" @click="submitReply">发送</el-button>
              </template>
            </el-input>
            <el-button link type="info" style="margin-left: 10px;" @click="cancelReply">取消</el-button>
          </div>

        </div>
      </div>
    </div>
    <el-empty v-else description="还没有人留言，快来抢沙发吧~" />

    <div class="comment-pagination" v-if="commentList.length > commentPageSize">
      <el-pagination
          background
          layout="total, prev, pager, next"
          :total="commentList.length"
          :page-size="commentPageSize"
          v-model:current-page="commentCurrentPage"
      />
    </div>

    <FeedbackDialog v-model="reportVisible" :type="3" :target-id="reportTargetId" />
  </el-card>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Warning } from '@element-plus/icons-vue'
import request from '@/utils/request'
import FeedbackDialog from "@/components/FeedbackDialog.vue"; // 引入举报组件
import { useClientPagination } from '@/composables/useListWindow'

const props = defineProps({
  currentUser: { type: Object, required: true },
  targetId: { type: [Number, String], required: true },
  targetType: { type: Number, default: 1 }, // 1代表书籍/商品留言
  sellerId: { type: [Number, String], required: true }
})

const emit = defineEmits(['require-login'])

const router = useRouter()

const newComment = ref('')
const commentList = ref([])

const {
  currentPage: commentCurrentPage,
  pageSize: commentPageSize,
  pageList: pagedComments,
  resetPage: resetCommentPage
} = useClientPagination(commentList, { pageSize: 8 })

watch(commentList, resetCommentPage)

// 回复目标和展开状态。
const activeRootId = ref(null)
const activeReplyId = ref(null)
const replyTargetName = ref('')
const replyContent = ref('')

const reportVisible = ref(false)
const reportTargetId = ref(null)

const currentUser = computed(() => props.currentUser)

const isHiddenByRelation = (item) => {
  return Number(item?.relationStatus) === 3 || Number(item?.relationStatus) === 4
}

const hideBlockedComments = (comments = []) => {
  return comments
      .filter(item => !isHiddenByRelation(item))
      .map(item => ({
        ...item,
        children: Array.isArray(item.children)
            ? item.children.filter(child => !isHiddenByRelation(child))
            : []
      }))
}

// 拉取留言数据（内部自管）
const fetchComments = async () => {
  if (!props.targetId) return
  try {
    const res = await request.get(`/system/comment/list?targetType=${props.targetType}&targetId=${props.targetId}`)
    commentList.value = hideBlockedComments(res.data || [])
  } catch (e) {
    console.warn('获取留言失败')
  }
}

// 登录后的留言需要按当前账号的屏蔽关系重新筛选。
watch([() => props.targetId, () => props.currentUser.userId], () => {
  if (props.targetId) fetchComments()
}, { immediate: true })

// 跳转用户主页
const goToUserProfile = (userId) => {
  if (!userId) return
  const routeUrl = router.resolve(`/user/${userId}`)
  window.open(routeUrl.href, '_blank')
}

// 唤起回复框
const openReply = (commentObj) => {
  activeRootId.value = commentObj.parentId === 0 || !commentObj.parentId ? commentObj.id : commentObj.parentId
  activeReplyId.value = commentObj.id
  replyTargetName.value = commentObj.authorName
  replyContent.value = ''
}

// 取消回复
const cancelReply = () => {
  activeRootId.value = null
  activeReplyId.value = null
  replyTargetName.value = ''
  replyContent.value = ''
}

// 提交方法
const doSubmitComment = async (parentId, content) => {
  const token = localStorage.getItem('token')
  if (!token) {
    emit('require-login')
    return
  }
  if (currentUser.value.status === 1) {
    ElMessage.error('您的账号已被封禁，无法操作')
    return
  }
  if (!content.trim()) {
    ElMessage.warning('留言内容不能为空')
    return
  }

  const payload = {
    targetType: props.targetType,
    targetId: props.targetId,
    content: content.trim(),
    parentId: parentId
  }

  try {
    await request.post('/system/comment/add', payload)
    ElMessage.success('发送成功！')
    newComment.value = ''
    cancelReply()
    await fetchComments()
  } catch (e) {
    ElMessage.error('发送失败')
  }
}

const submitComment = () => doSubmitComment(0, newComment.value)
const submitReply = () => doSubmitComment(activeReplyId.value, replyContent.value)

// 删除留言
const handleDeleteComment = (commentId) => {
  ElMessageBox.confirm('确定要删除这条留言吗？如果是主楼，其下的回复也会一并消失！', '确认', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    try {
      await request.delete(`/system/comment/delete/${commentId}`)
      ElMessage.success('删除成功')
      await fetchComments()
    } catch (error) {
      ElMessage.error('删除失败')
    }
  }).catch(() => {})
}

// 唤起举报面板 (内部处理，不再 emit 给父级)
const openReport = (commentId) => {
  if (!currentUser.value || !currentUser.value.userId) {
    emit('require-login')
    return
  }
  reportTargetId.value = commentId
  reportVisible.value = true
}
</script>

<style scoped>
.comment-input-box .el-input { flex: 1; }
.root-comment { display: flex; gap: 15px; margin-bottom: 20px; padding-bottom: 20px; border-bottom: 1px solid #ebeef5; }
.root-comment:last-child { border-bottom: none; margin-bottom: 0; padding-bottom: 0; }
.comment-header { display: flex; align-items: center; gap: 8px; margin-bottom: 6px; }
.author-name { font-size: 14px; color: #303133; font-weight: 600; cursor: pointer; transition: color 0.2s; }
.author-name:hover { color: #409EFF; }
.role-tag { transform: scale(0.9); }
.comment-text { font-size: 14px; color: #303133; line-height: 1.6; white-space: pre-wrap; }
.comment-footer { margin-top: 8px; display: flex; align-items: center; }
.comment-footer .time { font-size: 12px; color: #909399; }
.action-btn { font-size: 12px; color: #909399; margin-left: 15px; cursor: pointer; transition: color 0.2s; }
.action-btn:hover { color: #409EFF; }
.action-btn.delete-btn:hover { color: #f56c6c; }
.children-list { margin-top: 15px; padding: 15px 18px; background-color: #f8f9fa; border-radius: 8px; display: flex; flex-direction: column; gap: 16px; border: 1px solid #ebeef5; }
.child-item { display: flex; gap: 12px; }
.reply-target-text { font-size: 13px; color: #606266; margin-left: 4px; }
.target-name { color: #409EFF; cursor: pointer; font-weight: 500; margin: 0 2px; }
.inline-reply-box { margin-top: 15px; display: flex; align-items: center; background-color: #f4f4f5; padding: 12px 15px; border-radius: 8px; }
.inline-reply-box .el-input { flex: 1; }
:deep(.inline-reply-box .el-input-group__append) { background-color: #409EFF; border-color: #409EFF; color: white; padding: 0 20px; transition: all 0.2s; }
:deep(.inline-reply-box .el-input-group__append:hover) { background-color: #66b1ff; border-color: #66b1ff; }
:deep(.inline-reply-box .el-input-group__append .el-button) { color: white; border: none; background: transparent; font-weight: bold; }
.inline-reply-box .el-button--info.is-link { color: #909399; font-weight: 500; }
.inline-reply-box .el-button--info.is-link:hover { color: #f56c6c; }
.comment-pagination { display: flex; justify-content: center; margin-top: 18px; }
</style>
