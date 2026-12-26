<template>
  <div class="user-profile-wrapper" style="position: relative;">
    <el-card class="user-card" shadow="never">

      <div class="avatar-box">
        <el-avatar :size="90" :src="userInfo.avatar ? (userInfo.avatar) : '/avatar.svg'" />

        <div style="display: flex; justify-content: center; align-items: center; gap: 6px; margin: 10px 0;">
          <h2 class="nickname" style="margin: 0;">{{ userInfo.nickname || '未命名用户' }}</h2>
          <el-icon v-if="userInfo.gender === 1" color="#409EFF" size="18" style="font-weight: bold;"><Male /></el-icon>
          <el-icon v-else-if="userInfo.gender === 2" color="#F56C6C" size="18" style="font-weight: bold;"><Female /></el-icon>
        </div>

        <p class="bio-text">{{ userInfo.bio || '这个人很懒，什么都没写~' }}</p>
      </div>

      <div class="assets-box">
        <div class="asset-group">
          <div class="asset-item clickable-stat" @click="openRelationDialog(1)">
            <span class="val" :class="{ 'pop-anim': isFollowingChanging }">{{ userInfo.followingCount || 0 }}</span>
            <span class="lbl">关注</span>
          </div>
          <div class="asset-item clickable-stat" @click="openRelationDialog(2)">
            <span class="val" :class="{ 'pop-anim': isFansChanging }">{{ userInfo.fansCount || 0 }}</span>
            <span class="lbl">粉丝</span>
          </div>
        </div>
      </div>

    </el-card>

    <el-dialog v-model="relationDialogVisible" :title="relationDialogTitle" width="450px" center destroy-on-close>
      <div style="margin-bottom: 15px;">
        <el-input v-model="listQuery.keyword" placeholder="搜索用户昵称" clearable @keyup.enter="fetchRelationList">
          <template #append><el-button @click="fetchRelationList">搜索</el-button></template>
        </el-input>
      </div>
      <div class="relation-list-container" v-loading="relationLoading">
        <el-empty v-if="relationList.length === 0" description="暂无数据" />
        <div class="relation-user-item" v-for="user in visibleRelationList" :key="user.id" @click="goToUserProfile(user.id)">
          <el-avatar :size="40" :src="user.avatar ? (user.avatar) : '/avatar.svg'" />
          <div class="user-info-text">
            <div class="nickname">{{ user.nickname || '系统用户' }}</div>
            <div class="bio text-ellipsis">{{ user.bio || '这个人很懒，什么都没写' }}</div>
          </div>
          <el-icon style="color: #c0c4cc; font-size: 18px;"><ArrowRight /></el-icon>
        </div>
        <div class="relation-more" v-if="hiddenRelationCount > 0">
          <el-button link type="primary" @click="showMoreRelations">查看更多 ({{ hiddenRelationCount }})</el-button>
        </div>
      </div>
    </el-dialog>

  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Warning, Male, Female, ArrowRight } from '@element-plus/icons-vue'
import { getRelationList } from '@/api/relation'
import { useVisibleWindow } from '@/composables/useListWindow'

const router = useRouter()

const props = defineProps({
  userInfo: { type: Object, required: true, default: () => ({}) },
  isFansChanging: { type: Boolean, default: false },
  isFollowingChanging: { type: Boolean, default: false }
})

// 内部状态：关系列表弹窗逻辑
const relationDialogVisible = ref(false)
const relationDialogTitle = ref('')
const relationList = ref([])
const {
  visibleList: visibleRelationList,
  hiddenCount: hiddenRelationCount,
  showMore: showMoreRelations,
  resetWindow: resetRelationWindow
} = useVisibleWindow(relationList, { initial: 30, step: 30 })
const relationLoading = ref(false)
const listQuery = ref({ targetUserId: '', type: 1, keyword: '' })

const openRelationDialog = (type) => {
  const targetId = props.userInfo.userId || props.userInfo.id
  if (!targetId) return

  relationDialogTitle.value = type === 1 ? '关注列表' : '粉丝列表'
  listQuery.value = { targetUserId: targetId, type, keyword: '' }
  resetRelationWindow()
  relationDialogVisible.value = true
  fetchRelationList()
}

const fetchRelationList = async () => {
  relationLoading.value = true
  try {
    const res = await getRelationList(listQuery.value)
    relationList.value = res.data
  } catch (e) {
    ElMessage.error('获取列表失败')
  } finally {
    relationLoading.value = false
  }
}

const goToUserProfile = (userId) => {
  relationDialogVisible.value = false
  if(!userId) return
  const routeUrl = router.resolve(`/user/${userId}`)
  window.open(routeUrl.href, '_blank')
}
</script>

<style scoped>
/* 容器与卡片基础样式 */
.user-profile-wrapper { width: 100%; margin-bottom: 20px; }
.user-card { border-radius: 12px; position: relative; }

/* 头像与基础信息区域 */
.avatar-box { display: flex; flex-direction: column; align-items: center; padding: 20px 0; border-bottom: 1px solid #ebeef5; }
.nickname { margin: 15px 0 5px; color: #303133; font-size: 20px; }
.bio-text { font-size: 13px; color: #909399; text-align: center; padding: 0 20px; line-height: 1.5; }

/* 认证标签与徽章 */
.auth-tag { margin-bottom: 15px; }
.auth-tags-wrapper {
  display: flex;
  justify-content: center;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}
.custom-badge {
  font-weight: 600;
  border-radius: 12px;
  padding: 0 12px;
  border: none;
}
.auth-tag :deep(.el-tag__content) {
  display: flex;
  align-items: center;
  gap: 4px;
}
.auth-tag .el-icon {
  margin-right: 0;
}

/* 资产/数据统计区域 */
.assets-box { display: flex; align-items: center; justify-content: center; padding: 20px 0; }
.asset-group {
  display: flex;
  flex: 1;
  justify-content: center;
  gap: 30px; /* 增加一点间距，因为旁边没有信用分了 */
}
.asset-item { display: flex; flex-direction: column; align-items: center; gap: 8px; }
.val { font-size: 18px; font-weight: bold; color: #303133; }
.lbl { font-size: 12px; color: #909399; }

/* 可点击统计项与交互特效 */
.clickable-stat { cursor: pointer; transition: all 0.2s ease; padding: 5px 10px; border-radius: 6px; }
.clickable-stat:hover { background-color: #f0f2f5; transform: translateY(-2px); }

/* 数字跳动动画 */
@keyframes pop-bounce {
  0% { transform: scale(1); color: #303133; }
  30% { transform: scale(1.4); color: #409EFF; }
  60% { transform: scale(0.9); color: #409EFF; }
  100% { transform: scale(1); color: #303133; }
}
.pop-anim {
  display: inline-block;
  animation: pop-bounce 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275) both;
}

/* 关注/粉丝弹窗列表样式 */
.relation-list-container { max-height: 400px; overflow-y: auto; padding: 0 5px; }
.relation-more { display: flex; justify-content: center; padding: 10px 0; }
.relation-user-item {
  display: flex;
  align-items: center;
  padding: 12px 10px;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
  transition: background 0.2s;
  border-radius: 6px;
}
.relation-user-item:hover { background-color: #f5f7fa; }
.user-info-text { flex: 1; margin-left: 12px; min-width: 0; }
.user-info-text .nickname { font-size: 15px; color: #303133; font-weight: 500; margin-bottom: 4px; }
.user-info-text .bio { font-size: 12px; color: #909399; }
.text-ellipsis { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
</style>
