<template>
  <div class="intervention-card">
    <div class="card-header">
      <div class="title">
        <el-icon class="pulse-icon"><FirstAidKit /></el-icon>
        <span>今日 AI 调理处方</span>
      </div>
      <el-tag v-if="advice" :type="getStatusType(advice.syndromeName)" effect="dark">
        {{ advice.syndromeName }}
      </el-tag>
    </div>

    <div v-if="loading" class="loading-state">
      <el-skeleton :rows="6" animated />
    </div>

    <div v-else-if="advice" class="advice-content">
      <div class="advice-section diet">
        <div class="section-header">
          <el-icon><Food /></el-icon>
          <span>饮食调理</span>
        </div>
        <p class="section-text">{{ advice.dietAdvice }}</p>
        <div class="food-tags" v-if="advice.recommendedFoods?.length">
          <span class="tag-label">推荐:</span>
          <el-tag v-for="food in advice.recommendedFoods" :key="food" type="success" size="small" effect="plain">
            {{ food }}
          </el-tag>
        </div>
        <div class="food-tags avoid" v-if="advice.avoidFoods?.length">
          <span class="tag-label">忌口:</span>
          <el-tag v-for="food in advice.avoidFoods" :key="food" type="danger" size="small" effect="plain">
            {{ food }}
          </el-tag>
        </div>
      </div>

      <div class="advice-section lifestyle">
        <div class="section-header">
          <el-icon><Calendar /></el-icon>
          <span>起居调养</span>
        </div>
        <p class="section-text">{{ advice.lifestyleAdvice }}</p>
      </div>

      <div class="advice-section exercise">
        <div class="section-header">
          <el-icon><Basketball /></el-icon>
          <span>运动建议</span>
        </div>
        <p class="section-text">{{ advice.exerciseAdvice }}</p>
      </div>

      <div class="advice-section acupoint">
        <div class="section-header">
          <el-icon><Location /></el-icon>
          <span>穴位保健</span>
        </div>
        <p class="section-text">{{ advice.acupointAdvice }}</p>
      </div>
    </div>

    <div v-else class="empty-state">
      <el-empty description="请先完成今日打卡获取AI调理建议" :image-size="80" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { FirstAidKit, Food, Calendar, Basketball, Location } from '@element-plus/icons-vue'
import type { InterventionAdvice } from '../api'

const props = defineProps<{
  advice: InterventionAdvice | null
  loading?: boolean
}>()

const getStatusType = (syndromeName: string) => {
  const statusMap: Record<string, string> = {
    '痰热壅肺': 'danger',
    '痰湿阻肺': 'warning',
    '肺脾气虚': 'info',
    '肺肾气虚': 'info',
    '肺肾气阴两虚': 'primary',
    '一般调理': 'success'
  }
  return statusMap[syndromeName] || 'info'
}
</script>

<style scoped>
.intervention-card {
  background: linear-gradient(135deg, rgba(30, 40, 70, 0.9) 0%, rgba(20, 28, 58, 0.95) 100%);
  border-radius: 12px;
  padding: 20px;
  height: 100%;
  max-height: 100%;
  display: flex;
  flex-direction: column;
  border: 1px solid rgba(64, 158, 255, 0.2);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
  overflow: hidden;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.title {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
  font-weight: 600;
  color: #e0e0e0;
}

.pulse-icon {
  color: #67c23a;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.6; }
}

.advice-content {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.advice-section {
  background: rgba(255, 255, 255, 0.05);
  border-radius: 8px;
  padding: 12px;
  border-left: 3px solid;
}

.advice-section.diet {
  border-left-color: #67c23a;
}

.advice-section.lifestyle {
  border-left-color: #409eff;
}

.advice-section.exercise {
  border-left-color: #e6a23c;
}

.advice-section.acupoint {
  border-left-color: #f56c6c;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 500;
  color: #e0e0e0;
}

.section-text {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.7);
}

.food-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
}

.food-tags.avoid {
  margin-top: 6px;
}

.tag-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  margin-right: 4px;
}

.loading-state {
  flex: 1;
  padding: 20px 0;
}

.empty-state {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}
</style>
