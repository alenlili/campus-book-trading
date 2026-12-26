<template>
  <el-container class="admin-layout">
    <el-aside width="220px" class="admin-aside">
      <div class="admin-logo">管理后台</div>
      <el-menu
          :default-active="route.path"
          router
          class="admin-menu"
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
      >
        <el-sub-menu v-if="canVisit('/admin/config')" index="/admin/config">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统配置</span>
          </template>

          <el-menu-item v-if="canVisit('/admin/config/announcement')" index="/admin/config/announcement">
            <el-icon><Notification /></el-icon>
            <span>公告管理</span>
          </el-menu-item>

          <el-menu-item v-if="canVisit('/admin/config/banner')" index="/admin/config/banner">
            <el-icon><Picture /></el-icon>
            <span>轮播图管理</span>
          </el-menu-item>

          <el-menu-item v-if="canVisit('/admin/config/category')" index="/admin/config/category">
            <el-icon><Grid /></el-icon>
            <span>分类管理</span>
          </el-menu-item>
        </el-sub-menu>

        <el-menu-item v-if="canVisit('/admin/dashboard')" index="/admin/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据看板</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/user')" index="/admin/user">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/book')" index="/admin/book">
          <el-icon><Collection /></el-icon>
          <span>书籍管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/order')" index="/admin/order">
          <el-icon><List /></el-icon>
          <span>订单管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/interact')" index="/admin/interact">
          <el-icon><Message /></el-icon>
          <span>内容管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/feedback')" index="/admin/feedback">
          <el-icon><Message /></el-icon>
          <span>工单管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/chat')" index="/admin/chat">
          <el-icon><Service /></el-icon>
          <span>在线客服</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/admin/circles')" index="/admin/circles">
          <el-icon><ChatLineSquare /></el-icon>
          <span>圈子治理</span>
        </el-menu-item>
        <el-menu-item v-if="!sessionInfo().memberId" index="/admin/team">
          <el-icon><Key /></el-icon>
          <span>角色与子账号</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="admin-header">
        <div class="breadcrumb">
          <span class="breadcrumb-title">{{ route.meta.title || '管理控制台' }}</span>
        </div>
        <div class="admin-profile">
          <el-button type="danger" link @click="exitAdmin">退出系统</el-button>
        </div>
      </el-header>

      <el-main class="admin-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { Key, ChatLineSquare } from '@element-plus/icons-vue'
import {
  User,
  Collection,
  List,
  DataLine,
  Message,
  Grid,
  Notification,
  Service,
  Setting,
  Picture
} from '@element-plus/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { logout, canVisit, sessionInfo } from '@/utils/auth'

// 获取当前激活的路由对象，用于读取 meta 数据和路径映射
const route = useRoute()

// 获取全局路由实例，用于触发页面导航
const router = useRouter()

// 退出后台登录
const exitAdmin = () => {
  logout()
  ElMessage.success('已退出后台')
  router.push('/backend/login')
}
</script>

<style scoped>
/* 撑满全屏高度，避免底部留白 */
.admin-layout {
  height: 100vh;
}

.admin-aside {
  background-color: #304156;
  display: flex;
  flex-direction: column;
}

/* 侧边栏顶部系统名称标识 */
.admin-logo {
  height: 60px;
  line-height: 60px;
  text-align: center;
  color: #ffffff;
  font-size: 18px;
  font-weight: bold;
  background-color: #2b3643;
  letter-spacing: 1px;
}

/* 去除默认的右侧边框以避免与容器边距冲突 */
.admin-menu {
  flex: 1;
  border-right: none;
}

/* 顶部导航栏，采用两端对齐布局 */
.admin-header {
  background-color: #ffffff;
  border-bottom: 1px solid #dcdfe6;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 0 20px;
}

/* 顶部面包屑标题字号和加粗设定 */
.breadcrumb-title {
  font-weight: bold;
  font-size: 16px;
  color: #303133;
}

/* 主内容区域使用浅灰色背景区分层级感 */
.admin-main {
  background-color: #f0f2f5;
  padding: 20px;
}
</style>
