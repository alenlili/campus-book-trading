<template>

  <div class="cart-container">
    <el-card class="cart-card" shadow="never">
      <div class="cart-header">
        <el-radio-group v-model="activeFolder" size="large" class="folder-filters">
          <el-radio-button value="all">全部</el-radio-button>
          <el-radio-button v-for="folder in folderList" :key="folder" :value="folder">{{ folder }}</el-radio-button>
        </el-radio-group>

        <div class="header-actions">
          <el-input v-model="searchQuery" placeholder="在当前列表中搜索..." prefix-icon="Search" clearable style="width: 250px;" />
        </div>
      </div>

      <div class="cart-list" v-if="filteredList.length > 0">
        <div class="cart-item" v-for="item in favoritePageList" :key="item.id">
          <el-checkbox
              v-model="selectedIds"
              :value="item.id"
              :disabled="item.status !== 1 || item.stock <= 0 || item.sellerStatus === 1 || item.relationStatus === 3 || item.relationStatus === 4"
              class="item-checkbox"
          >
            <span style="display: none;">隐藏默认label</span>
          </el-checkbox>

          <div class="item-main" @click="goToDetail(item.bookId)">
            <el-image :src="item.coverImage" class="item-img" fit="cover" />
            <div class="item-info">
              <h3 class="item-title">{{ item.bookTitle }}</h3>
              <div class="item-tags">
                <el-tag size="small" type="info" v-if="item.folderName !== '默认收藏夹'">📁 {{ item.folderName }}</el-tag>

                <el-tag size="small" type="danger" effect="plain" v-if="item.stock <= 0 || item.status !== 1">已失效/售罄</el-tag>
                <el-tag size="small" type="info" effect="dark" v-else-if="item.sellerStatus === 1">卖家账号异常</el-tag>
                <el-tag size="small" type="info" effect="dark" v-else-if="item.relationStatus === 3 || item.relationStatus === 4">因隐私设置失效</el-tag>

                <el-tag size="small" type="success" effect="plain" v-if="item.shippingType === 0">包邮</el-tag>
                <el-tag size="small" type="primary" effect="plain" v-else-if="item.shippingType === 1">运费: ￥{{ item.freightFee }}</el-tag>
                <el-tag size="small" type="warning" effect="plain" v-else-if="item.shippingType === 2">运费待谈</el-tag>
              </div>
            </div>
          </div>
          <div class="item-delivery-area" style="width: 180px; margin-right: 15px; display: flex; flex-direction: column; justify-content: center; align-items: center; gap: 8px;">

            <div style="font-size: 12px; color: #909399; text-align: center; width: 100%; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;" :title="item.sellerProvince ? `${item.sellerProvince} ${item.sellerCity} ${item.sellerDistrict}` : '发货地未知'">
              <template v-if="item.sellerProvince">
                 {{ item.sellerProvince }} {{ item.sellerCity }} {{ item.sellerDistrict }}
              </template>
              <template v-else>
                发货地未知
              </template>
            </div>

            <div v-show="selectedIds.indexOf(item.id) !== -1">
              <el-radio-group v-if="isElectronicBook(item)" :model-value="2" size="small" disabled>
                <el-radio-button :value="2">电子书</el-radio-button>
              </el-radio-group>
              <el-radio-group v-else v-model="item.userDeliveryChoice" size="small">
                <el-radio-button :value="0" :disabled="item.deliverySupport === 1">快递</el-radio-button>
                <el-radio-button :value="1" :disabled="item.deliverySupport === 0">面交</el-radio-button>
              </el-radio-group>
            </div>

          </div>

          <div class="item-quantity" style="width: 120px; text-align: center;">
            <span v-if="isElectronicBook(item)" style="font-size: 12px; color: #67c23a;">电子书</span>
            <el-input-number v-else-if="item.sellerType === 'official'" v-model="item.quantity" :min="1" :max="item.stock" size="small" />
            <span v-else style="font-size: 12px; color: #909399;">闲置书</span>
          </div>

          <div class="item-price" style="width: 120px; text-align: right;">
            <div style="color: #f56c6c; font-size: 18px; font-weight: bold;">￥{{ item.price }}</div>
            <div v-if="item.originalPrice && item.originalPrice > item.price" style="font-size: 12px; color: #909399; text-decoration: line-through;">
              ￥{{ item.originalPrice }}
            </div>
          </div>

          <div class="item-actions">
            <el-button link type="primary" @click.stop="handleMoveFolder(item)">移入收藏夹</el-button>
            <el-button link type="danger" @click.stop="handleRemove(item.id)">移除</el-button>
          </div>
        </div>
      </div>

      <el-empty v-else description="空空如也，快去发现好书吧~" />

      <div class="cart-pagination" v-if="filteredList.length > favoritePageSize">
        <el-pagination
            background
            layout="total, prev, pager, next"
            :total="filteredList.length"
            :page-size="favoritePageSize"
            v-model:current-page="favoriteCurrentPage"
        />
      </div>

      <div class="cart-footer" v-if="filteredList.length > 0">
        <div class="footer-left">
          <el-checkbox :model-value="isAllSelected" @change="handleSelectAll" :indeterminate="isIndeterminate">全选</el-checkbox>
          <el-button link type="danger" style="margin-left: 20px;" :disabled="selectedIds.length === 0" @click="handleBatchRemove">
            批量移除
          </el-button>
        </div>

        <div class="footer-right" style="display: flex; align-items: center;">
          <div class="total-info">已选 <span class="highlight">{{ selectedIds.length }}</span> 件</div>

          <template v-if="selectedIds.length > 0">
            <div class="total-price-box" style="margin-left: 20px; text-align: right;">
              <div style="color: #f56c6c; font-size: 20px; font-weight: bold;">商品合计 ￥{{ finalTotalPrice.toFixed(2) }}</div>
              <div v-if="totalOriginalPrice > finalTotalPrice" style="font-size: 12px; color: #909399; text-decoration: line-through;">
                原价: ￥{{ totalOriginalPrice.toFixed(2) }}
              </div>
            </div>
            <el-button type="primary" size="large" class="checkout-btn" style="margin-left: 20px;" @click="handleBatchCheckout">
              结算
            </el-button>
          </template>
        </div>
      </div>

    </el-card>
    <el-dialog v-model="moveDialogVisible" title="移入收藏夹" width="400px" center>
      <div style="margin-bottom: 20px; color: #606266; font-size: 14px;">
        将 <span style="color: #409EFF; font-weight: bold;">《{{ currentMoveItem?.bookTitle }}》</span> 移至：
      </div>
      <el-select
          v-model="targetFolderInput"
          filterable
          allow-create
          default-first-option
          :filter-method="handleFolderFilter"
          @change="handleFolderChange"
          placeholder="请选择或输入新文件夹名称"
          style="width: 100%;"
      >
        <el-option v-for="folder in filteredMoveFolderOptions" :key="folder" :label="folder" :value="folder" />
      </el-select>
      <div style="font-size: 12px; color: #909399; margin-top: 8px;">
        💡 提示：在框内输入新名称并回车即可直接创建新收藏夹。
      </div>

      <template #footer>
        <el-button @click="cancelMoveFolder">取消</el-button>
        <el-button type="primary" @click="submitMoveFolder" :loading="moveLoading">确认移入</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkoutVisible" title="🛒 确认订单地址" width="500px" center destroy-on-close>
      <div style="margin-bottom: 20px;">
        <div style="font-weight: bold; margin-bottom: 10px;">选择收货地址 (仅针对需要邮寄的商品)</div>
        <el-select v-model="selectedAddressText" placeholder="请选择收货地址" style="width: 100%;" size="large">
          <el-option
              v-for="addr in myAddressList"
              :key="addr.id"
              :label="`${addr.province}${addr.city}${addr.district}${addr.detailAddress} - ${addr.receiverName}`"
              :value="`${addr.province}${addr.city}${addr.district}${addr.detailAddress} (${addr.receiverName} 收) ${addr.phone}`"
          >
            <span style="float: left; font-weight: bold;">
              <el-tag size="small" type="danger" v-if="addr.isDefault === 1" style="margin-right: 5px;">默认</el-tag>
              {{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detailAddress }}
            </span>
            <span style="float: right; color: #8492a6; font-size: 13px">
              {{ addr.receiverName }}
            </span>
          </el-option>
        </el-select>
        <div v-if="myAddressList.length === 0" style="color: #f56c6c; font-size: 12px; margin-top: 5px;">
          暂无地址，请先前往设置中心添加。
        </div>
      </div>

      <div style="background: #fafafa; padding: 15px; border-radius: 8px;">
        <div style="display: flex; justify-content: space-between; margin-bottom: 8px; color: #606266;">
          <span>商品总计：</span>
          <span>￥{{ finalTotalPrice.toFixed(2) }}</span>
        </div>
        <div style="display: flex; justify-content: space-between; margin-bottom: 12px; color: #606266;">
          <span>配送运费：</span>
          <span>￥{{ totalFreightFee.toFixed(2) }}</span>
        </div>
        <el-divider border-style="dashed" style="margin: 10px 0;" />
        <div style="display: flex; justify-content: space-between; align-items: center;">
          <span style="font-weight: bold; font-size: 16px;">最终实付：</span>
          <span style="color: #f56c6c; font-size: 24px; font-weight: bold;">￥{{ checkoutTotalAmount.toFixed(2) }}</span>
        </div>
      </div>

      <el-alert
          v-if="hasNegotiatingFreight"
          title="包含运费待谈商品，支付后请务必在私信中与卖家协商补交！"
          type="warning"
          show-icon
          :closable="false"
          style="margin-top: 15px;"
      />

      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedAddressText" @click="confirmCheckoutDialog" style="width: 150px;">
          确认下单
        </el-button>
      </template>
    </el-dialog>

    <CashierModal ref="cashierRef" @success="onPaySuccess" @timeout="onPayTimeout" />

  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { Search, FolderAdd } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { batchCreateOrder } from '@/api/order'
import { getAddressList } from '@/api/address'
import CashierModal from "@/components/CashierModal.vue";
import { useClientPagination } from '@/composables/useListWindow'

const router = useRouter()
const activeFolder = ref('all')
const searchQuery = ref('')
const selectedIds = ref([]) // 收藏记录 ID，批量操作时使用
const cartData = ref([])
const cashierRef = ref(null)
const folderSearchKeyword = ref('')

// 默认收藏夹已有固定入口。
const folderList = computed(() => {
  const folders = new Set(cartData.value.map(item => item.folderName))
  folders.delete('默认收藏夹')
  return Array.from(folders)
})

const moveFolderOptions = computed(() => ['默认收藏夹', ...folderList.value])

const filteredMoveFolderOptions = computed(() => {
  const keyword = folderSearchKeyword.value.trim().toLowerCase()
  if (!keyword) return moveFolderOptions.value
  return moveFolderOptions.value.filter(folder => folder.toLowerCase().includes(keyword))
})

const normalizeFolderName = (name) => (typeof name === 'string' ? name.trim() : '')

const isElectronicBook = (item) => Number(item?.isElectronic) === 1

const getInitialDeliveryChoice = (item) => {
  if (isElectronicBook(item)) return 2
  return item.deliverySupport === 1 ? 1 : 0
}

const filteredList = computed(() => {
  let result = cartData.value
  if (activeFolder.value !== 'all') {
    result = result.filter(item => item.folderName === activeFolder.value)
  }
  if (searchQuery.value) {
    const q = searchQuery.value.toLowerCase()
    result = result.filter(item => item.bookTitle.toLowerCase().includes(q))
  }
  return result
})

const {
  currentPage: favoriteCurrentPage,
  pageSize: favoritePageSize,
  pageList: favoritePageList,
  resetPage: resetFavoritePage
} = useClientPagination(filteredList, { pageSize: 8 })

watch([activeFolder, searchQuery], resetFavoritePage)

const selectablePageItems = computed(() => favoritePageList.value.filter(i =>
    i.status === 1 &&
    i.stock > 0 &&
    i.sellerStatus !== 1 &&
    i.relationStatus !== 3 &&
    i.relationStatus !== 4
))

const totalPrice = computed(() => {
  return cartData.value
      .filter(item => selectedIds.value.includes(item.id))
      .reduce((sum, item) => sum + Number(item.price), 0)
})

const isAllSelected = computed(() => {
  const validItems = selectablePageItems.value
  return validItems.length > 0 && validItems.every(i => selectedIds.value.includes(i.id))
})

const isIndeterminate = computed(() => {
  const pageSelectedCount = selectablePageItems.value.filter(i => selectedIds.value.includes(i.id)).length
  return pageSelectedCount > 0 && pageSelectedCount < selectablePageItems.value.length
})

onMounted(() => {
  fetchFavorites()
})

const fetchFavorites = async () => {
  try {
    const res = await request.get('/system/favorite/list')
    cartData.value = res.data.map(item => ({
      ...item,
      userDeliveryChoice: getInitialDeliveryChoice(item)
    }))
  } catch (e) {
    ElMessage.error('获取收藏列表失败')
  }
}
const handleSelectAll = (val) => {
  if (val) {
    const ids = selectablePageItems.value.map(i => i.id)
    selectedIds.value = Array.from(new Set([...selectedIds.value, ...ids]))
  } else {
    const ids = selectablePageItems.value.map(i => i.id)
    selectedIds.value = selectedIds.value.filter(id => !ids.includes(id))
  }
}

const goToDetail = (bookId) => {
  const routeUrl = router.resolve(`/book/${bookId}`)
  window.open(routeUrl.href, '_blank')
}

const moveDialogVisible = ref(false)
const currentMoveItem = ref(null)
const targetFolderInput = ref('')
const moveLoading = ref(false)

const handleMoveFolder = (item) => {
  currentMoveItem.value = item
  targetFolderInput.value = item.folderName
  folderSearchKeyword.value = ''
  moveDialogVisible.value = true
}

const cancelMoveFolder = () => {
  folderSearchKeyword.value = ''
  moveDialogVisible.value = false
}

const handleFolderFilter = (query) => {
  folderSearchKeyword.value = query
}

const handleFolderChange = (value) => {
  targetFolderInput.value = value
  folderSearchKeyword.value = ''
}

const getTargetFolderName = () => {
  const typedName = normalizeFolderName(folderSearchKeyword.value)
  const selectedName = normalizeFolderName(targetFolderInput.value)
  return typedName || selectedName
}

const submitMoveFolder = async () => {
  const folderName = getTargetFolderName()
  if (!folderName) {
    ElMessage.warning('名称不能为空')
    return
  }
  targetFolderInput.value = folderName
  moveLoading.value = true
  try {
    const payload = {
      id: currentMoveItem.value.id,
      folderName
    }
    await request.put('/system/favorite/move', payload)

    const targetItem = cartData.value.find(i => i.id === currentMoveItem.value.id)
    if (targetItem) {
      targetItem.folderName = folderName
    }

    ElMessage.success('移动成功！')
    moveDialogVisible.value = false
    folderSearchKeyword.value = ''
// 当前文件夹清空后回到全部收藏。
    if (activeFolder.value !== 'all' && filteredList.value.length === 0) {
      activeFolder.value = 'all'
    }
  } catch (e) {
    ElMessage.error('移动失败')
  } finally {
    moveLoading.value = false
  }
}

const handleRemove = async (id) => {
  try {
    await request.delete(`/system/favorite/remove/${id}`)
    ElMessage.success('已移出收藏')
    cartData.value = cartData.value.filter(item => item.id !== id)
    selectedIds.value = selectedIds.value.filter(selectedId => selectedId !== id)
    if (activeFolder.value !== 'all' && filteredList.value.length === 0) {
      activeFolder.value = 'all'
    }
  } catch (e) {}
}

const handleBatchRemove = () => {
  ElMessageBox.confirm(`确定要移除选中的 ${selectedIds.value.length} 件商品吗？`, '警告', { type: 'warning' }).then(async () => {
    try {
      const idsStr = selectedIds.value.join(',')
      await request.delete(`/system/favorite/remove/${idsStr}`)
      cartData.value = cartData.value.filter(item => !selectedIds.value.includes(item.id))
      selectedIds.value = []
      ElMessage.success('批量移除成功')
      if (activeFolder.value !== 'all' && filteredList.value.length === 0) {
        activeFolder.value = 'all'
      }
    } catch (e) {}
  }).catch(() => {})
}

const finalTotalPrice = computed(() => {
  const sum = cartData.value
      .filter(item => selectedIds.value.includes(item.id))
      .reduce((sum, item) => sum + Number(item.price) * (item.quantity || 1), 0)
  return sum
})

// 交付结果中 2 表示电子交付，配送选项中的 2 表示快递和面交均可。
const getActualDeliveryMethod = (item) => {
  if (isElectronicBook(item)) return 2
  if (item.deliverySupport === 0) return 0
  if (item.deliverySupport === 1) return 1
  return item.userDeliveryChoice
}

// 只合计快递商品的固定运费。
const totalFreightFee = computed(() => {
  return cartData.value
      .filter(item => selectedIds.value.includes(item.id))
      .reduce((sum, item) => {
        const method = getActualDeliveryMethod(item)
        if (method === 0 && item.shippingType === 1) {
          return sum + Number(item.freightFee || 0)
        }
        return sum
      }, 0)
})

const hasNegotiatingFreight = computed(() => {
  return cartData.value
      .filter(item => selectedIds.value.includes(item.id))
      .some(item => getActualDeliveryMethod(item) === 0 && item.shippingType === 2)
})

const checkoutTotalAmount = computed(() => {
  return finalTotalPrice.value + totalFreightFee.value
})

const totalOriginalPrice = computed(() => {
  return cartData.value
      .filter(item => selectedIds.value.includes(item.id))
      .reduce((sum, item) => {
        const op = item.originalPrice && item.originalPrice > item.price ? item.originalPrice : item.price;
        return sum + Number(op) * (item.quantity || 1)
      }, 0)
})

const checkoutVisible = ref(false)
const myAddressList = ref([])
const selectedAddressText = ref('')

const handleBatchCheckout = async () => {
  const selectedItems = cartData.value.filter(item => selectedIds.value.includes(item.id))
  if (selectedItems.length === 0) return

  // 只要有一件商品走快递，就需要选择收货地址。
  const needAddress = selectedItems.some(item => getActualDeliveryMethod(item) === 0)

  if (needAddress) {
    try {
      const res = await getAddressList()
      myAddressList.value = res.data
      if (res.data && res.data.length > 0) {
        const d = res.data[0]
        selectedAddressText.value = `${d.province}${d.city}${d.district}${d.detailAddress} (${d.receiverName} 收) ${d.phone}`
      } else {
        selectedAddressText.value = ''
      }
      checkoutVisible.value = true
    } catch (e) {
      ElMessage.error('获取地址列表失败')
    }
  } else {
    try {
      await ElMessageBox.confirm(`即将生成实付 ￥${checkoutTotalAmount.value.toFixed(2)} 的订单，是否继续？`, '确认下单', { type: 'info', confirmButtonText: '确认下单' })
      executeBatchPay('无需统一地址', selectedItems)
    } catch (e) { return }
  }
}

const confirmCheckoutDialog = () => {
  const selectedItems = cartData.value.filter(item => selectedIds.value.includes(item.id))
  executeBatchPay(selectedAddressText.value, selectedItems)
}

const executeBatchPay = async (finalAddress, selectedItems) => {
  const payableAmount = checkoutTotalAmount.value

  const checkoutItems = selectedItems.map(item => ({
    favoriteId: item.id,
    quantity: item.quantity ?? 1,
    deliveryMethod: getActualDeliveryMethod(item)
  }))

  try {
    const res = await batchCreateOrder({
      items: checkoutItems,
      address: finalAddress
    })

    // 一次结算可能生成多笔订单。
    const newOrderIds = res.data

    ElMessage.success('订单已成功拆分，请完成支付！')

    cartData.value = cartData.value.filter(item => !selectedIds.value.includes(item.id))
    selectedIds.value = []
    checkoutVisible.value = false

    cashierRef.value.open({
      orderIds: newOrderIds,
      amount: payableAmount,
      createTime: new Date().toISOString()
    })

  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '结算失败，部分商品可能已被抢走')
    fetchFavorites() // 下单失败后同步库存
  }
}

const onPaySuccess = () => {
  router.push({ path: '/order', query: { role: 'buyer' } })
}

const onPayTimeout = () => {
  router.push({ path: '/order', query: { role: 'buyer' } })
}

</script>

<style scoped>
.cart-container { max-width: 1100px; margin: 0 auto; padding-bottom: 80px; }
.cart-card { border-radius: 12px; min-height: 600px; position: relative; }

.cart-header { display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #ebeef5; padding-bottom: 10px; margin-bottom: 20px; }
.header-actions { display: flex; gap: 15px; }
:deep(.el-tabs__header) { margin-bottom: 0; }
:deep(.el-tabs__nav-wrap::after) { display: none; }

.cart-item { display: flex; align-items: center; padding: 20px; border: 1px solid #ebeef5; border-radius: 8px; margin-bottom: 15px; transition: all 0.3s; background: #fff; }
.cart-item:hover { box-shadow: 0 4px 12px rgba(0,0,0,0.05); border-color: #c6e2ff; }
.item-checkbox { margin-right: 20px; }

.item-main { flex: 1; display: flex; gap: 15px; cursor: pointer; }
.item-img { width: 80px; height: 100px; border-radius: 6px; background-color: #f5f7fa; }
.item-title { margin: 0 0 10px 0; font-size: 16px; color: #303133; }
.item-tags { display: flex; gap: 10px; }

.item-price { width: 150px; text-align: right; color: #f56c6c; font-size: 20px; font-weight: bold; }

.item-actions { width: 200px; display: flex; justify-content: flex-end; gap: 15px; }

.cart-footer {
  position: absolute; bottom: 0; left: 0; width: 100%; height: 70px;
  background: #fcfcfd; border-top: 1px solid #ebeef5;
  display: flex; justify-content: space-between; align-items: center;
  padding: 0 20px; box-sizing: border-box; border-radius: 0 0 12px 12px;
}
.footer-left { display: flex; align-items: center; }
.footer-right { display: flex; align-items: center; gap: 20px; }
.total-info { font-size: 14px; color: #606266; }
.highlight { color: #f56c6c; font-weight: bold; margin: 0 4px; }
.checkout-btn { width: 120px; font-weight: bold; border-radius: 20px; }
.cart-pagination { display: flex; justify-content: center; padding: 8px 0 88px; }

</style>
