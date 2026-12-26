import axios from 'axios'
import { ElMessage } from 'element-plus'
import { clearAuthSession } from './auth'

const service = axios.create({ timeout: 12000 })

service.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

function rejectResponse(response, error) {
  const result = response?.data
  const code = result?.code || response?.status
  const token = localStorage.getItem('token')
  // 切换账号前发出的请求可能最后返回，不能据此清除新会话。
  if (code === 401 && token && response.config.headers.Authorization === `Bearer ${token}`) {
    clearAuthSession()
    window.dispatchEvent(new Event('auth-cleared'))
  }
  const message = result?.msg || (code === 413 ? '文件过大' : '请求失败，请稍后重试')
  ElMessage.error(message)
  return Promise.reject(error || new Error(message))
}

service.interceptors.response.use(
  response => response.data?.code === 200 ? response.data : rejectResponse(response),
  error => rejectResponse(error.response, error)
)

export default service
