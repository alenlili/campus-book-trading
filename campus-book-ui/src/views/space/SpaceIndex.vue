<template>
  <div class="space-container">
    <el-row :gutter="30">

      <el-col :span="12">

        <SpaceProfileCard :userInfo="userInfo" />

        <el-card class="content-card" shadow="never" style="min-height: 400px;">
          <div v-if="!hasOpenedSpace" class="activation-shield">
            <el-empty description="空间未激活">
              <el-button type="primary" @click="handleOpenSpace" :loading="activating">
                激活我的空间
              </el-button>
            </el-empty>
          </div>

          <el-tabs v-else v-model="activeTab">
            <el-tab-pane label="我的动态" name="my-feed">
              <PostFeed
                  ref="feedRef"
                  feed-type="my-feed"
                  :community-id="spaceId"
                  @open-detail="handleOpenDetail"
              />
              <PostPublisher v-if="hasOpenedSpace" :community-id="spaceId" @refresh="refreshList" />
            </el-tab-pane>

            <el-tab-pane label="关注动态" name="following-feed" lazy>
              <PostFeed
                  feed-type="following-feed"
                  @open-detail="handleOpenDetail"
              />
            </el-tab-pane>
          </el-tabs>

        </el-card>

      </el-col>

      <el-col :span="12">
        <div class="right-area-container">

          <PostDetailPanel
              v-if="detailVisible"
              :post-id="activePostId"
              @close="detailVisible = false"
          />

          <CommunityMessagePanel     v-else
                                     @open-detail="handleOpenDetail" />

        </div>
      </el-col>

    </el-row>

  </div>
</template>

<script setup>
import {ref, onMounted, computed} from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import SpaceProfileCard from '@/components/space/SpaceProfileCard.vue'
import request from '@/utils/request'
import { getUserInfo } from '@/api/user'
import PostPublisher from "@/components/space/PostPublisher.vue";
import PostFeed from '@/components/space/PostFeed.vue'
import PostDetailPanel from '@/components/space/PostDetailPanel.vue'
import CommunityMessagePanel from "@/components/space/CommunityMessagePanel.vue";
import { useRoute } from 'vue-router'

const route = useRoute()
const router = useRouter()
const activeTab = ref('my-feed')
const userInfo = ref({})
const spaceId = ref(null)
const hasOpenedSpace = computed(() => spaceId.value !== null)
const activating = ref(false)
const feedRef = ref(null)
const loadBaseInfo = async () => {
  const infoStr = localStorage.getItem('userInfo')
  if (!infoStr) {
    ElMessage.error('请先登录')
    router.push('/mall')
    return
  }
  const localUser = JSON.parse(infoStr)
  try {
    const res = await getUserInfo(localUser.userId)
    userInfo.value = res.data

    await checkSpaceStatus()
  } catch (e) {
    console.warn('获取用户信息失败')
  }
}

const checkSpaceStatus = async () => {
  const res = await request.get('/system/community/check-space')
  spaceId.value = res.data // 未开通时返回 null
}

const handleOpenSpace = async () => {
  activating.value = true
  try {
    const res = await request.post('/system/community/open-space')
    // 开通接口返回完整空间对象。
    spaceId.value = res.data.id
    ElMessage.success('专属空间激活成功！')
  } finally {
    activating.value = false
  }
}

const refreshList = () => {
  if (activeTab.value === 'my-feed' && feedRef.value) {
    feedRef.value.refresh()
  }
}

const detailVisible = ref(false)
const activePostId = ref(null)

const handleOpenDetail = (postId) => {
  activePostId.value = postId
  detailVisible.value = true
}

onMounted(() => {
  loadBaseInfo()

  if (route.query.postId) {
    handleOpenDetail(route.query.postId)
  }
})
</script>

<style scoped>
.space-container {
  padding: 10px 0;
  max-width: 1200px;
  margin: 0 auto;
}
.activation-shield {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100%;
  min-height: 400px;
  background: rgba(255, 255, 255, 0.9);
  border-radius: 8px;
}
:deep(.space-tabs .el-tabs__item) {
  padding: 0 20px;
}
.space-container { padding: 20px; max-width: 1400px; margin: 0 auto; }
.right-placeholder {
  border: 2px dashed #ebeef5;
  border-radius: 12px;
  min-height: 800px;
  display: flex;
  flex-direction: column;
  padding: 20px;
}
</style>
