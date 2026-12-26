<template>
  <el-dialog v-model="visible" title="确认订单信息" width="550px" destroy-on-close class="checkout-dialog">
    <div class="checkout-header" style="text-align: center; margin-bottom: 25px; padding-bottom: 20px; border-bottom: 1px dashed #ebeef5;">
      <h2 style="color: #f56c6c; margin: 0 0 5px 0; font-size: 28px;">￥{{ checkoutTotalAmount }}</h2>
      <div style="font-size: 13px; color: #e6a23c; margin-bottom: 12px; font-weight: bold;">
        {{ checkoutFreightTip }}
      </div>
      <div v-if="extMsgId" style="font-size: 13px; color: #e6a23c; background: #fdf6ec; padding: 4px 10px; border-radius: 12px; border: 1px solid #f3d19e; display: inline-block;">
        <el-icon><Discount /></el-icon> 正在使用专属特价购买: 《{{ bookInfo?.title }}》
      </div>
      <span v-else style="font-size: 13px; color: #909399; background: #f4f4f5; padding: 4px 10px; border-radius: 12px;">
        正在购买: 《{{ bookInfo?.title }}》
      </span>
    </div>

    <el-form :model="orderForm" label-width="90px" label-position="left">
      <template v-if="isElectronic">
        <el-alert
            title="虚拟资料 / 电子书"
            type="success"
            description="付款后可在电子书库查看。"
            show-icon
            :closable="false"
            style="margin-bottom: 20px;"
        />
      </template>
      <template v-else>
        <el-alert
            v-if="bookInfo?.shippingType === 2 && currentDeliveryMethod === 0"
            title="运费另议，请先联系卖家"
            type="warning"
            show-icon
            :closable="false"
            style="margin-bottom: 15px;"
        />

        <el-form-item label="交付方式" required>
          <el-radio-group v-model="orderForm.deliveryMethod" v-if="bookInfo?.deliverySupport === 2">
            <el-radio :value="0">快递包裹</el-radio>
            <el-radio :value="1">线下当面交易</el-radio>
          </el-radio-group>
          <div v-else-if="bookInfo?.deliverySupport === 0">
            <el-tag type="primary" effect="dark">仅支持快递邮寄</el-tag>
            <span v-if="isOfficial" style="margin-left: 10px; font-size: 12px; color: #f56c6c;">(官方商家专供)</span>
          </div>
          <div v-else-if="bookInfo?.deliverySupport === 1">
            <el-tag type="warning" effect="dark">仅支持同城面交</el-tag>
          </div>
        </el-form-item>

        <el-form-item label="收货地址" required v-if="currentDeliveryMethod === 0">
          <el-select
              v-model="orderForm.address"
              placeholder="请选择收货地址"
              style="width: 100%;"
              size="large"
          >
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
                {{ addr.receiverName }} {{ addr.phone }}
              </span>
            </el-option>
          </el-select>
          <div v-if="myAddressList.length === 0" style="font-size: 12px; color: #f56c6c; margin-top: 5px;">
            <el-icon><Warning /></el-icon> 您还没有设置收货地址，请先前往设置中心添加。
          </div>
        </el-form-item>
      </template>

      <el-form-item label="订单备注" v-if="!isOfficial">
        <el-input
            v-model="orderForm.remark"
            type="textarea"
            placeholder="选填：对卖家说点什么..."
            maxlength="100"
            show-word-limit
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false" size="large">取 消</el-button>
      <el-button type="primary" @click="submitOrder" :loading="orderLoading" size="large" style="width: 140px; font-weight: bold;">
        确认并支付
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {Discount, Warning} from '@element-plus/icons-vue'
import request from '@/utils/request'
import { getAddressList } from '@/api/address'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  bookInfo: { type: Object, required: true },
  extMsgId: { type: [String, Number], default: null } // 用于接收专属特价卡的消息ID
})

const emit = defineEmits(['update:modelValue', 'success'])

// 双向绑定 Dialog 状态
const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val)
})

const orderLoading = ref(false)
const myAddressList = ref([])
const orderForm = ref({ deliveryMethod: null, remark: '', address: '' })

// 派生状态
const isElectronic = computed(() => props.bookInfo?.isElectronic === 1)
const isOfficial = computed(() => props.bookInfo?.sellerType === 'official')

const currentDeliveryMethod = computed(() => {
  if (isElectronic.value) return null
  if (props.bookInfo?.deliverySupport === 0) return 0
  if (props.bookInfo?.deliverySupport === 1) return 1
  return orderForm.value.deliveryMethod
})

const checkoutTotalAmount = computed(() => {
  const basePrice = Number(props.bookInfo?.price) || 0
  if (isElectronic.value || currentDeliveryMethod.value === 1) return basePrice.toFixed(2)
  if (props.bookInfo?.shippingType === 1) return (basePrice + (Number(props.bookInfo.freightFee) || 0)).toFixed(2)
  return basePrice.toFixed(2)
})

const checkoutFreightTip = computed(() => {
  if (isElectronic.value) return '电子交付'
  if (currentDeliveryMethod.value === 1) return '同城面交'
  if (props.bookInfo?.shippingType === 0) return '包邮'
  if (props.bookInfo?.shippingType === 1) return `含商品 ￥${props.bookInfo.price} + 运费 ￥${props.bookInfo.freightFee}`
  if (props.bookInfo?.shippingType === 2) return `仅商品 ￥${props.bookInfo.price} (运费待协商补交)`
  return ''
})

// 拉取地址
const fetchMyAddresses = async () => {
  try {
    const res = await getAddressList()
    myAddressList.value = res.data
    if (res.data && res.data.length > 0) {
      const defaultAddr = res.data[0]
      orderForm.value.address = `${defaultAddr.province}${defaultAddr.city}${defaultAddr.district}${defaultAddr.detailAddress} (${defaultAddr.receiverName} 收) ${defaultAddr.phone}`
    }
  } catch (e) {
    console.warn("获取地址失败")
  }
}

// 每次打开弹窗时初始化数据
watch(visible, (val) => {
  if (val && props.bookInfo) {
    orderForm.value = {
      deliveryMethod: props.bookInfo.deliverySupport === 2 ? 0 : props.bookInfo.deliverySupport,
      remark: '',
      address: ''
    }
    if (!isElectronic.value) fetchMyAddresses()
  }
})

// 提交订单逻辑
const submitOrder = async () => {
  if (!isElectronic.value && currentDeliveryMethod.value === 0 && !orderForm.value.address?.trim()) {
    return ElMessage.warning('请填写收货地址')
  }

  orderLoading.value = true
  try {
    const payload = {
      bookId: props.bookInfo.id,
      deliveryMethod: currentDeliveryMethod.value,
      address: orderForm.value.address,
      remark: orderForm.value.remark
    }
    // 特价凭消息编号核销，收银台以服务端返回的金额为准。
    if (props.extMsgId) {
      payload.extMsgId = props.extMsgId
    }
    // 生成订单
    const res = await request.post('/system/order/create', payload)
    const newOrderId = res.data

    ElMessage.success('下单成功')
    visible.value = false

    emit('success', {
      orderId: newOrderId,
      amount: checkoutTotalAmount.value
    })

  } catch (e) {
    ElMessage.error(e.response?.data?.msg || '下单失败')
  } finally {
    orderLoading.value = false
  }
}
</script>
