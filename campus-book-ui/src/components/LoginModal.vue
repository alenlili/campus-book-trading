<template>
  <el-dialog v-model="visible" title="登录" width="400px" center destroy-on-close>
    <div class="login-modal-content">
      <el-tabs v-model="loginModalMode" stretch style="margin-bottom: 15px;">
        <el-tab-pane label="📱 手机号" name="phone"></el-tab-pane>
        <el-tab-pane label="🎓 学校学号" name="school"></el-tab-pane>
      </el-tabs>

      <el-form :validate-on-rule-change="false" :model="loginForm" :rules="modalRules" ref="loginFormRef" label-position="top">
        <template v-if="loginModalMode === 'phone'">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="loginForm.phone" placeholder="请输入绑定的手机号" clearable />
          </el-form-item>
        </template>
        <template v-if="loginModalMode === 'school'">
          <el-form-item label="学校" prop="school">
            <el-select-v2
                v-model="loginForm.school"
                :options="schoolOptions" :allow-create="!sites.length" default-first-option
                placeholder="请选择或搜索学校"
                filterable
                style="width: 100%;"
            />
          </el-form-item>
          <el-form-item label="学号" prop="studentId">
            <el-input v-model.trim="loginForm.studentId" placeholder="请输入学号" clearable />
          </el-form-item>
        </template>

        <el-form-item label="密码" prop="password">
          <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" @keyup.enter="submitLogin" />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <div style="display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 8px; width: 100%;">
        <el-link type="primary" :underline="false" @click="goToRegister">
          没有账号？去注册
        </el-link>
        <div>
          <el-button @click="visible = false">暂不登录</el-button>
          <el-button type="primary" @click="submitLogin" :loading="loginLoading" style="width: 100px;">
            登录
          </el-button>
        </div>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, computed, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login } from '@/api/user'
import { saveAuthSession } from '@/utils/auth'
import { useSites } from '@/composables/useSites'
const { schoolOptions, sites } = useSites()

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:modelValue', 'success'])
const router = useRouter()

// 双向绑定 Dialog 的显示状态
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const loginLoading = ref(false)
const loginModalMode = ref('phone')
const loginFormRef = ref(null)

const loginForm = reactive({
  phone: '',
  school: '',
  studentId: '',
  password: ''
})

const modalRules = computed(() => {
  return {
    phone: [{ required: loginModalMode.value === 'phone', message: '请输入手机号', trigger: 'blur' }],
    school: [{ required: loginModalMode.value === 'school', message: '请选择学校', trigger: 'change' }],
    studentId: [{ required: loginModalMode.value === 'school', message: '请输入学号', trigger: 'blur' }],
    password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
  }
})

// 新标签页打开注册/登录大页
const goToRegister = () => {
  const routeUrl = router.resolve('/login')
  window.open(routeUrl.href, '_blank')
}

const submitLogin = () => {
  if (!loginFormRef.value) return

  loginFormRef.value.validate(async (valid) => {
    if (valid) {
      loginLoading.value = true
      try {
        let payload = { password: loginForm.password }
        if (loginModalMode.value === 'phone') {
          payload.username = loginForm.phone
        } else {
          payload.username = `${loginForm.school}_${loginForm.studentId}`
        }

        const res = await login(payload)
        saveAuthSession(res.data)

        ElMessage.success('登录成功！')
        visible.value = false // 关闭弹窗

        // 登录完成后继续打开此前点击的页面。
        emit('success')

      } catch (error) {
        // 登录失败的提示由请求拦截器统一显示。
      } finally {
        loginLoading.value = false
      }
    }
  })
}

watch(visible, open => {
  if (!open) loginForm.password = ''
})
</script>
