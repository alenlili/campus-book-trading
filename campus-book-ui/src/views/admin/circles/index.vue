<template>
  <el-card shadow="never">
    <el-tabs v-model="tab">
      <el-tab-pane name="content" label="社区内容管理">
        <ModerationPanel platform />
      </el-tab-pane>
      <el-tab-pane name="moderators" label="校区版主">
        <el-form inline @submit.prevent="assign">
          <el-form-item label="用户 ID">
            <el-input v-model.trim="target" placeholder="请输入已认证用户 ID" maxlength="18" />
          </el-form-item>
          <el-form-item><el-button type="primary" native-type="submit">任命版主</el-button></el-form-item>
        </el-form>
        <el-table :data="moderators">
          <el-table-column prop="userId" label="用户 ID" />
          <el-table-column prop="nickname" label="昵称" />
          <el-table-column prop="school" label="学校" />
          <el-table-column prop="campus" label="校区" />
          <el-table-column label="操作">
            <template #default="{ row }"><el-button type="danger" link @click="update(row.userId, false)">撤销版主</el-button></template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessageBox, ElMessage } from 'element-plus'
import request from '@/utils/request'
import ModerationPanel from '@/views/circles/ModerationPanel.vue'

const tab = ref('content')
const target = ref('')
const moderators = ref([])
const url = '/system/admin/circles/moderators'

async function load() {
  moderators.value = (await request.get(url)).data
}
watch(tab, value => { if (value === 'moderators') load() })

function assign() {
  if (!/^[1-9]\d*$/.test(target.value)) return ElMessage.warning('请输入有效的用户 ID')
  update(target.value, true)
}
async function update(id, grant) {
  const message = grant ? '确定将用户 ' + id + ' 任命为其认证校区的版主？' : '确定撤销用户 ' + id + ' 的版主权限？'
  if (!await ElMessageBox.confirm(message, '版主权限').catch(() => false)) return
  await request.post(url + '/' + id, null, { params: { grant } })
  target.value = ''
  ElMessage.success('版主权限已更新')
  await load()
}
</script>

<style scoped>
p { color: var(--el-text-color-secondary); font-size: 14px; }
</style>
