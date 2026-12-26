import { shallowRef, watch } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const pending = new Set()
const changedPost = shallowRef(null)

// 同一条动态可能同时出现在列表和右侧详情中。以接口返回的选中状态更新两处。
export function usePostActions(findPost) {
  watch(changedPost, change => {
    const item = findPost(change.id)
    if (item) Object.assign(item, change.fields)
  })

  async function toggle(item, targetType, relationType, flag, counter) {
    if (!localStorage.getItem('token')) return ElMessage.warning('请先登录')
    const key = `${targetType}/${item.id}/${relationType}`
    if (pending.has(key)) return
    pending.add(key)
    try {
      const params = new URLSearchParams({ targetType, targetId: item.id, relationType })
      const { data: selected } = await request.post('/system/community-relation/action', params)
      const delta = Number(selected) - Number(!!item[flag])
      const fields = { [flag]: selected, [counter]: Math.max(0, (Number(item[counter]) || 0) + delta) }
      Object.assign(item, fields)
      if (targetType === 2) changedPost.value = { id: item.id, fields }
    } catch {
      // 请求失败时保留原状态。
    } finally {
      pending.delete(key)
    }
  }

  return {
    handleCollect: post => toggle(post, 2, 1, 'isCollected', 'collectCount'),
    handleLike: (item, type = 2) => toggle(item, type, 3, 'isLiked', 'likeCount'),
    handleDislike: (item, type = 2) => toggle(item, type, 4, 'isDisliked', 'dislikeCount')
  }
}
