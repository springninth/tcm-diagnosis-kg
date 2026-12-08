<template>
  <div class="overview-cards">
    <div class="stat-card total">
      <div class="stat-icon">
        <el-icon><Calendar /></el-icon>
      </div>
      <div class="stat-content">
        <div class="stat-value">{{ data?.totalCheckIns || 0 }}</div>
        <div class="stat-label">累计打卡天数</div>
      </div>
    </div>

    <div class="stat-card streak">
      <div class="stat-icon">
        <el-icon><Timer /></el-icon>
      </div>
      <div class="stat-content">
        <div class="stat-value">{{ data?.currentStreak || 0 }}</div>
        <div class="stat-label">连续打卡天数</div>
      </div>
    </div>

    <div class="stat-card severity">
      <div class="stat-icon">
        <el-icon><TrendCharts /></el-icon>
      </div>
      <div class="stat-content">
        <div class="stat-value" :class="getSeverityClass(data?.averageSeverity)">
          {{ data?.averageSeverity?.toFixed(1) || '0.0' }}
        </div>
        <div class="stat-label">平均严重度</div>
      </div>
    </div>

    <div class="stat-card status">
      <div class="stat-icon">
        <el-icon><FirstAidKit /></el-icon>
      </div>
      <div class="stat-content">
        <div class="stat-value status-text">{{ data?.todayStatus || '未打卡' }}</div>
        <div class="stat-label">今日证型</div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { Calendar, Timer, TrendCharts, FirstAidKit } from '@element-plus/icons-vue'
import type { DashboardOverview } from '../api'

const props = defineProps<{
  data: DashboardOverview | null
}>()

const getSeverityClass = (score: number | undefined) => {
  if (score === undefined) return ''
  if (score < 20) return 'mild'
  if (score < 35) return 'moderate'
  return 'severe'
}
</script>

<style scoped>
.overview-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  height: 100%;
}

.stat-card {
  background: linear-gradient(135deg, rgba(30, 40, 70, 0.6) 0%, rgba(20, 28, 58, 0.8) 100%);
  border-radius: 12px;
  padding: 16px;
  display: flex;
  align-items: center;
  gap: 12px;
  border: 1px solid rgba(255, 255, 255, 0.1);
  transition: all 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 20px rgba(64, 158, 255, 0.2);
  border-color: rgba(64, 158, 255, 0.3);
}

.stat-icon {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  color: #fff;
}

.total .stat-icon {
  background: linear-gradient(135deg, #409eff 0%, #2c8cf0 100%);
}

.streak .stat-icon {
  background: linear-gradient(135deg, #67c23a 0%, #5daf34 100%);
}

.severity .stat-icon {
  background: linear-gradient(135deg, #e6a23c 0%, #d4a020 100%);
}

.status .stat-icon {
  background: linear-gradient(135deg, #f56c6c 0%, #f23c3c 100%);
}

.stat-content {
  flex: 1;
}

.stat-value {
  font-size: 28px;
  font-weight: 700;
  color: #fff;
  line-height: 1.2;
  margin-bottom: 4px;
}

.stat-value.mild {
  color: #67c23a;
}

.stat-value.moderate {
  color: #e6a23c;
}

.stat-value.severe {
  color: #f56c6c;
}

.stat-value.status-text {
  font-size: 18px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
}

@media (max-width: 1200px) {
  .overview-cards {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
