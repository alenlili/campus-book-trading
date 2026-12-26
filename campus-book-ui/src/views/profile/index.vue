<template>
  <div class="privacy-shield-container" v-if="relationStatus === 3 || relationStatus === 4">
    <el-empty description="由于一方隐私设置，该主页不可见">
      <template #image>
        <el-icon :size="80" color="#dcdfe6"><Lock /></el-icon>
      </template>
      <div style="font-family: monospace; color: #909399; margin-top: 10px;">
        UID: {{ 10000 + Number(route.params.id) }}
      </div>
      <div style="margin-top: 20px;">
        <el-button type="primary" @click="handleSmartBack ">返回上一页</el-button>
        <el-button v-if="relationStatus === 3" type="warning" plain @click="handleRelationAction(4)">
          解除拉黑
        </el-button>
      </div>
    </el-empty>
  </div>
  <div class="profile-container" v-else>
    <div v-if="userInfo.status === 1" style="margin: 10px 0; width: 100%;">
      <el-alert title="该账号因违规处于封禁限制状态" type="error" show-icon :closable="false" center />
    </div>
    <el-row :gutter="20">
      <el-col :span="8">
        <UserProfileCard
            :userInfo="userInfo"
            :isSelf="isSelf"
            :myStatus="myStatus"
            :relationStatus="relationStatus"
            :isFansChanging="isFansChanging"
            :isFollowingChanging="isFollowingChanging"
            @message="goToPrivateMessage"
            @relation-action="handleRelationAction"
        />
      </el-col>

      <el-button
          v-if="isSelf && Number(userInfo.userType) === 2"
          type="danger"
          effect="dark"
          @click="router.push('/admin')"
          style="position: absolute; right: 20px; top: 20px; z-index: 10;"
      >
        <el-icon><Setting /></el-icon>
        <span style="margin-left: 5px; font-weight: bold;">进入管理后台</span>
      </el-button>

      <el-button
          v-if="isSelf && Number(userInfo.userType) === 1"
          type="danger"
          effect="dark"
          @click="router.push('/seller')"
          style="position: absolute; right: 20px; top: 20px; z-index: 10;"
      >
        <el-icon><Setting /></el-icon>
        <span style="margin-left: 5px; font-weight: bold;">进入商家后台</span>
      </el-button>

      <el-col :span="16">
        <el-card class="content-card" shadow="never">
          <el-tabs v-model="activeTab" class="profile-tabs">

            <el-tab-pane label=" 书仓" name="inventory">
              <BookInventoryPanel
                  :books="myBooks"
                  :isSelf="isSelf"
                  :userInfo="userInfo"
                  @refresh="fetchUserBooks(userInfo.userId || userInfo.id || route.params.id)"
              />
            </el-tab-pane>

            <el-tab-pane label=" 买入" name="bought" v-if="isSelf">
              <OrderManagePanel
                  type="bought"
                  :orders="boughtList"
                  @hide-order="handleHideOrder"
              />
            </el-tab-pane>

            <el-tab-pane label="  卖出" name="sold" v-if="isSelf">
              <OrderManagePanel
                  type="sold"
                  :orders="soldList"
                  @hide-order="handleHideOrder"
              />
            </el-tab-pane>

            <el-tab-pane name="reviews">
              <template #label>
                评价
                <el-badge v-if="isSelf && pendingCount > 0" :value="pendingCount" type="danger" style="margin-left: 5px;" />
              </template>

              <ReviewBoardPanel
                  :isSelf="isSelf"
                  :userInfo="userInfo"
                  @update-pending-count="val => pendingCount = val"
              />
            </el-tab-pane>

            <el-tab-pane label="足迹" name="history" v-if="isSelf">
              <FilterSearchHeader
                  v-if="historyList.length > 0 || historyKeyword"
                  :tabs="[]"
                  v-model:searchKeyword="historyKeyword"
                  searchPlaceholder="搜索书名..."
                  style="justify-content: center;"
              />

              <el-empty v-if="historyList.length === 0" description="没有留下任何足迹" />
              <el-empty v-else-if="filteredHistoryList.length === 0" description="未找到匹配的书籍足迹" />

              <div v-else style="display: flex; flex-direction: column; gap: 15px;">
                <el-card shadow="hover" v-for="item in pagedHistoryList" :key="item.id" style="cursor: pointer;" @click="openNewTab('/book/' + item.id)">
                  <div style="display: flex; gap: 15px; align-items: center;">
                    <el-image :src="item.coverImage" style="width: 50px; height: 70px; border-radius: 4px;" fit="cover"/>
                    <div style="flex: 1;">
                      <h4 style="margin: 0 0 8px 0; color: #303133;">{{ item.title }}</h4>
                      <span style="color: #f56c6c; font-weight: bold;">￥{{ item.price }}</span>
                    </div>
                    <div style="color: #909399; font-size: 12px;">看过的时间: {{ item.time }}</div>
                  </div>
                </el-card>
              </div>

              <div class="history-pagination" v-if="filteredHistoryList.length > historyPageSize">
                <el-pagination
                    background
                    layout="total, prev, pager, next"
                    :total="filteredHistoryList.length"
                    :page-size="historyPageSize"
                    v-model:current-page="historyCurrentPage"
                />
              </div>
            </el-tab-pane>

            <el-tab-pane label=" 动态" name="moments" v-if="!isSelf">
              <UserPostFeedPanel :userId="route.params.id" />
            </el-tab-pane>

          </el-tabs>
        </el-card>
      </el-col>
    </el-row>
  </div>

  <LoginModal v-model="loginModalVisible" @success="handleLoginSuccess" />
</template>

<script setup>
import { ref, onMounted, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Setting, Lock } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUserInfo } from '@/api/user'
import { getUserBooks } from '@/api/book'
import request from '@/utils/request'
import { getOrderList } from '@/api/order'
import { doRelationAction, getRelationStatus } from '@/api/relation'
import FilterSearchHeader from '@/components/FilterSearchHeader.vue'
import UserProfileCard from "@/components/profile/UserProfileCard.vue";
import OrderManagePanel from "@/components/profile/OrderManagePanel.vue";
import BookInventoryPanel from "@/components/profile/BookInventoryPanel.vue";
import ReviewBoardPanel from "@/components/profile/ReviewBoardPanel.vue";
import UserPostFeedPanel from "@/components/profile/UserPostFeedPanel.vue";
import LoginModal from "@/components/LoginModal.vue";
import { useClientPagination } from '@/composables/useListWindow'

const route = useRoute()
const router = useRouter()
const activeTab = ref('inventory')
const userInfo = ref({})
const myBooks = ref([])
const historyList = ref([])
const isFansChanging = ref(false)
const isFollowingChanging = ref(false)
const pendingCount = ref(0)

const historyKeyword = ref('')

const boughtList = ref([])
const soldList = ref([])
const myStatus = ref(0)
const loginModalVisible = ref(false)
const pendingAuthAction = ref(null)

const isSelf = computed(() => {
  const infoStr = localStorage.getItem('userInfo')
  let currentUserId = null
  if (infoStr) {
    try { currentUserId = JSON.parse(infoStr).userId } catch (e) {}
  }
  return !route.params.id || String(route.params.id) === String(currentUserId)
})

const relationStatus = ref(0)
const requireLogin = (action) => {
  pendingAuthAction.value = action
  loginModalVisible.value = true
}

const handleLoginSuccess = async () => {
  const action = pendingAuthAction.value
  pendingAuthAction.value = null
  await loadProfileData()

  if (action?.type === 'relation') {
    handleRelationAction(action.actionType)
  } else if (action?.type === 'message') {
    goToPrivateMessage()
  }
}

const fetchRelationStatus = async () => {
  if (isSelf.value || !route.params.id) return
  try {
    const res = await getRelationStatus(route.params.id)
    relationStatus.value = res.data
  } catch (e) { console.warn("请求未完成") }
}
watch(() => route.params.id, fetchRelationStatus, { immediate: true })

watch(() => userInfo.value.fansCount, (newVal, oldVal) => {
  if (oldVal !== undefined && newVal !== oldVal) {
    isFansChanging.value = true
    setTimeout(() => { isFansChanging.value = false }, 400)
  }
})

watch(() => userInfo.value.followingCount, (newVal, oldVal) => {
  if (oldVal !== undefined && newVal !== oldVal) {
    isFollowingChanging.value = true
    setTimeout(() => { isFollowingChanging.value = false }, 400)
  }
})

const handleRelationAction = async (actionType) => {
  if (!localStorage.getItem('token')) {
    requireLogin({ type: 'relation', actionType })
    return
  }

  if (myStatus.value === 1) return ElMessage.error('您的账号处于异常状态，无法操作')
  if (userInfo.value.status === 1) {
    return ElMessage.error('对方账号处于异常状态，无法进行社交操作')
  }

  if (actionType === 3) {
    await ElMessageBox.confirm('拉黑后，双方将自动取消关注且无法私信，确认拉黑？', '警告', { type: 'warning' })
  }
  try {
    await doRelationAction({ targetId: route.params.id, action: actionType })
    ElMessage.success('操作成功')

    if (actionType === 1) {
      userInfo.value.fansCount = (userInfo.value.fansCount || 0) + 1
    } else if (actionType === 2) {
      userInfo.value.fansCount = Math.max(0, (userInfo.value.fansCount || 0) - 1)
    } else if (actionType === 3) {
      if (relationStatus.value === 1 || relationStatus.value === 2) {
        userInfo.value.fansCount = Math.max(0, (userInfo.value.fansCount || 0) - 1)
      }
    }
    await fetchRelationStatus()
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '操作失败')
  }
}

const goToPrivateMessage = () => {
  if (!localStorage.getItem('token')) {
    requireLogin({ type: 'message' })
    return
  }

  if (myStatus.value === 1) return ElMessage.error('您的账号处于异常状态，无法私信')
  if (userInfo.value.status === 1) return ElMessage.error('对方账号处于异常状态，无法私信')
  if (relationStatus.value === 3) return ElMessage.warning('您已拉黑对方，无法私信')
  router.push({ path: '/message', query: { contactId: route.params.id } })
}

const loadProfileData = async () => {
  let currentUserId = null
  const infoStr = localStorage.getItem('userInfo')
  if (infoStr) {
    try { currentUserId = JSON.parse(infoStr).userId } catch (e) {}
  }
  // 浏览他人主页时，互动权限仍受当前登录账号状态限制。
  if (currentUserId) {
    try {
      const myRes = await getUserInfo(currentUserId)
      myStatus.value = Number(myRes.data?.status || 0)
    } catch (e) {}
  }
  let targetUserId = null
  if (isSelf.value) {
    const infoStr = localStorage.getItem('userInfo')
    if (infoStr) {
      try {
        userInfo.value = JSON.parse(infoStr)
        targetUserId = userInfo.value.userId
      } catch (e) {}
    }
    if (targetUserId) {
      try {
        const res = await getUserInfo(targetUserId)
        userInfo.value = { ...userInfo.value, ...res.data }
      } catch (e) {}
    }
    await fetchMyOrders()
  } else {
    targetUserId = route.params.id
    try {
      const res = await getUserInfo(targetUserId)
      userInfo.value = res.data
    } catch (e) {
      ElMessage.error('获取用户信息失败')
    }
  }
  if (targetUserId) {
    await fetchUserBooks(targetUserId)
  }
}

onMounted(() => { loadProfileData() })
watch(() => route.params.id, (newId, oldId) => {
  if (newId !== oldId) loadProfileData()
})

const fetchMyOrders = async () => {
  try {
    const [boughtRes, soldRes] = await Promise.all([
      getOrderList({ role: 'buyer' }),
      getOrderList({ role: 'seller' })
    ])
    boughtList.value = boughtRes.data?.rows || boughtRes.data || []
    soldList.value = soldRes.data?.rows || soldRes.data || []
  } catch (e) { console.error('获取订单失败') }
}

const handleHideOrder = (orderId) => {
  ElMessageBox.confirm('移除后该订单将不再您的列表中显示，确认移除？', '移除订单').then(async () => {
    try {
      await request.put(`/system/order/hide/${orderId}`)
      ElMessage.success('订单已移除')
      fetchMyOrders()
    } catch (e) {}
  }).catch(() => {})
}

const fetchUserBooks = async (userId) => {
  try {
    const res = await getUserBooks(userId)
    myBooks.value = res.data
  } catch (e) { ElMessage.error('获取发布列表失败') }

  if (isSelf.value) {
    const historyStr = localStorage.getItem('viewHistory')
    if (historyStr) { historyList.value = JSON.parse(historyStr) }
  }
}

const filteredHistoryList = computed(() => {
  if (!historyKeyword.value) return historyList.value
  const kw = historyKeyword.value.toLowerCase()
  return historyList.value.filter(item => (item.title || '').toLowerCase().includes(kw))
})

const {
  currentPage: historyCurrentPage,
  pageSize: historyPageSize,
  pageList: pagedHistoryList,
  resetPage: resetHistoryPage
} = useClientPagination(filteredHistoryList, { pageSize: 6 })

watch([historyKeyword, historyList], resetHistoryPage)

const openNewTab = (path) => {
  const routeUrl = router.resolve(path)
  window.open(routeUrl.href, '_blank')
}

const handleSmartBack = () => {
  if (window.history.state && window.history.state.back) {
    router.back()
  } else {
    // 直接打开主页链接时可能没有站内历史记录。
    if (window.opener) {
      window.close()
    } else {
      router.push('/mall')
    }
  }
}

</script>
<style scoped>
.profile-container { padding: 10px 0; }
.profile-tabs { margin-top: 10px; }
:deep(.el-tabs__item) { font-size: 14px; padding: 0 15px; }

.privacy-shield-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 60vh;
  background: #fff;
  border-radius: 8px;
  margin: 20px auto;
  max-width: 1200px;
}
.history-pagination { display: flex; justify-content: center; margin-top: 18px; }
</style>
