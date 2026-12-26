<template>
  <el-dialog v-model="visible" title="🕵️ 恶意评价快照取证" width="450px" destroy-on-close>
    <div v-if="review" class="light-review-container">

      <!-- 主评价区域 -->
      <div class="main-review">
        <div class="content-text">{{ review.content || '该用户仅打分，未留下文字。' }}</div>
        <div class="time-text">
          <el-icon><Clock /></el-icon> 评价时间：{{ review.createTime }}
        </div>
      </div>

      <el-divider border-style="dashed" style="margin: 15px 0;" />

      <!-- 追评区域 -->
      <div v-if="review.appendContent" class="append-review">
        <div class="append-tag">追加评价</div>
        <div class="content-text" style="color: #606266;">{{ review.appendContent }}</div>
        <div class="time-text">
          <el-icon><Clock /></el-icon> 追加时间：{{ review.appendTime }}
        </div>
      </div>

      <!-- 违规附图 -->
      <div v-if="review.images" class="image-evidence" style="margin-top: 15px;">
        <div style="font-size: 13px; color: #909399; margin-bottom: 8px;">附带图片：</div>
        <div style="display: flex; gap: 8px; flex-wrap: wrap;">
          <el-image
              v-for="(img, idx) in review.images.split(',')"
              :key="idx"
              style="width: 80px; height: 80px; border-radius: 4px; border: 1px solid #ebeef5;"
              :src="img"
              :preview-src-list="review.images.split(',').map(i => i)"
              fit="cover"
              preview-teleported
          />
        </div>
        <div v-if="review.imagesUpdateTime" class="time-text" style="margin-top: 8px;">
          <el-icon><Clock /></el-icon> 图片更新于：{{ review.imagesUpdateTime }}
        </div>
      </div>

    </div>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { Clock } from '@element-plus/icons-vue'

const visible = ref(false)
const review = ref(null)

const open = (reviewData) => {
  review.value = reviewData
  visible.value = true
}

defineExpose({ open })
</script>

<style scoped>
.light-review-container {
  padding: 0 10px;
}
.content-text {
  font-size: 14px;
  color: #303133;
  line-height: 1.6;
  word-break: break-all;
}
.time-text {
  font-size: 12px;
  color: #a8abb2;
  margin-top: 6px;
  display: flex;
  align-items: center;
  gap: 4px;
}
.append-review {
  padding: 10px 12px;
  background-color: #fafafa;
  border-left: 3px solid #e6a23c;
  border-radius: 4px;
}
.append-tag {
  font-size: 12px;
  color: #e6a23c;
  font-weight: bold;
  margin-bottom: 6px;
}
</style>
