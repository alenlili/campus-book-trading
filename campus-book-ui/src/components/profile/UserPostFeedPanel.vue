<template>
  <div class="user-post-feed" v-loading="loading">

    <el-empty v-if="spaceId === null && !loading" description="该用户尚未开通个人空间">
      <template #image>
        <el-icon :size="60" color="#dcdfe6"><Lock /></el-icon>
      </template>
    </el-empty>

    <el-empty v-else-if="postList.length === 0 && !loading" description="该用户很懒，还没有发表过动态" />

    <div v-else class="feed-list">
      <el-card
          v-for="post in postList"
          :key="post.id"
          class="post-card"
          shadow="hover"
          @click="jumpToSpace(post.id)"
      >
        <div class="post-header">
          <el-avatar :size="40" :src="post.authorAvatar ? post.authorAvatar : ''" />
          <div class="header-info">
            <span class="nickname">{{ post.authorName }}</span>
            <span class="time">{{ post.createTime }}</span>
          </div>
        </div>

        <div class="post-title">{{ post.title }}</div>

        <div class="post-content">{{ post.content }}</div>

        <div class="post-images" v-if="post.images">
          <el-image
              v-for="(img, index) in post.images.split(',').slice(0, 3)"
              :key="index"
              :src="img"
              class="preview-img"
              fit="cover"
          />
          <div v-if="post.images.split(',').length > 3" class="more-img-mask">
            +{{ post.images.split(',').length - 3 }}
          </div>
        </div>

        <div class="post-footer">
          <span><el-icon><View /></el-icon> {{ post.viewCount || 0 }}</span>
          <span><el-icon><Pointer /></el-icon> {{ post.likeCount || 0 }}</span>
          <span><el-icon><ChatDotSquare /></el-icon> {{ post.commentCount || 0 }}</span>
          <span><el-icon><Star /></el-icon> {{ post.collectCount || 0 }}</span>
        </div>
      </el-card>

      <div class="pagination-container" v-if="total > size">
        <el-pagination
            background
            layout="prev, pager, next"
            :total="total"
            :page-size="size"
            v-model:current-page="page"
            @current-change="fetchPosts"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Lock, View, Pointer, ChatDotSquare, Star } from '@element-plus/icons-vue'
import request from '@/utils/request'

const props = defineProps({
  userId: { type: [String, Number], required: true }
})

const router = useRouter()
const loading = ref(true)
const spaceId = ref(null)
const postList = ref([])

const page = ref(1)
const size = ref(5)
const total = ref(0)

const fetchTargetSpace = async () => {
  loading.value = true
  try {
    // 如果没有，请在 CommunityController 补一个 /system/community/user-space/{userId}
    const res = await request.get(`/system/community/user-space/${props.userId}`)
    if (res.data && res.data.id) {
      spaceId.value = res.data.id
      await fetchPosts() // 查到空间后，紧接着查帖子
    } else {
      spaceId.value = null
      loading.value = false
    }
  } catch (e) {
    spaceId.value = null
    loading.value = false
  }
}

const fetchPosts = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/post/list', {
      params: { communityId: spaceId.value, page: page.value, size: size.value, feedType: 0 }
    })
    postList.value = res.data.records || []
    total.value = res.data.total || 0
  } catch (e) {
    console.warn('获取动态失败')
  } finally {
    loading.value = false
  }
}

// 个人空间通过 postId 打开对应动态。
const jumpToSpace = (postId) => {
  const routeUrl = router.resolve({ path: '/space', query: { postId: postId } })
  window.open(routeUrl.href, '_blank')
}

onMounted(() => { fetchTargetSpace() })
watch(() => props.userId, fetchTargetSpace)
</script>

<style scoped>
.user-post-feed { min-height: 300px; }
.post-card { margin-bottom: 15px; cursor: pointer; transition: all 0.3s; border-radius: 8px; }
.post-card:hover { transform: translateY(-2px); box-shadow: 0 4px 12px rgba(0,0,0,0.1) !important; }
.post-header { display: flex; align-items: center; margin-bottom: 12px; }
.header-info { margin-left: 10px; display: flex; flex-direction: column; }
.nickname { font-size: 14px; font-weight: bold; color: #303133; }
.time { font-size: 12px; color: #909399; margin-top: 2px; }
.post-title { font-size: 16px; font-weight: bold; margin-bottom: 8px; color: #303133; }
.post-content { font-size: 14px; color: #606266; margin-bottom: 12px; display: -webkit-box; -webkit-line-clamp: 3; -webkit-box-orient: vertical; overflow: hidden; }
.post-images { display: flex; gap: 10px; margin-bottom: 12px; position: relative; }
.preview-img { width: 100px; height: 100px; border-radius: 6px; }
.more-img-mask { position: absolute; right: 0; bottom: 0; width: 100px; height: 100px; background: rgba(0,0,0,0.5); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 20px; font-weight: bold; border-radius: 6px; z-index: 2; pointer-events: none; }
.post-footer { display: flex; gap: 20px; color: #909399; font-size: 13px; }
.post-footer span { display: flex; align-items: center; gap: 4px; }
.pagination-container { display: flex; justify-content: center; margin-top: 20px; }
</style>
