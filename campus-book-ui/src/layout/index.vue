<template>
  <div class="community-layout">

    <header class="top-header">
      <div class="header-content">
        <div class="logo-area" @click="router.push('/mall')">
          <span class="logo-emoji">📚</span>
          <span class="logo-text">去淘书</span>
        </div>

        <div class="header-actions">
          <el-button link class="nav-btn" @click="openProtectedPath('/circles')">
            <el-icon><ChatDotRound /></el-icon> 书友圈
          </el-button>
          <template v-if="isLoggedIn">
            <el-button link class="nav-btn" @click="openNewTab('/library')">
              <el-icon><Reading /></el-icon> 电子书库
            </el-button>
            <el-button link class="nav-btn" @click="openNewTab('/profile')">
              <el-icon><User /></el-icon> 我的主页
            </el-button>

            <el-divider direction="vertical" />

            <span class="welcome-text">Hi, {{ userName }}</span>
            <el-button type="info" plain size="small" round @click="handleLogout">退出</el-button>
          </template>

          <template v-else>
            <el-button link class="nav-btn" @click="router.push('/backend/login')">
              <el-icon><Monitor /></el-icon> 后台入口
            </el-button>
            <el-button type="primary" round @click="goToLogin">登录 / 注册</el-button>
          </template>


        </div>
      </div>
      <AnnouncementWidget />
    </header>

    <main class="main-content">
      <router-view :key="$route.fullPath" />
    </main>

    <div class="side-toolbar">
      <div class="tool-item publish-item" @click="openProtectedPath('/publish')">
        <div class="icon-circle"><el-icon><Plus /></el-icon></div>
        <span>发布</span>
      </div>

      <div class="tool-item" @click="openProtectedPath('/favorite')">
        <el-icon><Star /></el-icon>
        <span>书单</span>
      </div>

      <div class="tool-item" @click="openProtectedPath('/space')">
        <el-icon><ChatDotRound /></el-icon>
        <span>动态</span>
      </div>

      <div class="tool-item" @click="openProtectedPath('/message')">
        <el-badge :value="unreadCount" :max="99" :hidden="unreadCount === 0" class="msg-badge">
          <el-icon><ChatDotRound /></el-icon>
        </el-badge>
        <span>消息</span>
      </div>

      <div class="tool-item" @click="openFeedbackDialog">
        <el-icon><Service /></el-icon>
        <span>反馈</span>
      </div>
    </div>

  </div>
  <FeedbackDialog v-model="feedbackVisible" :type="0" />
  <LoginModal v-model="loginModalVisible" @success="handleLoginSuccess" />
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { logout, sessionInfo } from '@/utils/auth'
import { useRouter } from 'vue-router'
import { User, Plus, Star, ChatDotRound, Monitor, Service, Reading } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { useChat } from '@/composables/useChat'
import { getUserInfo } from '@/api/user'
import {getAddressList} from "@/api/address.js";
import FeedbackDialog from "@/components/FeedbackDialog.vue";
import AnnouncementWidget from "@/components/AnnouncementWidget.vue";
import LoginModal from "@/components/LoginModal.vue";

const router = useRouter()
const { unreadCount, initWebSocket, closeWebSocket } = useChat()
const isLoggedIn = ref(!!localStorage.getItem('token'))
const userName = ref(sessionInfo().nickname || '同学')
const loginModalVisible = ref(false)
const pendingProtectedPath = ref('')
const feedbackVisible = ref(false)

const handleLogout = () => {
  logout()
  isLoggedIn.value = false
  ElMessage.success('已安全退出')
  router.push('/mall') // 退出后依然留在开放页面
}

// 游客去登录
const goToLogin = () => {
  router.push('/login')
}

// 新标签页打开路由
const openNewTab = (path) => {
  const routeUrl = router.resolve(path)
  window.open(routeUrl.href, '_blank')
}

const openProtectedPath = (path) => {
  if (!localStorage.getItem('token')) {
    pendingProtectedPath.value = path
    loginModalVisible.value = true
    return
  }
  openNewTab(path)
}

const handleLoginSuccess = () => {
  if (pendingProtectedPath.value === '__feedback__') {
    pendingProtectedPath.value = ''
    feedbackVisible.value = true
  } else if (pendingProtectedPath.value) {
    const path = pendingProtectedPath.value
    pendingProtectedPath.value = ''
    openNewTab(path)
  }
}

const resetLogin = () => {
  isLoggedIn.value = false
  userName.value = ''
  closeWebSocket()
}
function showUser() {
  userName.value = sessionInfo().nickname || '同学'
}

async function refreshIdentity() {
  const token = localStorage.getItem('token')
  const { userId, memberId } = sessionInfo()
  if (!token || !userId || memberId) return
  isLoggedIn.value = true
  showUser()
  initWebSocket()

  // 学校和默认收货城市供各页面共享。某一项暂时读不到时，保留它上一次的值。
  const [user, addresses] = await Promise.allSettled([getUserInfo(userId), getAddressList()])
  if (token !== localStorage.getItem('token')) return
  const updated = sessionInfo()
  if (user.status === 'fulfilled') Object.assign(updated, user.value.data)
  if (addresses.status === 'fulfilled') {
    const list = addresses.value.data || []
    const address = list.find(a => a.isDefault === 1) || list[0]
    updated.city = address?.city || ''
    updated.province = address?.province || ''
  }
  localStorage.setItem('userInfo', JSON.stringify(updated))
  window.dispatchEvent(new Event('identity-updated'))
}

onMounted(() => {
  window.addEventListener('auth-saved', refreshIdentity)
  window.addEventListener('identity-updated', showUser)
  window.addEventListener('auth-cleared', resetLogin)
  refreshIdentity()
})
onUnmounted(() => {
  window.removeEventListener('auth-saved', refreshIdentity)
  window.removeEventListener('identity-updated', showUser)
  window.removeEventListener('auth-cleared', resetLogin)
  closeWebSocket()
})

const openFeedbackDialog = () => {
  if (!isLoggedIn.value) {
    pendingProtectedPath.value = '__feedback__'
    loginModalVisible.value = true
    return
  }
  feedbackVisible.value = true
}

</script>

<style scoped>
/* 全局温和底色 */
.community-layout {
  min-height: 100vh;
  background-color: #f5f7fa;
  position: relative;
}

/* 顶部导航栏：白底、微阴影、常驻顶部 */
.top-header {
  background-color: rgba(255, 255, 255, 0.95);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid #ebeef5;
  position: sticky;
  top: 0;
  z-index: 100;
  height: 60px;
  display: flex;
  align-items: center;
  box-shadow: 0 2px 10px rgba(0,0,0,0.02);
}

.header-content {
  width: 100%;
  max-width: 1200px; /* 控制最大阅读宽度 */
  margin: 0 auto;
  padding: 0 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.logo-area {
  display: flex;
  align-items: center;
  cursor: pointer;
}
.logo-emoji { font-size: 24px; margin-right: 8px; }
.logo-text { font-size: 18px; font-weight: 800; color: #303133; letter-spacing: 1px; }

/* 右侧导航操作区 */
.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}
.nav-btn {
  color: #606266;
  font-size: 14px;
  font-weight: 500;
}
.nav-btn:hover { color: #409EFF; }
.nav-btn .el-icon { margin-right: 4px; font-size: 16px; }
.welcome-text { font-size: 13px; color: #909399; margin: 0 10px; }

/* 主体内容区：居中，限制最大宽度 */
.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px 20px 60px 20px;
}

/* 右侧悬浮工具栏 (胶囊状) */
.side-toolbar {
  position: fixed;
  right: clamp(12px, calc((100vw - 1370px) / 2), 30px);
  top: 50%;
  transform: translateY(-50%);
  background: #ffffff;
  border-radius: 30px;
  box-shadow: 0 8px 24px rgba(0,0,0,0.06);
  padding: 20px 10px;
  display: flex;
  flex-direction: column;
  gap: 25px;
  z-index: 99;
  border: 1px solid #f2f6fc;
}

.tool-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #909399;
  cursor: pointer;
  transition: all 0.3s ease;
}
.tool-item:hover {
  color: #409EFF;
  transform: translateY(-2px);
}
.tool-item .el-icon { font-size: 22px; margin-bottom: 4px; }
.tool-item span { font-size: 12px; }

/* 特殊的发布大按钮 */
.publish-item {
  color: #303133;
}
.publish-item:hover { color: #ff8c00; }
.icon-circle {
  width: 44px;
  height: 44px;
  background: linear-gradient(135deg, #ffd000, #ff8c00);
  border-radius: 50%;
  display: flex;
  justify-content: center;
  align-items: center;
  margin-bottom: 6px;
  box-shadow: 0 4px 10px rgba(255, 140, 0, 0.3);
}
.icon-circle .el-icon { color: #fff; font-size: 20px; margin: 0; }

.msg-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-right: 5px;
}

:deep(.el-badge__content.is-fixed) {
  top: 5px;
  right: 5px;
  transform: translateY(-50%) translateX(100%) scale(0.8);
}

/* 工具栏从正文外侧移到底部，给窄屏留出完整的筛选和阅读区域。 */
@media (min-width: 961px) and (max-width: 1399px) {
  .main-content { padding-right: 90px; }
}
@media (max-width: 960px), (max-height: 500px) {
  .side-toolbar {
    right: 0;
    left: 0;
    top: auto;
    bottom: 0;
    flex-direction: row;
    justify-content: space-around;
    gap: 0;
    border-radius: 14px 14px 0 0;
    padding: 8px 0 calc(8px + env(safe-area-inset-bottom));
    transform: none;
  }
  .tool-item { flex: 1; justify-content: center; }
  .icon-circle { height: 26px; width: 26px; margin-bottom: 3px; }
  .main-content { padding: 16px 12px calc(90px + env(safe-area-inset-bottom)); }
  .header-content { padding: 0 12px; min-width: 0; }
  .welcome-text, .el-divider { display: none; }
  .header-actions { gap: 8px; }
  .header-actions .el-button { margin: 0; }
}
@media (max-width: 680px) {
  .header-content { flex-wrap: wrap; gap: 8px; padding: 10px 12px; }
  .top-header { height: auto; }
  .header-actions { width: 100%; overflow-x: auto; gap: 12px; }
  .nav-btn { font-size: 13px; }
  .nav-btn .el-icon { display: none; }
  .top-header :deep(.announcement-widget) { position: absolute; right: 0; top: 12px; }
}
</style>
