export function buildUserSession(authData = {}) {
  const { token, ...userInfo } = authData
  userInfo.userId = authData.userId || authData.id
  return userInfo
}

export function saveAuthSession(authData = {}) {
  if (authData.token) {
    localStorage.setItem('token', authData.token)
  }
  const userInfo = buildUserSession(authData)
  localStorage.setItem('userInfo', JSON.stringify(userInfo))
  window.dispatchEvent(new Event('auth-saved'))
  return userInfo
}

export function clearAuthSession() {
  localStorage.removeItem('token')
  localStorage.removeItem('userInfo')
}

export function getStoredUserType() {
  const userInfoStr = localStorage.getItem('userInfo')
  if (!userInfoStr) return null
  try {
    return Number(JSON.parse(userInfoStr).userType)
  } catch (e) {
    return null
  }
}

export function sessionInfo() {
  try { return JSON.parse(localStorage.getItem('userInfo') || '{}') || {} }
  catch { return {} }
}

export function canVisit(path, info = sessionInfo()) {
  const [, area, section] = path.split('/')
  const type = Number(info.userType)
  if ((area === 'admin' && type !== 2) || (area === 'seller' && type !== 1)) return false
  if (!info.memberId) return true
  return ['admin', 'seller'].includes(area) && info.permissions?.includes(section)
}

export function firstPage(info = sessionInfo()) {
  const area = Number(info.userType) === 2 ? 'admin' : 'seller'
  const section = info.memberId ? info.permissions?.[0] : 'dashboard'
  return `/${area}/${section || 'dashboard'}${section === 'config' ? '/announcement' : ''}`
}

export async function logout() {
  const token = localStorage.getItem('token')
  clearAuthSession()
  window.dispatchEvent(new Event('auth-cleared'))
  if (token) {
    try {
      await fetch('/system/user/logout', {
        method: 'POST', headers: { Authorization: `Bearer ${token}` }, keepalive: true
      })
    } catch {
      // 网络中断时本机仍需退出，服务器会话按原期限过期。
    }
  }
}
