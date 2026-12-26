<template>
  <div class="community-book-card" @click="goToDetail(book.id)">
    <div class="image-wrapper" @click.stop>
      <div class="ebook-ribbon" v-if="book.isElectronic === 1">
        <span>电子资料</span>
      </div>

      <el-carousel v-if="images.length > 1" trigger="hover" height="220px" :autoplay="false" arrow="hover">
        <el-carousel-item v-for="(img, index) in images" :key="index">
          <el-image
              :src="img"
              class="book-image"
              fit="cover"
              :preview-src-list="images"
              :initial-index="index"
              :hide-on-click-modal="false"
              :preview-teleported="true"
          />
        </el-carousel-item>
      </el-carousel>

      <el-image
          v-else
          :src="images[0]"
          class="book-image single-image"
          fit="cover"
          :preview-src-list="images"
          :hide-on-click-modal="false"
          :preview-teleported="true"
      >
        <template #error><div class="image-slot">暂无图片</div></template>
      </el-image>

      <div class="want-badge" v-if="book.wantCount > 0">
        ❤ {{ book.wantCount }} 人想要
      </div>

      <div class="trust-badges">
        <el-tag v-if="mySchool && book.sellerSchool === mySchool" type="primary" effect="light" size="small" round>
          同校
        </el-tag>
        <el-tag v-if="myCity && book.sellerCity && book.sellerCity === myCity" type="success" effect="light" size="small" round>
          同城
        </el-tag>
      </div>
    </div>

    <div class="card-info">
      <h3 class="book-title">
        <el-tag
            v-if="book.sellerType === 'official'"
            type="danger"
            effect="dark"
            size="small"
            class="premium-badge"
        >
          优选
        </el-tag>
        {{ book.title }}
      </h3>

      <div class="price-row">
        <span class="price">￥{{ book.price }}</span>
        <span class="original-price" v-if="book.originalPrice">￥{{ book.originalPrice }}</span>
        <div class="freight-tag" v-if="book.isElectronic === 1 || book.deliverySupport !== 1">
          <span v-if="book.isElectronic === 1" class="free">自动发货</span>
          <span v-else-if="book.shippingType === 2" class="cost">运费待谈</span>
          <span v-else-if="book.shippingType === 0 || !book.freightFee" class="free">包邮</span>
          <span v-else class="cost">运费 ￥{{ book.freightFee }}</span>
        </div>
      </div>

      <div v-if="book.sellerCampus" class="campus-label">{{ book.sellerSchool }} · {{ book.sellerCampus }}</div>
      <div class="trade-tags">
        <el-tag size="small" type="success" v-if="book.isElectronic === 1">电子版</el-tag>
        <template v-else>
          <el-tag size="small" type="info" v-if="book.deliverySupport === 0 || book.deliverySupport === 2">快递</el-tag>
          <el-tag size="small" type="warning" v-if="book.deliverySupport === 1 || book.deliverySupport === 2">面交</el-tag>
        </template>
      </div>

      <div class="card-footer">
        <div class="seller-zone" @click.stop>
          <el-popover placement="top-start" :width="220" trigger="hover" effect="light">
            <template #reference>
              <div class="avatar-trigger" @click.stop="goToUserProfile(book.userId)">
                <el-avatar :size="24" :src="book.sellerAvatar || '/avatar.svg'" />
                <span class="seller-name">{{ book.sellerNickname }}</span>
              </div>
            </template>

            <div class="seller-popover-card">
              <div class="popover-header" style="cursor: pointer;" @click.stop="goToUserProfile(book.userId)">
                <el-avatar :size="40" :src="book.sellerAvatar || '/avatar.svg'" />
                <div class="popover-titles">
                  <b>{{ book.sellerNickname }}</b>
                  <span class="school-tag" v-if="book.sellerSchool">{{ book.sellerSchool }} {{ book.sellerCampus }}</span>
                </div>
              </div>

              <div class="popover-stats">
                <div class="stat-item-mini">
                  <span class="val">{{ book.fansCount || 0 }}</span>
                  <span class="lbl">粉丝</span>
                </div>
                <div class="stat-divider"></div>
                <div class="stat-item-mini">
                  <span class="val">
                    <el-tag :type="getRatingColor(book.sellerRating, book.reviewCount)" size="small" round effect="plain" style="border: none; background: transparent; font-weight: bold; padding: 0;">
                      {{ getRatingText(book.sellerRating, book.reviewCount) }}
                    </el-tag>
                  </span>
                  <span class="lbl">卖家信用</span>
                </div>
              </div>
            </div>
          </el-popover>
        </div>

        <el-tooltip content="在新标签页打开" placement="top">
          <el-button circle size="small" class="new-tab-btn" @click.stop="openNewTab(book.id)">
            <el-icon><TopRight /></el-icon>
          </el-button>
        </el-tooltip>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { TopRight } from '@element-plus/icons-vue'
import { useRouter } from 'vue-router'

const props = defineProps({
  book: {
    type: Object,
    required: true
  },
  mySchool: {
    type: String,
    default: ''
  },
  myCity: {
    type: String,
    default: ''
  }
})

const router = useRouter()

const goToDetail = (id) => {
  router.push(`/book/${id}`)
}

const openNewTab = (id) => {
  const routeUrl = router.resolve(`/book/${id}`)
  window.open(routeUrl.href, '_blank')
}

const goToUserProfile = (userId) => {
  if(!userId) return
  const routeUrl = router.resolve(`/user/${userId}`)
  window.open(routeUrl.href, '_blank')
}

const images = computed(() => {
  const { coverImage, detailImages } = props.book
  const list = [coverImage, ...(detailImages || '').split(',')].map(url => url?.trim()).filter(Boolean)
  return list.length ? list : ['/book.svg']
})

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
</script>

<style scoped>
.campus-label { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; color: #606266; font-size: 12px; margin-bottom: 8px; }
/* 社区化柔性卡片区域 (直接从父组件迁移过来) */
.community-book-card { background: #fff; border-radius: 16px; overflow: hidden; cursor: pointer; transition: all 0.3s ease; margin-bottom: 20px; box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04); display: flex; flex-direction: column; height: 100%; }
.community-book-card:hover { transform: translateY(-4px); box-shadow: 0 12px 24px rgba(0, 0, 0, 0.08); }

.image-wrapper { position: relative; width: 100%; height: 220px; background-color: #f5f7fa; overflow: hidden; }
.book-image { width: 100%; height: 100%; display: block; }
.community-book-card:hover .single-image { transform: scale(1.05); }
.image-slot { display: flex; justify-content: center; align-items: center; width: 100%; height: 100%; color: #909399; font-size: 14px; }

.want-badge { position: absolute; top: 10px; left: 10px; background: rgba(0,0,0,0.5); color: #fff; padding: 4px 10px; border-radius: 12px; font-size: 12px; backdrop-filter: blur(4px); z-index: 9; width: fit-content; }
.trust-badges { position: absolute; bottom: 8px; left: 8px; display: flex; gap: 5px; z-index: 10; pointer-events: none; }
.trust-badges > * { pointer-events: auto; }

:deep(.el-carousel__arrow) { background-color: rgba(255, 255, 255, 0.7); color: #333; }
:deep(.el-carousel__arrow:hover) { background-color: #fff; }

.card-info { padding: 12px 16px; display: flex; flex-direction: column; flex-grow: 1; }
.book-title { margin: 0 0 8px; font-size: 15px; font-weight: 600; color: #303133; display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; line-height: 1.4; height: 42px; }
.price-row { margin-bottom: 12px; display: flex; align-items: baseline; flex-wrap: wrap; row-gap: 6px; }
.price { color: #f56c6c; font-size: 18px; font-weight: bold; margin-right: 8px; }
.original-price { color: #c0c4cc; font-size: 12px; text-decoration: line-through; }

.trade-tags { margin-top: 5px; margin-bottom: 8px; display: flex; gap: 5px; flex-wrap: wrap; }

.card-footer { display: flex; justify-content: space-between; align-items: center; margin-top: auto; padding-top: 10px; border-top: 1px solid #f2f6fc; }
.avatar-trigger { display: flex; align-items: center; gap: 6px; padding: 2px 6px; border-radius: 20px; transition: background 0.2s; }
.avatar-trigger:hover { background: #f5f7fa; }
.seller-name { font-size: 12px; color: #606266; max-width: 80px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.new-tab-btn { border: none; background: #f5f7fa; color: #909399; }
.new-tab-btn:hover { background: #e9e9eb; color: #409EFF; }

.seller-popover-card { display: flex; flex-direction: column; gap: 12px; }
.popover-header { display: flex; align-items: center; gap: 10px; }
.popover-titles { display: flex; flex-direction: column; gap: 4px; }
.popover-titles b { font-size: 14px; color: #303133; }
.school-tag { font-size: 11px; background: #e1f3d8; color: #67c23a; padding: 2px 6px; border-radius: 4px; display: inline-block; }

.popover-stats { display: flex; justify-content: space-around; align-items: center; background: #f5f7fa; padding: 10px 8px; border-radius: 6px; }
.stat-item-mini { display: flex; flex-direction: column; align-items: center; gap: 4px; }
.stat-item-mini .val { font-size: 14px; font-weight: bold; color: #303133; }
.stat-item-mini .lbl { font-size: 12px; color: #909399; }
.stat-divider { width: 1px; height: 20px; background-color: #dcdfe6; }

.ebook-ribbon { position: absolute; top: -2px; right: -2px; width: 65px; height: 65px; overflow: hidden; z-index: 10; }
.ebook-ribbon span { position: absolute; display: block; width: 100px; padding: 4px 0; background: linear-gradient(135deg, #67C23A 0%, #85ce61 100%); color: #fff; font-size: 11px; font-weight: bold; text-align: center; right: -26px; top: 12px; transform: rotate(45deg); box-shadow: 0 2px 6px rgba(103,194,58,0.4); }

.freight-tag { margin-left: auto; font-size: 12px; }
.freight-tag .free { color: #67C23A; background: #f0f9eb; padding: 2px 6px; border-radius: 4px; font-weight: bold; }
.freight-tag .cost { color: #909399; }

.premium-badge { margin-right: 5px; vertical-align: text-bottom; font-weight: bold; border-radius: 4px; }
@media (max-width: 640px) {
  .card-info { padding: 10px; }
  .price { font-size: 16px; }
  .freight-tag { white-space: nowrap; }
}
</style>
