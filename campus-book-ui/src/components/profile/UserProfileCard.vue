<template>
  <div class="user-profile-wrapper" style="position: relative;">
    <el-card class="user-card" shadow="never">
      <el-button
          v-if="!isSelf"
          type="primary"
          circle plain
          :disabled="myStatus === 1 || userInfo.status === 1"
          @click="emit('message')"
          style="position: absolute; top: 15px; right: 15px; z-index: 10;"
          title="发私信"
      >
        <el-icon><ChatDotRound /></el-icon>
      </el-button>

      <div style="display:  flex; margin-bottom: 12px; align-items: center; flex-wrap: wrap;">
        <el-tag v-if="Number(userInfo.userType) === 1" type="warning" effect="dark" size="small" class="auth-tag custom-badge">
          <el-icon><Shop /></el-icon>优选商家
        </el-tag>
        <el-tag v-else-if="isSelf && userInfo.hasPendingOfficialApply" type="info" effect="plain" size="small" class="custom-badge">
          <el-icon class="is-loading"><Loading /></el-icon> 审核中...
        </el-tag>
        <el-button v-else-if="isSelf && Number(userInfo.userType) !== 1 && Number(userInfo.userType) !== 2"
                   type="warning" size="small" plain round :disabled="myStatus === 1" @click="openMerchantApply">
          申请入驻
        </el-button>
      </div>

      <div class="avatar-box">
        <el-avatar :size="90" :src="userInfo.avatar ? (userInfo.avatar) : '/avatar.svg'" />

        <div style="display: flex; justify-content: center; align-items: center; gap: 6px; margin: 10px 0;">
          <h2 class="nickname" style="margin: 0;">{{ userInfo.nickname || '未命名用户' }}</h2>
          <el-icon v-if="userInfo.gender === 1" color="#409EFF" size="18" style="font-weight: bold;"><Male /></el-icon>
          <el-icon v-else-if="userInfo.gender === 2" color="#F56C6C" size="18" style="font-weight: bold;"><Female /></el-icon>
        </div>

        <div class="uid-box" style="font-size: 12px; color: #909399; margin-bottom: 8px; font-family: monospace;">
          UID: {{ 10000 + Number(userInfo.id || 0) }}
        </div>

        <div class="auth-tags-wrapper">
          <el-tag v-if="userInfo.studentAuthStatus !== 2" size="small" type="info" effect="plain" class="auth-tag">
            <el-icon><Warning /></el-icon> 未认证学校
          </el-tag>
          <el-tag v-if="userInfo?.studentAuthStatus === 2" size="small" type="primary" effect="light" class="auth-tag custom-badge">
            🎓 {{ userInfo.school || '学生认证' }}
          </el-tag>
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

        <div class="asset-divider"></div>

        <div class="asset-group">
          <template v-if="userInfo.userType !== 1 && userInfo.userType !== 'official'">
            <div class="asset-item clickable-stat">
              <span class="val">
                <el-tag :type="getRatingColor(userInfo.sellerRating)" size="small" round effect="plain" style="border: none; background: transparent; font-weight: bold; padding: 0;">
                  {{ getRatingText(userInfo.sellerRating) }}
                </el-tag>
              </span>
              <span class="lbl">卖家信用</span>
            </div>
            <div class="asset-item clickable-stat">
              <span class="val">
                <el-tag :type="getRatingColor(userInfo.buyerRating)" size="small" round effect="plain" style="border: none; background: transparent; font-weight: bold; padding: 0;">
                  {{ getRatingText(userInfo.buyerRating) }}
                </el-tag>
              </span>
              <span class="lbl">买家信用</span>
            </div>
          </template>
          <template v-else>
            <div class="asset-item clickable-stat">
              <span class="val" style="font-family: monospace; color: #f56c6c;">{{ userInfo.reviewCount > 0 ? userInfo.sellerRating : '-' }}</span>
              <span class="lbl">卖家信用</span>
            </div>
            <div class="asset-item clickable-stat">
              <span class="val" style="font-family: monospace; color: #e6a23c;">{{ userInfo.reviewCount > 0 ? userInfo.logisticsRating : '-' }}</span>
              <span class="lbl">物流速度</span>
            </div>
          </template>
        </div>
      </div>

      <div style="text-align: center; margin: 30px 0;">
        <el-button v-if="isSelf" type="info" plain size="large" @click="router.push('/settings')" style="width: 200px;">
          <el-icon><Setting /></el-icon> 设置中心
        </el-button>

        <template v-else>
          <el-button v-if="relationStatus === 0 || relationStatus === 3" type="primary" size="large" :disabled="myStatus === 1 || userInfo.status === 1" @click="emit('relation-action', 1)" style="width: 140px;">
            <el-icon><Plus /></el-icon> 关注
          </el-button>
          <el-button v-if="relationStatus === 1" type="info" plain size="large" :disabled="myStatus === 1 || userInfo.status === 1" @click="emit('relation-action', 2)" style="width: 140px;">
            已关注
          </el-button>
          <el-button v-if="relationStatus === 2" type="info" plain size="large" :disabled="myStatus === 1 || userInfo.status === 1" @click="emit('relation-action', 2)" style="width: 140px;">
            <el-icon><Switch /></el-icon> 互相关注
          </el-button>

          <el-button v-if="relationStatus !== 3" type="danger" text :disabled="myStatus === 1 || userInfo.status === 1" @click="emit('relation-action', 3)" style="margin-left: 15px;">
            拉黑
          </el-button>
          <el-button v-else type="warning" plain :disabled="myStatus === 1 || userInfo.status === 1" @click="emit('relation-action', 4)" style="margin-left: 15px;">
            解除拉黑
          </el-button>
        </template>
      </div>
    </el-card>

    <el-dialog v-model="relationDialogVisible" :title="relationDialogTitle" width="450px" center destroy-on-close>
      <div v-if="isSelf" style="margin-bottom: 15px;">
        <el-input v-model="listQuery.keyword" placeholder="搜索用户昵称" clearable @keyup.enter="fetchRelationList">
          <template #append><el-button @click="fetchRelationList">搜索</el-button></template>
        </el-input>
      </div>
      <div v-else style="text-align: center; margin-bottom: 15px; color: #e6a23c; font-size: 13px;">
        <el-icon><Warning /></el-icon> 因隐私保护，仅展示最近 20 条记录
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

    <FeedbackDialog
        v-model="applyDialogVisible"
        :type="1"
        @success="handleApplySuccess"
    />

  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Warning, Shop, Loading, Setting, Plus, Switch, Male, Female, ArrowRight } from '@element-plus/icons-vue'
import { getRelationList } from '@/api/relation'
import { useVisibleWindow } from '@/composables/useListWindow'
import FeedbackDialog from "@/components/FeedbackDialog.vue";

const router = useRouter()
const route = useRoute()

const props = defineProps({
  userInfo: { type: Object, required: true, default: () => ({}) },
  isSelf: { type: Boolean, default: false },
  myStatus: { type: Number, default: 0 },
  relationStatus: { type: Number, default: 0 },
  isFansChanging: { type: Boolean, default: false },
  isFollowingChanging: { type: Boolean, default: false }
})

const emit = defineEmits([
  'message',         // 发私信
  'relation-action' // 关注/拉黑等 (传 actionType)
])

// 信用分计算
const getRatingColor = (score) => {
  const s = Number(score || 0)
  if (s === 0) return 'val-info'
  if (s >= 4.8) return 'danger'
  if (s >= 4.5) return 'warning'
  if (s >= 4.0) return 'primary'
  return 'info'
}
const getRatingText = (score) => {
  const s = Number(score || 0)
  if (s === 0) return '未知'
  if (s >= 4.8) return '极好'
  if (s >= 4.5) return '优秀'
  if (s >= 4.0) return '良好'
  return '一般'
}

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
  // 获取目标ID，兼容当前路由ID或当前用户ID
  const targetId = route.params.id || JSON.parse(localStorage.getItem('userInfo'))?.userId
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
// 商家入驻申请逻辑
const applyDialogVisible = ref(false)

const openMerchantApply = () => {
  // myStatus 已经是通过 props 传进来的了，直接用
  if (props.myStatus === 1) {
    return ElMessage.error('您的账号处于异常状态，无法申请入驻')
  }
  applyDialogVisible.value = true
}

const handleApplySuccess = () => {
  // 乐观更新 UI
  props.userInfo.hasPendingOfficialApply = true

  // 更新本地存储，防止刷新后状态丢失
  const infoStr = localStorage.getItem('userInfo')
  if (infoStr) {
    try {
      const localInfo = JSON.parse(infoStr)
      localInfo.hasPendingOfficialApply = true
      localStorage.setItem('userInfo', JSON.stringify(localInfo))
    } catch (e) {}
  }
}
</script>

<style scoped>
/* 容器与卡片基础样式 */
.user-profile-wrapper { width: 100%; }
.user-card { border-radius: 12px; min-height: 550px; position: relative; }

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
  gap: 15px;
}
.asset-divider {
  width: 1px;
  height: 30px;
  background-color: #e4e7ed;
  margin: 0 10px;
  flex-shrink: 0;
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
