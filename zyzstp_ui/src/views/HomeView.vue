<template>
  <div class="home-page">
    <section class="welcome-panel">
      <div>
        <p class="eyebrow">望闻问智</p>
        <h1>{{ greeting }}，{{ userStore.realName || userStore.username }}</h1>
        <p class="subtitle">望闻问智——知识图谱驱动的中医四诊仿真与实训工作站</p>
      </div>
      <div class="hero-actions">
        <el-button :icon="Share" @click="go('/workplace/knowledge-brain')">进入知识图谱展示中心</el-button>
        <el-button :icon="TrendCharts" @click="go('/workplace/dashboard')">查看数据大盘</el-button>
        <el-button :icon="VideoPlay" type="warning" plain @click="openVideoDemo">视频演示</el-button>
        <el-button :icon="Monitor" type="success" plain @click="openShowcase">项目介绍</el-button>
      </div>
    </section>

    <section class="entry-grid">
      <button v-for="entry in visibleEntries" :key="entry.path" class="entry-card" @click="go(entry.path)">
        <el-icon><component :is="entry.icon" /></el-icon>
        <span>{{ entry.title }}</span>
        <small>{{ entry.desc }}</small>
      </button>
    </section>

    <section class="mini-status">
      <el-card shadow="never">
        <template #header>今日待办</template>
        <div class="todo-list">
          <button v-for="item in todos" :key="item.title" @click="go(item.path)">
            <span>{{ item.title }}</span>
            <em>{{ item.desc }}</em>
          </button>
        </div>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <span>最近接诊</span>
            <el-button v-if="userStore.canAccessClinical" link type="primary" @click="go('/clinical/cases')">更多</el-button>
          </div>
        </template>
        <el-table :data="recentRecords" size="small" empty-text="暂无接诊记录">
          <el-table-column prop="patientName" label="患者" width="110" />
          <el-table-column prop="diagnosisResult" label="诊断" show-overflow-tooltip />
          <el-table-column prop="createTime" label="时间" width="120">
            <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
          </el-table-column>
        </el-table>
      </el-card>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  Checked,
  Collection,
  CollectionTag,
  DataAnalysis,
  FirstAidKit,
  FolderOpened,
  Monitor,
  Share,
  Setting,
  TrendCharts,
  User,
  VideoPlay
} from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import { cloudDashboardApi } from '../api'
import type { DashboardOverviewVO, DiagnosisRecord } from '../api'

const router = useRouter()
const userStore = useUserStore()
const overview = ref<DashboardOverviewVO | null>(null)

const greeting = computed(() => {
  const hour = new Date().getHours()
  if (hour < 12) return '上午好'
  if (hour < 18) return '下午好'
  return '晚上好'
})

const entries = computed(() => [
  { title: '智能接诊', desc: '录入患者与症状，生成辨证结果', path: '/clinical/diagnosis', icon: FirstAidKit, show: userStore.canAccessClinical },
  { title: '患者监测', desc: '查看患者健康打卡与随访趋势', path: '/clinical/monitor', icon: Monitor, show: userStore.canAccessClinical },
  { title: '历史医案', desc: '回看接诊记录与脱敏医案', path: '/clinical/cases', icon: FolderOpened, show: userStore.canAccessClinical },
  { title: '虚拟诊室', desc: '发布病例、组建考试、学生实训', path: '/education/simulation', icon: Monitor, show: userStore.canAccessEducation },
  { title: '考试复盘', desc: '查看错题归因与教学反馈', path: '/education/exam-review', icon: Checked, show: userStore.canAccessEducation },
  { title: '我的学习', desc: '学生个人训练入口', path: '/education/my-learning', icon: Collection, show: userStore.isStudent },
  { title: '题库管理', desc: '维护题库、导入导出题目模板', path: '/system/questions', icon: Collection, show: userStore.canAccessSystem },
  { title: '字典管理', desc: '维护证型、分类等基础数据', path: '/system/dict', icon: CollectionTag, show: userStore.canAccessSystem },
  { title: '用户管理', desc: '维护教师、医生、学生账号', path: '/system/users', icon: User, show: userStore.isAdmin },
  { title: '角色管理', desc: '配置角色权限与菜单范围', path: '/system/roles', icon: Setting, show: userStore.isAdmin },
  { title: '知识图谱展示中心', desc: '展示项目核心知识图谱与构建逻辑', path: '/workplace/knowledge-brain', icon: Share, show: true },
  { title: '运营大屏', desc: '查看运营态势与来源分布', path: '/workplace/admin-screen', icon: DataAnalysis, show: userStore.isAdmin },
  { title: '数据大盘', desc: '查看详细接诊统计', path: '/workplace/dashboard', icon: TrendCharts, show: true }
])

const visibleEntries = computed(() => entries.value.filter(item => item.show))
const recentRecords = computed<DiagnosisRecord[]>(() => (overview.value?.recentRecords || []).slice(0, 3))

const todos = computed(() => [
  { title: '完成一次智能接诊', desc: `${overview.value?.todayCount || 0} 条今日记录`, path: '/clinical/diagnosis' },
  { title: '发布或预览训练病例', desc: '从医案转入虚拟诊室', path: '/education/simulation' },
  { title: '查看考试复盘', desc: '把薄弱点回流教学安排', path: '/education/exam-review' }
].filter(item => {
  if (item.path.startsWith('/clinical')) return userStore.canAccessClinical
  if (item.path.startsWith('/education')) return userStore.canAccessEducation
  return true
}))

const go = (path: string) => {
  router.push(path)
}

const openShowcase = () => {
  window.open('/show.html', '_blank')
}

const openVideoDemo = () => {
  window.open('/video-demo.html', '_blank')
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return new Date(timeStr).toLocaleString('zh-CN', {
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

onMounted(async () => {
  try {
    overview.value = await cloudDashboardApi.getOverview()
  } catch {
    overview.value = { todayCount: 0, totalCount: 0, avgDailyCount: 0, topSymptoms: [], recentRecords: [] }
  }
})
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.welcome-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 28px;
  background: #fff;
  border-radius: 8px;
  border: 1px solid #e4e7ed;
  flex-wrap: wrap;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 18px;
}

.eyebrow {
  margin: 0 0 8px;
  color: #1a6e4a;
  font-size: 13px;
  font-weight: 600;
}

h1 {
  margin: 0;
  font-size: 28px;
  color: #303133;
}

.subtitle {
  margin: 10px 0 0;
  color: #606266;
}

.entry-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.entry-card {
  min-height: 124px;
  padding: 18px;
  text-align: left;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
  color: #303133;
  cursor: pointer;
  transition: all 0.2s;
}

.entry-card:hover {
  border-color: #1a6e4a;
  background: #e8f5ee;
  color: #1a6e4a;
}

.entry-card .el-icon {
  font-size: 24px;
}

.entry-card span,
.entry-card small {
  display: block;
}

.entry-card span {
  margin-top: 12px;
  font-weight: 700;
}

.entry-card small {
  margin-top: 8px;
  color: #606266;
  line-height: 1.5;
}

.mini-status {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.todo-list {
  display: grid;
  gap: 10px;
}

.todo-list button {
  display: grid;
  gap: 4px;
  padding: 14px;
  text-align: left;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
  cursor: pointer;
}

.todo-list button:hover {
  border-color: #1a6e4a;
  background: #f4faf6;
}

.todo-list span {
  font-weight: 700;
  color: #303133;
}

.todo-list em {
  color: #909399;
  font-style: normal;
}

@media (max-width: 1100px) {
  .entry-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .mini-status {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 700px) {
  .welcome-panel {
    align-items: flex-start;
    flex-direction: column;
  }

  .entry-grid {
    grid-template-columns: 1fr;
  }
}
</style>
