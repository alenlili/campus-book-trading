<template>
  <div class="admin-user-container">
    <!-- 顶部工具栏 (筛选查表) -->
    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="queryParams">
        <el-form-item label="用户昵称">
          <el-input v-model="queryParams.nickname" placeholder="模糊搜索" clearable />
        </el-form-item>
        <el-form-item label="用户类型">
          <el-select v-model="queryParams.userType" placeholder="全部" clearable style="width: 150px;">
            <el-option label="普通用户" :value="0" />
            <el-option label="一手商家" :value="1" />
            <el-option label="管理员" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 数据库可视化表格 -->
    <el-card shadow="never" class="table-card" style="margin-top: 15px;">
      <el-table :data="userList" v-loading="loading" border stripe>
        <el-table-column prop="id" label="UID" width="80" align="center" />
        <el-table-column label="头像" width="70" align="center">
          <template #default="{ row }">
            <el-avatar :size="32" :src="row.avatar ? row.avatar : ''" />
          </template>
        </el-table-column>
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="phone" label="手机号" width="120" />

        <el-table-column label="学校认证" min-width="210">
          <template #default="{ row }">
            <template v-if="row.school">
              <div>{{ row.school }} {{ row.campus }}</div>
              <span v-if="row.studentAuthStatus === 1">
                {{ row.studentId }}
                <el-button type="success" link @click="reviewStudent(row, 'approve')">通过</el-button>
                <el-button type="danger" link @click="reviewStudent(row, 'reject')">驳回</el-button>
              </span>
              <el-tag v-else :type="row.studentAuthStatus === 2 ? 'success' : 'info'">{{ row.studentAuthStatus === 2 ? '已认证' : '未通过' }}</el-tag>
            </template>
            <span v-else>未申请</span>
          </template>
        </el-table-column>
        <el-table-column label="身份类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.userType === 0" type="info">普通用户</el-tag>
            <el-tag v-else-if="row.userType === 1" type="warning" effect="dark">一手商家</el-tag>
            <el-tag v-else-if="row.userType === 2" type="danger" effect="dark">管理员</el-tag>
          </template>
        </el-table-column>

        <!-- 封禁状态机 -->
        <el-table-column label="账号状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'">
              {{ row.status === 0 ? '正常' : '已封禁' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="createTime" label="注册时间" width="160" />

        <!-- 操作区 -->
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <!-- 提权/降级 -->
            <el-button
                v-if="row.userType === 0"
                size="small" type="primary" plain
                @click="handleTypeChange(row, 1)"
            >认证为商家</el-button>
            <el-button
                v-else-if="row.userType === 1"
                size="small" type="warning" plain
                @click="handleTypeChange(row, 0)"
            >取消认证</el-button>

            <!-- 封号/解封 -->
            <el-button
                v-if="row.status === 0"
                size="small" type="danger"
                @click="handleStatusChange(row, 1)"
            >封禁</el-button>
            <el-button
                v-else
                size="small" type="success"
                @click="handleStatusChange(row, 0)"
            >解封</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top: 20px; display: flex; justify-content: flex-end;">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="queryParams.pageSize"
            v-model:current-page="queryParams.pageNum"
            @current-change="fetchUserList"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

const queryParams = ref({ nickname: '', userType: null, pageNum: 1, pageSize: 10 })
const userList = ref([])
const loading = ref(false)
const total = ref(0)

const fetchUserList = async () => {
  loading.value = true
  try {
    // 假设后端写了一个对应的 GET /system/admin/user/list 接口
    const res = await request.get('/system/admin/user/list', { params: queryParams.value })
    userList.value = res.data.records || res.data
    total.value = res.data.total || 0
  } catch (e) {
    ElMessage.error('获取列表失败')
  } finally {
    loading.value = false
  }
}

async function reviewStudent(row, decision) {
  const action = decision === 'approve' ? '通过' : '驳回'
  await ElMessageBox.confirm(`确认${action} ${row.nickname} 的学校认证申请？`, '审核学校身份')
  const { school, campus, studentId } = row
  await request.put(`/system/admin/user/student/${row.id}`, { school, campus, studentId, decision })
  ElMessage.success('已审核')
  await fetchUserList()
}

const handleSearch = () => {
  queryParams.value.pageNum = 1
  fetchUserList()
}

const handleTypeChange = async (row, targetType) => {
  const actionText = targetType === 1 ? '认证其为一手商家' : '撤销其商家身份'
  await ElMessageBox.confirm(`确定要 ${actionText} 吗？`, '身份变更', { type: 'warning' })
  try {
    await request.put(`/system/admin/user/type/${row.id}`, { userType: targetType })
    ElMessage.success('身份更新成功')
    fetchUserList()
  } catch (e) { ElMessage.error('操作失败') }
}

const handleStatusChange = async (row, targetStatus) => {
  const actionText = targetStatus === 1 ? '封禁' : '解封'
  await ElMessageBox.confirm(`确定要 ${actionText} 该账号吗？`, '高危操作', { type: 'error' })
  try {
    await request.put(`/system/admin/user/status/${row.id}`, { status: targetStatus })
    ElMessage.success('账号状态已更新')
    fetchUserList()
  } catch (e) { ElMessage.error('操作失败') }
}

onMounted(() => {
  fetchUserList()
})
</script>
