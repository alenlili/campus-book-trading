<template>
  <section class="team" v-loading="loading">
    <el-card shadow="never">
      <template #header>
        <div class="bar">
          <h3>团队角色</h3>
          <el-button type="primary" @click="editRole()">新建角色</el-button>
        </div>
      </template>
      <el-table :data="team.roles" empty-text="先创建角色，再给成员分配权限">
        <el-table-column prop="name" label="角色名称" min-width="120" />
        <el-table-column label="可用模块" min-width="300">
          <template #default="{ row }">
            <el-tag v-for="p in row.permissions" :key="p" class="permission">{{ labels[p] }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="editRole(row)">编辑</el-button>
            <el-popconfirm title="确定删除此角色？" @confirm="removeRole(row)">
              <template #reference><el-button link type="danger" :disabled="team.members.some(m => m.roleId === row.id)">删除</el-button></template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
    <el-card shadow="never">
      <template #header>
        <div class="bar">
          <h3>子账号</h3>
          <el-button type="primary" :disabled="!team.roles.length" @click="editMember()">添加成员</el-button>
        </div>
      </template>
      <el-table :data="team.members" empty-text="暂无团队成员">
        <el-table-column prop="username" label="登录账号" />
        <el-table-column prop="roleName" label="角色" />
        <el-table-column label="状态">
          <template #default="{ row }"><el-tag :type="row.enabled ? 'success' : 'info'">{{ row.enabled ? '已启用' : '已停用' }}</el-tag></template>
        </el-table-column>
        <el-table-column label="操作" width="140">
          <template #default="{ row }"><el-button link type="primary" @click="editMember(row)">管理</el-button></template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="visible" :title="kind === 'role' ? '角色权限' : '子账号设置'" width="min(460px, 94vw)" destroy-on-close @closed="form = {}">
      <el-form label-position="top" @submit.prevent="save">
        <template v-if="kind === 'role'">
          <el-form-item label="角色名称"><el-input v-model.trim="form.name" maxlength="32" placeholder="例如 图书编辑" /></el-form-item>
          <el-form-item label="允许访问">
            <el-checkbox-group v-model="form.permissions" class="grid">
              <el-checkbox v-for="p in team.available" :key="p" :value="p">{{ labels[p] }}</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="登录账号"><el-input v-model.trim="form.username" :disabled="!!form.id" maxlength="32" placeholder="以字母开头，4 至 32 位" /></el-form-item>
          <el-form-item label="分配角色"><el-select v-model="form.roleId">
            <el-option v-for="role in team.roles" :key="role.id" :label="role.name" :value="role.id" />
          </el-select></el-form-item>
          <el-form-item :label="form.id ? '重置密码' : '初始密码'">
            <el-input v-model="form.password" type="password" autocomplete="new-password" show-password
                     :placeholder="form.id ? '留空则保留原密码' : '至少 6 位'" />
          </el-form-item>
          <el-switch v-model="form.enabled" active-text="启用账号" />
        </template>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const labels = { dashboard: '数据看板', book: '书籍管理', order: '订单处理', interact: '内容管理',
  chat: '客户服务', feedback: '工单审批', config: '系统配置', circles: '圈子治理' }
const team = ref({ roles: [], members: [], available: [] })
const form = ref({})
const kind = ref('role')
const visible = ref(false)
const loading = ref(false)
const saving = ref(false)

async function refresh() {
  loading.value = true
  try { team.value = (await request.get('/system/team')).data }
  finally { loading.value = false }
}
function editRole(row) {
  kind.value = 'role'
  form.value = { id: row?.id, name: row?.name || '', permissions: [...(row?.permissions || [])] }
  visible.value = true
}
function editMember(row) {
  kind.value = 'member'
  form.value = { id: row?.id, username: row?.username || '', roleId: row?.roleId, password: '', enabled: row ? !!row.enabled : true }
  visible.value = true
}
async function save() {
  if (saving.value) return
  saving.value = true
  try {
    await request.post(`/system/team/${kind.value}`, form.value)
    visible.value = false
    ElMessage.success('已保存')
    await refresh()
  } finally { saving.value = false }
}
async function removeRole(row) {
  await request.delete(`/system/team/role/${row.id}`)
  await refresh()
}
onMounted(refresh)
</script>

<style scoped>
.team { display: grid; gap: 20px; grid-template-columns: minmax(0, 1fr); }
.bar { display: flex; align-items: center; justify-content: space-between; gap: 16px; }
.bar h3 { margin: 0 0 6px; font-size: 16px; }
.grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 4px 24px; }
.permission { margin: 2px 6px 2px 0; }
</style>
