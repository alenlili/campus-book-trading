<template>
  <div class="detail-container">
    <el-page-header @back="goBack" title="返回商城" class="page-header">
      <template #content>
        <span class="text-large font-600 mr-3">书籍详情</span>
      </template>
    </el-page-header>

    <div v-if="loading" class="loading-box">
      <el-skeleton :rows="8" animated />
    </div>

    <div v-else-if="relationStatus === 3 || relationStatus === 4" class="shield-container" style="padding: 80px 0; display: flex; justify-content: center; align-items: center; background: #ffffff; border-radius: 8px; margin-top: 20px;">
      <el-empty description="由于一方隐私设置，该商品不可见">
        <template #image>
          <el-icon :size="80" color="#dcdfe6"><Lock /></el-icon>
        </template>
        <div style="font-family: monospace; color: #909399; margin-top: 10px;" v-if="bookInfo && bookInfo.userId">
          卖家 UID: {{ 10000 + Number(bookInfo.userId) }}
        </div>
        <div style="margin-top: 20px;">
          <el-button type="primary" @click="goBack">返回上一页</el-button>
          <el-button v-if="relationStatus === 3" type="warning" plain @click="handleRelationAction(4)">
            解除拉黑
          </el-button>
        </div>
      </el-empty>
    </div>

    <div v-else-if="bookInfo && bookInfo.sellerStatus === 1" class="shield-container" style="padding: 80px 0; display: flex; justify-content: center; align-items: center; background: #ffffff; border-radius: 8px; margin-top: 20px;">
      <el-empty description="该卖家账户状态异常，商品暂不可见">
        <template #image>
          <el-icon :size="80" color="#f56c6c"><Warning /></el-icon>
        </template>
        <div style="margin-top: 20px;">
          <el-button type="primary" @click="goBack">返回上一页</el-button>
        </div>
      </el-empty>
    </div>

    <div v-else-if="bookInfo && bookInfo.isDeleted === 1" class="shield-container" style="padding: 80px 0; display: flex; justify-content: center; align-items: center; background: #ffffff; border-radius: 8px; margin-top: 20px;">
      <el-empty description="哎呀，该商品已被卖家删除或下架">
        <template #image>
          <el-icon :size="80" color="#909399"><Delete /></el-icon>
        </template>
        <div style="margin-top: 20px;">
          <el-button type="primary" @click="goBack">返回上一页</el-button>
        </div>
      </el-empty>
    </div>

    <template v-else-if="bookInfo">
      <div class="content-layout">
        <div class="main-content">
          <el-card class="book-detail-card" shadow="never">
            <el-row :gutter="40">
              <el-col :xs="24" :sm="10" class="cover-col">
                <el-image
                    :src="bookInfo.coverImage || '/book.svg'"
                    class="main-cover"
                    fit="cover"
                    :preview-src-list="bookInfo.coverImage ? [bookInfo.coverImage] : []"
                />
              </el-col>

              <el-col :xs="24" :sm="14">
                <div class="info-section" style="position: relative;">

                  <div v-if="bookInfo.stock <= 0 || bookInfo.status !== 1" class="sold-out-watermark">
                    {{ bookInfo.status === 0 ? '已下架' : '已售罄' }}
                  </div>

                  <h1 class="book-title">{{ bookInfo.title }}</h1>
                  <p class="book-author">作者：{{ bookInfo.author || '未知作者' }}</p>

                  <div class="stats-row">
                    <span class="stat-item"><el-icon><View /></el-icon> {{ bookInfo.viewCount }} 次浏览</span>
                    <span class="stat-item"><el-icon><Star /></el-icon> {{ bookInfo.wantCount || 0 }} 人想要</span>
                    <span class="stat-item" style="color: #67c23a; font-weight: bold;" v-if="isOfficial && !isElectronic">
                      <el-icon><Box /></el-icon> 库存: {{ bookInfo.stock || 0 }} 件
                    </span>
                  </div>

                  <div class="price-box" style="margin: 20px 0; padding: 15px; background: #fff5f5; border-radius: 8px;">
                    <div style="display: flex; align-items: baseline; gap: 10px;">
                      <span style="font-size: 28px; color: #f56c6c; font-weight: bold;">￥{{ bookInfo.price }}</span>
                      <span v-if="bookInfo.originalPrice && bookInfo.originalPrice > bookInfo.price" style="font-size: 14px; color: #909399; text-decoration: line-through;">
                        原价: ￥{{ bookInfo.originalPrice }}
                      </span>
                    </div>
                    <template v-if="!isElectronic && bookInfo.deliverySupport !== 1">
                      <el-tag v-if="bookInfo.shippingType === 0" type="success" effect="plain" size="small">包邮</el-tag>
                      <el-tag v-else-if="bookInfo.shippingType === 1" type="primary" effect="plain" size="small">运费: ￥{{ bookInfo.freightFee }}</el-tag>
                      <el-tag v-else-if="bookInfo.shippingType === 2" type="warning" effect="plain" size="small">运费待谈</el-tag>
                    </template>
                  </div>

                  <div class="delivery-info-board" style="margin: 15px 0; padding: 10px 15px; background: #f8f9fa; border-radius: 8px;">
                    <div style="font-size: 13px; color: #606266; margin-bottom: 8px;" v-if="!isElectronic && sellerLocation">
                      <el-icon><Location /></el-icon> 卖家位置：
                      <span style="color: #303133; font-weight: bold;">
                        {{ [sellerLocation.province, sellerLocation.city === sellerLocation.province ? '' : sellerLocation.city,
                           sellerLocation.district].filter(Boolean).join(' ') }}
                      </span>
                    </div>

                    <div style="font-size: 13px; color: #606266; display: flex; align-items: center; gap: 8px;">
                      <el-icon><Van /></el-icon> 支持交付：
                      <el-tag size="small" type="success" effect="dark" v-if="isElectronic">📥 电子/虚拟交付</el-tag>
                      <template v-else>
                        <el-tag size="small" effect="plain" v-if="bookInfo.deliverySupport === 0 || bookInfo.deliverySupport === 2">快递邮寄</el-tag>
                        <el-tag size="small" type="warning" effect="plain" v-if="bookInfo.deliverySupport === 1 || bookInfo.deliverySupport === 2">同城面交</el-tag>
                      </template>
                    </div>
                  </div>

                  <div class="action-box">

                    <template v-if="isOwner">
                      <el-button type="primary" size="large" @click="handleEditBook">📝 编辑当前商品</el-button>
                    </template>

                    <template v-else>

                      <el-button
                          v-if="isPurchased"
                          type="success"
                          size="large"
                          @click="handleGoToRead"
                          class="read-btn"
                      >
                        📖 立即阅读
                      </el-button>

                      <template v-else>
                        <el-button
                            type="primary"
                            size="large"
                            class="buy-btn"
                            @click="handleAction('buy')"
                            :disabled="bookInfo.stock <= 0 || bookInfo.status !== 1 || currentUser.status === 1"
                        >
                          <template v-if="currentUser.status === 1">🚫 账号异常</template>
                          <template v-else-if="bookInfo.status === 0">已下架</template>
                          <template v-else-if="bookInfo.stock <= 0 || bookInfo.status !== 1">已售罄</template>
                          <template v-else-if="isElectronic">📥 立即获取电子版</template>
                          <template v-else>🛒 立即拍下</template>
                        </el-button>

                      <el-button
                          :type="isFavorited ? 'danger' : 'default'"
                          size="large"
                          @click="handleAction('want')"
                          style="position: relative;"
                          :disabled="currentUser.status === 1 || (!isFavorited && bookInfo.status !== 1)"
                      >
                        <span v-if="showPlusOne" class="plus-one-anim">+1</span>
                        {{ isFavorited ? '❤ 已收藏' : '🤍 想要' }}
                      </el-button>
                    </template>
                    </template>
                  </div>

                </div>
              </el-col>
            </el-row>
          </el-card>
        </div>

        <div class="side-content">
          <el-card class="seller-card" shadow="hover" v-if="bookInfo" >
            <div class="seller-header" style="cursor: pointer; z-index: 10;" @click.stop="goToUserProfile(bookInfo.userId)">
              <el-avatar
                  :size="60"
                  :src="bookInfo.sellerAvatar ? (bookInfo.sellerAvatar) : '/avatar.svg'"
              />
              <div class="seller-info" style="display: flex; flex-direction: column; align-items: center; gap: 8px;">
                <div class="seller-name-row">
                  <div class="nickname" style="font-weight: bold; font-size: 16px; text-align: center;">
                    {{ bookInfo.sellerNickname || '未命名卖家' }}
                  </div>
                </div>
                <div class="tags-row" style="display: flex; align-items: center; justify-content: center; gap: 8px;">
                  <el-tag size="small" type="success" effect="plain" v-if="bookInfo.sellerSchool">
                    <span style="display: flex; align-items: center; gap: 4px;">
                      <el-icon><School /></el-icon>
                      <span>{{ bookInfo.sellerSchool }}</span>
                    </span>
                  </el-tag>
                </div>
              </div>
            </div>

            <div class="seller-bio" style="margin-top: 15px; margin-bottom: 15px; color: #909399; font-size: 13px;">
              {{ bookInfo.sellerBio || '这个人很懒，什么都没写~' }}
            </div>

            <div class="seller-stats">
              <div class="stat-block">
                <div class="val">{{ bookInfo.fansCount || 0 }}</div>
                <div class="lbl">粉丝</div>
              </div>

              <template v-if="!isOfficial">
                <div class="stat-block">
                  <div class="val">
                    <el-tag :type="getRatingColor(bookInfo.sellerRating, bookInfo.reviewCount)" size="small" round effect="plain" style="border: none; background: transparent; font-weight: bold; padding: 0;">
                      {{ getRatingText(bookInfo.sellerRating, bookInfo.reviewCount) }}
                    </el-tag>
                  </div>
                  <div class="lbl">卖家信用</div>
                </div>
              </template>

              <template v-else>
                <div class="stat-block">
                  <div class="val" style="color: #f56c6c;">{{ bookInfo.reviewCount > 0 ? bookInfo.sellerRating : '-' }}</div>
                  <div class="lbl">店铺评分</div>
                </div>
              </template>
            </div>

            <el-button type="info" plain class="contact-btn" style="width: 100%; margin-top: 15px;" @click="handleChat" >
              💬 私信卖家
            </el-button>
          </el-card>
        </div>
      </div>

      <div class="detail-section">
        <div class="section-title">宝贝详情</div>
        <div class="book-description" v-if="bookInfo.description">
          {{ bookInfo.description }}
        </div>
        <el-empty v-else :image-size="60" description="卖家很懒，没有写详细描述~" />

        <div class="detail-images-list" v-if="bookInfo.detailImages">
          <el-image
              v-for="(img, index) in bookInfo.detailImages.split(',')"
              :key="index"
              :src="img"
              :preview-src-list="bookInfo.detailImages.split(',').map(i => i)"
              :initial-index="index"
              lazy
              fit="cover"
              class="detail-img-item"
          >
            <template #placeholder>
              <div class="image-slot">加载中<span class="dot">...</span></div>
            </template>
          </el-image>
        </div>
      </div>

      <div class="reviews-section" style="margin-top: 30px; width: 100%;" v-if="isElectronic || isOfficial">
        <BookReviewPanel :book-id="bookInfo.id" />
      </div>

        <div class="comments-section" style="margin-top: 30px; width: 100%;" v-else>
          <CommentPanel
              :current-user="currentUser"
              :target-id="bookInfo.id"
              :seller-id="bookInfo.userId"
              @require-login="pendingAction = ''; loginModalVisible = true"
          />
        </div>

    </template>

    <div v-else class="shield-container" style="padding: 80px 0; display: flex; justify-content: center; align-items: center; background: #ffffff; border-radius: 8px; margin-top: 20px;">
      <el-empty description="商品走丢了~">
        <el-button type="primary" @click="goBack">返回上一页</el-button>
      </el-empty>
    </div>

    <LoginModal v-model="loginModalVisible" @success="handleLoginSuccess" />

    <CheckoutModal
        v-model="buyDialogVisible"
        :book-info="bookInfo"
        @success="handleCheckoutSuccess"
    />

    <CashierModal ref="cashierRef" @success="onPaySuccess" @timeout="onPayTimeout" />
  </div>
</template>

<script setup>
import { readEbook } from '@/utils/ebook'
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { sessionInfo } from '@/utils/auth'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { View, Star, School, Box, Warning, Lock, Delete, Location, Van } from '@element-plus/icons-vue'
import LoginModal from '@/components/LoginModal.vue'
import BookReviewPanel from '@/components/Review/BookReviewPanel.vue'
import CashierModal from '@/components/CashierModal.vue'
import request from '@/utils/request'
import { getBookDetail } from '@/api/book'
import { addFavorite, cancelFavorite, checkFavorite } from '@/api/favorite'
import { getSellerLocation } from '@/api/address'
import { getRelationStatus, doRelationAction } from '@/api/relation'
import CommentPanel from "@/components/mall/CommentPanel.vue";
import CheckoutModal from "@/components/mall/CheckoutModal.vue";

const route = useRoute()
const router = useRouter()
const cashierRef = ref(null)

const loginModalVisible = ref(false)
const pendingAction = ref('') // 暂存被登录拦截的操作指令（如 'buy' 或 'want'）

const currentUser = ref(sessionInfo())
const syncUser = () => { currentUser.value = sessionInfo() }
const resetUser = () => {
  syncUser()
  isFavorited.value = false
  isPurchased.value = false
  relationStatus.value = 0
  buyDialogVisible.value = false
}

// 游客点“想要”前看不到已有收藏，登录后要先核对，避免把它误当作取消收藏。
const handleLoginSuccess = async () => {
  syncUser()
  const action = pendingAction.value
  pendingAction.value = ''
  await refreshBookState()
  if (!currentUser.value.userId || isOwner.value || [3, 4].includes(relationStatus.value)) return
  if (action === 'want' && isFavorited.value) return
  if (action === 'buy' && isPurchased.value) return
  await executeAction(action)
}

const loading = ref(true)
const bookInfo = ref({ sellerNickname: '', sellerSchool: '', sellerAvatar: '' })
const isFavorited = ref(false)
const showPlusOne = ref(false) // 控制收藏 "+1" 动画
const isPurchased = ref(false) // 电子书是否已购买

// 基础计算属性：商品类型与归属
const isElectronic = computed(() => bookInfo.value?.isElectronic === 1)
const isOfficial = computed(() => bookInfo.value?.sellerType === 'official')
const isOwner = computed(() => {
  if (!currentUser.value.userId || !bookInfo.value?.userId) return false
  return String(currentUser.value.userId) === String(bookInfo.value.userId)
})

// 卖家信用评分计算器 (纯函数，不依赖响应式数据)
const getRatingColor = (score, count) => {
  const s = Number(score)
  if (s === 0 || !count) return 'info'
  if (s >= 4.8) return 'danger'
  if (s >= 4.5) return 'warning'
  if (s >= 4.0) return 'primary'
  return 'info'
}
const getRatingText = (score, count) => {
  const s = Number(score)
  if (s === 0 || !count) return '暂无'
  if (s >= 4.8) return '极好'
  if (s >= 4.5) return '优秀'
  if (s >= 4.0) return '良好'
  return '一般'
}

// 社交状态变量 (0:正常 1:已关注 2:互关 3:我拉黑TA 4:TA拉黑我)
const relationStatus = ref(0)

const fetchRelationStatus = async (sellerId) => {
  if (!currentUser.value.userId || String(currentUser.value.userId) === String(sellerId)) return
  try {
    const token = localStorage.getItem('token')
    const res = await getRelationStatus(sellerId)
    if (token === localStorage.getItem('token')) relationStatus.value = res.data
  } catch (e) {
    console.warn('获取社交关系状态失败')
  }
}

const handleRelationAction = async (actionType) => {
  try {
    await doRelationAction({ targetId: bookInfo.value.userId, action: actionType })
    ElMessage.success('已解除拉黑，页面恢复可见')
    await fetchRelationStatus(bookInfo.value.userId) // 立刻刷新视图
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '操作失败')
  }
}

const buyDialogVisible = ref(false)
const createdOrderId = ref(null)
const sellerLocation = ref(null)

// 结算组件完成创单后，接管并唤醒收银台
const handleCheckoutSuccess = ({ orderId, amount }) => {
  createdOrderId.value = orderId // 暂存给支付失败后跳转用

  // 创建订单时已占用库存。
  bookInfo.value.stock -= 1
  if(bookInfo.value.stock <= 0) bookInfo.value.status = 2

  // 呼出独立收银台组件
  cashierRef.value.open({
    orderIds: [orderId],
    amount: amount,
    createTime: new Date().toISOString()
  })
}

// 收银台回调处理
const onPaySuccess = () => router.push(`/order/${createdOrderId.value}`)
const onPayTimeout = () => router.push(`/order/${createdOrderId.value}`)

const goBack = () => {
  if (window.history.state && window.history.state.back) router.back()
  else router.push('/mall')
}

const goToUserProfile = (userId) => {
  if (!userId) return ElMessage.warning('未能获取到卖家身份标识')
  window.open(router.resolve(`/user/${userId}`).href, '_blank')
}

const handleEditBook = () => {
  window.open(router.resolve(`/publish?id=${bookInfo.value.id}`).href, '_blank')
}

const handleChat = () => {
  if (!bookInfo.value?.userId) return ElMessage.error('无法获取卖家信息')
  router.push({ path: '/message', query: { contactId: bookInfo.value.userId } })
}

// 统一权限拦截中转站
const handleAction = (action) => {
  if (!localStorage.getItem('token')) {
    pendingAction.value = action
    loginModalVisible.value = true
    return
  }
  executeAction(action)
}

// 实际业务执行逻辑（买/想要）
const executeAction = async (action) => {
  if (action === 'buy') {
    buyDialogVisible.value = true
  } else if (action === 'want') {
    if (isFavorited.value) {
      try {
        await cancelFavorite(bookInfo.value.id)
        isFavorited.value = false
        bookInfo.value.wantCount = Math.max(0, (bookInfo.value.wantCount || 0) - 1)
        ElMessage.success('已取消想要 💔')
      } catch (e) {}
      return
    }
    try {
      await addFavorite({ bookId: bookInfo.value.id })
      ElMessage.success('成功加入想要列表！')
      isFavorited.value = true
      bookInfo.value.wantCount = (bookInfo.value.wantCount || 0) + 1
      showPlusOne.value = true
      setTimeout(() => { showPlusOne.value = false }, 800)
    } catch {
      // 收藏失败时保留按钮和计数原值。
    }
  }
}

// 虚拟商品阅读与下载
const handleGoToRead = () => readEbook(bookInfo.value.id, bookInfo.value.title)

async function refreshBookState() {
  const token = localStorage.getItem('token')
  const { id, userId } = bookInfo.value
  if (!id || !token || isOwner.value) return
  const [favorite, purchase] = await Promise.allSettled([
    checkFavorite(id),
    isElectronic.value ? request.get(`/system/book/checkPurchase/${id}`) : null,
    fetchRelationStatus(userId)
  ])
  if (token !== localStorage.getItem('token')) return
  if (favorite.status === 'fulfilled') isFavorited.value = favorite.value.data
  if (purchase.status === 'fulfilled') isPurchased.value = purchase.value?.data || false
}

const fetchSellerLocation = async () => {
  if (!bookInfo.value?.userId) return
  try {
    const res = await getSellerLocation(bookInfo.value.userId)
    sellerLocation.value = res.data
  } catch (e) {
    console.warn("获取卖家发货地失败")
  }
}

onMounted(async () => {
  window.addEventListener('auth-saved', syncUser)
  window.addEventListener('identity-updated', syncUser)
  window.addEventListener('auth-cleared', resetUser)
  const bookId = route.params.id
  if (bookId) {
    try {
      const res = await getBookDetail(bookId)
      bookInfo.value = res.data

      await refreshBookState()

      // 静默写入本地浏览历史
      const historyStr = localStorage.getItem('viewHistory')
      let historyArr = historyStr ? JSON.parse(historyStr) : []
      historyArr = historyArr.filter(item => item.id !== bookInfo.value.id)
      historyArr.unshift({
        id: bookInfo.value.id,
        title: bookInfo.value.title,
        coverImage: bookInfo.value.coverImage,
        price: bookInfo.value.price,
        time: new Date().toLocaleString()
      })
      if (historyArr.length > 20) historyArr.pop()
      localStorage.setItem('viewHistory', JSON.stringify(historyArr))

    } catch (error) {
      ElMessage.error('获取详情失败')
    } finally {
      loading.value = false
    }
  }
})

onUnmounted(() => {
  window.removeEventListener('auth-saved', syncUser)
  window.removeEventListener('identity-updated', syncUser)
  window.removeEventListener('auth-cleared', resetUser)
})

// 监听商品信息更新，获取发货地数据
watch(() => bookInfo.value, (newVal) => {
  if (newVal && newVal.userId) fetchSellerLocation()
}, { immediate: true })

</script>

<style scoped>
.detail-container { padding: 10px 20px; max-width: 1200px; margin: 0 auto; }
.page-header { background-color: #fff; padding: 15px 20px; border-radius: 8px; margin-bottom: 20px; }
.content-layout { display: flex; gap: 20px; align-items: flex-start; }
.main-content { flex: 1; min-width: 0; }
.side-content { width: 300px; position: sticky; top: 80px; }

.book-detail-card { border-radius: 12px; padding: 20px; }
.main-cover { width: 100%; height: 400px; border-radius: 8px; box-shadow: 0 4px 12px rgba(0,0,0,0.1); }

.info-section { padding-left: 10px; }
.book-title { font-size: 24px; color: #303133; margin-top: 0; margin-bottom: 10px; }
.book-author { font-size: 14px; color: #606266; margin-bottom: 15px; }

/* 浏览量数据条 */
.stats-row { display: flex; gap: 20px; margin-bottom: 20px; color: #909399; font-size: 13px; }
.stat-item { display: flex; align-items: center; gap: 4px; }

.price-box { background-color: #fcf6eb; padding: 15px 20px; border-radius: 6px; margin-bottom: 25px; }
.action-box { display: flex; flex-wrap: wrap; gap: 12px; }
.action-box .el-button { margin: 0; }
.buy-btn { width: 180px; }

/* 右侧卖家名片卡样式 */
.seller-card { border-radius: 12px; text-align: center; }
.seller-header { display: flex; flex-direction: column; align-items: center; gap: 10px; margin-bottom: 20px; }
.nickname { font-size: 18px; font-weight: bold; color: #303133; }
.seller-stats { display: flex; justify-content: space-around; border-top: 1px solid #ebeef5; border-bottom: 1px solid #ebeef5; padding: 15px 0; margin-bottom: 20px; }
.stat-block { display: flex; flex-direction: column; gap: 5px; }
.val { font-size: 16px; font-weight: bold; color: #303133; }
.lbl { font-size: 12px; color: #909399; }
.contact-btn { width: 100%; border-radius: 20px; }

/* 售罄大印章样式 */
.sold-out-watermark {
  position: absolute;
  top: 40%;
  left: 50%;
  transform: translate(-50%, -50%) rotate(-25deg);
  font-size: 80px;
  color: rgba(180, 184, 194, 0.4); /* 半透明高级灰 */
  border: 8px solid rgba(180, 184, 194, 0.4);
  border-radius: 20px;
  padding: 10px 40px;
  font-weight: 900;
  letter-spacing: 15px;
  pointer-events: none; /* 穿透点击，不影响下方文字复制 */
  z-index: 10;
  user-select: none;
}

/* 炫酷的 +1 升空消失动画 */
.plus-one-anim {
  position: absolute;
  top: -15px;
  right: 20px;
  color: #f56c6c;
  font-weight: 900;
  font-size: 18px;
  pointer-events: none; /* 不阻挡点击 */
  animation: floatUpAndFade 0.8s ease-out forwards;
}

@keyframes floatUpAndFade {
  0% { opacity: 1; transform: translateY(0) scale(1); }
  50% { opacity: 1; transform: translateY(-25px) scale(1.3); }
  100% { opacity: 0; transform: translateY(-40px) scale(1); }
}
.detail-section {
  background: #fff;
  padding: 20px;
  border-radius: 8px;
  margin-top: 20px;
}
.section-title {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 15px;
  padding-left: 10px;
  border-left: 4px solid #409EFF;
}
.book-description {
  font-size: 14px;
  color: #606266;
  line-height: 1.8;
  white-space: pre-wrap; /* 关键：保留换行 */
  margin-bottom: 20px;
  padding: 0 10px;
}
/* 容器：向内挤压留出呼吸空间，图片间保持紧凑 */
.detail-images-list {
  display: flex;
  flex-direction: column;
  align-items: center; /* 图片居中 */
  gap: 12px; /* 图片之间依然紧密相连 */
  padding: 15px 40px 30px;
}

/* 图片实体：自适应容器，但加以最大宽度限制 */
.detail-img-item {
  width: 100%;
  max-width: 650px; /* 限制详情图的最大阅读宽度 */
  border-radius: 8px; /* 稍微圆润一点点 */
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08); /* 加深一点阴影，让边缘更清晰 */
}

.comment-footer .time {
  font-size: 12px;
  color: #909399;
}

.inline-reply-box .el-input {
  flex: 1;
}

:deep(.inline-reply-box .el-input-group__append) {
  background-color: #409EFF;
  border-color: #409EFF;
  color: white;
  padding: 0 20px;
  transition: all 0.2s;
}

:deep(.inline-reply-box .el-input-group__append:hover) {
  background-color: #66b1ff;
  border-color: #66b1ff;
}

/* 去除内部自带 button 的默认背景色，交由父级 append 统一控制 */
:deep(.inline-reply-box .el-input-group__append .el-button) {
  color: white;
  border: none;
  background: transparent;
  font-weight: bold;
}

/* 取消按钮的悬浮反馈 */
.inline-reply-box .el-button--info.is-link {
  color: #909399;
  font-weight: 500;
}
.inline-reply-box .el-button--info.is-link:hover {
  color: #f56c6c;
}

.comment-input-box .el-input {
  flex: 1;
}
@media (max-width: 1024px) {
  .content-layout { display: block; }
  .side-content { position: static; width: 100%; margin-top: 16px; }
}
@media (max-width: 767px) {
  .detail-container, .book-detail-card { padding: 0; }
  .info-section { padding: 18px 0 0; }
  .main-cover { height: 300px; }
  .stats-row, .delivery-info-board > div { flex-wrap: wrap; }
  .action-box .el-button { flex: 1; }
  .book-title { overflow-wrap: anywhere; }
}
</style>
