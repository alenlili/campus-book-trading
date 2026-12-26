<template>
  <el-card class="custom-panel-card" shadow="never">

    <div class="flex-nav-row">
      <div class="nav-item" :class="{ 'is-active': activeTab === 'replies' }" @click="toggleTab('replies')">
        <el-badge :value="unreadCounts.replies" :hidden="!unreadCounts.replies" class="nav-badge">
          <div class="nav-content">
            <el-icon class="nav-icon"><ChatDotSquare /></el-icon>
            <span class="nav-text" v-show="activeTab === 'replies' || !activeTab">回复</span>
          </div>
        </el-badge>
      </div>

      <div class="nav-item" :class="{ 'is-active': activeTab === 'likes' }" @click="toggleTab('likes')">
        <el-badge :value="unreadCounts.likes" :hidden="!unreadCounts.likes" class="nav-badge">
          <div class="nav-content">
            <el-icon class="nav-icon"><Pointer /></el-icon>
            <span class="nav-text" v-show="activeTab === 'likes' || !activeTab">赞与踩</span>
          </div>
        </el-badge>
      </div>

      <div class="nav-item" :class="{ 'is-active': activeTab === 'collections' }" @click="toggleTab('collections')">
        <div class="nav-content">
          <el-icon class="nav-icon"><Star /></el-icon>
          <span class="nav-text" v-show="activeTab === 'collections' || !activeTab">我的收藏</span>
        </div>
      </div>
    </div>

    <div class="expanded-content-box" v-if="activeTab">

      <div class="list-wrapper" v-if="activeTab === 'replies'" v-loading="loading.replies">
        <template v-if="lists.replies.length > 0">
          <div class="interaction-item clickable-item" v-for="item in lists.replies" :key="item.id" @click="handleItemClick(item)">
            <el-avatar :size="36" :src="item.triggerUserAvatar ? item.triggerUserAvatar : ''" @click.stop="goToUserProfile(item.triggerUserId)" class="clickable-avatar" />
            <div class="item-content">
              <div class="user-action">
                <span class="name" @click.stop="goToUserProfile(item.triggerUserId)">{{ item.triggerUserName }}</span>
                <span class="action">回复了你的{{ item.targetType === 1 ? '留言' : '帖子' }}</span>
                <span class="time">{{ item.createTime }}</span>
              </div>
              <div class="reply-text">{{ item.replyContent }}</div>
              <div class="target-text">"{{ item.targetContent }}"</div>
            </div>
          </div>
        </template>
        <el-empty v-else description="暂无新回复" :image-size="60" />
        <div class="panel-pagination" v-if="pagination.replies.total > pagination.replies.size">
          <el-pagination
              background
              layout="prev, pager, next"
              :total="pagination.replies.total"
              :page-size="pagination.replies.size"
              v-model:current-page="pagination.replies.page"
              @current-change="fetchTabList('replies')"
          />
        </div>
      </div>

      <div class="list-wrapper" v-if="activeTab === 'likes'" v-loading="loading.likes">
        <template v-if="lists.likes.length > 0">
          <div class="interaction-item clickable-item" v-for="item in lists.likes" :key="item.id" @click="handleItemClick(item)">
            <el-avatar :size="36" :src="item.triggerUserAvatar ? item.triggerUserAvatar : ''" @click.stop="goToUserProfile(item.triggerUserId)" class="clickable-avatar" />
            <div class="item-content">
              <div class="user-action">
                <span class="name" @click.stop="goToUserProfile(item.triggerUserId)">{{ item.triggerUserName }}</span>
                <span class="action" :class="item.actionType === 3 ? 'is-like' : 'is-dislike'">
                  {{ item.actionType === 3 ? '赞了' : '踩了' }}你的{{ item.targetType === 1 ? '评论' : '帖子' }}
                </span>
                <span class="time">{{ item.createTime }}</span>
              </div>
              <div class="target-text">"{{ item.targetContent }}"</div>
            </div>
          </div>
        </template>
        <el-empty v-else description="暂无互动" :image-size="60" />
        <div class="panel-pagination" v-if="pagination.likes.total > pagination.likes.size">
          <el-pagination
              background
              layout="prev, pager, next"
              :total="pagination.likes.total"
              :page-size="pagination.likes.size"
              v-model:current-page="pagination.likes.page"
              @current-change="fetchTabList('likes')"
          />
        </div>
      </div>

      <div class="list-wrapper" v-if="activeTab === 'collections'" v-loading="loading.collections">
        <template v-if="lists.collections.length > 0">
          <div class="interaction-item clickable-item" v-for="item in lists.collections" :key="item.id" @click="handleItemClick(item)">
            <el-avatar :size="36" :src="item.triggerUserAvatar ? item.triggerUserAvatar : ''" @click.stop="goToUserProfile(item.triggerUserId)" class="clickable-avatar" />
            <div class="item-content">
              <div class="user-action">
                <span class="name" @click.stop="goToUserProfile(item.triggerUserId)">{{ item.triggerUserName }}</span>
                <span class="action">发布的帖子</span>
                <span class="time">收藏于 {{ item.createTime }}</span>
              </div>
              <div class="target-text">"{{ item.targetContent }}"</div>
            </div>
          </div>
        </template>
        <el-empty v-else description="暂无收藏" :image-size="60" />
        <div class="panel-pagination" v-if="pagination.collections.total > pagination.collections.size">
          <el-pagination
              background
              layout="prev, pager, next"
              :total="pagination.collections.total"
              :page-size="pagination.collections.size"
              v-model:current-page="pagination.collections.page"
              @current-change="fetchTabList('collections')"
          />
        </div>
      </div>

    </div>

    <div class="empty-state" v-else>
      <el-icon :size="80" color="#f0f2f5"><Promotion /></el-icon>
      <p>点击上方或右侧查看</p>
    </div>

  </el-card>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ChatDotSquare, Pointer, Star, Promotion } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const emit = defineEmits(['open-detail']) // 向父组件发送打开详情的指令

// 选中的 Tab，默认为 null（全收起）
const activeTab = ref(null)

// 只有回复和点赞有红点，收藏没有
const unreadCounts = ref({ replies: 0, likes: 0 })
const lists = ref({ replies: [], likes: [], collections: [] })
const loading = ref({ replies: false, likes: false, collections: false })
const pagination = ref({
  replies: { page: 1, size: 8, total: 0 },
  likes: { page: 1, size: 8, total: 0 },
  collections: { page: 1, size: 8, total: 0 }
})

const interactionPaths = {
  replies: '/system/interaction/replies',
  likes: '/system/interaction/likes',
  collections: '/system/interaction/collections'
}

const isHiddenByRelation = (item) => {
  return Number(item?.relationStatus) === 3 || Number(item?.relationStatus) === 4
}

// 获取红点数 (挂载时触发)
const fetchUnreadCounts = async () => {
  try {
    const res = await request.get('/system/chat/community-notices')
    const notices = res.data || []

    unreadCounts.value = { replies: 0, likes: 0 }
    notices.forEach(msg => {
      if (msg.msgType === 6) unreadCounts.value.replies++
      if (msg.msgType === 7) unreadCounts.value.likes++
    })
  } catch (e) {
    console.warn('获取红点失败')
  }
}

// 开关逻辑
const toggleTab = async (tabName) => {
  if (activeTab.value === tabName) {
    activeTab.value = null
    return
  }
  activeTab.value = tabName

  await fetchTabList(tabName, { reset: true })

  if (tabName === 'replies') {
    if (unreadCounts.value.replies > 0) {
      await request.delete('/system/chat/community-notices/clear?type=6')
      unreadCounts.value.replies = 0
    }
  }
  else if (tabName === 'likes') {
    if (unreadCounts.value.likes > 0) {
      await request.delete('/system/chat/community-notices/clear?type=7')
      unreadCounts.value.likes = 0
    }
  }
}

const fetchTabList = async (tabName, options = {}) => {
  const state = pagination.value[tabName]
  if (!state) return
  if (options.reset) state.page = 1

  loading.value[tabName] = true
  try {
    const res = await request.get(interactionPaths[tabName], {
      params: { page: state.page, size: state.size }
    })
    lists.value[tabName] = (res.data?.records || []).filter(item => !isHiddenByRelation(item))
    state.total = res.data?.total || lists.value[tabName].length
  } finally {
    loading.value[tabName] = false
  }
}

// 跳转个人主页
const goToUserProfile = (uid) => {
  if (!uid) return
  window.open(router.resolve(`/user/${uid}`).href, '_blank')
}

// 路由分发器：点击列表项进行跳转
const handleItemClick = (item) => {
  // actionType: 1-收藏, 3-赞, 4-踩, 6-回复
  // 收藏的目标是动态，可以直接打开详情。
  if (item.actionType === 1) {
    emit('open-detail', item.targetId)
    return
  }

  // 评论回复
  if (item.actionType === 6) {
    // targetType: 1-书本的留言, 2-社区的帖子评论
    if (item.targetType === 1) {
      // 非社区留言，打开新标签页跳转到二手书详情
      window.open(router.resolve(`/book/${item.targetId}`).href, '_blank')
    } else {
      // 社区的，直接在右侧打开动态详情
      emit('open-detail', item.targetId)
    }
    return
  }

  // 点赞和点踩可能来自动态或评论。
  if (item.actionType === 3 || item.actionType === 4) {
    // targetType: 1-赞了评论, 2-赞了帖子
    if (item.targetType === 2) {
      emit('open-detail', item.targetId) // 赞了帖子，正常传帖子ID
    } else {
      // 赞了评论：由于 DTO 没带出评论所属的帖子 ID，暂时先通过提示或者当做特殊情况处理
      // 原帖已删除时不跳转。
      emit('open-detail', item.targetId)
      ElMessage.info('正在定位原帖...')
    }
  }
}

onMounted(() => {
  fetchUnreadCounts()
})
</script>

<style scoped>
.custom-panel-card {
  height: calc(100vh - 100px);
  position: sticky;
  top: 10px;
  border-radius: 12px;
  display: flex;
  flex-direction: column;
  background: #fff;
}

:deep(.el-card__body) {
  padding: 0;
  display: flex;
  flex-direction: column;
  height: 100%;
}

/* 排版：弹性伸缩导航 */
.flex-nav-row {
  display: flex;
  gap: 12px;
  padding: 16px;
  background: #fff;
  border-bottom: 1px solid #f0f2f5;
}

.nav-item {
  flex: 1; /* 默认均分宽度 */
  height: 60px;
  background: #f4f4f5;
  border-radius: 10px;
  display: flex;
  justify-content: center;
  align-items: center;
  cursor: pointer;
  transition: all 0.4s cubic-bezier(0.25, 0.8, 0.25, 1);
  color: #606266;
  position: relative;
  overflow: hidden;
}

.nav-item:hover {
  background: #e9e9eb;
}

/* 激活状态：变宽挤占空间，改变颜色 */
.nav-item.is-active {
  flex: 3;
  background: #409EFF;
  color: #fff;
  box-shadow: 0 4px 12px rgba(64, 158, 255, 0.3);
}

.nav-content {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  font-weight: bold;
}

.nav-icon { font-size: 20px; }
.nav-text { white-space: nowrap; }

:deep(.nav-badge) { display: inline-flex; }

/* 下方展出的内容框 */
.expanded-content-box {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  background: #fcfcfd;
  animation: slideDown 0.3s ease-out;
}

@keyframes slideDown {
  from { opacity: 0; transform: translateY(-10px); }
  to { opacity: 1; transform: translateY(0); }
}

.empty-state {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  color: #c0c4cc;
  font-size: 14px;
}

/* 可点击交互效果 */
.clickable-item {
  cursor: pointer;
  transition: background-color 0.2s;
  padding: 14px 10px !important;
  border-radius: 8px;
}
.clickable-item:hover {
  background-color: #f0f2f5;
}

.clickable-avatar {
  cursor: pointer;
  transition: opacity 0.2s;
}
.clickable-avatar:hover {
  opacity: 0.8;
}

.interaction-item {
  display: flex;
  gap: 12px;
  border-bottom: 1px dashed #ebeef5;
}
.interaction-item:last-child { border-bottom: none; }

.item-content { flex: 1; }
.user-action { font-size: 13px; margin-bottom: 6px; }
.user-action .name { font-weight: bold; color: #409EFF; margin-right: 5px; cursor: pointer; }
.user-action .name:hover { text-decoration: underline; }
.user-action .action { color: #606266; margin-right: 10px; }
.user-action .time { color: #909399; font-size: 12px; }

.is-like { color: #F56C6C !important; font-weight: bold; }
.is-dislike { color: #909399 !important; }

.reply-text { font-size: 14px; color: #303133; margin-bottom: 8px; line-height: 1.5; }
.target-text {
  font-size: 13px;
  color: #909399;
  background: #f0f2f5;
  padding: 8px 10px;
  border-radius: 6px;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
  overflow: hidden;
}
.panel-pagination { display: flex; justify-content: center; margin-top: 14px; }
</style>
