<template>
  <div class="seller-dashboard-container">
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-header">
            <span class="stat-title">在售商品数</span>
            <el-tag size="small" type="primary" effect="light">件</el-tag>
          </div>
          <div class="stat-value primary-color">{{ stats.onlineBooks || 0 }}</div>
          <div class="stat-footer">
            <span class="text-muted">已下架/封锁：{{ stats.offlineBooks || 0 }} 件</span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-header">
            <span class="stat-title">待处理发货</span>
            <el-tag size="small" type="warning" effect="light">急</el-tag>
          </div>
          <div class="stat-value warning-color">{{ stats.pendingShipOrders || 0 }}</div>
          <div class="stat-footer">
            <span class="text-muted">请尽快安排物流或面交</span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-header">
            <span class="stat-title">累计成交单量</span>
            <el-tag size="small" type="success" effect="light">单</el-tag>
          </div>
          <div class="stat-value success-color">{{ stats.completedOrders || 0 }}</div>
          <div class="stat-footer">
            <span class="text-muted">历史所有已完成订单</span>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-header">
            <span class="stat-title">累计总营收</span>
            <el-tag size="small" type="danger" effect="light">元</el-tag>
          </div>
          <div class="stat-value danger-color">￥{{ stats.totalRevenue || '0.00' }}</div>
          <div class="stat-footer">
            <span class="text-muted">仅统计已支付/已完成金额</span>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>近7天营收趋势</span>
            </div>
          </template>
          <div ref="trendChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>店铺资产分布</span>
            </div>
          </template>
          <div ref="bookPieChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount, nextTick } from 'vue'
import echarts from '@/utils/charts'
import request from '@/utils/request'
import { ElMessage } from 'element-plus'

const stats = ref({
  onlineBooks: 0,
  offlineBooks: 0,
  pendingShipOrders: 0,
  completedOrders: 0,
  totalRevenue: 0
})

const trendChartRef = ref(null)
const bookPieChartRef = ref(null)

let trendChart = null
let bookPieChart = null

const fetchDashboardData = async () => {
  try {
    const res = await request.get('/system/seller/dashboard/stats')
    if (res.code === 200) {
      stats.value = res.data

      // 等图表容器完成布局后再初始化。
      await nextTick()
      initTrendChart(res.data.trendData)
      initBookPieChart(res.data.onlineBooks, res.data.offlineBooks)
    }
  } catch (error) {
    console.warn('经营数据拉取失败:')
  }
}

const initTrendChart = (trendData) => {
  if (!trendChartRef.value || !trendData) return
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: {
      trigger: 'axis',
      formatter: '{b} <br/>营收: ￥{c}'
    },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trendData.categories
    },
    yAxis: { type: 'value' },
    series: [{
      name: '营业额',
      type: 'line',
      smooth: true,
      data: trendData.series,
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(230,162,60,0.5)' },
          { offset: 1, color: 'rgba(230,162,60,0.1)' }
        ])
      },
      itemStyle: { color: '#E6A23C' }
    }]
  })
}

const initBookPieChart = (onlineCount, offlineCount) => {
  if (!bookPieChartRef.value) return
  bookPieChart = echarts.init(bookPieChartRef.value)
  bookPieChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { top: '5%', left: 'center' },
    color: ['#67C23A', '#909399'],
    series: [
      {
        name: '商品状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: { show: false, position: 'center' },
        emphasis: {
          label: { show: true, fontSize: 18, fontWeight: 'bold' }
        },
        labelLine: { show: false },
        data: [
          { value: onlineCount || 0, name: '营业中商品' },
          { value: offlineCount || 0, name: '下架/封锁商品' }
        ]
      }
    ]
  })
}

const handleResize = () => {
  if (trendChart) trendChart.resize()
  if (bookPieChart) bookPieChart.resize()
}

onMounted(() => {
  fetchDashboardData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (trendChart) trendChart.dispose()
  if (bookPieChart) bookPieChart.dispose()
})
</script>

<style scoped>
.seller-dashboard-container {
  min-height: 100%;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  height: 130px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
}

.stat-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #606266;
  font-size: 14px;
}

.stat-value {
  font-size: 28px;
  font-weight: bold;
  margin: 10px 0;
  font-family: monospace;
}

.stat-footer {
  font-size: 12px;
  color: #909399;
  border-top: 1px solid #ebeef5;
  padding-top: 8px;
  margin-top: auto;
}

.primary-color { color: #409EFF; }
.warning-color { color: #E6A23C; }
.success-color { color: #67C23A; }
.danger-color { color: #F56C6C; }

.card-header {
  font-weight: bold;
  color: #303133;
}
</style>
