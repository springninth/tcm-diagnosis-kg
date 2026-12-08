<template>
  <div class="dashboard-cloud-page">
    <!-- 医师筛选（管理员可见） -->
    <el-card v-if="userStore.isAdmin" class="filter-card">
      <div class="filter-bar">
        <span class="label">数据筛选：</span>
        <el-select
          v-model="selectedDoctor"
          placeholder="全部医师"
          clearable
          style="width: 200px"
          @change="handleDoctorChange"
        >
          <el-option
            v-for="doctor in doctorList"
            :key="doctor.username"
            :label="doctor.realName"
            :value="doctor.username"
          />
        </el-select>
        <el-tag v-if="selectedDoctor" type="primary" class="filter-tag">
          正在查看：{{ getDoctorName(selectedDoctor) }}
        </el-tag>
      </div>
    </el-card>

    <!-- 统计卡片 -->
    <div class="stats-row">
      <el-card class="stat-card" :body-style="{ padding: '20px' }">
        <div class="stat-item">
          <div class="stat-icon blue">
            <el-icon :size="32"><Calendar /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ overviewData?.todayCount || 0 }}</div>
            <div class="stat-label">今日接诊</div>
          </div>
        </div>
      </el-card>

      <el-card class="stat-card" :body-style="{ padding: '20px' }">
        <div class="stat-item">
          <div class="stat-icon green">
            <el-icon :size="32"><DocumentChecked /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ overviewData?.totalCount || 0 }}</div>
            <div class="stat-label">累计接诊</div>
          </div>
        </div>
      </el-card>

      <el-card class="stat-card" :body-style="{ padding: '20px' }">
        <div class="stat-item">
          <div class="stat-icon orange">
            <el-icon :size="32"><TrendCharts /></el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ overviewData?.avgDailyCount || 0 }}</div>
            <div class="stat-label">日均接诊</div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 图表区域 -->
    <div class="charts-row">
      <!-- 7天趋势图 -->
      <el-card class="chart-card trend-card">
        <template #header>
          <div class="card-header">
            <span>近7天接诊趋势</span>
            <el-button type="primary" link @click="refreshData">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </div>
        </template>
        <div ref="trendChartRef" class="chart-container"></div>
      </el-card>

      <!-- 证型分布饼图 -->
      <el-card class="chart-card pie-card">
        <template #header>
          <div class="card-header">
            <span>证型分布统计</span>
          </div>
        </template>
        <div ref="pieChartRef" class="chart-container"></div>
      </el-card>
    </div>

    <!-- 高频症状和最近记录 -->
    <div class="bottom-row">
      <el-card class="list-card">
        <template #header>
          <div class="card-header">
            <span>高频症状 TOP5</span>
          </div>
        </template>
        <el-table :data="overviewData?.topSymptoms || []" :show-header="false">
          <el-table-column prop="name" label="症状" />
          <el-table-column prop="count" label="次数" width="80" align="center">
            <template #default="{ row }">
              <el-tag type="primary">{{ row.count }}次</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <el-card class="list-card">
        <template #header>
          <div class="card-header">
            <span>最近接诊记录</span>
          </div>
        </template>
        <el-table :data="overviewData?.recentRecords || []" size="small">
          <el-table-column prop="patientName" label="患者" width="100" />
          <el-table-column prop="diagnosisResult" label="证型" show-overflow-tooltip />
          <el-table-column prop="createTime" label="时间" width="150">
            <template #default="{ row }">
              {{ formatTime(row.createTime) }}
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Calendar, DocumentChecked, TrendCharts, Refresh } from '@element-plus/icons-vue'
import * as echarts from 'echarts'
import { useUserStore } from '../stores/user'
import { cloudDashboardApi, userApi } from '../api'
import type { DashboardOverviewVO, TrendVO, PatternStatVO, User } from '../api'

const route = useRoute()
const userStore = useUserStore()

// 数据
const overviewData = ref<DashboardOverviewVO | null>(null)
const trendData = ref<TrendVO | null>(null)
const patternData = ref<PatternStatVO[]>([])
const doctorList = ref<User[]>([])
const selectedDoctor = ref<string>('')

// 图表
const trendChartRef = ref<HTMLElement>()
const pieChartRef = ref<HTMLElement>()
let trendChart: echarts.ECharts | null = null
let pieChart: echarts.ECharts | null = null

// 初始化医师列表
const loadDoctors = async () => {
  if (!userStore.isAdmin) return
  try {
    const doctors = await userApi.getDoctors()
    doctorList.value = doctors
  } catch (error) {
    console.error('加载医师列表失败', error)
  }
}

// 加载大屏数据
const loadDashboardData = async () => {
  try {
    const doctorName = selectedDoctor.value || undefined

    const [overview, trend, patterns] = await Promise.all([
      cloudDashboardApi.getOverview(doctorName),
      cloudDashboardApi.get7DayTrend(doctorName),
      cloudDashboardApi.getPatternStats(doctorName)
    ])

    overviewData.value = overview || { todayCount: 0, totalCount: 0, avgDailyCount: 0, topSymptoms: [], recentRecords: [] }
    trendData.value = trend || { dates: [], counts: [] }
    patternData.value = patterns || []

    // 更新图表
    nextTick(() => {
      renderTrendChart()
      renderPieChart()
    })
  } catch (error: any) {
    overviewData.value = { todayCount: 0, totalCount: 0, avgDailyCount: 0, topSymptoms: [], recentRecords: [] }
    trendData.value = { dates: [], counts: [] }
    patternData.value = []
    nextTick(() => {
      renderTrendChart()
      renderPieChart()
    })
    ElMessage.error('加载数据失败：' + error.message)
    console.error('Dashboard load error:', error)
  }
}


// 渲染趋势图
const renderTrendChart = () => {
  if (!trendChartRef.value || !trendData.value || !trendData.value.dates || !trendData.value.counts) return

  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}<br/>接诊数量: {c}人'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: trendData.value.dates.map(d => d?.slice(5) || ''), // MM-DD
      axisLabel: {
        rotate: 30
      }
    },
    yAxis: {
      type: 'value',
      minInterval: 1
    },
    series: [{
      data: trendData.value.counts,
      type: 'line',
      smooth: true,
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(64, 158, 255, 0.3)' },
          { offset: 1, color: 'rgba(64, 158, 255, 0.05)' }
        ])
      },
      itemStyle: {
        color: '#409eff'
      },
      lineStyle: {
        width: 3
      }
    }]
  }

  trendChart.setOption(option, true)
}

// 渲染饼图
const renderPieChart = () => {
  if (!pieChartRef.value) return
  if (!pieChart) {
    pieChart = echarts.init(pieChartRef.value)
  }

  // 如果没有数据，显示空状态
  if (!patternData.value || patternData.value.length === 0) {
    pieChart.setOption({
      title: {
        text: '暂无数据',
        left: 'center',
        top: 'center',
        textStyle: {
          color: '#909399',
          fontSize: 14
        }
      },
      series: []
    }, true)
    return
  }

  const pieData = patternData.value.map(item => ({
    name: item.name,
    value: item.count
  }))

  const sortedPieData = [...pieData].sort((a, b) => b.value - a.value)
  const visibleLimit = 8
  const visibleData = sortedPieData.slice(0, visibleLimit)
  const otherData = sortedPieData.slice(visibleLimit)
  const otherValue = otherData.reduce((sum, item) => sum + item.value, 0)
  const displayData = otherValue > 0
    ? [...visibleData, { name: '其他证型', value: otherValue }]
    : visibleData

  const option: echarts.EChartsOption = {
    tooltip: {
      trigger: 'axis',
      axisPointer: {
        type: 'shadow'
      },
      formatter: (params: any) => {
        const item = Array.isArray(params) ? params[0] : params
        return `${item.name}: ${item.value}例`
      }
    },
    grid: {
      left: 90,
      right: 24,
      top: 18,
      bottom: 18,
      containLabel: true
    },
    xAxis: {
      type: 'value',
      axisLabel: {
        color: '#909399'
      },
      splitLine: {
        lineStyle: {
          color: '#ebeef5'
        }
      }
    },
    yAxis: {
      type: 'category',
      data: displayData.map(item => item.name).reverse(),
      axisLabel: {
        color: '#606266',
        width: 72,
        overflow: 'truncate'
      },
      axisTick: {
        show: false
      }
    },
    series: [{
      type: 'bar',
      data: displayData.map(item => item.value).reverse(),
      barWidth: 16,
      itemStyle: {
        color: new echarts.graphic.LinearGradient(1, 0, 0, 0, [
          { offset: 0, color: '#73c0de' },
          { offset: 1, color: '#5470c6' }
        ]),
        borderRadius: [0, 8, 8, 0]
      },
      label: {
        show: true,
        position: 'right',
        color: '#606266',
        formatter: '{c}'
      }
    }]
  }

  pieChart.setOption(option, true)
}

// 刷新数据
const refreshData = () => {
  loadDashboardData()
  ElMessage.success('数据已刷新')
}

// 医师切换
const handleDoctorChange = () => {
  loadDashboardData()
}

// 获取医师名称
const getDoctorName = (username: string) => {
  const doctor = doctorList.value.find(d => d.username === username)
  return doctor?.realName || username
}

// 格式化时间
const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  const date = new Date(timeStr)
  return date.toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

// 监听路由参数变化
watch(() => route.query.doctor, (newDoctor) => {
  if (newDoctor && typeof newDoctor === 'string') {
    selectedDoctor.value = newDoctor
    loadDashboardData()
  }
}, { immediate: true })

// 窗口大小变化
const handleResize = () => {
  trendChart?.resize()
  pieChart?.resize()
}

onMounted(() => {
  loadDoctors()
  if (!route.query.doctor) {
    loadDashboardData()
  }
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  pieChart?.dispose()
})
</script>

<style scoped>
.dashboard-cloud-page {
  padding: 0;
}

.filter-card {
  margin-bottom: 20px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
}

.filter-bar .label {
  font-size: 14px;
  color: #606266;
}

.filter-tag {
  margin-left: 12px;
}

.stats-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  margin-bottom: 20px;
}

.stat-card {
  :deep(.el-card__body) {
    padding: 20px;
  }
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 16px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.stat-icon.blue {
  background: linear-gradient(135deg, #409eff 0%, #2c8cf0 100%);
}

.stat-icon.green {
  background: linear-gradient(135deg, #67c23a 0%, #5daf34 100%);
}

.stat-icon.orange {
  background: linear-gradient(135deg, #e6a23c 0%, #d4a03c 100%);
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 32px;
  font-weight: 600;
  color: #303133;
  line-height: 1;
  margin-bottom: 8px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.charts-row {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
}

.chart-card {
  min-height: 350px;
}

.pie-card {
  min-width: 0;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 16px;
  font-weight: 600;
}

.chart-container {
  height: 280px;
  min-width: 0;
}

.bottom-row {
  display: grid;
  grid-template-columns: 1fr 2fr;
  gap: 20px;
}

.list-card {
  min-height: 300px;
}

@media (max-width: 1200px) {
  .stats-row {
    grid-template-columns: 1fr;
  }

  .charts-row {
    grid-template-columns: 1fr;
  }

  .bottom-row {
    grid-template-columns: 1fr;
  }
}
</style>
