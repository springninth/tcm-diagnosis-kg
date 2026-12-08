<template>
  <div class="patient-dashboard">
    <!-- 患者身份标识 -->
    <div class="patient-header">
      <div class="viewer-info">
        <el-tag type="primary" size="large" effect="dark">
          <el-icon><User /></el-icon>
          {{ userStore.realName || userStore.username || '未知用户' }}
          （{{ userStore.isAdmin ? '系统管理员' : '医师' }}）
        </el-tag>
        <el-divider direction="vertical" />
        <span class="viewing-label">正在查看患者：</span>
        <el-tag type="success" size="large" effect="dark">
          {{ currentPatient?.name || '未知患者' }}
        </el-tag>
        <span v-if="currentPatient?.idCard" class="id-card">
          身份证号：{{ currentPatient.idCard }}
        </span>
      </div>
      <div class="header-actions">
        <el-tag v-if="isPatientView" type="warning" size="large">
          患者视图 - 仅查看自己的数据
        </el-tag>
        <el-button 
          v-if="!isPatientView" 
          type="warning" 
          @click="generateMockDataForPatient"
          :loading="generatingMock"
        >
          <el-icon><DataLine /></el-icon>
          生成30天模拟数据
        </el-button>
        <el-button v-if="!isPatientView" @click="backToDoctorView">
          <el-icon><ArrowLeft /></el-icon>
          返回患者列表
        </el-button>
      </div>
    </div>

    <!-- 统计概览 -->
    <OverviewCards :data="overview" />

    <!-- 主内容区 -->
    <div class="dashboard-grid">
      <!-- 左侧：今日打卡 -->
      <div class="left-sidebar">
        <SymptomSelector
          :patient-name="currentPatient?.name"
          @check-in="handleCheckIn"
        />
      </div>

      <!-- 中间：趋势和统计 -->
      <div class="center-content">
        <div class="trend-section">
          <HealthTrendChart :data="trendData" />
        </div>
        <div class="stats-section">
          <FrequencyStats :data="overview" />
        </div>
      </div>

      <!-- 右侧：AI建议和知识图谱 -->
      <div class="right-sidebar">
        <div class="intervention-wrapper">
          <AIInterventionCard :advice="intervention" />
        </div>
        <div class="graph-wrapper">
          <div class="graph-header">
            <span class="title">
              <el-icon><Share /></el-icon>
              今日病机演变拓扑图
            </span>
          </div>
          <div class="graph-content">
            <KnowledgeGraphView :graph="knowledgeGraph" />
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, ArrowLeft, Share, DataLine } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'

import SymptomSelector from '../components/SymptomSelector.vue'
import KnowledgeGraphView from '../components/KnowledgeGraphView.vue'
import HealthTrendChart from '../components/HealthTrendChart.vue'
import FrequencyStats from '../components/FrequencyStats.vue'
import AIInterventionCard from '../components/AIInterventionCard.vue'
import OverviewCards from '../components/OverviewCards.vue'

import { dashboardApi, graphApi } from '../api'
import type { TrendData, DashboardOverview, InterventionAdvice, HealthLogEntry, KnowledgeGraph } from '../api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 当前患者信息（如果是医生查看，从路由参数获取；如果是患者自己，从登录信息获取）
const currentPatient = ref<{ name: string; idCard?: string } | null>(null)
const isPatientView = ref(false)

// 数据
const trendData = ref<TrendData | null>(null)
const overview = ref<DashboardOverview | null>(null)
const intervention = ref<InterventionAdvice | null>(null)
const todayEntry = ref<HealthLogEntry | null>(null)
const knowledgeGraph = ref<KnowledgeGraph | null>(null)

const loadingTrend = ref(false)
const loadingOverview = ref(false)
const loadingIntervention = ref(false)
const generatingMock = ref(false)

// 加载所有数据
const loadAllData = async () => {
  await Promise.all([
    loadTrendData(),
    loadOverview(),
    loadIntervention(),
    loadTodayEntry()
  ])
}

// 加载趋势数据
const loadTrendData = async () => {
  loadingTrend.value = true
  try {
    const patientName = currentPatient.value?.name
    const data = await dashboardApi.get30DayTrend(patientName)
    console.log('趋势数据加载成功:', data)
    trendData.value = data
  } catch (error: any) {
    console.error('加载趋势数据失败:', error)
    ElMessage.error('加载趋势数据失败: ' + (error.message || '未知错误'))
  } finally {
    loadingTrend.value = false
  }
}

// 加载概览数据
const loadOverview = async () => {
  loadingOverview.value = true
  try {
    const patientName = currentPatient.value?.name
    overview.value = await dashboardApi.getOverview(patientName)
  } catch (error: any) {
    ElMessage.error('加载概览数据失败')
  } finally {
    loadingOverview.value = false
  }
}

// 加载干预建议
const loadIntervention = async () => {
  loadingIntervention.value = true
  try {
    const patientName = currentPatient.value?.name
    intervention.value = await dashboardApi.getTodayIntervention(patientName)
  } catch (error: any) {
    console.log('今日未打卡或获取建议失败')
  } finally {
    loadingIntervention.value = false
  }
}

// 加载今日打卡记录和知识图谱
const loadTodayEntry = async () => {
  try {
    const patientName = currentPatient.value?.name
    todayEntry.value = await dashboardApi.getTodayEntry(patientName)
    if (todayEntry.value?.symptoms?.length) {
      const graph = await graphApi.getSubgraph(todayEntry.value.symptoms)
      knowledgeGraph.value = graph
    }
  } catch (error) {
    todayEntry.value = null
    knowledgeGraph.value = null
  }
}

// 打卡处理 - SymptomSelector 内部已调用 API，这里只需刷新数据
const handleCheckIn = async (_result: any) => {
  ElMessage.success('打卡成功')
  // 刷新数据
  await loadAllData()
}

// 返回医生视图
const backToDoctorView = () => {
  router.push('/clinical/monitor')
}

// 为当前患者生成30天模拟数据
const generateMockDataForPatient = async () => {
  if (!currentPatient.value?.name) {
    ElMessage.warning('无法获取患者信息')
    return
  }
  
  generatingMock.value = true
  try {
    // 调用后端接口为当前患者生成模拟数据
    await dashboardApi.resetMockData(currentPatient.value.name)
    ElMessage.success(`已为 ${currentPatient.value.name} 生成30天模拟数据`)
    // 刷新数据
    await loadAllData()
  } catch (error: any) {
    ElMessage.error('生成模拟失败: ' + error.message)
  } finally {
    generatingMock.value = false
  }
}

// 初始化
onMounted(() => {
  // 先初始化用户信息
  userStore.initUser()
  
  // 从路由参数获取患者信息（如果是医生查看特定患者）
  // patientName 是通过 route params 传递的
  const patientName = route.params.patientName as string
  const patientId = route.query.patientId as string

  if (patientName && patientName !== 'undefined') {
    // 医生查看特定患者
    currentPatient.value = { name: patientName, idCard: patientId }
    isPatientView.value = false
  } else if (userStore.realName) {
    // 当前登录用户查看自己
    currentPatient.value = { name: userStore.realName }
    isPatientView.value = true
  } else {
    // 默认患者
    currentPatient.value = { name: '当前患者' }
    isPatientView.value = true
  }

  // 确保 patient 设置完成后再加载数据
  loadAllData()
})
</script>

<style scoped>
.patient-dashboard {
  min-height: 100vh;
  background: linear-gradient(135deg, #0a0e27 0%, #1a1f4b 100%);
  padding: 20px;
  color: #e0e0e0;
}

.patient-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  padding: 16px 20px;
  background: rgba(255, 255, 255, 0.05);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.2);
}

.viewer-info {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.viewing-label {
  color: #909399;
  font-size: 14px;
}

.id-card {
  color: #606266;
  font-size: 13px;
  margin-left: 8px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.dashboard-grid {
  display: grid;
  grid-template-columns: 320px 1fr 380px;
  gap: 20px;
  min-height: calc(100vh - 200px);
}

.left-sidebar {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.center-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 0;
}

.trend-section {
  flex: 2;
  min-height: 300px;
  background: rgba(20, 28, 58, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.2);
  padding: 16px;
  overflow: hidden;
}

.stats-section {
  flex: 1;
  min-height: 200px;
  background: rgba(20, 28, 58, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.2);
  padding: 16px;
  overflow: hidden;
}

.right-sidebar {
  display: flex;
  flex-direction: column;
  gap: 20px;
  min-height: 0;
}

.intervention-wrapper {
  flex: none;
  min-height: 350px;
  max-height: 50vh;
  overflow: hidden;
}

.graph-wrapper {
  flex: none;
  min-height: 300px;
  height: 35vh;
  max-height: 400px;
  background: rgba(20, 28, 58, 0.6);
  border-radius: 12px;
  border: 1px solid rgba(64, 158, 255, 0.2);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.graph-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  border-bottom: 1px solid rgba(64, 158, 255, 0.2);
}

.graph-header .title {
  font-size: 14px;
  font-weight: 600;
  color: #e0e0e0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.graph-content {
  flex: 1;
  overflow: hidden;
  padding: 8px;
}

.graph-content :deep(.knowledge-graph) {
  height: 100%;
}

.graph-content :deep(.chart-container) {
  height: 100% !important;
  min-height: 200px !important;
}

@media (max-width: 1400px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
    grid-template-rows: auto auto auto;
  }

  .right-sidebar {
    flex-direction: row;
  }

  .intervention-wrapper,
  .graph-wrapper {
    flex: 1;
    max-height: 400px;
  }
}

@media (max-width: 768px) {
  .dashboard-grid {
    grid-template-columns: 1fr;
  }

  .right-sidebar {
    flex-direction: column;
  }

  .patient-header {
    flex-direction: column;
    gap: 12px;
    text-align: center;
  }
}
</style>
