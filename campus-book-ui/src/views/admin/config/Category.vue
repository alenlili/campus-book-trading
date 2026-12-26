<template>
  <div class="admin-category">
    <el-card shadow="never">
      <template #header>
        <el-button type="primary" @click="openDialog(null)">
          <el-icon style="margin-right: 5px;"><Plus /></el-icon> 新增顶级分类
        </el-button>
      </template>

      <el-table
          :data="categoryList"
          row-key="id"
          :tree-props="{ children: 'children', hasChildren: 'hasChildren' }"
          v-loading="loading"
          border
          stripe
          max-height="620"
      >
        <el-table-column prop="name" label="分类名称" min-width="180" />
        <el-table-column prop="id" label="分类ID" width="100" align="center" />
        <el-table-column prop="sortOrder" label="排序权重" width="100" align="center" />

        <el-table-column label="操作" width="250" fixed="right" align="center">
          <template #default="{ row }">
            <el-button type="success" link @click="openDialog(row.id)">新增子类</el-button>
            <el-button type="primary" link @click="editCategory(row)">修改</el-button>
            <el-button type="danger" link @click="deleteCategory(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑分类' : '新增分类'" width="400px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="父级ID" prop="parentId">
          <el-input-number v-model="form.parentId" :min="0" disabled style="width: 100%;" />
          <div style="font-size: 12px; color: #909399;">(0 代表顶级分类)</div>
        </el-form-item>
        <el-form-item label="分类名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入分类名称" />
        </el-form-item>
        <el-form-item label="排序权重" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitForm" :loading="submitLoading">保存配置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import request from '@/utils/request'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

const loading = ref(false)
const submitLoading = ref(false)
const dialogVisible = ref(false)
const categoryList = ref([])
const formRef = ref(null)

const form = ref({
  id: null,
  parentId: 0,
  name: '',
  sortOrder: 0
})

const rules = {
  name: [{ required: true, message: '分类名称不可为空', trigger: 'blur' }]
}

/* 顶级分类的 parentId 为 0，叶子节点省略 children。 */
const buildTree = (data, parentId = 0) => {
  const tree = []
  for (const item of data) {
    if (item.parentId === parentId) {
      const children = buildTree(data, item.id)
      if (children.length > 0) {
        item.children = children
      }
      tree.push(item)
    }
  }
  return tree
}

const fetchCategories = async () => {
  loading.value = true
  try {
    const res = await request.get('/system/admin/config/category/tree')
    categoryList.value = buildTree(res.data)
  } finally {
    loading.value = false
  }
}

const openDialog = (parentId) => {
  form.value.parentId = parentId || 0
  dialogVisible.value = true
}

const editCategory = (row) => {
  form.value.id = row.id
  form.value.parentId = row.parentId
  form.value.name = row.name
  form.value.sortOrder = row.sortOrder
  dialogVisible.value = true
}

const submitForm = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await request.post('/system/admin/config/category', form.value)
      ElMessage.success('保存成功')
      dialogVisible.value = false
      fetchCategories()
    } catch (e) {
      ElMessage.error('保存失败')
    } finally {
      submitLoading.value = false
    }
  })
}

const deleteCategory = async (id) => {
  await ElMessageBox.confirm('确定删除此分类吗？', '危险操作', { type: 'error' })
  try {
    await request.delete(`/system/admin/config/category/${id}`)
    ElMessage.success('删除成功')
    fetchCategories()
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '删除失败')
  }
}

const resetForm = () => {
  if (formRef.value) formRef.value.resetFields()
  form.value.id = null
  form.value.parentId = 0
}

onMounted(() => {
  fetchCategories()
})
</script>
