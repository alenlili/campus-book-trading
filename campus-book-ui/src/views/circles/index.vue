<template>
  <div class="circles" v-if="profile">
    <main>
      <el-card shadow="never">
        <div class="heading">
          <el-tabs v-model="scope" @tab-change="switchBoard">
            <el-tab-pane label="公共社区" name="public" />
            <el-tab-pane label="我的校区" name="local" :disabled="!profile.board" />
          </el-tabs>
          <el-button type="primary" round @click="compose">发起讨论</el-button>
        </div>
        <div class="search">
          <el-input v-model="keyword" clearable placeholder="搜索讨论标题或正文" maxlength="80" @keyup.enter="load(1)" @clear="load(1)">
            <template #append><el-button @click="load(1)">搜索</el-button></template>
          </el-input>
          <el-checkbox v-model="mine" @change="load(1)">我发布的</el-checkbox>
        </div>
        <div class="tags">
          <el-check-tag v-for="name in ['', ...profile.categories]" :key="name" :checked="category === name"
                        @change="category = name; load(1)">{{ name || '全部' }}</el-check-tag>
        </div>
        <section v-loading="loading">
          <el-empty v-if="!loading && !rows.length" description="暂无相关讨论" />
          <button v-for="row in rows" :key="row.id" class="topic" @click="open(row.id)">
            <span>
              <strong><el-tag v-if="row.pinned" size="small" type="warning">置顶</el-tag> {{ row.title }}</strong>
              <small>{{ row.category }} · {{ row.nickname || '书友' }} · {{ row.createTime }}</small>
            </span>
            <span class="count">{{ row.replyCount }} 回复</span>
          </button>
        </section>
        <el-pagination v-if="total > 12" :page-size="12" :current-page="page" :total="total"
                       layout="prev, pager, next" @current-change="load" />
      </el-card>
    </main>
    <aside>
      <el-card shadow="never">
        <div class="book"><el-icon :size="30"><Reading /></el-icon></div>
        <h3>{{ boardName }}</h3>
        <p v-if="!profile.board">学校认证后可加入校区圈</p>
        <p v-else>{{ total }} 条讨论</p>
        <el-button v-if="profile.moderator" plain type="primary" @click="manage = true">版主管理</el-button>
      </el-card>
    </aside>

    <el-dialog v-model="writing" :title="'发起讨论 · ' + boardName" width="min(92vw, 600px)">
      <el-form label-position="top" @submit.prevent>
        <el-form-item label="分类">
          <el-select v-model="draft.category">
            <el-option v-for="name in profile.categories" :key="name" :label="name" :value="name" />
          </el-select>
        </el-form-item>
        <el-form-item label="标题"><el-input v-model="draft.title" maxlength="80" show-word-limit /></el-form-item>
        <el-form-item label="正文">
          <el-input type="textarea" v-model="draft.content" :rows="8" maxlength="4000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="writing = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="publish" :disabled="!draft.title.trim() || !draft.content.trim()">发布讨论</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="reading" size="min(96vw, 630px)" title="讨论详情" @closed="thread = null">
      <div v-if="thread">
        <h2>{{ thread.topic.title }}</h2>
        <article v-for="row in [thread.topic, ...thread.replies.records]" :key="row.id">
          <div class="heading">
            <small>{{ row.nickname || '书友' }} · {{ row.createTime }}</small>
            <el-button v-if="row.userId === profile.userId" type="danger" link @click="withdraw(row)">撤回</el-button>
            <el-button v-else link @click="report(row)">举报</el-button>
          </div>
          <p>{{ row.content }}</p>
          <strong v-if="!row.parentId">{{ thread.replies.total }} 条回复</strong>
        </article>
        <el-pagination v-if="thread.replies.total > 12" :page-size="12" :current-page="thread.replies.current"
                       :total="thread.replies.total" layout="prev, pager, next" @current-change="open(thread.topic.id, $event)" />
      </div>
      <template #footer>
        <el-input v-model="reply" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="写下你的回复" />
        <el-button type="primary" :disabled="!thread || !reply.trim()" :loading="saving" @click="respond">发表回复</el-button>
      </template>
    </el-drawer>
    <el-dialog v-model="manage" title="校区版主管理" width="min(96vw, 980px)" destroy-on-close>
      <ModerationPanel @changed="load(1)" />
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Reading } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import ModerationPanel from './ModerationPanel.vue'

const url = '/system/circles'
const profile = ref(null)
const scope = ref('public')
const local = computed(() => scope.value === 'local')
const boardName = computed(() => local.value ? [profile.value.board.school, profile.value.board.campus].join(' ').trim() : '公共社区')
const category = ref('')
const keyword = ref('')
const mine = ref(false)
const page = ref(1)
const total = ref(0)
const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const writing = ref(false)
const reading = ref(false)
const manage = ref(false)
const draft = ref({})
const thread = ref(null)
const reply = ref('')
let serial = 0

onMounted(async () => {
  profile.value = (await request.get(url + '/profile')).data
  await load(1)
})

function switchBoard() {
  keyword.value = ''
  category.value = ''
  mine.value = false
  load(1)
}

async function load(current) {
  const ticket = ++serial
  loading.value = true
  rows.value = []
  try {
    const params = { local: local.value, category: category.value, keyword: keyword.value, mine: mine.value, page: current }
    const { data } = await request.get(url + '/topics', { params })
    if (ticket !== serial) return
    if (!data.records.length && current > 1) return load(current - 1)
    rows.value = data.records
    total.value = data.total
    page.value = current
  } finally {
    if (ticket === serial) loading.value = false
  }
}

function compose() {
  draft.value = { category: category.value || profile.value.categories[0], title: '', content: '', local: local.value }
  writing.value = true
}

async function publish() {
  saving.value = true
  try {
    await request.post(url + '/topics', draft.value)
    writing.value = false
    ElMessage.success('讨论已发布')
    switchBoard()
  } finally {
    saving.value = false
  }
}

async function open(id, current = 1) {
  if (thread.value?.topic.id !== id) reply.value = ''
  const { data } = await request.get(url + '/topics/' + id, { params: { page: current } })
  if (current > 1 && !data.replies.records.length) return open(id, Math.max(1, data.replies.pages))
  thread.value = data
  reading.value = true
}

async function respond() {
  saving.value = true
  const { topic, replies } = thread.value
  try {
    await request.post(url + '/topics/' + topic.id + '/replies', { content: reply.value })
    reply.value = ''
    await open(topic.id, Math.floor(replies.total / 12) + 1)
    await load(page.value)
  } finally {
    saving.value = false
  }
}

async function report(row) {
  const input = await ElMessageBox.prompt('请填写举报原因', '举报内容', {
    inputType: 'textarea', inputValidator: value => (value?.trim() && value.length <= 200) || '请填写 1 至 200 字'
  }).catch(() => null)
  if (!input) return
  await request.post(url + '/' + row.id + '/report', { reason: input.value })
  ElMessage.success('举报已提交')
}

async function withdraw(row) {
  if (!await ElMessageBox.confirm('撤回后其他人将无法再查看这条内容。确定撤回？', '撤回内容').catch(() => false)) return
  await request.delete(url + '/' + row.id)
  if (row.parentId) await open(row.parentId, thread.value.replies.current)
  else reading.value = false
  await load(page.value)
}
</script>

<style scoped>
.circles { max-width: 1160px; margin: 24px auto; padding: 0 16px; display: grid; grid-template-columns: minmax(0, 1fr) 285px; gap: 24px; color: #303133; }
.el-card { border-radius: 12px; }
.heading, .search, .tags, .topic { display: flex; align-items: center; gap: 12px; justify-content: space-between; }
.tags { justify-content: flex-start; flex-wrap: wrap; margin: 18px 0 8px; gap: 8px; }
.search .el-input { max-width: 430px; }
section { min-height: 160px; }
.topic { color: inherit; background: transparent; border: 0; width: 100%; text-align: left; cursor: pointer; font-size: 16px; padding: 18px 0; border-bottom: 1px solid #ebeef5; }
.topic:hover strong { color: var(--el-color-primary); }
.topic strong, article p, h2, h3 { overflow-wrap: anywhere; }
small { display: block; color: #848b95; font-size: 13px; margin-top: 6px; }
.count { flex: none; font-size: 13px; color: #606266; }
.book { display: inline-flex; padding: 10px; background: var(--el-color-primary-light-9); color: var(--el-color-primary); border-radius: 14px; }
p { font-size: 14px; line-height: 1.8; color: #606266; }
article { padding: 12px 0; border-bottom: 1px solid #ebeef5; }
article p { white-space: pre-wrap; font-size: 15px; }
.el-pagination, .el-textarea + .el-button { margin-top: 15px; }
@media (max-width: 800px) {
  .circles { grid-template-columns: minmax(0, 1fr); padding: 0 6px; }
  .heading { flex-wrap: wrap; }
}
</style>
