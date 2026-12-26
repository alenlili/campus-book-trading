<template>
  <div class="inventory-panel">
    <FilterSearchHeader
        v-if="isSelf"
        :tabs="inventoryTabs"
        v-model:activeTab="filterStatus"
        v-model:searchKeyword="inventoryKeyword"
        searchPlaceholder="搜索书名..."
    />

    <div v-if="books.length === 0">
      <el-empty description="您的书仓还没有书籍哦" />
    </div>
    <div v-else-if="filteredBooks.length === 0">
      <el-empty description="未找到符合条件的书籍" />
    </div>

    <div class="book-manage-list" v-else>
      <el-card shadow="hover" class="manage-card" v-for="book in pagedBooks" :key="book.id" style="margin-bottom: 15px;">
        <div style="display: flex; justify-content: space-between; align-items: center;">

          <div class="book-info-brief" style="display: flex; gap: 15px; align-items: center; cursor: pointer;" @click="openNewTab('/book/' + book.id)">
            <el-image :src="book.coverImage" style="width: 50px; height: 70px; border-radius: 4px;" fit="cover"/>
            <div>
              <h4 style="margin: 0 0 5px 0; color: #303133;">{{ book.title }}</h4>
              <el-tag size="small" :type="book.status === 1 && book.stock > 0 ? 'success' : 'info'">
                {{ book.status === 0 ? '已下架' : book.stock > 0 && book.status === 1 ? '在售中' : '已售罄' }}
              </el-tag>
              <span style="color: #909399; font-size: 13px; margin-left: 10px;" v-if="!isSelf && book.isElectronic !== 1 && book.sellerType === 'official'">
                库存: {{ book.stock || 0 }}
              </span>
            </div>
          </div>

          <div style="display: flex; flex-direction: column; justify-content: center; align-items: flex-end; gap: 8px; margin-right: 20px;">
            <div class="quick-stock-box" v-if="isSelf && book.isElectronic !== 1 && book.sellerType === 'official'" @click.stop>
              <span style="font-size: 13px; color: #909399; margin-right: 8px;">库存</span>
              <el-input-number
                  v-model="book.stock"
                  :min="0"
                  :max="99999"
                  size="small"
                  @change="(value, previous) => handleStockChange(book, value, previous)"
              />
            </div>

            <div style="display: flex; flex-direction: column; align-items: flex-end; font-size: 12px; color: #a8abb2; line-height: 1.3; font-family: monospace;">
              <span v-if="book.updateTime === book.createTime">发布于：{{ book.createTime }}</span>
              <span v-if="book.updateTime && book.updateTime !== book.createTime">
                更新于：{{ book.updateTime }}
              </span>
            </div>
          </div>

          <div class="action-btns" v-if="isSelf">
            <el-button size="small" type="primary" plain @click.stop="openNewTab('/publish?id=' + book.id)">编辑</el-button>
            <el-button v-if="book.status === 1" size="small" type="warning" plain @click.stop="handleOfflineBook(book.id)">下架</el-button>
            <el-button v-else-if="book.stock > 0 || book.sellerType !== 'official'" size="small" type="success" @click.stop="handleOnlineBook(book.id)">重新上架</el-button>
            <el-button size="small" type="danger" text @click.stop="handleSoftDelete(book.id)">删除</el-button>
          </div>

        </div>
      </el-card>
    </div>

    <div class="panel-pagination" v-if="filteredBooks.length > inventoryPageSize">
      <el-pagination
          background
          layout="total, prev, pager, next"
          :total="filteredBooks.length"
          :page-size="inventoryPageSize"
          v-model:current-page="inventoryCurrentPage"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import FilterSearchHeader from '@/components/FilterSearchHeader.vue'
import { useClientPagination } from '@/composables/useListWindow'

const router = useRouter()

const props = defineProps({
  books: { type: Array, default: () => [] },
  isSelf: { type: Boolean, default: false },
  userInfo: { type: Object, default: () => ({}) }
})

// 库存变化后同步刷新父页面的数量。
const emit = defineEmits(['refresh'])

// 书仓内部的搜索和过滤状态
const filterStatus = ref('all')
const inventoryKeyword = ref('')

const inventoryTabs = [
  { label: '全部', value: 'all' },
  { label: '在售中', value: 'online' },
  { label: '已下架/售罄', value: 'offline' }
]

const filteredBooks = computed(() => {
  let list = props.books
  if (filterStatus.value === 'online') list = list.filter(b => b.status === 1 && b.stock > 0)
  if (filterStatus.value === 'offline') list = list.filter(b => b.status !== 1 || b.stock <= 0)

  if (inventoryKeyword.value) {
    const kw = inventoryKeyword.value.toLowerCase()
    list = list.filter(b => (b.title || '').toLowerCase().includes(kw))
  }
  return list
})

const {
  currentPage: inventoryCurrentPage,
  pageSize: inventoryPageSize,
  pageList: pagedBooks,
  resetPage: resetInventoryPage
} = useClientPagination(filteredBooks, { pageSize: 6 })

watch([filterStatus, inventoryKeyword, () => props.books], resetInventoryPage)

const handleStockChange = async (book, stock, originalStock) => {
  if (stock == null) {
    book.stock = originalStock
    return
  }
  try {
    await request.put('/system/book/update', { id: book.id, stock, originalStock })
    ElMessage.success('库存已更新')
  } finally {
    emit('refresh')
  }
}

const handleOfflineBook = (bookId) => {
  ElMessageBox.confirm('下架后商城将不再展示，确定下架？', '提示', { type: 'warning' }).then(async () => {
    try {
      await request.put(`/system/book/offline/${bookId}`)
      ElMessage.success('已下架')
      emit('refresh')
    } catch (e) {}
  }).catch(() => {})
}

const handleOnlineBook = async (bookId) => {
  try {
    await request.put(`/system/book/online/${bookId}`)
    ElMessage.success('重新上架成功！')
    emit('refresh')
  } catch {}
}

const handleSoftDelete = (bookId) => {
  ElMessageBox.confirm('删除后该书籍将对所有人不可见（包括您自己），确认删除？', '危险操作', {
    confirmButtonText: '确认删除', type: 'warning'
  }).then(async () => {
    try {
      await request.put(`/system/book/softDelete/${bookId}`)
      ElMessage.success('已从库中移除')
      emit('refresh')
    } catch (e) {}
  }).catch(() => {})
}

const openNewTab = (path) => {
  const routeUrl = router.resolve(path)
  window.open(routeUrl.href, '_blank')
}
</script>

<style scoped>
  /* 书仓主容器 */
.inventory-panel {
  width: 100%;
}

/* 书籍列表容器 */
.book-manage-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}

/* 书籍卡片增强交互 */
.manage-card {
  transition: transform 0.2s ease, box-shadow 0.2s ease;
  border-radius: 8px;
}
.manage-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0,0,0,0.08) !important;
}

/* 左侧书籍信息简介 */
.book-info-brief {
  display: flex;
  gap: 15px;
  align-items: center;
  cursor: pointer;
}
.book-info-brief:hover h4 {
  color: #409EFF; /* 鼠标悬浮时书名变蓝，增强点击暗示 */
  transition: color 0.2s;
}

.quick-stock-box {
  display: flex;
  align-items: center;
  margin-bottom: 5px;
}

/* 右侧操作按钮组 */
.action-btns {
  display: flex;
  align-items: center;
  gap: 8px; /* 统一按钮间距 */
}

/* 覆盖 Element Plus 按钮默认边距 */
.action-btns :deep(.el-button) {
  margin-left: 0;
}
.panel-pagination { display: flex; justify-content: center; margin-top: 18px; }
</style>
