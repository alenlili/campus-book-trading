import { ElMessage, ElMessageBox } from 'element-plus'

export async function readEbook(id, title) {
  const token = localStorage.getItem('token')
  if (!token) return ElMessage.warning('请先登录')
  try {
    const response = await fetch(`/system/file/ebook/${id}`, { headers: { Authorization: `Bearer ${token}` } })
    if (!response.ok) throw new Error('暂无可下载的资料，请检查订单或联系卖家')
    if (response.headers.get('content-type')?.includes('application/json')) {
      const { code, data, msg } = await response.json()
      if (code !== 200) throw new Error(msg)
      await ElMessageBox.alert(data, title || '电子资料', {
        confirmButtonText: '复制资料信息',
        callback: async action => {
          if (action !== 'confirm') return
          try {
            await navigator.clipboard.writeText(data)
            ElMessage.success('已复制')
          } catch { ElMessage.info('浏览器不支持自动复制，请手动选中资料信息') }
        }
      })
      return
    }
    const suffix = response.headers.get('content-disposition')?.match(/\.([a-z0-9]+)"?$/i)?.[1] || 'bin'
    const url = URL.createObjectURL(await response.blob())
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = `${title || '电子书'}.${suffix}`
    anchor.click()
    setTimeout(() => URL.revokeObjectURL(url), 30000)
  } catch (error) {
    ElMessage.error(error.message || '下载失败，请稍后再试')
  }
}
