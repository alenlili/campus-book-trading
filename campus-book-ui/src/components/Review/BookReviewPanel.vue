<template>
  <div class="book-review-panel">
    <el-card shadow="never" style="border-radius: 12px; border: 1px solid #ebeef5;">
      <template #header>
        <div style="font-weight: bold; font-size: 16px;">
          商品评价
        </div>
      </template>

      <div class="review-dashboard" v-loading="statsLoading" v-if="stats.total > 0">
        <div class="dashboard-left">
          <div class="avg-score-text">{{ stats.avgScore.toFixed(1) }}</div>
          <el-rate v-model="stats.avgScore" disabled text-color="#ff9900" allow-half />
        </div>

        <div class="dashboard-mid">
          <div class="progress-row">
            <span>5 星</span>
            <el-progress :percentage="getPercent(stats.star5)" color="#f56c6c" :stroke-width="6" :show-text="false" class="custom-progress" />
          </div>
          <div class="progress-row">
            <span>4 星</span>
            <el-progress :percentage="getPercent(stats.star4)" color="#f39c12" :stroke-width="6" :show-text="false" class="custom-progress" />
          </div>
          <div class="progress-row">
            <span>3 星</span>
            <el-progress :percentage="getPercent(stats.star3)" color="#e6a23c" :stroke-width="6" :show-text="false" class="custom-progress" />
          </div>
          <div class="progress-row">
            <span>2 星</span>
            <el-progress :percentage="getPercent(stats.star2)" color="#909399" :stroke-width="6" :show-text="false" class="custom-progress" />
          </div>
          <div class="progress-row">
            <span>1 星</span>
            <el-progress :percentage="getPercent(stats.star1)" color="#c0c4cc" :stroke-width="6" :show-text="false" class="custom-progress" />
          </div>
        </div>

        <div class="dashboard-right">
          <div class="primary-tags">
            <el-button class="filter-btn" round :type="activeFilter === 'all' ? 'primary' : 'default'" @click="handleFilter('all')">
              全部评价 {{ stats.total }}
            </el-button>
            <el-button class="filter-btn" round :type="activeFilter === 'hasImage' ? 'primary' : 'default'" @click="handleFilter('hasImage')">
              有图晒单 {{ stats.hasImageCount }}
            </el-button>
            <el-button class="filter-btn" round :type="activeFilter === 'hasAppend' ? 'primary' : 'default'" @click="handleFilter('hasAppend')">
              用户追评 {{ stats.hasAppendCount }}
            </el-button>
          </div>
        </div>
      </div>

      <div class="star-filter-bar" v-if="stats.total > 0">
        <span class="filter-label">按星级筛选：</span>
        <el-button round size="small" :type="activeFilter === '5' ? 'danger' : 'default'" plain @click="handleFilter('5')">
          5星 {{ stats.star5 }}
        </el-button>
        <el-button round size="small" :type="activeFilter === '4' ? 'warning' : 'default'" plain @click="handleFilter('4')">
          4星 {{ stats.star4 }}
        </el-button>
        <el-button round size="small" :type="activeFilter === '3' ? 'warning' : 'default'" plain @click="handleFilter('3')">
          3星 {{ stats.star3 }}
        </el-button>
        <el-button round size="small" :type="activeFilter === '2' ? 'info' : 'default'" plain @click="handleFilter('2')">
          2星 {{ stats.star2 }}
        </el-button>
        <el-button round size="small" :type="activeFilter === '1' ? 'info' : 'default'" plain @click="handleFilter('1')">
          1星 {{ stats.star1 }}
        </el-button>
      </div>

      <el-divider v-if="stats.total > 0" border-style="dashed" style="margin: 15px 0;" />

      <div class="review-list-container" v-loading="loading">
        <el-empty v-if="reviewList.length === 0" description="没有符合条件的评价" />

        <div class="review-card" v-for="review in reviewList" :key="review.id">
          <div class="review-header">
            <el-avatar :size="36" :src="review.reviewerAvatar ? (review.reviewerAvatar) : '/avatar.svg'" />
            <div class="header-info">
              <div class="name-row">
                <span class="reviewer-name">{{ review.reviewerNickname || '匿名买家' }}</span>
                <span class="review-date">{{ review.createTime }}</span>
              </div>
              <div class="stars-row" style="display: flex; align-items: center; gap: 16px;">
                <div style="display: flex; align-items: center; font-size: 13px; color: #606266;">
                  <span style="margin-right: 4px;">综合评价</span>
                  <el-rate v-model="review.score" disabled show-score text-color="#ff9900" size="small" />
                </div>
                <div v-if="review.logisticsScore" style="display: flex; align-items: center; font-size: 13px; color: #909399;">
                  <span style="margin-right: 4px;">物流速度</span>
                  <el-rate v-model="review.logisticsScore" disabled show-score text-color="#e6a23c" size="small" />
                </div>
              </div>
            </div>
          </div>

          <div class="review-content">{{ review.content || '该用户买得很爽，但没有留下文字~' }}</div>

          <div class="append-content-box" v-if="review.appendContent">
            <div class="append-tag">追加评价</div>
            <div class="append-text">{{ review.appendContent }}</div>
          </div>

          <div class="review-images" v-if="review.images">
            <el-image
                v-for="(img, idx) in review.images.split(',')"
                :key="idx"
                :src="img"
                :preview-src-list="review.images.split(',').map(i => i)"
                fit="cover"
                class="review-img"
                lazy
            />
          </div>
        </div>

        <div class="pagination-wrapper" v-if="total > 0">
          <el-pagination
              background
              layout="prev, pager, next"
              :total="total"
              v-model:current-page="pageNum"
              :page-size="10"
              @current-change="fetchReviews"
              style="justify-content: center; margin-top: 20px;"
          />
        </div>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import request from '@/utils/request'

const props = defineProps({
  bookId: { type: [Number, String], required: true }
})

const loading = ref(false)
const statsLoading = ref(false)
const reviewList = ref([])
const total = ref(0)
const pageNum = ref(1)
const activeFilter = ref('all') // 当前激活的筛选状态

// 统计数据模型
const stats = ref({
  total: 0,
  avgScore: 0,
  star5: 0,
  star4: 0,
  star3: 0,
  star2: 0,
  star1: 0,
  hasImageCount: 0,
  hasAppendCount: 0
})

// 计算进度条百分比
const getPercent = (count) => {
  if (stats.value.total === 0) return 0
  return Math.round((count / stats.value.total) * 100)
}

// 读取评分统计
const fetchStats = async () => {
  if (!props.bookId) return
  statsLoading.value = true
  try {
    const res = await request.get(`/system/review/stats/book/${props.bookId}`)
    stats.value = res.data
  } catch (error) {
    console.warn('获取评价统计失败')
  } finally {
    statsLoading.value = false
  }
}

// 获取列表数据 (带筛选器)
const fetchReviews = async () => {
  if (!props.bookId) return
  loading.value = true
  try {
    const res = await request.get(`/system/review/list/book/${props.bookId}`, {
      params: {
        filterType: activeFilter.value, // 携带筛选条件
        pageNum: pageNum.value,
        pageSize: 10
      }
    })
    reviewList.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.warn('获取评价列表失败')
  } finally {
    loading.value = false
  }
}

// 触发筛选
const handleFilter = (type) => {
  if (activeFilter.value === type) return
  activeFilter.value = type
  pageNum.value = 1 // 切换筛选条件时，重置回第一页
  fetchReviews()
}

// 监听书籍ID变化，初始化数据
watch(() => props.bookId, (newId) => {
  if (newId) {
    activeFilter.value = 'all'
    pageNum.value = 1
    fetchStats() // 拉取统计
    fetchReviews() // 拉取列表
  }
}, { immediate: true })
</script>

<style scoped>
/* 现代化 Dashboard 样式 */
.review-dashboard {
  display: flex;
  align-items: center;
  padding: 10px 0 20px 0;
  gap: 30px;
}

.dashboard-left {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-right: 1px solid #ebeef5;
  padding-right: 30px;
}

.avg-score-text {
  font-size: 36px;
  font-weight: bold;
  color: #f56c6c;
  line-height: 1;
  margin-bottom: 8px;
}

.dashboard-mid {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 150px;
  border-right: 1px solid #ebeef5;
  padding-right: 30px;
}

.progress-row {
  display: flex;
  align-items: center;
  font-size: 12px;
  color: #606266;
}

.progress-row span {
  width: 35px;
}

.custom-progress {
  flex: 1;
}

.dashboard-right {
  flex: 1;
}

.filter-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

/* 列表样式保留 */
.review-card { padding: 20px 0; border-bottom: 1px solid #f2f6fc; }
.review-card:last-child { border-bottom: none; }
.review-header { display: flex; align-items: center; margin-bottom: 12px; }
.header-info { margin-left: 12px; flex: 1; }
.name-row { display: flex; justify-content: space-between; align-items: center; margin-bottom: 4px; }
.reviewer-name { font-size: 14px; font-weight: 600; color: #303133; }
.review-date { font-size: 12px; color: #c0c4cc; }
.review-content { font-size: 14px; color: #303133; line-height: 1.6; margin-bottom: 12px; }
.review-images { display: flex; gap: 10px; flex-wrap: wrap; margin-bottom: 12px; }
.review-img { width: 80px; height: 80px; border-radius: 6px; border: 1px solid #ebeef5; cursor: zoom-in; }

/* 追评气泡 */
.append-content-box { margin-top: 10px; margin-bottom: 12px; padding: 12px; background-color: #f8f9fa; border-radius: 6px; border-left: 3px solid #e6a23c; }
.append-tag { font-size: 12px; color: #e6a23c; font-weight: bold; margin-bottom: 6px; }
.append-text { font-size: 13px; color: #606266; line-height: 1.5; }
</style>
