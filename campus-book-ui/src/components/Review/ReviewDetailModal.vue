<template>
  <el-dialog v-model="visible" title="评价详情" width="550px" center destroy-on-close>
    <div class="review-detail-content" v-if="review">

      <!-- 买卖双方关系溯源看板 -->
      <div class="transaction-parties">
        <!-- 评价人 -->
        <div class="party">
          <el-avatar :size="45" :src="review.reviewerAvatar ? (review.reviewerAvatar) : defaultAvatar"
                     @click="goToUserProfile(review.reviewerId)"
                     style="cursor: pointer;" />
          <div class="party-name">{{ review.reviewerNickname || '匿名用户' }}</div>
          <el-tag size="small" type="info" effect="plain">{{ review.evaluateRole === 1 ? '买家' : '卖家' }} (评价人)</el-tag>
        </div>

        <!-- 评价指向标 -->
        <div class="party-arrow" style="display: flex; flex-direction: column; align-items: center; gap: 4px;">

          <div style="font-size: 12px; color: #606266; display: flex; align-items: center; gap: 4px;">
            综合评价
            <el-rate v-model="review.score " disabled text-color="#ff9900" class="mini-rate" />
          </div>

          <div v-if="review.logisticsScore" style="font-size: 12px; color: #909399; display: flex; align-items: center; gap: 4px;">
            物流速度
            <el-rate v-model="review.logisticsScore" disabled text-color="#e6a23c" size="small" class="mini-rate" />
          </div>

          <el-icon class="arrow-icon"><Right /></el-icon>
        </div>

        <!-- 被评价人 (Target) -->
        <div class="party">
          <el-avatar :size="45" :src="review.targetAvatar ? (review.targetAvatar) : defaultAvatar"
                     @click="goToUserProfile(review.targetId)"
                     style="cursor: pointer;" />
          <div class="party-name">{{ review.targetNickname || '注销用户' }}</div>
          <el-tag size="small" type="info" effect="plain">{{ review.evaluateRole === 1 ? '卖家' : '买家' }} (被评价人)</el-tag>
        </div>
      </div>

      <!-- 商品溯源与订单直通车 -->
      <div class="book-snapshot">
        <el-image :src="review.bookCover" class="book-cover" fit="cover" />
        <div class="book-info">
          <div class="book-title">{{ review.bookTitle || '商品信息已隐藏' }}</div>
          <div class="date-text">完成时间：{{ review.finishTime || '暂无数据' }}</div>
        </div>
        <!-- 跳转按钮组 -->
        <div class="action-btns">
          <el-button size="small" plain @click="goToBook">看商品</el-button>
          <!-- 看订单按钮仅限买卖双方(当事人)可见 -->
          <el-button v-if="isParty" size="small" type="primary" plain @click="goToOrder">看订单</el-button>
        </div>
      </div>

      <el-divider border-style="dashed" />

      <!-- 文字与高清大图 -->
      <div class="content-box">
        {{ review.content || '该用户未填写详细评价内容。' }}
      </div>

      <div  style="font-size: 12px; color: #c0c4cc; margin-top: 5px; text-align: right;">
        <el-icon><Clock /></el-icon> 评价时间：{{ review.createTime }}
      </div>

      <el-divider border-style="dashed" />

      <!-- 追评气泡框 (带时间展示)  -->
      <div class="append-content-box" v-if="review.appendContent" style="margin-top: 15px; padding: 12px; background: #fafafa; border-radius: 6px; border-left: 3px solid #e6a23c;">
        <!-- 头部：标签与时间左右对齐 -->
        <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px;">
          <div class="append-tag" style="font-size: 12px; color: #e6a23c; font-weight: bold;">追加评价</div>
          <!-- 追评时间展示 -->
          <div class="append-time" style="font-size: 12px; color: #909399; font-family: monospace;">
            {{ "追加于：" + review.appendTime }}
          </div>
        </div>
        <!-- 文字内容 -->
        <div class="append-text" style="font-size: 13px; color: #606266; line-height: 1.5;">
          {{ review.appendContent }}
        </div>
      </div>

      <!-- 高清大图 -->
      <div class="images-box" v-if="review.images" style="margin-top: 15px;">
        <el-image
            v-for="(img, idx) in previewList"
            :key="idx"
            class="review-thumbnail"
            :src="img"
            :preview-src-list="previewList"
            :initial-index="idx"
            :preview-teleported="true"
            fit="cover"
        />
      </div>
      <!-- 显示图片最后修改时间 -->
      <div v-if="review.imagesUpdateTime" style="font-size: 12px; color: #c0c4cc; margin-top: 5px; text-align: right;">
        <el-icon><Clock /></el-icon> 图片最后更新于：{{ review.imagesUpdateTime }}
      </div>
      <!-写追评按钮 🌟 -->
      <div class="review-actions" style="margin-top: 20px; display: flex; justify-content: space-between; align-items: center;">

        <!-- 举报按钮：不能举报自己，封禁用户不可见 -->
        <div>
          <el-button
              v-if="currentUser && currentUserStatus !== 1 && Number(currentUser.id || currentUser.userId) !== Number(review.reviewerId)"
              size="small"
              type="danger"
              plain
              @click="handleReport(review.id)"
          >
            🚨 举报该评价
          </el-button>
        </div>

        <!-- 追评按钮 -->
        <div v-if="currentUser && (Number(currentUser.id) === Number(review.reviewerId) || Number(currentUser.userId) === Number(review.reviewerId)) && !review.appendContent">
          <el-button
              size="small"
              type="primary"
              plain
              :disabled="currentUserStatus === 1"
              @click="handleAppendReview(review)"
          >
            <el-icon v-if="currentUserStatus !== 1"><EditPen /></el-icon>
            {{ currentUserStatus === 1 ? '🚫 账号异常，不可追评' : '写追评' }}
          </el-button>
        </div>
      </div>

    </div>
  </el-dialog>

  <!-- 挂载追评操作组件 -->
  <AppendReviewModal ref="appendReviewRef" @success="onAppendSuccess" />

  <FeedbackDialog v-model="reportVisible" :type="4" :target-id="reportTargetId" />
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Clock, EditPen, Right } from '@element-plus/icons-vue'
import AppendReviewModal from "@/components/Review/AppendReviewModal.vue"
import { ElMessage } from "element-plus"
import { getUserInfo } from '@/api/user'
import FeedbackDialog from "@/components/FeedbackDialog.vue";

// 获取当前登录用户，用于基础判定
const currentUser = computed(() => JSON.parse(localStorage.getItem('userInfo') || '{}'))

// 用于存放当前操作者的【实时】状态 (0:正常, 1:封禁)
const currentUserStatus = ref(0)

const visible = ref(false)
const review = ref(null)
const defaultAvatar = '/avatar.svg'
const router = useRouter()

const previewList = computed(() => {
  if (!review.value?.images) return []
  return review.value.images
      .split(',')
      .map(img => img.trim())
      .filter(Boolean)
      .map(img => img.startsWith('http') ? img : img)
})

const open = async (reviewData) => { // 改为 async 方法
  review.value = reviewData
  visible.value = true

  // 打开详情时重新检查账号状态。
  const uid = currentUser.value?.id || currentUser.value?.userId
  if (uid) {
    try {
      const res = await getUserInfo(uid)
      currentUserStatus.value = res.data?.status || 0 // 实时更新状态
    } catch (e) {
      console.warn('获取实时用户状态失败')
    }
  }
}

// 权限计算：判断当前用户是否为该交易的当事人（买家或卖家）
const isParty = computed(() => {
  if (!currentUser.value || !review.value) return false;
  const uid = Number(currentUser.value.id || currentUser.value.userId); // 兼容 id 和 userId
  return uid === Number(review.value.reviewerId) || uid === Number(review.value.targetId);
})

// 跳转主页方法
const goToUserProfile = (userId) => {
  if (!userId) {
    ElMessage.warning('未能获取到身份标识');
    return;
  }
  const routeUrl = router.resolve(`/user/${userId}`)
  window.open(routeUrl.href, '_blank')
}

// 跳商品详情
const goToBook = () => {
  if (review.value.bookId) {
    window.open(router.resolve({ path: `/book/${review.value.bookId}` }).href, '_blank')
  }
}

// 跳订单详情
const goToOrder = () => {
  if (review.value.orderId) {
    window.open(router.resolve({ path: `/order/${review.value.orderId}` }).href, '_blank')
  }
}

const appendReviewRef = ref(null)

const handleAppendReview = (reviewObj) => {
  appendReviewRef.value.open(reviewObj)
}

// 追评后只刷新当前评价。
const emit = defineEmits(['refresh-list'])

const onAppendSuccess = () => {
  emit('refresh-list')
}

// 举报
const reportVisible = ref(false)
const reportTargetId = ref(null)

/**
 * 唤起举报面板，将评价ID作为目标凭证发给后台
 */
const handleReport = (reviewId) => {
  if (!currentUser.value || (!currentUser.value.id && !currentUser.value.userId)) {
    ElMessage.warning('需验证身份后方可提交举报')
    return
  }
  reportTargetId.value = reviewId
  reportVisible.value = true
}

defineExpose({ open })
</script>

<style scoped>
.transaction-parties { display: flex; justify-content: space-between; align-items: center; padding: 15px; background: #fafafa; border-radius: 8px; margin-bottom: 15px; }
.party { display: flex; flex-direction: column; align-items: center; width: 120px; }
.party-name { font-size: 14px; font-weight: bold; color: #303133; margin: 8px 0 4px; text-align: center; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; width: 100%; }
.party-arrow { display: flex; flex-direction: column; align-items: center; flex: 1; }
.mini-rate { transform: scale(0.9); margin-bottom: 5px; }
.arrow-icon { font-size: 24px; color: #c0c4cc; }

.book-snapshot { display: flex; align-items: center; gap: 15px; padding: 10px; border: 1px solid #ebeef5; border-radius: 8px; }
.book-cover { width: 45px; height: 60px; border-radius: 4px; border: 1px solid #f0f2f5; }
.book-info { flex: 1; min-width: 0; }
.book-title { font-size: 14px; font-weight: bold; color: #303133; margin-bottom: 5px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.date-text { font-size: 12px; color: #909399; }
.action-btns {
  display: flex;
  flex-direction: row; /* 横向排列 */
  align-items: center;
  gap: 8px; /* 按钮之间的间距 */
}

.action-btns .el-button {
  margin-left: 0;
  width: 70px; /* 固定宽度，强迫症福音 */
}
.content-box {
  font-size: 14px;
  color: #303133;
  line-height: 1.6;
  margin-bottom: 15px;
  background: #fcfcfd;
  padding: 15px;
  border-radius: 6px;

  /* 固定框，可拉伸，不随字数暴走 */
  max-height: 120px;      /* 初始最高只显示大约 5-6 行 */
  min-height: 60px;       /* 给一个保底高度 */
  overflow-y: auto;       /* 字数超了自动出现滚动条，绝不往外撑 */
  resize: vertical;
}

/* 美化一下这个框里的滚动条，显得更高级 */
.content-box::-webkit-scrollbar {
  width: 6px;
}
.content-box::-webkit-scrollbar-thumb {
  background: #dcdfe6;
  border-radius: 3px;
}
/* 重新定义图片画廊排版 */
.images-box {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;       /* 图片之间的黄金间距 */
  padding-bottom: 10px;
}

.review-thumbnail {
  /* 固定大小的正方形“框”，不论原图什么比例，统统收进去 */
  width: 90px;
  height: 90px;

  /* 圆角与精致的边框，使其像一个“作品展示框” */
  border-radius: 8px;
  border: 1px solid #ebeef5;

  /* 鼠标悬停时的状态：变为放大镜，提示可点击 */
  cursor: zoom-in;

  /* 增加平滑过渡效果，配合 hover */
  transition: transform 0.3s, box-shadow 0.3s, border-color 0.3s;

  background-color: #fafafa; /* 未加载出来时的底色 */
}

/* 鼠标悬停交互：轻轻浮起，边框变色，增强高级感 */
.review-thumbnail:hover {
  transform: translateY(-2px); /* 向上轻轻浮起 */
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1); /* 增加投影 */
  border-color: #409EFF; /* 边框变成主题蓝色 */
}

/* 兼容一手卖家商品图的尺寸对齐 */
.review-img {
  width: 100%;
  height: 100%;
}
</style>
