<template>
  <el-dialog v-model="visible" title="留言上下文审查" width="550px" destroy-on-close>
    <div v-loading="loading" style="max-height: 60vh; overflow-y: auto; padding: 10px 15px;">
      <el-empty v-if="!threadData.length" description="数据走失了" />

      <el-timeline v-else>
        <el-timeline-item
            v-for="(node, index) in threadData"
            :key="node.id"
            :type="node.isTarget ? 'danger' : 'info'"
            :hollow="!node.isTarget"
            :timestamp="node.createTime"
            placement="top"
        >
          <el-card shadow="hover" :style="{ border: node.isTarget ? '2px solid #f56c6c' : '1px solid #ebeef5', background: node.isTarget ? '#fef0f0' : '#fff' }">

            <div style="display: flex; align-items: center; gap: 8px; margin-bottom: 8px;">
              <el-avatar :size="28" :src="node.avatar ? (node.avatar) : '/avatar.svg'" />
              <span style="font-weight: bold; font-size: 14px; color: #303133;">{{ node.nickname }}</span>

              <el-tag v-if="node.isRoot" size="small" type="primary" effect="plain">楼主</el-tag>
              <el-tag v-if="node.isTarget" size="small" type="danger" effect="dark"> 当前审查目标</el-tag>
              <el-tag v-if="node.status === 1" size="small" type="info" effect="dark" style="margin-left: auto;">已被封禁</el-tag>
            </div>

            <div v-if="node.replyToNickname" style="font-size: 12px; color: #409EFF; margin-bottom: 4px; display: flex; align-items: center; gap: 4px;">
              <el-icon><CaretRight /></el-icon> 回复 @{{ node.replyToNickname }}：
            </div>

            <div style="color: #606266; font-size: 14px; line-height: 1.6;">
              {{ node.content }}
            </div>
          </el-card>
        </el-timeline-item>
      </el-timeline>
    </div>
    <template #footer>
<!--      <span style="font-size: 12px; color: #909399; float: left; margin-top: 8px;">-->
<!--      </span>-->
<!--      <el-button @click="visible = false">关闭审查窗口</el-button>-->
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import request from '@/utils/request'
import { CaretRight } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

// 支持从外部传入接口前缀，方便 Admin 和 Seller 复用
const props = defineProps({
  apiPrefix: {
    type: String,
    default: '/system/admin/interact/comment/thread/'
  }
})

const visible = ref(false)
const loading = ref(false)
const threadData = ref([])

const open = async (commentId) => {
  visible.value = true
  loading.value = true
  threadData.value = []

  try {
    // 拼接外部传进来的接口路径
    const res = await request.get(`${props.apiPrefix}${commentId}`)
    if (res.code === 200) {
      threadData.value = res.data
    }
  } catch (error) {
    ElMessage.error('上下文加载失败')
  } finally {
    loading.value = false
  }
}

defineExpose({ open })
</script>
