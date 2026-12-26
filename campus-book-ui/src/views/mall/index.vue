<template>
  <div class="mall-container">

    <div class="mall-top-bar">
      <div class="top-bar-left">
        <el-input
            v-model="searchQuery"
            placeholder="搜索书名、作者或 ISBN"
            maxlength="80"
            @keyup.enter="applySearch"
            class="search-input"
            clearable
            :prefix-icon="Search"
        />
        <div class="modern-filters">
          <div class="modern-filter-btn" :class="{ 'active-official': filterOfficial }" @click="filterOfficial = !filterOfficial">
            官方优选
          </div>
          <div class="modern-filter-btn" :class="{ 'active-electronic': filterElectronic }" @click="filterElectronic = !filterElectronic">
            电子资料
          </div>
        </div>
      </div>
    </div>

    <div class="category-bar">
      <span
          class="category-item"
          :class="{ active: activeParentCategory === null }"
          @click="selectParentCategory(null)"
      >
        全部分类
      </span>
      <span
          class="category-item"
          v-for="cat in parentCategories"
          :key="cat.id"
          :class="{ active: activeParentCategory === cat.id }"
          @click="selectParentCategory(cat.id)"
      >
        {{ cat.name }}
      </span>
    </div>

    <div class="sub-category-filter" v-if="activeParentCategory !== null && currentSubCategories.length > 0">
      <el-select
          v-model="activeSubCategory"
          placeholder="可输入关键字搜索子分类..."
          clearable
          filterable
          class="sub-category-select"
      >
        <el-option label="默认（全部）" :value="null" />
        <el-option
            v-for="subCat in currentSubCategories"
            :key="subCat.id"
            :label="subCat.name"
            :value="subCat.id"
        />
      </el-select>
    </div>

    <div class="banner-section" v-if="activeParentCategory === null && !keyword && bannerList.length > 0" >
      <el-carousel
          trigger="click"
          height="280px"
          :interval="5000"  style="border-radius: 12px; overflow: hidden; margin-bottom: 25px; box-shadow: 0 4px 15px rgba(0,0,0,0.08);"
      >
        <el-carousel-item
            v-for="banner in bannerList"
            :key="banner.id"
            @click="goToBannerBook(banner)"
            style="cursor: pointer;"
        >
          <el-image
              :src="banner.customImage || banner.bookCover || '/book.svg'"
              fit="cover"
              style="width: 100%; height: 100%;"
          >
            <template #error>
              <div class="image-slot" style="background: #f5f7fa; height: 100%; display: flex; align-items: center; justify-content: center; color: #909399;">
                图片加载失败
              </div>
            </template>
          </el-image>
        </el-carousel-item>
      </el-carousel>
    </div>

    <div class="local-filter-bar">
      <div class="modern-filters">
        <el-tooltip :disabled="!!myCity" content="尚未配置默认收货地址" placement="top">
          <div class="modern-filter-btn" :class="{ active: filterSameCity, disabled: !myCity }" @click="myCity && (filterSameCity = !filterSameCity)">
            <el-icon><Location /></el-icon> 同城
          </div>
        </el-tooltip>
        <el-tooltip :disabled="!!mySchool" content="尚未绑定学校" placement="top">
          <div class="modern-filter-btn" :class="{ active: filterSameSchool, disabled: !mySchool }" @click="toggleMySchool">
            <el-icon><Location /></el-icon> 同校
          </div>
        </el-tooltip>
        <el-select v-model="school" filterable clearable placeholder="全部学校"
                   aria-label="学校" class="school-select" @change="campus = ''">
          <el-option v-for="item in schools" :key="item" :label="item" :value="item" />
        </el-select>
        <el-select v-if="school && campuses.length" v-model="campus" clearable filterable
                   aria-label="校区" placeholder="全部校区" class="campus-select">
          <el-option v-for="item in campuses" :key="item" :label="item" :value="item" />
        </el-select>
      </div>
      <el-radio-group v-model="sort" aria-label="图书排序">
        <el-radio-button value="latest">最新上架</el-radio-button>
        <el-radio-button value="recommend">为你推荐</el-radio-button>
        <el-radio-button value="hot">热门</el-radio-button>
        <el-radio-button value="priceAsc">价格 ↑</el-radio-button>
        <el-radio-button value="priceDesc">价格 ↓</el-radio-button>
      </el-radio-group>
    </div>
    <div v-if="loading" class="loading-box">
      <el-skeleton :rows="5" animated />
    </div>
    <el-empty v-else-if="failed" description="书单加载失败">
      <el-button type="primary" plain @click="fetchBooks">重试</el-button>
    </el-empty>
    <div v-else-if="bookList.length === 0" class="empty-box">
      <el-empty description="没有符合条件的图书，试试其他关键词或校区" />
    </div>

    <el-row v-else :gutter="20" class="book-grid">
      <el-col :xs="12" :sm="8" :md="6" :lg="6" v-for="book in bookList" :key="book.id">
        <BookCard
            :book="book"
            :my-school="mySchool"
            :my-city="myCity"
        />
      </el-col>
    </el-row>

    <div class="mall-pagination" v-if="!loading && !failed && total > mallPageSize">
      <el-pagination
          background
          layout="total, prev, pager, next"
          :total="total"
          :page-size="mallPageSize"
          v-model:current-page="mallCurrentPage"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Location } from '@element-plus/icons-vue'

import { searchBooks, getBookCampuses } from '@/api/book'
import { getCategoryList } from '@/api/category'
import { sessionInfo } from '@/utils/auth'
import request from '@/utils/request'
import BookCard from '@/components/mall/BookCard.vue'

const router = useRouter()
const bookList = ref([])
const bannerList = ref([])
const categoryList = ref([])
const loading = ref(true)
const searchQuery = ref('')

const filterOfficial = ref(false)
const filterElectronic = ref(false)
const filterSameCity = ref(false)
const school = ref('')
const campus = ref('')
const locations = ref([])
const schools = computed(() => [...new Set([mySchool.value, ...locations.value.map(o => o.school)].filter(Boolean))])
const campuses = computed(() => locations.value.filter(o => o.school === school.value && o.campus).map(o => o.campus))
const filterSameSchool = computed(() => !!mySchool.value && school.value === mySchool.value)
const toggleMySchool = () => {
  if (!mySchool.value) return
  school.value = filterSameSchool.value ? '' : mySchool.value
  campus.value = ''
}

const activeParentCategory = ref(null)
const activeSubCategory = ref(null)

const mySchool = ref('')
const myCity = ref('')
const accountId = ref(sessionInfo().userId)

const parentCategories = computed(() => categoryList.value.filter(cat => cat.parentId === 0 || !cat.parentId))

const currentSubCategories = computed(() => {
  if (activeParentCategory.value === null) return []
  return categoryList.value.filter(cat => cat.parentId === activeParentCategory.value)
})

const selectParentCategory = (id) => {
  activeParentCategory.value = id
  activeSubCategory.value = null
}

const goToBannerBook = (banner) => {
  if (!banner?.bookId) {
    ElMessage.warning('该轮播图尚未关联有效书籍')
    return
  }
  router.push(`/book/${banner.bookId}`)
}

// 同城匹配时统一直辖市名称。
const resolveRealCity = (province, city) => {
  if (!city) return ''
  if (['市辖区', '县', '省直辖县级行政区划', '自治区直辖县级行政区划'].includes(city)) {
    return province
  }
  return city
}

const updateIdentity = () => {
  const user = sessionInfo()
  if (accountId.value !== user.userId) {
    if (filterSameSchool.value) {
      school.value = ''
      campus.value = ''
    }
    filterSameCity.value = false
  }
  accountId.value = user.userId
  mySchool.value = user.school || ''
  myCity.value = resolveRealCity(user.province, user.city) || ''
  if (!myCity.value) filterSameCity.value = false
}

const onStorage = event => {
  if (event.key === 'userInfo') updateIdentity()
}

const fetchCategories = async () => {
  try {
    const res = await getCategoryList()
    categoryList.value = res.data
  } catch (error) {
    console.error('获取分类失败')
  }
}

const sort = ref('latest')
const keyword = ref('')
const mallCurrentPage = ref(1)
const mallPageSize = 12
const total = ref(0)
const failed = ref(false)
let requestId = 0
let timer

const applySearch = () => {
  clearTimeout(timer)
  keyword.value = searchQuery.value.trim()
}
watch(searchQuery, value => {
  clearTimeout(timer)
  if (!value) applySearch()
  else timer = setTimeout(applySearch, 300)
})

const filters = computed(() => ({
  keyword: keyword.value || undefined,
  categoryId: activeSubCategory.value || activeParentCategory.value || undefined,
  sort: sort.value,
  official: filterOfficial.value,
  isElectronic: filterElectronic.value ? 1 : undefined,
  school: school.value || undefined,
  campus: campus.value || undefined,
  city: filterSameCity.value ? myCity.value : undefined
}))

const fetchBooks = async () => {
  const id = ++requestId
  loading.value = true
  failed.value = false
  try {
    const { data } = await searchBooks({ ...filters.value, page: mallCurrentPage.value, size: mallPageSize })
    // 快速连续输入时，只展示最后一次查询的结果。
    if (id !== requestId) return
    total.value = data.total
    bookList.value = data.records
    if (!data.records.length && mallCurrentPage.value > 1) {
      mallCurrentPage.value = Math.max(1, Math.ceil(total.value / mallPageSize))
    }
  } catch {
    if (id === requestId) failed.value = true
  } finally {
    if (id === requestId) loading.value = false
  }
}

watch([filters, accountId], () => {
  if (mallCurrentPage.value === 1) fetchBooks()
  else mallCurrentPage.value = 1
})
watch(mallCurrentPage, fetchBooks)

const fetchBanners = async () => {
  try {
    const res = await request.get('/system/banner/list')
    if (res.code === 200) bannerList.value = res.data
  } catch (error) {
    console.warn('获取首页轮播图失败')
  }
}

onMounted(() => {
  updateIdentity()
  window.addEventListener('auth-saved', updateIdentity)
  window.addEventListener('auth-cleared', updateIdentity)
  window.addEventListener('identity-updated', updateIdentity)
  window.addEventListener('storage', onStorage)
  fetchBanners()
  fetchCategories()
  fetchBooks()
  getBookCampuses().then(({ data }) => { locations.value = data }).catch(() => {
    ElMessage.warning('学校列表暂时不可用')
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('auth-saved', updateIdentity)
  window.removeEventListener('auth-cleared', updateIdentity)
  window.removeEventListener('identity-updated', updateIdentity)
  window.removeEventListener('storage', onStorage)
  clearTimeout(timer)
  requestId++
})
</script>

<style scoped>
.mall-container { padding: 0 10px 40px; }

/* 顶部栏位 */
.mall-top-bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; gap: 20px;}
.top-bar-left { display: flex; align-items: center; gap: 15px; }
.search-input { width: 350px; }

/* 一级分类栏 */
.category-bar { display: flex; gap: 15px; overflow-x: auto; padding-bottom: 10px; margin-bottom: 10px; }
.category-item { padding: 6px 16px; background: #fff; border-radius: 20px; font-size: 14px; color: #606266; cursor: pointer; transition: all 0.2s; box-shadow: 0 2px 6px rgba(0,0,0,0.02); white-space: nowrap; }
.category-item:hover { color: #409EFF; }
.category-item.active { background: #409EFF; color: #fff; font-weight: bold; }

/* 滚动条美化 */
.category-bar { scrollbar-width: thin; scrollbar-color: #dcdfe6 transparent; }
.category-bar::-webkit-scrollbar { height: 6px; }
.category-bar::-webkit-scrollbar-track { background: transparent; border-radius: 4px; }
.category-bar::-webkit-scrollbar-thumb { background: #e4e7ed; border-radius: 4px; transition: background 0.3s; }
.category-bar::-webkit-scrollbar-thumb:hover { background: #c0c4cc; }

/* 二级分类栏 */
.sub-category-filter { margin-bottom: 20px; animation: fadeInDown 0.3s ease; }
.sub-category-select { width: 260px; }
@keyframes fadeInDown {
  from { opacity: 0; transform: translateY(-5px); }
  to { opacity: 1; transform: translateY(0); }
}

/* 现代风药丸按钮 (Pill Button) */
.local-filter-bar, .modern-filters { display: flex; gap: 10px; align-items: center; flex-wrap: wrap; }
.local-filter-bar { margin-bottom: 20px; justify-content: space-between; }
.school-select { width: 190px; }
.campus-select { width: 150px; }
@media (max-width: 640px) {
  .top-bar-left { flex-wrap: wrap; width: 100%; }
  .search-input { width: 100%; }
  .school-select, .campus-select { width: 140px; }
  .local-filter-bar :deep(.el-radio-group) {
    display: grid;
    grid-template-columns: 1.12fr 1.12fr .74fr .94fr .94fr;
    width: 100%;
  }
  .local-filter-bar :deep(.el-radio-button__inner) {
    box-sizing: border-box;
    width: 100%;
    padding: 8px 2px;
    font-size: 12px;
  }
}
.modern-filter-btn { display: inline-flex; align-items: center; gap: 4px; padding: 6px 14px; border-radius: 20px; background: #f4f4f5; color: #606266; font-size: 13px; cursor: pointer; transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1); user-select: none; }
.modern-filter-btn:hover:not(.disabled) { background: #e9e9eb; }
.modern-filter-btn.active-official { background: #fef0f0; color: #f56c6c; border: 1px solid #fbc4c4; font-weight: bold; }
.modern-filter-btn.active-electronic { background: #f0f9eb; color: #67C23A; border: 1px solid #e1f3d8; font-weight: bold; }
.modern-filter-btn.active { background: #ecf5ff; color: #409EFF; border: 1px solid #b3d8ff; font-weight: bold; }
.modern-filter-btn.disabled { opacity: 0.5; cursor: not-allowed; }
.mall-pagination { display: flex; justify-content: center; padding: 24px 0 0; }
</style>
