import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'
import { schoolOptions as schools } from '@/assets/data/schools'

const sites = ref([])
let loading

export function useSites() {
  onMounted(async () => {
    loading ||= request.get('/system/user/sites').then(({ data }) => { sites.value = data })
      .catch(() => { loading = null })
    await loading
  })
  const schoolOptions = computed(() => sites.value.length
    ? [...new Set(sites.value.map(s => s.school))].map(value => ({ value, label: value }))
    : schools)
  function campuses(school) {
    return sites.value.filter(s => s.school === school && s.campus).map(s => s.campus)
  }
  return { schoolOptions, campuses, sites }
}
