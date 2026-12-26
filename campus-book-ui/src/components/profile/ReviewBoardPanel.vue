<template>
  <div class="review-board-panel">
    <div class="review-board-header">
      <span class="tip-text">
        <el-icon><DataLine /></el-icon>
        已在平台积累 {{ userInfo.reviewCount || 0 }} 笔来往交易评价
      </span>
    </div>

    <FilterSearchHeader
        :tabs="reviewTabs"
        v-model:activeTab="reviewFilter"
        v-model:searchKeyword="reviewKeyword"
        searchPlaceholder="搜索书名/人名..."
    />

    <div class="review-list-container" v-loading="reviewLoading">

      <div v-if="reviewFilter === 'pending'">
        <el-empty v-if="!pendingReviewList?.length" description="没有待评价的订单" />
        <el-empty v-else-if="!filteredPendingReviewList?.length" description="未搜索到相关的待评价订单" />

        <el-card v-else shadow="hover" v-for="order in pagedPendingReviewList" :key="order.id"
                 class="manage-card clickable-order-card"
                 style="margin-bottom:15px; cursor: pointer;"
                 @click="openNewTab('/order/' + order.id)">
          <div style="display: flex; justify-content: space-between; align-items: center;">

            <div style="display: flex; gap: 15px; align-items: center;">
              <el-image :src="order.coverImage" style="width: 50px; height: 70px; border-radius: 4px;" fit="cover"/>
              <div>
                <h4 style="margin: 0 0 5px 0; color: #303133;">{{ order.bookTitle }}</h4>
                <span style="color: #909399; font-size: 13px;">交易完成时间：{{ order.finishTime }}</span>
              </div>
            </div>

            <div style="display: flex; align-items: center; gap: 15px;">
              <div style="display: flex; align-items: center; gap: 10px; cursor: pointer;"
                   @click.stop="openNewTab('/user/' + getOtherPartyInfo(order).id)"
                   title="查看对方主页">

                <div style="display: flex; flex-direction: column; align-items: flex-end; justify-content: center;">
                  <span style="font-size: 13px; color: #409EFF; font-weight: 500;">
                    {{ getOtherPartyInfo(order).nickname || '未命名用户' }}
                  </span>
                  <el-tag :type="getOtherPartyInfo(order).roleType" size="small" effect="light" style="margin-top: 4px; height: 18px; line-height: 16px; padding: 0 4px; border-radius: 4px;">
                    {{ getOtherPartyInfo(order).roleLabel }}
                  </el-tag>
                </div>

                <el-avatar
                    :size="38"
                    :src="getOtherPartyInfo(order).avatar ? (getOtherPartyInfo(order).avatar) : '/avatar.svg'"
                    style="border: 1px solid #ebeef5;"
                />
              </div>

              <el-divider direction="vertical" style="height: 30px;" />

              <div style="display: flex; flex-direction: column; align-items: center;">
                <el-button
                    type="warning"
                    :disabled="userInfo.status === 1"
                    @click.stop="handleOpenReviewModal(order)"
                    style="margin-left: 5px;"
                >
                  去评价
                </el-button>
                <span v-if="userInfo.status === 1" style="font-size: 11px; color: #f56c6c; margin-top: 4px; margin-left: 5px;">
                  账号异常，无法评价
                </span>
              </div>
            </div>
          </div>
        </el-card>

        <div class="pagination-area" v-if="filteredPendingReviewList.length > pendingPageSize">
          <el-pagination
              background
              layout="total, prev, pager, next"
              :total="filteredPendingReviewList.length"
              :page-size="pendingPageSize"
              v-model:current-page="pendingCurrentPage"
          />
        </div>
      </div>

      <div v-else>
        <el-empty v-if="!reviewList?.length" description="该分类下暂无公开评价" />
        <el-empty v-else-if="!filteredReviewList?.length" description="未搜索到相关评价" />

        <div class="compact-review-card" v-for="review in filteredReviewList" :key="review.id" @click="openReviewDetail(review)">
          <div class="compact-left">
            <el-avatar :size="45" :src="review.reviewerAvatar ? (review.reviewerAvatar) : '/avatar.svg'" />
          </div>

          <div class="compact-mid">
            <div class="mid-header" style="display: flex; align-items: center; gap: 8px;">
              <span class="name">{{ review.reviewerNickname || '匿名用户' }}</span>
              <el-tag size="small" :type="review.evaluateRole === 1 ? 'warning' : 'success'" effect="plain">
                {{ review.evaluateRole === 1 ? '买家评价' : '卖家评价' }}
              </el-tag>

              <el-tag v-if="review.isBlind === 1" size="small" type="info" effect="plain">
                <span style="display: flex; align-items: center; gap: 4px;">
                  <el-icon><Lock /></el-icon> <span>待公开</span>
                </span>
              </el-tag>

              <el-rate v-model="review.score" disabled text-color="#ff9900" size="small" style="margin-left: auto;" />
            </div>
            <div class="mid-content text-ellipsis">
              {{ review.content || '该用户未填写详细评价。' }}
            </div>
            <div class="mid-tags" v-if="review.images || review.appendContent">
              <template v-if="review.images">
                <el-icon style="color:#909399;"><Picture /></el-icon> <span style="font-size:12px;color:#909399;margin-left:3px;margin-right:10px;">有附图</span>
              </template>
              <span v-if="review.appendContent" style="font-size:12px;color:#e6a23c;">有追评</span>
            </div>
          </div>

          <div class="compact-right">
            <el-image v-if="review.bookCover" :src="review.bookCover" class="snapshot-cover" fit="cover" />
            <div class="right-title text-ellipsis">{{ review.bookTitle || '商品失效' }}</div>
          </div>
        </div>
      </div>

      <div class="pagination-area" v-if="reviewTotal > 0 && reviewFilter !== 'pending'" style="margin-top: 20px; display: flex; justify-content: center;">
        <el-pagination
            background
            layout="prev, pager, next"
            :total="reviewTotal"
            :page-size="10"
            v-model:current-page="reviewPageNum"
            @current-change="handleReviewPageChange"
        />
      </div>
    </div>

    <ReviewModal ref="reviewRef" @success="onReviewSuccess" />
    <ReviewDetailModal ref="detailModalRef" />
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { DataLine, Lock, Picture } from '@element-plus/icons-vue'
import request from '@/utils/request'
import FilterSearchHeader from '@/components/FilterSearchHeader.vue'
import ReviewModal from '@/components/Review/ReviewModal.vue'
import ReviewDetailModal from '@/components/Review/ReviewDetailModal.vue'
import { useClientPagination } from '@/composables/useListWindow'

const router = useRouter()
const route = useRoute()

const props = defineProps({
  isSelf: { type: Boolean, default: false },
  userInfo: { type: Object, required: true }
})

// 抛出事件：用来告诉父组件当前有多少个待评价，以便在 Tab 标签上展示红点
const emit = defineEmits(['update-pending-count'])

// --- 评价系统全家桶变量 ---
const reviewList = ref([])      // 历史评价列表数据
const pendingReviewList = ref([]) // 待评价列表数据
const reviewLoading = ref(false)
const reviewTotal = ref(0)
const reviewPageNum = ref(1)
const reviewFilter = ref(props.isSelf ? 'pending' : 'received')
const reviewKeyword = ref('')

const reviewRef = ref(null)
const detailModalRef = ref(null)

// 评价的 Tabs 权限计算逻辑 (区分看自己、看别人，以及是否为优选商家)
const reviewTabs = computed(() => {
  // 识别是否为一手卖家 (优选商家)
  const isOfficialSeller = Number(props.userInfo.userType) === 1

  if (props.isSelf) {
    // 优选商家看自己：只显示“我收到的”
    if (isOfficialSeller) {
      return [{ label: '全部评价', value: 'received' }]
    }
    // 普通用户看自己：全显示
    return [
      { label: '待评价', value: 'pending' },
      { label: '已评价', value: 'given' },
      { label: '我收到的', value: 'received' }
    ]
  } else {
    // 别人看优选商家：只显示“TA 收到的”
    if (isOfficialSeller) {
      return [{ label: 'TA 收到的', value: 'received' }]
    }
    // 别人看普通用户：全显示
    return [
      { label: 'TA 收到的', value: 'received' },
      { label: 'TA 给出的', value: 'given' }
    ]
  }
})

// 监听 Tab 选项，防止用户处于无权限的 Tab 上
watch(reviewTabs, (newTabs) => {
  if (newTabs && newTabs.length > 0) {
    const isFilterValid = newTabs.some(tab => tab.value === reviewFilter.value)
    if (!isFilterValid) {
      reviewFilter.value = newTabs[0].value
    }
  }
}, { immediate: true })

// 监听待评价数量的变化，同步给父组件
watch(() => pendingReviewList.value.length, (newVal) => {
  emit('update-pending-count', newVal)
})

// 搜索过滤逻辑
const filteredPendingReviewList = computed(() => {
  if (!reviewKeyword.value) return pendingReviewList.value
  const kw = reviewKeyword.value.toLowerCase()
  return pendingReviewList.value.filter(o =>
      (o.bookTitle || '').toLowerCase().includes(kw) ||
      String(o.orderSn || o.order_sn || '').toLowerCase().includes(kw)
  )
})

const {
  currentPage: pendingCurrentPage,
  pageSize: pendingPageSize,
  pageList: pagedPendingReviewList,
  resetPage: resetPendingPage
} = useClientPagination(filteredPendingReviewList, { pageSize: 5 })

watch([reviewKeyword, pendingReviewList], resetPendingPage)

const filteredReviewList = computed(() => {
  if (!reviewKeyword.value) return reviewList.value
  const kw = reviewKeyword.value.toLowerCase()
  return reviewList.value.filter(r =>
      (r.bookTitle || '').toLowerCase().includes(kw) ||
      (r.reviewerNickname || '').toLowerCase().includes(kw) ||
      String(r.orderSn || r.order_sn || '').toLowerCase().includes(kw)
  )
})

const fetchReviewList = async (filterType) => {
  const targetId = route.params.id || props.userInfo?.id || JSON.parse(localStorage.getItem('userInfo'))?.userId;
  if (!targetId) return;

  reviewLoading.value = true
  try {
    if (filterType === 'pending') {
      const res = await request.get('/system/order/list/pending_review')
      pendingReviewList.value = res.data || []
    } else {
      const res = await request.get('/system/review/list/user', {
        params: {
          userId: targetId,
          type: filterType,
          pageNum: reviewPageNum.value,
          pageSize: 10
        }
      })
      reviewList.value = res.data?.records || []
      reviewTotal.value = res.data?.total || 0
    }
  } catch (error) {
    console.warn('拉取评价数据失败:')
  } finally {
    reviewLoading.value = false
  }
}

// 监听过滤器变化，拉取数据并重置分页
watch(reviewFilter, (newFilter) => {
  reviewPageNum.value = 1
  fetchReviewList(newFilter)
})

// 组件挂载时拉取一次数据
onMounted(() => {
  fetchReviewList(reviewFilter.value)
})

const handleReviewPageChange = (val) => {
  reviewPageNum.value = val
  fetchReviewList(reviewFilter.value)
}

// 唤起评价弹窗
const handleOpenReviewModal = (order) => {
  const myRole = order.buyerId === props.userInfo.id ? 1 : 2
  reviewRef.value.open({
    orderId: order.id,
    evaluateRole: myRole,
    sellerType: order.sellerType,
    singleSidedReview: order.singleSidedReview
  })
}

// 评价成功回调
const onReviewSuccess = () => {
  fetchReviewList('pending')
}

// 打开评价详情
const openReviewDetail = (review) => {
  detailModalRef.value.open(review)
}

// 获取交易另一方的信息（头像、昵称、身份）
const getOtherPartyInfo = (order) => {
  const isBuyer = order.buyerId === props.userInfo.id;
  return {
    id: isBuyer ? order.sellerId : order.buyerId,
    roleLabel: isBuyer ? '卖家' : '买家',
    roleType: isBuyer ? 'success' : 'primary',
    nickname: isBuyer ? order.sellerNickname : order.buyerNickname,
    avatar: isBuyer ? order.sellerAvatar : order.buyerAvatar
  };
};

const openNewTab = (path) => {
  const routeUrl = router.resolve(path)
  window.open(routeUrl.href, '_blank')
}
</script>

<style scoped>
/* 粘贴原主文件中与评价相关的 CSS 样式 */
.review-board-header { margin-bottom: 15px; padding: 12px; background-color: #fcfcfd; border-left: 4px solid #409EFF; border-radius: 0 4px 4px 0; }
.review-board-header .tip-text { font-size: 13px; color: #606266; display: flex; align-items: center; gap: 6px; }
.review-list-container { padding: 10px 5px; }
:deep(.el-rate__icon) { font-size: 16px; margin-right: 2px; }

.compact-review-card { display: flex; align-items: center; padding: 15px; background: #fff; border-radius: 8px; margin-bottom: 12px; border: 1px solid #ebeef5; cursor: pointer; transition: all 0.2s; }
.compact-review-card:hover { border-color: #c6e2ff; background: #fafcff; }
.compact-left { margin-right: 15px; }
.compact-mid { flex: 1; min-width: 0; padding-right: 15px; border-right: 1px dashed #e4e7ed; }
.mid-header { display: flex; align-items: center; gap: 10px; margin-bottom: 6px; }
.mid-header .name { font-size: 14px; font-weight: bold; color: #303133; }
.mid-content { font-size: 13px; color: #606266; display: -webkit-box; -webkit-box-orient: vertical; -webkit-line-clamp: 2; overflow: hidden; word-break: break-all; white-space: normal; line-height: 1.5; }
.mid-tags { margin-top: 6px; display: flex; align-items: center; }
.snapshot-cover { width: 40px; height: 55px; border-radius: 4px; margin-bottom: 5px; border: 1px solid #ebeef5; }
.compact-right { width: 90px; padding-left: 15px; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.right-title { font-size: 11px; }
.text-ellipsis { white-space: nowrap; overflow: hidden; text-overflow: wrap; max-width: 100%;}
.pagination-area { margin-top: 20px; display: flex; justify-content: center; }
</style>
