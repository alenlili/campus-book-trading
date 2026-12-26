<template>
  <div class="commercial-auth-layout">
    <div class="brand-section">
      <div class="brand-content">
        <h1 class="logo-text">📚 校园一二手书流转平台</h1>
        <p class="slogan">让每一本好书，都能遇到下一个懂它的人。</p>
        <ul class="features">
          <li>✨ 校园认证，同校淘书</li>
          <li>📖 新书、二手书、电子资料</li>
          <li>💼 校内面交，快递寄送</li>
        </ul>
      </div>
    </div>

    <div class="form-section">
      <div class="form-container">
        <h2 class="form-title">{{ isLoginMode ? '欢迎回来' : '创建平台账号' }}</h2>
        <p class="form-subtitle">{{ isLoginMode ? '请选择您的登录方式' : '选择手机号或学校学号注册' }}</p>

        <el-tabs v-model="loginMode" class="mode-tabs">
          <el-tab-pane label="📱 手机号" name="phone"></el-tab-pane>
          <el-tab-pane label="🎓 学校学号" name="school"></el-tab-pane>
        </el-tabs>

        <el-form :validate-on-rule-change="false" :model="form" :rules="dynamicRules" ref="authForm" label-position="top" size="large">

          <template v-if="loginMode === 'phone'">
            <el-form-item label="手机号码" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入11位手机号" clearable prefix-icon="Iphone" />
            </el-form-item>

          </template>

          <template v-if="loginMode === 'school'">
            <el-form-item label="所在学校" prop="school">

              <el-select-v2
                  v-model="form.school" @change="form.campus = ''"
                  :options="schoolOptions" :allow-create="!sites.length" default-first-option
                  placeholder="请选择或搜索您的学校"
                  filterable
                  style="width: 100%;"
              >
                <template #prefix><el-icon><School /></el-icon></template>
              </el-select-v2>
            </el-form-item>

            <el-form-item v-if="!isLoginMode && (campuses(form.school).length || !sites.length)" label="所在校区" prop="campus">
              <el-select v-if="sites.length" v-model="form.campus" placeholder="请选择校区">
                <el-option v-for="name in campuses(form.school)" :key="name" :label="name" :value="name" />
              </el-select>
              <el-input v-else v-model.trim="form.campus" maxlength="80" placeholder="不分校区可留空" />
            </el-form-item>
            <el-form-item label="您的学号" prop="studentId">
              <el-input v-model.trim="form.studentId" placeholder="请输入学号" clearable prefix-icon="User" />
            </el-form-item>
          </template>

          <el-form-item :label="isLoginMode ? '密码' : '设置密码'" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入至少6位密码" prefix-icon="Lock" />
          </el-form-item>

          <div v-if="!isLoginMode && form.password" class="password-strength">
            <span class="strength-text" :style="{ color: passwordStrengthColor }">强度：{{ passwordStrengthText }}</span>
            <el-progress :percentage="passwordStrengthScore * 25" :color="passwordStrengthColor" :show-text="false" :stroke-width="4" />
          </div>

          <el-form-item v-if="!isLoginMode" label="确认密码" prop="confirmPassword" style="margin-top: 15px;">
            <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入密码" prefix-icon="Lock" />
          </el-form-item>

          <template v-if="!isLoginMode">
            <el-form-item label="平台昵称" prop="nickname">
              <el-input v-model="form.nickname" placeholder="想让大家怎么称呼你？" prefix-icon="User" />
            </el-form-item>
          </template>

          <el-button type="primary" @click="handleSubmit" :loading="loading" class="submit-btn">
            {{ isLoginMode ? '立 即 登 录' : '注 册 并 进 入' }}
          </el-button>

          <div class="toggle-mode">
            <el-link type="primary" :underline="false" @click="toggleMode">
              {{ isLoginMode ? '还没有账号？点此注册' : '已有账号？直接登录' }}
            </el-link>
          </div>

          <div style="text-align: center; margin-top: 25px;">
            <el-button link type="info" @click="router.push('/mall')">
              🏠 暂不登录，先去商城逛逛
            </el-button>
          </div>
        </el-form>
      </div>
    </div>

    <el-dialog v-model="showWelcomeDialog" title="🎉 注册成功！欢迎来到平台" width="450px" center :close-on-click-modal="false" :show-close="false">
      <div class="welcome-content">
        <p class="welcome-text">{{ loginMode === 'school' ? '学校认证待审核' : '已自动登录' }}</p>

        <el-button
            v-if="loginMode === 'phone'"
            type="success"
            size="large"
            class="action-btn"
            @click="goToSettingsSecurity"
        >
          🛡️ 补充身份认证 (推荐)
        </el-button>
        <el-button type="primary" size="large" class="action-btn" @click="handleRoute('publish')">📚 我要发布闲置</el-button>
        <el-button size="large" class="action-btn" @click="handleRoute('mall')">🛒 先去逛逛</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import {ref, reactive, computed} from 'vue'
import { register, login } from '@/api/user'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { saveAuthSession } from '@/utils/auth'
import { School } from '@element-plus/icons-vue'
import { useSites } from '@/composables/useSites'
const { schoolOptions, campuses, sites } = useSites()

const router = useRouter()
const isLoginMode = ref(true)
const loginMode = ref('phone')
const loading = ref(false)
const authForm = ref(null)
const showWelcomeDialog = ref(false)


const form = reactive({
  phone: '',
  school: '',
  studentId: '',
  password: '',
  confirmPassword: '',
  campus: '',
  nickname: ''
})

const passwordStrengthScore = computed(() => {
  const pwd = form.password
  if (!pwd) return 0
  let score = 0
  if (pwd.length >= 6) score += 1
  if (/[a-zA-Z]/.test(pwd)) score += 1
  if (/[0-9]/.test(pwd)) score += 1
  if (/[^a-zA-Z0-9]/.test(pwd)) score += 1
  return score
})
const passwordStrengthText = computed(() => {
  const s = passwordStrengthScore.value
  if (s <= 1) return '弱，建议增加复杂度'
  if (s === 2) return '中'
  return '强'
})
const passwordStrengthColor = computed(() => {
  const s = passwordStrengthScore.value
  if (s <= 1) return '#f56c6c'
  if (s === 2) return '#e6a23c'
  return '#67c23a'
})

const validateConfirmPassword = (rule, value, callback) => {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致！'))
  } else {
    callback()
  }
}

// 手机号和学校学号只校验当前选中的一组。
const dynamicRules = computed(() => ({
  phone: [
    { required: loginMode.value === 'phone', message: '手机号不可为空', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的11位手机号', trigger: 'blur' }
  ],
  school: [
    { required: loginMode.value === 'school', message: '请选择所在学校', trigger: 'change' }
  ],
  campus: [
    { required: campuses(form.school).length > 0 && !sites.value.some(s => s.school === form.school && !s.campus),
      message: '请选择所在校区', trigger: 'change' }
  ],
  studentId: [
    { required: loginMode.value === 'school', message: '请输入学号', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '密码不可为空', trigger: 'blur' },
    { min: 6, message: '密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: !isLoginMode.value, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ],
  nickname: [
    { required: !isLoginMode.value, message: '请输入平台昵称', trigger: 'blur' }
  ]
}))

const toggleMode = () => {
  isLoginMode.value = !isLoginMode.value
  authForm.value.resetFields()
}

const handleSubmit = () => {
  authForm.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      let payload = { password: form.password }

      if (isLoginMode.value) {
        if (loginMode.value === 'phone') {
          payload.username = form.phone
        } else {
          payload.username = `${form.school}_${form.studentId}`
        }

        const res = await login(payload)
        ElMessage.success('登录成功！')
        saveAuthSession(res.data)
        await router.push('/mall')

      } else {
        payload.nickname = form.nickname
        payload.regType = loginMode.value

        if (loginMode.value === 'phone') {
          payload.phone = form.phone
        } else {
          payload.school = form.school
          payload.campus = form.campus
          payload.studentId = form.studentId
        }

        await register(payload)

        // 注册成功后，使用组装好的账号静默登录
        const loginAccount = loginMode.value === 'phone' ? form.phone : `${form.school}_${form.studentId}`
        const loginRes = await login({ username: loginAccount, password: form.password })

        saveAuthSession(loginRes.data)

        showWelcomeDialog.value = true
      }
    } catch (error) {
      // 请求失败时保留表单，方便修改后重试。
    } finally {
      loading.value = false
    }
  })
}

// 跳往设置中心
const goToSettingsSecurity = () => {
  localStorage.setItem('settings_active_menu', 'security')

  router.push('/settings')
}

const handleRoute = (destination) => {
  showWelcomeDialog.value = false
   if (destination === 'publish') router.push('/publish')
  else if (destination === 'mall') router.push('/mall')
}

</script>

<style scoped>
.commercial-auth-layout { display: flex; min-height: 100vh; width: 100%; background-color: #f5f7fa; }
.brand-section { flex: 5; background: linear-gradient(135deg, #1d2b64 0%, #f8cdda 100%); color: white; display: flex; align-items: center; justify-content: center; padding: 40px; }
.brand-content { max-width: 500px; }
.logo-text { font-size: 36px; margin-bottom: 20px; font-weight: 800; letter-spacing: 2px; }
.slogan { font-size: 18px; opacity: 0.9; margin-bottom: 40px; }
.features { list-style: none; padding: 0; font-size: 16px; line-height: 2.5; }
.form-section { flex: 4; background-color: #ffffff; display: flex; align-items: center; justify-content: center; box-shadow: -10px 0 30px rgba(0,0,0,0.05); }
.form-container { box-sizing: border-box; width: 100%; max-width: 440px; padding: 20px; margin: auto; }
.form-title { font-size: 28px; color: #303133; margin-bottom: 10px; }
.form-subtitle { font-size: 14px; color: #909399; margin-bottom: 20px; }

.mode-tabs { margin-bottom: 20px; }
:deep(.mode-tabs .el-tabs__nav-scroll) { display: flex; justify-content: center; }

.submit-btn { width: 100%; height: 48px; font-size: 16px; border-radius: 8px; margin-top: 10px; }
.toggle-mode { text-align: center; margin-top: 20px; }

/* 弹窗样式 */
.welcome-content { text-align: center; padding: 10px 0; }
.welcome-text { margin-bottom: 25px; color: #606266; font-size: 15px; }
.action-buttons { display: flex; flex-direction: column; gap: 15px; }
.action-btn { width: 100%; margin-left: 0 !important; }

/* 密码强度条样式 */
.password-strength { margin-top: -10px; margin-bottom: 15px; }
.strength-text { font-size: 12px; margin-bottom: 5px; display: inline-block; }
@media (max-width: 760px) {
  .commercial-auth-layout { display: block; background: #fff; }
  .brand-section { padding: 22px 12px; }
  .logo-text { font-size: 21px; margin: 0; letter-spacing: 1px; }
  .slogan, .features { display: none; }
  .form-container { padding: 20px 24px 28px; }
  .form-title { font-size: 24px; margin-top: 0; }
  .form-section { box-shadow: none; }
}
</style>
