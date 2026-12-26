import { computed, ref, watch } from 'vue'

export function useClientPagination(source, options = {}) {
  const pageSize = ref(options.pageSize || 10)
  const currentPage = ref(1)

  const total = computed(() => source.value?.length || 0)
  const pageList = computed(() => {
    const start = (currentPage.value - 1) * pageSize.value
    return (source.value || []).slice(start, start + pageSize.value)
  })

  const resetPage = () => {
    currentPage.value = 1
  }

  watch([total, pageSize], () => {
    const maxPage = Math.max(1, Math.ceil(total.value / pageSize.value))
    if (currentPage.value > maxPage) currentPage.value = maxPage
  })

  return {
    currentPage,
    pageSize,
    total,
    pageList,
    resetPage
  }
}

export function useVisibleWindow(source, options = {}) {
  const initial = options.initial || 80
  const step = options.step || initial
  const fromEnd = options.fromEnd || false
  const visibleLimit = ref(initial)

  const hiddenCount = computed(() => Math.max(0, (source.value?.length || 0) - visibleLimit.value))
  const visibleList = computed(() => {
    const list = source.value || []
    if (!fromEnd) return list.slice(0, visibleLimit.value)
    return list.slice(Math.max(0, list.length - visibleLimit.value))
  })

  const showMore = () => {
    visibleLimit.value += step
  }

  const resetWindow = () => {
    visibleLimit.value = initial
  }

  return {
    visibleLimit,
    visibleList,
    hiddenCount,
    showMore,
    resetWindow
  }
}
