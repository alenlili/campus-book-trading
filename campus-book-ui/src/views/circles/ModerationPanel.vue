<template>
  <div>
    <div class="filters">
      <el-radio-group v-model="filter" @change="load(1)">
        <el-radio-button value="reported">待处理举报</el-radio-button>
        <el-radio-button value="active">展示中</el-radio-button>
        <el-radio-button value="hidden">已隐藏</el-radio-button>
      </el-radio-group>
      <el-input v-model="keyword" clearable maxlength="80" placeholder="搜索学校、标题或正文" @keyup.enter="load(1)" @clear="load(1)">
        <template #append><el-button @click="load(1)">查询</el-button></template>
      </el-input>
    </div>
    <el-table :data="rows" v-loading="busy" empty-text="该分组暂无内容">
      <el-table-column label="来源" min-width="150">
        <template #default="{ row }">
          {{ row.school || '公共社区' }} {{ row.campus }}
          <div>{{ row.nickname || '书友' }} · ID {{ row.userId }}</div>
          <small>{{ row.createTime }}</small>
        </template>
      </el-table-column>
      <el-table-column label="讨论内容" min-width="240">
        <template #default="{ row }">
          <strong>{{ row.parentId ? '回复主题 #' + row.parentId : '#' + row.id + ' ' + row.title }}</strong>
          <p>{{ row.content }}</p>
          <p v-if="row.reasons" class="report">举报理由 · {{ row.reasons }}</p>
        </template>
      </el-table-column>
      <el-table-column label="处理" width="184">
        <template #default="{ row }">
          <el-button v-if="!row.hidden && !row.parentId" link type="primary" @click="act(row, row.pinned ? 'unpin' : 'pin')">
            {{ row.pinned ? '取消置顶' : '置顶' }}
          </el-button>
          <el-button v-if="row.hidden" link type="success" @click="act(row, 'restore')">恢复展示</el-button>
          <el-button v-if="!row.hidden || (platform && row.hidden === 1)" link type="danger" @click="act(row, 'hide')">
            {{ row.hidden ? '转为平台隐藏' : '隐藏' }}
          </el-button>
          <el-button v-if="row.reasons" link @click="act(row, 'dismiss')">驳回举报</el-button>
        </template>
      </el-table-column>
    </el-table>
    <el-pagination :current-page="page" :total="total" :page-size="12" layout="total, prev, pager, next" @current-change="load" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const props = defineProps({ platform: Boolean })
const url = props.platform ? '/system/admin/circles' : '/system/circles'
const emit = defineEmits(['changed'])
const rows = ref([])
const page = ref(1)
const total = ref(0)
const keyword = ref('')
const filter = ref('reported')
const busy = ref(false)
let serial = 0

async function load(current) {
  const ticket = ++serial
  busy.value = true
  rows.value = []
  try {
    const { data } = await request.get(url + '/queue', {
      params: { page: current, filter: filter.value, keyword: keyword.value }
    })
    if (ticket !== serial) return
    if (current > 1 && !data.records.length) return load(current - 1)
    rows.value = data.records
    total.value = data.total
    page.value = current
  } finally {
    if (ticket === serial) busy.value = false
  }
}

async function act(row, action) {
  const labels = { pin: '置顶', unpin: '取消置顶', hide: '隐藏', restore: '恢复展示', dismiss: '驳回全部待处理举报' }
  const warning = action === 'hide' && !row.parentId ? '该主题下的回复将同时不可见。' : ''
  const ok = await ElMessageBox.confirm('确定' + labels[action] + '吗？' + warning, '内容管理').catch(() => false)
  if (!ok) return
  await request.post(url + '/' + row.id + '/moderate', null, { params: { action } })
  ElMessage.success('处理成功')
  emit('changed')
  await load(page.value)
}
onMounted(() => load(1))
</script>

<style scoped>
.filters { display: flex; flex-wrap: wrap; gap: 12px; justify-content: space-between; margin-bottom: 16px; }
.filters .el-input { width: 265px; }
p { margin: 4px 0; white-space: pre-wrap; overflow-wrap: anywhere; max-height: 160px; overflow: auto; }
.report { color: var(--el-color-danger); }
.el-pagination { margin-top: 16px; }
</style>
