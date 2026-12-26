<template>
  <div class="library-container">
    <!-- 外框使用固定高度，并设置 flex 布局使分页器沉底 -->
    <el-card class="library-card" shadow="never">
      <!-- 书架头部 -->
      <div class="library-header">
        <div class="title-area">
          <el-icon class="header-icon"><Reading /></el-icon>
          <span class="header-text">我的书架</span>
<!--          <el-tag size="small" type="success" effect="light" style="margin-left: 10px;">永久拥有</el-tag>-->
        </div>

        <div class="header-actions">
          <el-input v-model="searchQuery" placeholder="搜索我的书库..." prefix-icon="Search" clearable style="width: 250px;" />
        </div>
      </div>

      <!-- 书架主体 -->
      <div class="bookshelf-body" v-loading="loading">
        <div class="bookshelf-grid" v-if="paginatedList.length > 0">
          <div class="book-card" v-for="item in paginatedList" :key="item.id">

            <div class="cover-wrapper" @click="goToDetail(item.bookId)">
              <el-image :src="item.coverImage" class="book-cover" fit="cover" />
              <div class="book-mask">
                <el-icon size="30" color="#fff"><View /></el-icon>
              </div>
            </div>

            <!-- 信息区 -->
            <div class="book-info">
              <h3 class="book-title" :title="item.bookTitle">{{ item.bookTitle }}</h3>
              <div class="book-meta">
                <span class="meta-author">作者: {{ item.author || '佚名' }}</span>
                <span class="meta-time">入库时间: {{ formatDate(item.payTime) }}</span>
              </div>
            </div>

            <!-- 操作区 -->
            <div class="book-actions">
              <el-button type="primary" plain class="read-btn" @click="handleGoToRead(item)">
                📖 立即阅读
              </el-button>

              <!-- 卖家被弱化，扔到最不起眼的右下角角落 -->
              <div class="meta-seller-corner" :title="'提供者: ' + item.sellerNickname">
                卖家: {{ item.sellerNickname || '未知' }}
              </div>
            </div>
          </div>
        </div>

        <el-empty v-else-if="!loading" description="书架空空如也，快去淘几本电子书充实一下吧~" />
      </div>

      <!-- 底部翻页器 -->
      <div class="pagination-wrapper" v-if="filteredList.length > 0">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="filteredList.length"
            :page-size="pageSize"
            v-model:current-page="currentPage"
        />
      </div>

    </el-card>
  </div>
</template>

<script setup>
import { readEbook } from '@/utils/ebook'
import { ref, computed, watch, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Search, Reading, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const router = useRouter()
const searchQuery = ref('')
const libraryData = ref([])
const loading = ref(false)

const currentPage = ref(1)
const pageSize = ref(10) // 一页展示 10 本（刚好排满两行或三行）

onMounted(() => {
  fetchEbookLibrary()
})

const fetchEbookLibrary = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/order/ebook_library')
    libraryData.value = res.data
  } catch (e) {
    ElMessage.error('获取云端书库失败')
  } finally {
    loading.value = false
  }
}

// 先过滤搜索词
const filteredList = computed(() => {
  if (!searchQuery.value) return libraryData.value
  const q = searchQuery.value.toLowerCase()
  return libraryData.value.filter(item => item.bookTitle.toLowerCase().includes(q))
})

// 先过滤再分页，以筛选结果计算总页数。
const paginatedList = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredList.value.slice(start, end)
})

// 当搜索词改变时，自动将页码重置为第一页
watch(searchQuery, () => {
  currentPage.value = 1
})

const formatDate = (dateStr) => {
  if (!dateStr) return '未知'
  return dateStr.split('T')[0]
}

const goToDetail = (bookId) => {
  window.open(router.resolve(`/book/${bookId}`).href, '_blank')
}

const handleGoToRead = item => readEbook(item.bookId, item.bookTitle)
</script>

<style scoped>
.library-container {
  max-width: 1200px;
  margin: 20px auto;
}

/* 外框固定高度，并撑开内部布局 */
.library-card {
  border-radius: 12px;
  height: 800px;
  display: flex;
  flex-direction: column;
}

/* 穿透 el-card 的内部样式，使其占满高度 */
:deep(.el-card__body) {
  flex: 1;
  display: flex;
  flex-direction: column;
  padding: 20px;
}

.library-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 20px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 20px;
}

.title-area {
  display: flex;
  align-items: center;
}

.header-icon {
  font-size: 24px;
  color: #409EFF;
  margin-right: 10px;
}

.header-text {
  font-size: 20px;
  font-weight: bold;
  color: #303133;
}

.bookshelf-body {
  flex: 1; /* 撑满剩余空间 */
  overflow: hidden;
}

.bookshelf-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 20px;
  padding-bottom: 10px;
}

.book-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  overflow: hidden;
  transition: all 0.3s ease;
  background: #fff;
  display: flex;
  flex-direction: column;
}

.book-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 16px rgba(0,0,0,0.08);
}

/* 缩小封面区的高度 */
.cover-wrapper {
  position: relative;
  width: 100%;
  height: 200px;
  cursor: pointer;
  overflow: hidden;
}

.book-cover {
  width: 100%;
  height: 100%;
  transition: transform 0.3s ease;
}

.cover-wrapper:hover .book-cover {
  transform: scale(1.05);
}

.book-mask {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background: rgba(0,0,0,0.4);
  display: flex;
  justify-content: center;
  align-items: center;
  opacity: 0;
  transition: opacity 0.3s ease;
}

.cover-wrapper:hover .book-mask {
  opacity: 1;
}

.book-info {
  padding: 10px 12px;
  flex: 1;
}

.book-title {
  margin: 0 0 6px 0;
  font-size: 14px;
  color: #303133;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.book-meta {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.meta-author {
  font-size: 13px;
  color: #606266;
  font-weight: 500;
}

.meta-time {
  font-size: 12px;
  color: #a8abb2;
}

.book-actions {
  padding: 8px 12px 10px 12px;
  background: #fafafa;
  border-top: 1px dashed #ebeef5;
}

.read-btn {
  width: 100%;
  border-radius: 4px;
}

/* 卖家被弱化，放到角落 */
.meta-seller-corner {
  margin-top: 6px;
  font-size: 11px;
  color: #dcdfe6;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 分页器停靠底部 */
.pagination-wrapper {
  margin-top: 20px;
  display: flex;
  justify-content: center;
  padding-top: 15px;
  border-top: 1px solid #ebeef5;
}
</style>
