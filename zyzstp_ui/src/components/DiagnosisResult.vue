<template>
  <el-card class="diagnosis-result" shadow="hover">
    <template #header>
      <div class="card-header">
        <span class="title">诊断结果</span>
      </div>
    </template>

    <div v-if="!result" class="empty-state">
      <el-empty description="请选择症状并点击【智能诊断】开始分析" />
    </div>

    <div v-else class="result-content">
      <div class="diagnosed-syndromes">
        <h3>确诊证候</h3>
        <div v-if="result.diagnosedSyndromes.length === 0" class="no-diagnosis">
          <el-alert type="info" :closable="false">
            未检测到符合诊断标准的证候
          </el-alert>
        </div>
        <div v-else class="syndrome-cards">
          <el-card
            v-for="syndrome in result.diagnosedSyndromes"
            :key="syndrome.syndromeName"
            class="syndrome-card diagnosed"
            shadow="hover"
          >
            <div class="syndrome-name">{{ syndrome.syndromeName }}</div>
            <div class="syndrome-score">
              <el-tag type="danger" size="large">
                得分: {{ syndrome.score.toFixed(2) }}
              </el-tag>
            </div>
          </el-card>
        </div>
      </div>

      <el-divider />

      <div class="diagnosed-patterns">
        <h3>确诊证型</h3>
        <div v-if="!result.diagnosedPatterns || result.diagnosedPatterns.length === 0" class="no-patterns">
          <el-alert type="info" :closable="false">
            未检测到符合标准的证型
          </el-alert>
        </div>
        <div v-else class="pattern-cards">
          <el-card
            v-for="pattern in result.diagnosedPatterns"
            :key="pattern"
            class="pattern-card diagnosed"
            shadow="hover"
          >
            <div class="pattern-name">{{ pattern }}</div>
          </el-card>
        </div>
      </div>

      <el-divider />

      <div class="all-scores">
        <h3>所有证候得分</h3>
        <el-table :data="result.allScores" stripe style="width: 100%" max-height="300" size="small">
          <el-table-column prop="syndromeName" label="证候名称" width="200" />
          <el-table-column prop="score" label="得分" width="120" sortable>
            <template #default="scope">
              <el-tag :type="scope.row.diagnosed ? 'danger' : 'info'">
                {{ scope.row.score.toFixed(2) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="diagnosed" label="诊断状态" width="120">
            <template #default="scope">
              <el-tag :type="scope.row.diagnosed ? 'success' : 'info'">
                {{ scope.row.diagnosed ? '确诊' : '未达标' }}
              </el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import type { DiagnosisResult } from '../api'

defineProps<{
  result: DiagnosisResult | null
}>()
</script>

<style scoped>
.diagnosis-result {
  height: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.empty-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 300px;
}

.result-content {
  max-height: calc(100vh - 220px);
  overflow-y: auto;
}

.diagnosed-syndromes {
  margin-bottom: 12px;
}

.diagnosed-syndromes h3,
.diagnosed-patterns h3,
.all-scores h3 {
  margin-bottom: 12px;
  font-size: 16px;
  color: #303133;
}

.no-diagnosis {
  margin: 16px 0;
}

.no-patterns {
  margin: 16px 0;
}

.syndrome-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.pattern-cards {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
  gap: 12px;
  margin-bottom: 12px;
}

.syndrome-card {
  text-align: center;
  padding: 12px;
}

.syndrome-card.diagnosed {
  border: 2px solid #f56c6c;
}

.pattern-card {
  text-align: center;
  padding: 12px;
}

.pattern-card.diagnosed {
  border: 2px solid #e6a23c;
}

.syndrome-name {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 12px;
  color: #303133;
}

.pattern-name {
  font-size: 16px;
  font-weight: bold;
  margin-bottom: 12px;
  color: #303133;
}

.syndrome-score {
  display: flex;
  justify-content: center;
}
</style>
