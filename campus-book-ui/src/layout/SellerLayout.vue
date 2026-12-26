<template>
  <el-container class="seller-layout-container">
    <el-aside width="220px" class="aside-menu">
      <div class="logo-box">
        <el-icon :size="24" color="#E6A23C"><Shop /></el-icon>
        <span class="logo-text">优选工作台</span>
      </div>

      <el-menu
          :default-active="activeMenu"
          class="el-menu-vertical"
          background-color="#2b2f3a"
          text-color="#bfcbd9"
          active-text-color="#E6A23C"
          router
      >
        <el-menu-item v-if="canVisit('/seller/dashboard')" index="/seller/dashboard">
          <el-icon><DataLine /></el-icon>
          <span>数据看板</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/seller/book')" index="/seller/book">
          <el-icon><Goods /></el-icon>
          <span>书籍管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/seller/order')" index="/seller/order">
          <el-icon><Van /></el-icon>
          <span>订单中心</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/seller/interact')" index="/seller/interact">
          <el-icon><ChatLineSquare /></el-icon>
          <span>内容管理</span>
        </el-menu-item>

        <el-menu-item v-if="canVisit('/seller/chat')" index="/seller/chat">
          <el-icon><Service /></el-icon>
          <span>客户服务</span>
        </el-menu-item>

        <el-menu-item v-if="!sessionInfo().memberId" index="/seller/team">
          <el-icon><Key /></el-icon>
          <span>角色与子账号</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item>商家中心</el-breadcrumb-item>
            <el-breadcrumb-item>{{ currentRouteTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>

        <div class="header-right">
          <el-button v-if="!userInfo.memberId" type="primary" plain size="small" @click="goToMall" class="mall-btn">
            <el-icon><House /></el-icon>
            <span>返回商城</span>
          </el-button>

          <el-dropdown trigger="click" @command="handleCommand">
            <span class="user-dropdown">
              <el-avatar
                  :size="32"
                  :src="userInfo.avatar ? (userInfo.avatar) : '/avatar.svg'"
              />
              <span class="nickname">{{ userInfo.nickname || '优选商家' }}</span>
              <el-icon><CaretBottom /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item v-if="!userInfo.memberId" command="profile">店铺主页</el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <el-main class="main-content">
        <router-view v-slot="{ Component }">
          <transition name="fade-transform" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { Key } from '@element-plus/icons-vue'
import { onMounted, onUnmounted } from 'vue'
import { useChat } from '@/composables/useChat'
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Shop,
  DataLine,
  Goods,
  Van,
  ChatLineSquare,
  House,
  CaretBottom,
  Service
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { logout, canVisit, sessionInfo } from '@/utils/auth'

const route = useRoute()
const router = useRouter()

// 路由与面包屑状态同步
const activeMenu = computed(() => route.path)
const currentRouteTitle = computed(() => route.meta.title || '工作台')

// 初始化商家本地缓存信息
const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

// 视图切换：返回前台商城
const { initWebSocket, closeWebSocket } = useChat()
onMounted(() => { if (canVisit('/seller/chat')) initWebSocket() })
onUnmounted(closeWebSocket)

const goToMall = () => {
  router.push('/mall')
}

// 处理顶部下拉菜单的业务指令
const handleCommand = (command) => {
  if (command === 'logout') {
    ElMessageBox.confirm('确定要退出登录吗？', '系统提示', {
      confirmButtonText: '退出', cancelButtonText: '取消',
      type: 'warning'
    }).then(() => {
      logout()
      ElMessage.success('已退出登录')
      router.push('/backend/login')
    }).catch(() => {})
  } else if (command === 'profile') {
    router.push(`/user/${userInfo.value.userId}`)
  }
}
</script>

<style scoped>
/* 容器全屏铺满并隐藏溢出 */
.seller-layout-container {
  height: 100vh;
  width: 100%;
  overflow: hidden;
}

/* 侧边栏布局 */
.aside-menu {
  background-color: #2b2f3a;
  transition: width 0.28s;
  display: flex;
  flex-direction: column;
}

/* 商家 Logo 区域 */
.logo-box {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #2b2f3a;
  border-bottom: 1px solid #1f2229;
}

.logo-text {
  margin-left: 10px;
  font-weight: 600;
  font-size: 16px;
  color: #E6A23C;
}

.el-menu-vertical {
  border-right: none;
  flex: 1;
}

/* 顶部导航栏布局 */
.header {
  height: 60px;
  background-color: #ffffff;
  border-bottom: 1px solid #e6e6e6;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.header-left,
.header-right {
  display: flex;
  align-items: center;
}

.mall-btn {
  margin-right: 15px;
}

/* 用户信息下拉触发区 */
.user-dropdown {
  display: flex;
  align-items: center;
  cursor: pointer;
  padding: 0 8px;
}

.nickname {
  margin: 0 8px;
  font-size: 14px;
  color: #303133;
}

/* 内容区 */
.main-content {
  background-color: #f0f2f5;
  padding: 20px;
  box-sizing: border-box;
}
</style>
