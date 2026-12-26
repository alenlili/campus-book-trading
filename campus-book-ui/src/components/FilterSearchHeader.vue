<template>
  <div class="tab-header-bar">
    <div class="left-action">
      <div class="filter-tabs" v-if="tabs && tabs.length > 0">
        <div
            v-for="tab in tabs"
            :key="tab.value"
            class="tab-item"
            :class="{ active: activeTab === tab.value }"
            @click="$emit('update:activeTab', tab.value)"
        >
          {{ tab.label }}
        </div>
      </div>
      <slot name="left"></slot>
    </div>

    <el-input
        v-model="innerKeyword"
        :placeholder="searchPlaceholder"
        clearable
        :prefix-icon="Search"
        class="search-input"
    />
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { Search } from '@element-plus/icons-vue'

const props = defineProps({
  // Tab 数据源，格式: [{ label: '全部', value: 'all' }, ...]
  tabs: {
    type: Array,
    default: () => []
  },
  // 当前选中的 Tab 值
  activeTab: {
    type: [String, Number],
    default: ''
  },
  // 当前搜索关键词
  searchKeyword: {
    type: String,
    default: ''
  },
  // 搜索框占位符
  searchPlaceholder: {
    type: String,
    default: '搜索...'
  }
})

const emit = defineEmits(['update:activeTab', 'update:searchKeyword'])

const innerKeyword = computed({
  get: () => props.searchKeyword,
  set: (val) => emit('update:searchKeyword', val)
})
</script>

<style scoped>
.tab-header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
  flex-wrap: wrap;
  gap: 10px;
}
.left-action {
  display: flex;
  align-items: center;
}
.filter-tabs {
  display: flex;
  gap: 8px;
  overflow-x: auto;
  padding: 2px;
}
.tab-item {
  padding: 4px 12px;
  border-radius: 14px;
  background: #f4f4f5;
  color: #909399;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.3s;
  white-space: nowrap;
  border: 1px solid transparent;
}
.tab-item:hover { background: #e9e9eb; }
.tab-item.active {
  background: #ecf5ff;
  color: #409EFF;
  font-weight: bold;
  border-color: #a0cfff;
}
.search-input {
  width: 220px;
}
</style>
