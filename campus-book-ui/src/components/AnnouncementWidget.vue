<template>
  <div class="announcement-widget">
    <el-badge :is-dot="hasNew" class="bell-badge">
      <el-button link class="nav-btn" @click="visible = true">
        <el-icon size="16" style="margin-right: 4px;"><Bell /></el-icon> 官方公告
      </el-button>
    </el-badge>

    <el-dialog
        v-model="visible"
        title="平台系统公告"
        width="550px"
        @opened="markAsRead"
        append-to-body
        destroy-on-close
    >
      <div v-loading="loading" style="max-height: 50vh; overflow-y: auto; padding-right: 10px;">
        <el-timeline v-if="list.length > 0">
          <el-timeline-item
              v-for="(item, index) in list"
              :key="item.id"
              :timestamp="item.createTime"
              placement="top"
              :type="index === 0 && hasNew ? 'danger' : 'primary'"
              :hollow="index !== 0"
          >
            <el-card shadow="hover" :style="{ border: index === 0 && hasNew ? '1px solid #f56c6c' : '' }">
              <h4 style="margin: 0 0 10px 0; color: #303133;">
                {{ item.title }}
                <el-tag v-if="index === 0 && hasNew" type="danger" size="small" effect="dark" style="margin-left: 8px;">New</el-tag>
              </h4>
              <p style="margin: 0; color: #606266; font-size: 14px; line-height: 1.6; white-space: pre-wrap;">{{ item.content }}</p>
            </el-card>
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无官方公告" />
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Bell } from '@element-plus/icons-vue'
import request from '@/utils/request'

const visible = ref(false)
const loading = ref(false)
const list = ref([])
const hasNew = ref(false)

// 公告更新时重新显示未读标记。
const fetchAnnouncements = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/announcement/recent')
    if (res.code === 200 && res.data?.length > 0) {
      list.value = res.data

      const latestId = res.data[0].id
      const lastViewedId = Number(localStorage.getItem('last_viewed_announcement_id') || 0)

      // O(1) 复杂度的红点算法：只要线上最新ID大于本地缓存ID，就亮红点
      if (latestId > lastViewedId) {
        hasNew.value = true
      }
    }
  } finally {
    loading.value = false
  }
}

// 弹窗打开后才算已读。
const markAsRead = () => {
  if (hasNew.value && list.value.length > 0) {
    const latestId = list.value[0].id
    localStorage.setItem('last_viewed_announcement_id', latestId) // 覆盖本地记录
    hasNew.value = false // 熄灭红点
  }
}

onMounted(() => {
  fetchAnnouncements()
})
</script>

<style scoped>
.announcement-widget {
  display: inline-flex;
  align-items: center;
  margin-right: 20px; /* 与后面的按钮保持间距 */
}
.bell-badge {
  display: flex;
}
.nav-btn {
  font-size: 15px;
  color: #606266;
}
.nav-btn:hover {
  color: #409EFF;
}
</style>
