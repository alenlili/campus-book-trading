<template>
  <div class="settings-top-bar">
    <el-button link @click="router.back()" class="back-btn">
      <el-icon size="18"><ArrowLeft /></el-icon> <span style="font-size: 15px; margin-left: 5px;">返回</span>
    </el-button>
  </div>
  <div class="settings-container">
    <div class="settings-sidebar">
      <h2 class="sidebar-title">设置中心</h2>
      <el-menu :default-active="activeMenu" class="settings-menu" @select="handleSelect">
        <el-menu-item index="profile">
          <el-icon><User /></el-icon>
          <span>个人资料</span>
        </el-menu-item>
        <el-menu-item index="security">
          <el-icon><Lock /></el-icon>
          <span>账号与安全</span>
        </el-menu-item>
        <el-menu-item index="address">
          <el-icon><Location /></el-icon>
          <span>地址管理</span>
        </el-menu-item>
        <el-menu-item index="blacklist">
          <el-icon><CircleClose /></el-icon>
          <span>黑名单管理</span>
        </el-menu-item>
      </el-menu>
    </div>

    <div class="settings-content">

      <div v-if="activeMenu === 'profile'" class="panel-section">
        <div class="panel-header">个人资料完善</div>

        <el-form :model="profileForm" label-width="100px" style="max-width: 600px; margin-top: 20px;">
          <el-form-item label="个人头像">
            <el-upload
                class="avatar-uploader"
                action="/system/file/upload"
                :data="{ module: 'avatar' }"
                :show-file-list="false"
                :headers="uploadHeaders"
                :on-success="handleAvatarSuccess"
                :before-upload="beforeAvatarUpload"
            >
              <img v-if="profileForm.avatar" :src="profileForm.avatar" class="avatar-img" />
              <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
            </el-upload>
            <div style="margin-left: 15px; color: #909399; font-size: 12px; line-height: 1.5;">
              <p>点击上方图片更换头像</p>
              <p>支持 JPG/PNG 格式，不超过 2MB</p>
            </div>
          </el-form-item>

          <el-form-item label="用户昵称">
            <el-input v-model="profileForm.nickname" placeholder="起个响亮的名字" maxlength="20" show-word-limit />
          </el-form-item>

          <el-form-item label="性别" prop="gender">
            <el-radio-group v-model="profileForm.gender">
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
              <el-radio :value="0">保密</el-radio>
            </el-radio-group>
          </el-form-item>

          <el-form-item label="个性签名">
            <el-input v-model="profileForm.bio" type="textarea" :rows="3" placeholder="介绍一下你自己..." maxlength="100" show-word-limit />
          </el-form-item>

          <el-divider border-style="dashed" />
          <el-form-item>
            <el-button type="primary" @click="saveProfile" :loading="savingProfile">保存修改</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 账号与安全面板 -->
      <div v-if="activeMenu === 'security'" class="panel-section">
        <div class="panel-header">账号与安全</div>
        <div class="security-list">

          <div class="security-item">
            <div class="item-info">
              <el-icon class="item-icon" color="#E6A23C"><Lock /></el-icon>
              <div class="item-text">
                <div class="title">登录密码</div>
                <div class="desc">建议定期修改密码以保护账号安全</div>
              </div>
            </div>
            <div class="item-actions">
              <el-button type="primary" plain @click="pwdDialogVisible = true">修改密码</el-button>
            </div>
          </div>

          <!-- 📱 手机号管理卡片 -->
          <div class="security-item">
            <div class="item-info">
              <el-icon class="item-icon" color="#409EFF"><Iphone /></el-icon>
              <div class="item-text">
                <div class="title">绑定手机号</div>
                <div class="desc" v-if="currentUser.phone">已绑定：{{ maskPhone(currentUser.phone) }}</div>
                <div class="desc warning" v-else>未绑定，建议立即绑定以保护账号安全</div>
              </div>
            </div>
            <div class="item-actions">
              <el-button v-if="!currentUser.phone" type="primary" plain @click="openPhoneModal('bind')">立即绑定</el-button>
              <template v-else>
                <el-button link type="primary" @click="openPhoneModal('change')">换绑</el-button>
                <el-button link type="danger" @click="handleUnbindPhone">注销</el-button>
              </template>
            </div>
          </div>

          <!-- 🎓 学校认证管理卡片 -->
          <div class="security-item">
            <div class="item-info">
              <el-icon class="item-icon" color="#67C23A"><School /></el-icon>
              <div class="item-text">
                <div class="title">大学认证</div>
                <div class="desc" v-if="currentUser.studentAuthStatus === 2">已认证：{{ currentUser.school }} {{ currentUser.campus }} - {{ currentUser.studentId }}</div>
                <div class="desc warning" v-else-if="currentUser.studentAuthStatus === 1">待审核 · {{ currentUser.school }} {{ currentUser.campus }}</div>
                <div class="desc warning" v-else>未认证，审核通过后可进入校区圈</div>
              </div>
            </div>
            <div class="item-actions">
              <el-button v-if="!currentUser.school" type="success" plain @click="openSchoolModal('auth')">去认证</el-button>
              <template v-else>
                <el-button link type="primary" @click="openSchoolModal('update')">更新认证</el-button>
                <el-button link type="danger" @click="openUnbindSchoolModal">解绑</el-button>
              </template>
            </div>
          </div>

        </div>
      </div>

      <div v-if="activeMenu === 'address'" class="panel-section">
        <div class="panel-header">
          <span>收货地址</span>
          <el-button type="primary" @click="openAddressDialog()">+ 新增地址</el-button>
        </div>

        <div class="address-list" v-loading="loading">
          <el-empty v-if="addressList.length === 0" description="暂无收货地址，快去添加一个吧" />

          <div class="address-card" v-for="item in pagedAddressList" :key="item.id" :class="{ 'is-default': item.isDefault === 1 }">
            <div class="card-left">
              <div class="contact-info">
                <span class="name">{{ item.receiverName }}</span>
                <span class="phone">{{ item.phone }}</span>
                <el-tag size="small" type="danger" effect="dark" v-if="item.isDefault === 1" style="margin-left: 10px;">默认</el-tag>
              </div>
              <div class="detail-text">
                {{ item.province }} {{ item.city }} {{ item.district }} {{ item.detailAddress }}
              </div>
            </div>
            <div class="card-right">
              <el-radio :model-value="item.isDefault" :value="1" @click.prevent="handleSetDefault(item.id)">
                {{ item.isDefault === 1 ? '默认地址' : '设为默认' }}
              </el-radio>

              <el-divider direction="vertical" />
              <el-button size="small" type="primary" plain @click="openAddressDialog(item)">编辑</el-button>
              <el-divider direction="vertical" />
              <el-button link type="danger" @click="handleDelete(item.id)">删除</el-button>
            </div>
          </div>
        </div>
        <div class="settings-pagination" v-if="addressList.length > addressPageSize">
          <el-pagination
              background
              layout="total, prev, pager, next"
              :total="addressList.length"
              :page-size="addressPageSize"
              v-model:current-page="addressCurrentPage"
          />
        </div>
      </div>

      <div v-if="activeMenu === 'blacklist'" class="panel-section">
        <div class="panel-header">黑名单管理</div>
        <el-alert title="被拉黑的用户将无法访问您的主页、发送私信，并且互相屏蔽对方发布的商品。" type="error" :closable="false" style="margin-bottom: 20px;" />

        <div class="blacklist-grid" v-loading="blacklistLoading">
          <el-empty v-if="blacklistData.length === 0" description="黑名单为空" />

          <div class="black-card" v-for="user in pagedBlacklistData" :key="user.id">
            <el-avatar :size="54" :src="user.avatar ? (user.avatar) : '/avatar.svg'" />
            <div class="black-info">
              <div class="black-name">{{ user.nickname || '未命名用户' }}</div>
              <div class="black-uid">UID: {{ 10000 + Number(user.id) }}</div>
            </div>
            <el-button type="info" plain size="small" @click="handleUnblock(user.id)">解除</el-button>
          </div>
        </div>
        <div class="settings-pagination" v-if="blacklistData.length > blacklistPageSize">
          <el-pagination
              background
              layout="total, prev, pager, next"
              :total="blacklistData.length"
              :page-size="blacklistPageSize"
              v-model:current-page="blacklistCurrentPage"
          />
        </div>
      </div>

    </div>

    <el-dialog :title="dialogTitle" v-model="dialogVisible" width="550px" destroy-on-close>
      <el-form :model="addressForm" :rules="rules" ref="formRef" label-width="90px">
        <el-form-item label="收货人" prop="receiverName">
          <el-input v-model="addressForm.receiverName" placeholder="请输入收件人真实姓名" />
        </el-form-item>
        <el-form-item label="手机号码" prop="phone">
          <el-input v-model="addressForm.phone" placeholder="请输入11位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="所在地区" prop="regionData" required>
          <el-cascader
              size="large"
              :options="pcaTextArr"
              :props="{ value: 'label', label: 'label' }"
              v-model="addressForm.regionData"
              placeholder="请选择省 / 市 / 区"
              style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="详细地址" prop="detailAddress">
          <el-input v-model="addressForm.detailAddress" type="textarea" :rows="2" placeholder="请输入街道、小区、楼栋及门牌号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitAddress" :loading="submitLoading" style="width: 120px;">保存地址</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 1：绑定/换绑手机号 -->
    <el-dialog v-model="phoneModalVisible" :title="phoneModalType === 'bind' ? '绑定手机号' : '换绑手机号'" width="400px" center destroy-on-close>
      <el-form :model="phoneForm" :rules="phoneRules" ref="phoneFormRef" label-position="top">
        <el-form-item label="新手机号" prop="phone">
          <el-input v-model="phoneForm.phone" placeholder="请输入11位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="当前登录密码" prop="password">
          <el-input v-model="phoneForm.password" type="password" show-password autocomplete="current-password" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="phoneModalVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPhone" :loading="submitLoading">确认</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 2：学校身份认证/更新 -->
    <el-dialog v-model="schoolModalVisible" :title="schoolModalType === 'auth' ? '学校实名认证' : '更新学校认证'" width="400px" center destroy-on-close>
      <el-alert v-if="schoolModalType === 'update'" title="更新后将覆盖旧的学校和学号信息" type="warning" show-icon style="margin-bottom: 15px;" :closable="false" />
      <el-form :model="schoolForm" :rules="schoolRules" ref="schoolFormRef" label-position="top">
        <el-form-item label="学校" prop="school">
          <el-select-v2 v-model="schoolForm.school" @change="schoolForm.campus = ''" :options="schoolOptions" :allow-create="!sites.length" default-first-option placeholder="请搜索选择学校" filterable style="width: 100%;" />
        </el-form-item>
        <el-form-item v-if="campuses(schoolForm.school).length || !sites.length" label="所在校区">
          <el-select v-if="sites.length" v-model="schoolForm.campus" placeholder="请选择校区">
            <el-option v-for="name in campuses(schoolForm.school)" :key="name" :value="name" :label="name" />
          </el-select>
          <el-input v-else v-model.trim="schoolForm.campus" maxlength="80" placeholder="不分校区可留空" />
        </el-form-item>
        <el-form-item label="学号" prop="studentId">
          <el-input v-model="schoolForm.studentId" placeholder="请输入真实的学号" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="schoolModalVisible = false">取消</el-button>
        <el-button type="primary" @click="submitSchool" :loading="submitLoading">确认提交</el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 3：防失联 - 无手机号解绑学校 -->
    <el-dialog v-model="unbindSchoolModalVisible" title="安全拦截：需绑定手机号" width="400px" center destroy-on-close>
      <el-alert title="您尚未绑定手机号。为防止账号丢失，解绑学校前必须绑定一个新的手机号作为登录凭证。" type="error" :closable="false" style="margin-bottom: 20px;" />
      <el-form :model="forcePhoneForm" :rules="phoneRules" ref="forcePhoneFormRef" label-position="top">
        <el-form-item label="设置新手机号" prop="phone">
          <el-input v-model="forcePhoneForm.phone" placeholder="请输入11位手机号" maxlength="11" />
        </el-form-item>
        <el-form-item label="当前登录密码" prop="password">
          <el-input v-model="forcePhoneForm.password" type="password" show-password autocomplete="current-password" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="unbindSchoolModalVisible = false">放弃解绑</el-button>
        <el-button type="danger" @click="submitForceUnbindSchool" :loading="submitLoading">绑定并强制解绑</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="pwdDialogVisible" title="修改密码" width="400px" destroy-on-close @closed="resetPwdForm">
      <el-form :model="pwdForm" :rules="pwdRules" ref="pwdFormRef" label-width="80px">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="请输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitPwdUpdate" :loading="pwdLoading">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed,watch , reactive} from 'vue'
import {User, Location, Setting, ArrowLeft} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pcaTextArr } from 'element-china-area-data'
import { getAddressList, addAddress, updateAddress, deleteAddress, setDefaultAddress } from '@/api/address'
import router from "@/router/index.js";
import {getUserInfo, updateProfile} from '@/api/user'
import { Plus } from '@element-plus/icons-vue'
import { getBlacklist, doRelationAction } from '@/api/relation'
import { CircleClose } from '@element-plus/icons-vue'
import { bindPhoneApi, unbindPhoneApi, authSchoolApi, unbindSchoolApi } from '@/api/account'
import { useSites } from '@/composables/useSites'
const { schoolOptions, campuses, sites } = useSites()
import { Iphone, School, Lock } from '@element-plus/icons-vue'
import { destroyFileApi } from '@/api/file'
import request from '@/utils/request'
import { useClientPagination } from '@/composables/useListWindow'

const activeMenu = ref('address') // 默认停留在地址管理
const loading = ref(false)
const addressList = ref([])
const {
  currentPage: addressCurrentPage,
  pageSize: addressPageSize,
  pageList: pagedAddressList
} = useClientPagination(addressList, { pageSize: 6 })

// 获取当前登录用户信息
const currentUser = ref(JSON.parse(localStorage.getItem('userInfo') || '{}'))

// 菜单切换
const handleSelect = (index) => {
  activeMenu.value = index
}

// 地址管理逻辑
const fetchAddresses = async () => {
  loading.value = true
  try {
    const res = await getAddressList()
    addressList.value = res.data
  } catch (e) {
    ElMessage.error('获取地址列表失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  fetchAddresses()
})

const handleDelete = (id) => {
  ElMessageBox.confirm('确定要删除该收货地址吗？', '系统提示', { type: 'warning' }).then(async () => {
    await deleteAddress(id)
    ElMessage.success('删除成功')
    fetchAddresses()
  }).catch(() => {})
}

const handleSetDefault = async (id) => {
  await setDefaultAddress(id)
  ElMessage.success('已设为默认地址')
  fetchAddresses()
}

const dialogVisible = ref(false)
const submitLoading = ref(false)
const formRef = ref(null)
const dialogTitle = computed(() => addressForm.value.id ? '编辑收货地址' : '新增收货地址')

const addressForm = ref({
  id: null, receiverName: '', phone: '', detailAddress: '', isDefault: 0,
  regionData: [] // 依次为省、市、区县，编辑地址时按此顺序回填
})

const rules = {
  receiverName: [{ required: true, message: '请输入收货人姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  detailAddress: [{ required: true, message: '请输入详细地址', trigger: 'blur' }]
}

const openAddressDialog = (row = null) => {
  if (row) {
    // 编辑：将后端的三个字段拼装成数组喂给级联选择器
    addressForm.value = {
      ...row,
      regionData: [row.province, row.city, row.district]
    }
  } else {
    addressForm.value = { id: null, receiverName: '', phone: '', detailAddress: '', isDefault: 0, regionData: [] }
  }
  dialogVisible.value = true
}

const submitAddress = () => {
  formRef.value.validate(async (valid) => {
    if (!valid) return
    if (!addressForm.value.regionData || addressForm.value.regionData.length !== 3) {
      ElMessage.warning('请完整选择省/市/区')
      return
    }

    submitLoading.value = true
    try {
      // 地址级联控件使用数组，接口分别接收省、市、区。
      const payload = {
        ...addressForm.value,
        province: addressForm.value.regionData[0],
        city: addressForm.value.regionData[1],
        district: addressForm.value.regionData[2]
      }
      delete payload.regionData

      if (payload.id) {
        await updateAddress(payload)
        ElMessage.success('修改成功')
      } else {
        await addAddress(payload)
        ElMessage.success('添加成功')
      }
      dialogVisible.value = false
      fetchAddresses()
    } catch (e) {
      ElMessage.error('保存失败')
    } finally {
      submitLoading.value = false
    }
  })
}

const savingProfile = ref(false)
// 从计算属性 currentUser 拷贝一份用于表单绑定
const profileForm = ref({
  nickname: currentUser.value.nickname || '',
  bio: currentUser.value.bio || '',
  avatar: currentUser.value.avatar || '',
  School: currentUser.value.school || '',
  gender: currentUser.value.gender !== undefined ? currentUser.value.gender : 0
})
// 进入设置时重新读取个人资料，避免旧缓存覆盖其他页面的修改。
const fetchFreshProfile = async () => {
  if (!currentUser.value?.userId) return;

  try {
    const res = await getUserInfo(currentUser.value.userId)
    if (res.data) {
      profileForm.value.nickname = res.data.nickname || ''
      profileForm.value.avatar = res.data.avatar || ''
      profileForm.value.bio = res.data.bio || ''

      // 资料接口返回 id，登录信息使用 userId。
      res.data.userId = res.data.id;

      const updatedCache = { ...currentUser.value, ...res.data };

      localStorage.setItem('userInfo', JSON.stringify(updatedCache));
      currentUser.value = updatedCache; // 同步更新当前组件的响应式状态
    }
  } catch (e) {
    console.warn("同步个人信息失败")
  }
}

// 在组件挂载时，如果处于个人资料页，立即执行同步
onMounted(() => {
  fetchFreshProfile()
})

const saveProfile = async () => {
  savingProfile.value = true
  try {
    await updateProfile(profileForm.value)
    ElMessage.success('个人资料已更新')
    // 更新本地 localStorage 缓存
    const updatedUser = { ...currentUser.value, ...profileForm.value }
    currentUser.value = updatedUser
    localStorage.setItem('userInfo', JSON.stringify(updatedUser))
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    savingProfile.value = false
  }
}

// el-upload 直接上传文件，不经过 Axios 的请求拦截器。
const uploadHeaders = computed(() => {
  const token = localStorage.getItem('token')
  return token ? { 'Authorization': 'Bearer ' + token } : {}
})

const beforeAvatarUpload = (file) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png' || file.type === 'image/webp'
  const isLt2M = file.size / 1024 / 1024 < 2

  if (!isImage) {
    ElMessage.error('头像只能是 JPG/PNG/WEBP 格式!')
  }
  if (!isLt2M) {
    ElMessage.error('头像图片大小不能超过 2MB!')
  }
  return isImage && isLt2M
}

const handleAvatarSuccess = async (res, file) => {
  if (res.code === 200) {
    const oldAvatar = profileForm.value.avatar
    const newAvatar = res.data
    profileForm.value.avatar = newAvatar

    if (oldAvatar && oldAvatar !== currentUser.value.avatar && oldAvatar !== newAvatar) {
      try {
        await destroyFileApi(oldAvatar.replace('', ''))
      } catch (e) {}
    }

    ElMessage.success('头像上传成功，请保存修改')
  } else {
    ElMessage.error(res.msg || '头像上传失败')
  }
}

const blacklistData = ref([])
const blacklistLoading = ref(false)
const {
  currentPage: blacklistCurrentPage,
  pageSize: blacklistPageSize,
  pageList: pagedBlacklistData
} = useClientPagination(blacklistData, { pageSize: 8 })

// 监听菜单切换，切到黑名单时拉取数据
watch(activeMenu, (val) => {
  if (val === 'blacklist') fetchBlacklist()
})

const fetchBlacklist = async () => {
  blacklistLoading.value = true
  try {
    const res = await getBlacklist()
    blacklistData.value = res.data
  } finally {
    blacklistLoading.value = false
  }
}

const handleUnblock = async (targetId) => {
  try {
    // 关系操作 4 表示解除拉黑。
    await doRelationAction({ targetId, action: 4 })
    ElMessage.success('已解除拉黑')
    fetchBlacklist() // 刷新列表
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

// 手机号脱敏显示 (138****1234)
const maskPhone = (phone) => {
  if (!phone) return ''
  return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
}

const refreshLocalUser = (overrideData) => {
  currentUser.value = { ...currentUser.value, ...overrideData }
  localStorage.setItem('userInfo', JSON.stringify(currentUser.value))
}

// 📱 手机号管理逻辑
const phoneModalVisible = ref(false)
const phoneModalType = ref('bind') // 'bind' | 'change'
const phoneFormRef = ref(null)
const phoneForm = reactive({ phone: '', password: '' })

const phoneRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入当前登录密码', trigger: 'blur' }]
}

const openPhoneModal = (type) => {
  phoneModalType.value = type
  phoneForm.phone = ''
  phoneForm.password = ''
  phoneModalVisible.value = true
}

const submitPhone = async () => {
  if (!phoneFormRef.value) return
  await phoneFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await bindPhoneApi(phoneForm)
      ElMessage.success('手机号绑定成功')
      refreshLocalUser({ phone: phoneForm.phone }) // 更新视图
      phoneModalVisible.value = false
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '操作失败')
    } finally {
      submitLoading.value = false
    }
  })
}

const handleUnbindPhone = () => {
  if (!currentUser.value.school || !currentUser.value.studentId) {
    return ElMessage.warning('解绑失败：您必须保留至少一种登录方式（请先完成学校认证）')
  }
  ElMessageBox.confirm('注销手机号后，您只能使用学号方式登录，确认注销？', '安全警告', {
    confirmButtonText: '确认注销',
    type: 'warning'
  }).then(async () => {
    try {
      await unbindPhoneApi()
      ElMessage.success('手机号已安全解绑')
      refreshLocalUser({ phone: null })
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '解绑失败')
    }
  })
}

// 🎓 学校认证管理逻辑
const schoolModalVisible = ref(false)
const schoolModalType = ref('auth') // 'auth' | 'update'
const schoolFormRef = ref(null)
const schoolForm = reactive({ school: '', campus: '', studentId: '' })

const schoolRules = {
  school: [{ required: true, message: '请选择学校', trigger: 'change' }],
  studentId: [{ required: true, message: '请输入学号', trigger: 'blur' }]
}

const openSchoolModal = (type) => {
  schoolModalType.value = type
  schoolForm.school = type === 'update' ? currentUser.value.school : ''
  schoolForm.campus = type === 'update' ? currentUser.value.campus || '' : ''
  schoolForm.studentId = type === 'update' ? currentUser.value.studentId : ''
  schoolModalVisible.value = true
}

const submitSchool = async () => {
  if (!schoolFormRef.value) return
  await schoolFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      await authSchoolApi(schoolForm)
      ElMessage.success('申请已提交，请等待审核')
      refreshLocalUser({
        school: schoolForm.school,
        studentId: schoolForm.studentId,
        campus: schoolForm.campus,
        studentAuthStatus: 1
      })
      schoolModalVisible.value = false
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '认证失败')
    } finally {
      submitLoading.value = false
    }
  })
}

// 解绑学校逻辑
const unbindSchoolModalVisible = ref(false)
const forcePhoneFormRef = ref(null)
const forcePhoneForm = reactive({ phone: '', password: '' })

const openUnbindSchoolModal = () => {
  if (!currentUser.value.phone) {
    // 触发防失联拦截弹窗
    forcePhoneForm.phone = ''
    forcePhoneForm.password = ''
    unbindSchoolModalVisible.value = true
  } else {
    // 正常解绑流程
    ElMessageBox.confirm('解绑后您的实名标识将被隐藏，确认解绑？', '解除认证', {
      type: 'warning'
    }).then(() => executeUnbindSchool())
  }
}

const submitForceUnbindSchool = async () => {
  if (!forcePhoneFormRef.value) return
  await forcePhoneFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    await executeUnbindSchool({ newPhone: forcePhoneForm.phone, password: forcePhoneForm.password })
    submitLoading.value = false
  })
}

// 发送请求方法
const executeUnbindSchool = async (payload = {}) => {
  try {
    await unbindSchoolApi(payload)
    ElMessage.success('学校认证已解绑')

    // 从学号登录切换为手机号登录时，更新本地的登录标识。
    const updateData = {
      school: null, campus: '',
      studentId: null,
      studentAuthStatus: 0,
      showSchool: null
    }
    if (payload.newPhone) updateData.phone = payload.newPhone

    refreshLocalUser(updateData)
    unbindSchoolModalVisible.value = false
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '解绑失败')
  }
}

// 🔒 修改密码逻辑
const pwdDialogVisible = ref(false)
const pwdLoading = ref(false)
const pwdFormRef = ref(null)

const pwdForm = ref({
  oldPassword: '',
  newPassword: ''
})

const pwdRules = {
  oldPassword: [{ required: true, message: '原密码不可为空', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '新密码不可为空', trigger: 'blur' },
    { min: 6, message: '密码长度至少为6位', trigger: 'blur' }
  ]
}

// 阻断式状态清理
const resetPwdForm = () => {
  if (pwdFormRef.value) pwdFormRef.value.resetFields()
  pwdForm.value.oldPassword = ''
  pwdForm.value.newPassword = ''
}

// 修改密码
const submitPwdUpdate = () => {
  if (!pwdFormRef.value) return
  pwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    pwdLoading.value = true
    try {
      await request.put('/system/user/updatePassword', pwdForm.value)
      ElMessage.success('密码修改成功，请重新登录')
      pwdDialogVisible.value = false

      // 密码修改成功后，服务端已撤销该账号的会话。
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      router.push('/login') // 使用顶部已有的 router 实例
    } catch (e) {
      ElMessage.error(e.response?.data?.msg || '原密码错误或修改失败')
    } finally {
      pwdLoading.value = false
    }
  })
}

</script>

<style scoped>
.settings-container {
  display: flex;
  max-width: 1200px;
  margin: 20px auto;
  min-height: calc(100vh - 100px);
  background: #fff;
  border-radius: 8px;
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.05);
  overflow: hidden;
}

/* 左侧菜单 */
.settings-sidebar {
  width: 240px;
  background: #f8f9fa;
  border-right: 1px solid #ebeef5;
}
.sidebar-title {
  padding: 20px;
  margin: 0;
  font-size: 18px;
  color: #303133;
  border-bottom: 1px solid #ebeef5;
}
.settings-menu {
  border-right: none;
  background: transparent;
}
:deep(.el-menu-item.is-active) {
  background-color: #ecf5ff;
  font-weight: bold;
  border-right: 3px solid #409EFF;
}

/* 右侧内容 */
.settings-content {
  flex: 1;
  padding: 30px 40px;
  background: #fff;
}
.panel-header {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 25px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 地址卡片 */
.address-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
}
.address-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  transition: all 0.3s;
}
.address-card:hover {
  box-shadow: 0 4px 12px rgba(0,0,0,0.05);
  border-color: #c6e2ff;
}
.address-card.is-default {
  border: 1px solid #a0cfff;
  background: #f4f9ff;
}
.contact-info {
  margin-bottom: 8px;
}
.contact-info .name {
  font-size: 16px;
  font-weight: bold;
  color: #303133;
  margin-right: 15px;
}
.contact-info .phone {
  font-size: 15px;
  color: #606266;
}
.detail-text {
  font-size: 14px;
  color: #606266;
  line-height: 1.5;
}
.card-right {
  display: flex;
  align-items: center;
}

.avatar-item :deep(.el-form-item__content) {
  display: flex;
  align-items: center;
  justify-content: flex-start; /* 靠左对齐 */
}

.avatar-uploader :deep(.el-upload) {
  border: 1px dashed #dcdfe6 !important;
  border-radius: 50% !important;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: border-color 0.3s;
  background-color: #f5f7fa;

  width: 90px !important;
  height: 90px !important;

  display: flex !important;
  justify-content: center !important;
  align-items: center !important;
}

/* Hover 变色 */
.avatar-uploader :deep(.el-upload:hover) {
  border-color: #409EFF !important;
}

.avatar-img {
  width: 90px !important;
  height: 90px !important;

  /* 保持图片比例，不拉伸 */
  object-fit: cover !important;
  border-radius: 50% !important;
}

.avatar-uploader-icon {
  font-size: 28px !important;
  color: #8c939d;
}
/* 黑名单网格布局 */
.blacklist-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 15px;
}
.black-card {
  display: flex;
  align-items: center;
  padding: 15px;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  background: #fafafa;
  transition: box-shadow 0.2s;
}
.black-card:hover {
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.05);
}
.black-info {
  flex: 1;
  margin-left: 12px;
  min-width: 0;
}
.black-name {
  font-size: 15px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 4px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.black-uid {
  font-size: 12px;
  color: #909399;
  font-family: monospace;
}
.security-list {
  display: flex;
  flex-direction: column;
  gap: 15px;
  margin-top: 20px;
}

.security-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  background: #fafafa;
  border: 1px solid #ebeef5;
  border-radius: 8px;
  transition: box-shadow 0.2s;
}

.security-item:hover {
  box-shadow: 0 2px 12px 0 rgba(0,0,0,0.05);
}

.item-info {
  display: flex;
  align-items: center;
}

.item-icon {
  font-size: 28px;
  background: #fff;
  padding: 10px;
  border-radius: 50%;
  box-shadow: 0 2px 4px rgba(0,0,0,0.05);
  margin-right: 15px;
}

.item-text .title {
  font-size: 16px;
  font-weight: 500;
  color: #303133;
  margin-bottom: 6px;
}

.item-text .desc {
  font-size: 13px;
  color: #909399;
}

.item-text .desc.warning {
  color: #e6a23c;
}
.settings-pagination { display: flex; justify-content: center; margin-top: 18px; }
</style>
