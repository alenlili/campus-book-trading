<template>
  <div class="backend-login-page">
    <section class="login-shell">
      <aside class="brand-panel">
        <el-button link class="back-link" @click="router.push('/mall')">
          <el-icon><Back /></el-icon>
          <span>返回商城</span>
        </el-button>

        <div class="brand-content">
          <div class="brand-mark">
            <el-icon><Monitor /></el-icon>
          </div>
          <h1>校园图书运营后台</h1>
          <p>管理员、卖家与团队成员登录</p>
        </div>
      </aside>

      <main class="auth-panel">
        <div class="auth-heading">
          <span class="eyebrow">{{ activeRole === 'admin' ? 'ADMIN' : activeRole === 'staff' ? 'TEAM' : 'SELLER' }}</span>
          <h2>{{ activeRole === 'admin' ? '管理员登录' : activeRole === 'staff' ? '子账号登录' : '卖家登录' }}</h2>
        </div>

        <el-tabs v-model="activeRole" stretch class="role-tabs" @tab-change="resetValidate">
          <el-tab-pane label="管理员" name="admin" />
          <el-tab-pane label="卖家" name="seller" />
            <el-tab-pane label="子账号" name="staff" />
        </el-tabs>

        <el-form :validate-on-rule-change="false" ref="formRef" :model="form" :rules="rules" label-position="top" size="large">
          <template v-if="activeRole !== 'seller'">
            <el-form-item label="用户名" prop="username">
              <el-input
                v-model.trim="form.username"
                placeholder="请输入登录账号"
                clearable
                @keyup.enter="submitLogin"
              >
                <template #prefix><el-icon><User /></el-icon></template>
              </el-input>
            </el-form-item>
          </template>

          <template v-else>
            <el-segmented v-model="sellerMode" :options="sellerModeOptions" class="seller-switch" @change="resetValidate" />

            <template v-if="sellerMode === 'phone'">
              <el-form-item label="手机号" prop="phone">
                <el-input
                  v-model.trim="form.phone"
                  placeholder="请输入绑定手机号"
                  clearable
                  @keyup.enter="submitLogin"
                >
                  <template #prefix><el-icon><Iphone /></el-icon></template>
                </el-input>
              </el-form-item>
            </template>

            <template v-else>
              <el-form-item label="学校" prop="school">
                <el-select-v2
                  v-model="form.school"
                  :options="schoolOptions" :allow-create="!sites.length" default-first-option
                  placeholder="请选择或搜索学校"
                  filterable
                  style="width: 100%;"
                >
                  <template #prefix><el-icon><School /></el-icon></template>
                </el-select-v2>
              </el-form-item>

              <el-form-item label="学号" prop="studentId">
                <el-input
                  v-model.trim="form.studentId"
                  placeholder="请输入学号"
                  clearable
                  @keyup.enter="submitLogin"
                >
                  <template #prefix><el-icon><Postcard /></el-icon></template>
                </el-input>
              </el-form-item>
            </template>
          </template>

          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              type="password"
              show-password
              placeholder="请输入密码"
              @keyup.enter="submitLogin"
            >
              <template #prefix><el-icon><Lock /></el-icon></template>
            </el-input>
          </el-form-item>

          <el-button type="primary" class="submit-btn" :loading="loading" @click="submitLogin">
            <el-icon><Right /></el-icon>
            <span>进入后台</span>
          </el-button>
        </el-form>
      </main>
    </section>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { adminLogin, login } from '@/api/user'
import request from '@/utils/request'
import { logout, saveAuthSession, firstPage } from '@/utils/auth'
import { useSites } from '@/composables/useSites'
const { schoolOptions, sites } = useSites()
import {
  Back,
  Iphone,
  Lock,
  Monitor,
  Postcard,
  Right,
  School,
  User
} from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()

const activeRole = ref('admin')
const sellerMode = ref('phone')
const loading = ref(false)
const formRef = ref(null)

const sellerModeOptions = [
  { label: '手机号', value: 'phone' },
  { label: '学校学号', value: 'school' }
]

const form = reactive({
  username: '',
  phone: '',
  school: '',
  studentId: '',
  password: ''
})

const rules = computed(() => ({
  username: [
    { required: activeRole.value !== 'seller', message: '请输入登录账号', trigger: 'blur' }
  ],
  phone: [
    { required: activeRole.value === 'seller' && sellerMode.value === 'phone', message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的 11 位手机号', trigger: 'blur' }
  ],
  school: [
    { required: activeRole.value === 'seller' && sellerMode.value === 'school', message: '请选择学校', trigger: 'change' }
  ],
  studentId: [
    { required: activeRole.value === 'seller' && sellerMode.value === 'school', message: '请输入学号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' }
  ]
}))

const resetValidate = () => {
  formRef.value?.clearValidate()
}

const getRoleRedirect = (defaultPath) => {
  const redirect = route.query.redirect
  if (typeof redirect !== 'string') return defaultPath
  if (activeRole.value === 'admin' && redirect.startsWith('/admin')) return redirect
  if (activeRole.value === 'seller' && redirect.startsWith('/seller')) return redirect
  return defaultPath
}

const submitLogin = () => {
  if (!formRef.value) return

  formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    await logout()

    try {
      if (activeRole.value === 'staff') {
        const { data } = await request.post('/system/team/login', { username: form.username, password: form.password })
        saveAuthSession(data)
        await router.replace(firstPage(data))
        return
      }
      if (activeRole.value === 'admin') {
        const res = await adminLogin({
          username: form.username,
          password: form.password
        })
        saveAuthSession(res.data)
        ElMessage.success('管理员登录成功')
        await router.replace(getRoleRedirect('/admin/dashboard'))
        return
      }

      const sellerAccount = sellerMode.value === 'phone'
        ? form.phone
        : `${form.school}_${form.studentId}`
      const res = await login({
        username: sellerAccount,
        password: form.password
      })

      if (Number(res.data.userType) !== 1) {
        ElMessage.error('当前账号不是卖家账号，无法进入卖家后台')
        return
      }

      saveAuthSession(res.data)
      ElMessage.success('卖家登录成功')
      await router.replace(getRoleRedirect('/seller/dashboard'))
    } catch (e) {
      // 请求层已经统一提示错误
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.backend-login-page {
  min-height: 100vh;
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
  box-sizing: border-box;
  background:
    linear-gradient(135deg, rgba(28, 38, 50, 0.94), rgba(34, 50, 45, 0.9)),
    repeating-linear-gradient(90deg, rgba(255,255,255,0.06) 0 1px, transparent 1px 92px),
    #1c2632;
}

.login-shell {
  width: min(960px, 100%);
  min-height: 560px;
  display: grid;
  grid-template-columns: 1fr 420px;
  overflow: hidden;
  background: #ffffff;
  border-radius: 8px;
  box-shadow: 0 24px 70px rgba(0, 0, 0, 0.28);
}

.brand-panel {
  position: relative;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 48px;
  color: #ffffff;
  background:
    linear-gradient(160deg, rgba(16, 24, 34, 0.86), rgba(27, 86, 72, 0.8)),
    url("data:image/svg+xml,%3Csvg width='720' height='720' viewBox='0 0 720 720' xmlns='http://www.w3.org/2000/svg'%3E%3Cg fill='none' stroke='%23ffffff' stroke-opacity='.16' stroke-width='2'%3E%3Cpath d='M90 162h210c35 0 62 27 62 62v312H152c-35 0-62-27-62-62V162Z'/%3E%3Cpath d='M360 224c0-35 27-62 62-62h208v312c0 35-27 62-62 62H360V224Z'/%3E%3Cpath d='M150 240h150M150 308h150M420 240h150M420 308h150M420 376h110'/%3E%3C/g%3E%3C/svg%3E");
  background-size: cover;
  background-position: center;
}

.back-link {
  position: absolute;
  top: 24px;
  left: 24px;
  color: rgba(255, 255, 255, 0.88);
}

.back-link .el-icon {
  margin-right: 4px;
}

.brand-content {
  max-width: 360px;
}

.brand-mark {
  width: 54px;
  height: 54px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 24px;
  border-radius: 8px;
  color: #10221d;
  background: #f3c969;
  font-size: 28px;
}

.brand-content h1 {
  margin: 0 0 14px;
  font-size: 34px;
  line-height: 1.2;
  font-weight: 800;
  letter-spacing: 0;
}

.brand-content p {
  margin: 0;
  color: rgba(255, 255, 255, 0.82);
  font-size: 16px;
  line-height: 1.8;
}

.auth-panel {
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 48px 44px;
}

.auth-heading {
  margin-bottom: 20px;
}

.eyebrow {
  display: inline-block;
  margin-bottom: 8px;
  color: #1b6f5e;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0;
}

.auth-heading h2 {
  margin: 0;
  color: #1f2d3d;
  font-size: 28px;
  line-height: 1.3;
}

.role-tabs {
  margin-bottom: 22px;
}

.seller-switch {
  width: 100%;
  margin-bottom: 18px;
}

.submit-btn {
  width: 100%;
  height: 46px;
  margin-top: 8px;
  border-radius: 8px;
  font-size: 16px;
}

.submit-btn .el-icon {
  margin-right: 6px;
}

@media (max-width: 820px) {
  .backend-login-page {
    padding: 18px;
    align-items: stretch;
  }

  .login-shell {
    grid-template-columns: 1fr;
    min-height: 0;
  }

  .brand-panel {
    min-height: 220px;
    padding: 72px 28px 32px;
  }

  .brand-content h1 {
    font-size: 28px;
  }

  .auth-panel {
    padding: 34px 26px;
  }
}
</style>
