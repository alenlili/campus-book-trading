<template>
  <div class="dashboard-container">
    <el-row :gutter="20" class="stat-row">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">全站注册用户</div>
          <div class="stat-value" style="color: #409EFF;">{{ stats.totalUsers }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">流转书籍总数</div>
          <div class="stat-value" style="color: #67C23A;">{{ stats.totalBooks }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">累计交易订单</div>
          <div class="stat-value" style="color: #E6A23C;">{{ stats.totalOrders }}</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">平台总交易额(元)</div>
          <div class="stat-value" style="color: #F56C6C;">￥{{ stats.totalRevenue }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="16">
        <el-card shadow="never">
          <div ref="trendChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card shadow="never" style="margin-bottom: 20px;">
          <div ref="genderChartRef" style="height: 155px;"></div>
        </el-card>
        <el-card shadow="never">
          <div ref="bookTypeChartRef" style="height: 155px;"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>

  <el-row :gutter="20" class="chart-row" style="margin-top: 20px;">
    <el-col :span="12">
      <el-card shadow="never">
        <div ref="provinceChartRef" style="height: 300px;"></div>
      </el-card>
    </el-col>
    <el-col :span="12">
      <el-card shadow="never">
        <div ref="schoolChartRef" style="height: 300px;"></div>
      </el-card>
    </el-col>
  </el-row>

</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'
import echarts from '@/utils/charts'
import request from '@/utils/request'

const stats = ref({
  totalUsers: 0,
  totalBooks: 0,
  totalOrders: 0,
  totalRevenue: 0
})

const trendChartRef = ref(null)
const genderChartRef = ref(null)
const bookTypeChartRef = ref(null)
const provinceChartRef = ref(null)
const schoolChartRef = ref(null)

// 保留实例，供窗口缩放和组件卸载时使用。
let trendChart = null
let genderChart = null
let bookTypeChart = null
let provinceChart = null
let schoolChart = null

const fetchDashboardData = async () => {
  try {
    const res = await request.get('/system/admin/dashboard/stats')
    const data = res.data

    stats.value.totalUsers = data.totalUsers
    stats.value.totalBooks = data.totalBooks
    stats.value.totalOrders = data.totalOrders
    stats.value.totalRevenue = data.totalRevenue

    initProvinceChart(data.provinceData)
    initSchoolChart(data.schoolData)
    initTrendChart(data.trendData)
    initGenderChart(data.genderData)
    initBookTypeChart(data.bookTypeData)
  } catch (error) {
    console.warn('商品列表加载失败')
  }
}

const initTrendChart = (trendData) => {
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    title: { text: '近7天交易活跃度趋势', textStyle: { fontSize: 16 } },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: trendData.categories, boundaryGap: false },
    yAxis: { type: 'value' },
    series: [{
      data: trendData.series,
      type: 'line',
      smooth: true,
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(64,158,255,0.5)' },
          { offset: 1, color: 'rgba(64,158,255,0.1)' }
        ])
      },
      itemStyle: { color: '#409EFF' }
    }]
  })
}

const initGenderChart = (genderData) => {
  genderChart = echarts.init(genderChartRef.value)
  genderChart.setOption({
    title: { text: '用户画像分布', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    series: [{
      type: 'pie',
      radius: ['40%', '70%'],
      center: ['50%', '55%'],
      data: genderData,
      emphasis: {
        itemStyle: { shadowBlur: 10, shadowOffsetX: 0, shadowColor: 'rgba(0, 0, 0, 0.5)' }
      }
    }]
  })
}

const initBookTypeChart = (bookData) => {
  bookTypeChart = echarts.init(bookTypeChartRef.value)
  bookTypeChart.setOption({
    title: { text: '上架资产结构', textStyle: { fontSize: 14 } },
    tooltip: { trigger: 'item' },
    color: ['#67C23A', '#E6A23C'],
    series: [{
      type: 'pie',
      radius: '65%',
      center: ['50%', '55%'],
      data: bookData
    }]
  })
}

const initProvinceChart = (provinceData) => {
  provinceChart = echarts.init(provinceChartRef.value)
  provinceChart.setOption({
    title: { text: '用户省份分布 (默认地址)', left: 'center' },
    tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
    legend: { orient: 'vertical', left: 'left' },
    series: [{
      type: 'pie',
      radius: '60%',
      data: provinceData,
      emphasis: {
        itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0, 0, 0, 0.5)' }
      }
    }]
  })
}

const initSchoolChart = (schoolData) => {
  schoolChart = echarts.init(schoolChartRef.value)
  const names = schoolData.map(item => item.school || '未知院校')
  const values = schoolData.map(item => item.value)

  schoolChart.setOption({
    title: { text: '入驻院校热度排行 (Top 5)', left: 'center' },
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: names, axisLabel: { interval: 0, rotate: 30 } },
    yAxis: { type: 'value' },
    series: [{
      name: '用户数',
      type: 'bar',
      barWidth: '40%',
      data: values,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#83bff6' },
          { offset: 0.5, color: '#188df0' },
          { offset: 1, color: '#188df0' }
        ])
      }
    }]
  })
}

const handleResize = () => {
  if (trendChart) trendChart.resize()
  if (genderChart) genderChart.resize()
  if (bookTypeChart) bookTypeChart.resize()
}

onMounted(() => {
  fetchDashboardData()
  window.addEventListener('resize', handleResize)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  if (trendChart) trendChart.dispose()
  if (genderChart) genderChart.dispose()
  if (bookTypeChart) bookTypeChart.dispose()
})
</script>

<style scoped>
.dashboard-container {
  padding: 10px;
}
.stat-row {
  margin-bottom: 20px;
}
.stat-card {
  text-align: center;
  border-radius: 8px;
}
.stat-title {
  color: #909399;
  font-size: 14px;
  margin-bottom: 10px;
}
.stat-value {
  font-size: 28px;
  font-weight: bold;
}
.chart-row {
  margin-top: 10px;
}
</style>
