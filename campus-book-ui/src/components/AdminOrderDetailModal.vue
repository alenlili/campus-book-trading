<template>
  <el-dialog v-model="visible" title="🔍 订单全要素审计" width="800px" destroy-on-close>
    <div v-if="loading" v-loading="loading" style="height: 300px;"></div>
    <div v-else-if="data" class="admin-detail-content">

      <el-card shadow="never" class="info-section">
        <template #header><div class="section-title">交易生命周期</div></template>
        <el-steps :active="currentStep" align-center finish-status="success" size="small">
          <el-step title="下单" :description="data.order.createTime" />
          <el-step title="支付" :description="data.order.payTime || '未完成'" />
          <el-step title="发货/打卡" :description="data.order.sendTime || '未开始'" />
          <el-step title="完成" :description="data.order.finishTime || '未结束'" />
        </el-steps>
      </el-card>

      <el-row :gutter="20" style="margin-top: 20px;">
        <el-col :span="12">
          <el-card shadow="never" class="info-section user-compare">
            <template #header><div class="section-title">交易主体溯源</div></template>
            <div class="user-item">
              <el-tag size="small">买家</el-tag>
              <div class="u-info">
                <b>{{ data.buyer?.nickname }}</b>
                <span class="uid">UID: {{ 10000 + data.buyer?.id }}</span>
                <span class="phone">Tel: {{ data.buyer?.phone || '未绑定' }}</span>
              </div>
            </div>
            <el-divider />
            <div class="user-item">
              <el-tag size="small" type="success">卖家</el-tag>
              <div class="u-info">
                <b>{{ data.seller?.nickname }}</b>
                <span class="uid">UID: {{ 10000 + data.seller?.id }}</span>
                <span class="phone">Tel: {{ data.seller?.phone || '未绑定' }}</span>
              </div>
            </div>
          </el-card>
        </el-col>

        <el-col :span="12">
          <el-card shadow="never" class="info-section">
            <template #header><div class="section-title">财务与对账</div></template>
            <div class="finance-list">
              <div class="f-row"><span>书籍原价</span><span>￥{{ data.order.originalAmount }}</span></div>
              <div class="f-row"><span>购买数量</span><span>× {{ data.order.stockQuantity || 1 }}</span></div>
              <div class="f-row">
                <span>运费支出</span>
                <span>
                  ￥{{ data.order.freightFee }}
                  <el-tag v-if="data.order.freightStatus === 1" size="small" type="warning" effect="plain">待补交</el-tag>
                </span>
              </div>
              <el-divider />
              <div class="f-row total"><span>订单金额</span><span class="price">￥{{ data.order.totalAmount }}</span></div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never" style="margin-top: 20px;">
        <template #header><div class="section-title">履约存证</div></template>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="交付方式">
            <el-tag size="small" :type="deliveryTagType">{{ deliveryText }}</el-tag>
          </el-descriptions-item>

          <template v-if="data.order.deliveryMethod === 0">
            <el-descriptions-item label="收货地址">{{ data.order.address }}</el-descriptions-item>
            <el-descriptions-item label="物流单号">
              <b style="color: #409EFF;">{{ data.order.trackingNumber || '尚未发货' }}</b>
            </el-descriptions-item>
          </template>

          <template v-else-if="data.order.deliveryMethod === 1">
            <el-descriptions-item label="约定地点/备注">{{ data.order.address || '未填写备注' }}</el-descriptions-item>
          </template>

          <template v-else>
            <el-descriptions-item label="资源地址">
              <el-link v-if="data.book?.id" type="primary" @click="readEbook(data.book.id, data.book.title)">查看电子资料</el-link>
            </el-descriptions-item>
          </template>

          <el-descriptions-item label="买家留言">{{ data.order.remark || '无' }}</el-descriptions-item>

          <el-descriptions-item label="异常存证" v-if="data.order.orderStatus === 3">
            <el-alert :title="'取消原因：' + data.order.cancelReason" type="error" :closable="false" />
          </el-descriptions-item>
        </el-descriptions>
      </el-card>
    </div>
  </el-dialog>
</template>

<script setup>
import { readEbook } from '@/utils/ebook'
import { ref, computed } from 'vue'
import request from '@/utils/request'

const visible = ref(false)
const loading = ref(false)
const data = ref(null)

const open = async (id) => {
  visible.value = true
  loading.value = true
  try {
    const res = await request.get(`/system/admin/order/detail/${id}`)
    data.value = res.data
  } finally {
    loading.value = false
  }
}

const currentStep = computed(() => {
  if (!data.value) return 0
  const o = data.value.order
  if (o.orderStatus === 3) return 0
  if (o.finishTime) return 4
  if (o.sendTime) return 3
  if (o.payTime) return 2
  return 1
})

const deliveryText = computed(() => {
  const m = data.value?.order.deliveryMethod
  return m === 0 ? '快递包裹' : (m === 1 ? '同城面交' : '虚拟资料')
})

const deliveryTagType = computed(() => {
  const m = data.value?.order.deliveryMethod
  return m === 0 ? 'primary' : (m === 1 ? 'warning' : 'success')
})

defineExpose({ open })
</script>

<style scoped>
.section-title { font-weight: bold; font-size: 14px; }
.user-item { display: flex; align-items: flex-start; gap: 12px; }
.u-info { display: flex; flex-direction: column; font-size: 13px; gap: 4px; }
.uid, .phone { color: #909399; font-family: monospace; font-size: 12px; }
.finance-list .f-row { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 8px; color: #606266; }
.f-row.total { font-weight: bold; color: #303133; font-size: 15px; }
.price { color: #f56c6c; }
.minus { color: #ff9900; }
</style>
