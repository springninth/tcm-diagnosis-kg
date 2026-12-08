<template>
  <div class="workstation-page">
    <el-card class="patient-card">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><User /></el-icon>
            患者信息
          </span>
        </div>
      </template>

      <el-form :model="patientForm" class="patient-form" label-position="top">
        <el-row :gutter="20">
          <el-col :xs="24" :md="8">
            <el-form-item label="患者姓名">
              <el-input
                v-model="patientForm.patientName"
                placeholder="请输入患者姓名"
                size="large"
                clearable
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="身份证号">
              <el-input
                v-model="patientForm.patientIdCard"
                placeholder="请输入身份证号"
                size="large"
                clearable
                maxlength="18"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="联系电话">
              <el-input
                v-model="patientForm.patientPhone"
                placeholder="请输入联系电话"
                size="large"
                clearable
                maxlength="11"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card class="symptom-card">
      <template #header>
        <div class="card-header">
          <span class="title">
            <el-icon><FirstAidKit /></el-icon>
            症状选择
          </span>
          <el-tag v-if="selectedSymptomNames.length > 0" type="primary">
            已选 {{ selectedSymptomNames.length }} 项
          </el-tag>
        </div>
      </template>

      <div class="symptom-selector">
        <el-input
          v-model="searchText"
          placeholder="搜索症状..."
          clearable
          class="search-input"
          prefix-icon="Search"
        />

        <div class="symptom-tags">
          <el-checkbox-group v-model="selectedSymptomNames">
            <el-checkbox
              v-for="symptom in filteredSymptoms"
              :key="symptom.symptomCode"
              :label="symptom.symptomName"
              border
              class="symptom-checkbox"
            >
              {{ symptom.symptomName }}
            </el-checkbox>
          </el-checkbox-group>
        </div>

        <div class="quick-select">
          <span class="label">快速选择：</span>
          <el-tag
            v-for="symptom in commonSymptoms"
            :key="symptom"
            class="quick-tag"
            :effect="selectedSymptomNames.includes(symptom) ? 'dark' : 'plain'"
            @click="toggleSymptom(symptom)"
          >
            {{ symptom }}
          </el-tag>
        </div>
      </div>

      <div class="action-bar">
        <el-button @click="clearSelection">清空选择</el-button>
        <el-button
          type="primary"
          size="large"
          :loading="diagnosing"
          :disabled="!canDiagnose"
          @click="handleDiagnosis"
        >
          <el-icon><Search /></el-icon>
          开始辨证
        </el-button>
      </div>
    </el-card>

    <!-- 诊断结果对话框 -->
    <el-dialog
      v-model="resultDialogVisible"
      title="辨证诊断结果"
      width="800px"
      :close-on-click-modal="false"
    >
      <div v-if="diagnosisResult" class="diagnosis-result">
        <el-alert
          :title="`主要证型：${diagnosisResult.diagnosedPatterns?.[0] || '未明确'}`"
          type="success"
          :closable="false"
          class="main-pattern"
        />

        <div class="result-section">
          <h4>证素得分</h4>
          <el-table :data="diagnosisResult.allScores" size="small" border>
            <el-table-column prop="syndromeName" label="证素名称" />
            <el-table-column prop="score" label="得分" width="100">
              <template #default="{ row }">
                <el-tag :type="row.diagnosed ? 'success' : 'info'">
                  {{ row.score.toFixed(2) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="diagnosed" label="是否诊断" width="100">
              <template #default="{ row }">
                <el-tag v-if="row.diagnosed" type="success">是</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
          </el-table>
        </div>

        <div class="result-section">
          <h4>知识图谱</h4>
          <KnowledgeGraphView :graph="knowledgeGraph" class="result-graph" />
        </div>
      </div>

      <template #footer>
        <el-button @click="resultDialogVisible = false">关闭</el-button>
        <el-button type="primary" :loading="saving" @click="saveDiagnosis">
          <el-icon><Check /></el-icon>
          确认并保存
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { User, FirstAidKit, Search, Check } from '@element-plus/icons-vue'
import { diagnosisApi, graphApi, consultationApi } from '../api'
import type { DiagnosisResult, KnowledgeGraph } from '../api'
import KnowledgeGraphView from '../components/KnowledgeGraphView.vue'

// 患者信息
const patientForm = ref({
  patientName: '',
  patientIdCard: '',
  patientPhone: ''
})

// 症状选择 - API 返回对象数组 {symptomCode, symptomName, symptomType, ...}
interface Symptom {
  symptomCode: string
  symptomName: string
  symptomType: string
  description?: string
}
const allSymptoms = ref<Symptom[]>([])
const selectedSymptomNames = ref<string[]>([]) // 存储选中的症状名称
const searchText = ref('')
const diagnosing = ref(false)
const saving = ref(false)

// 诊断结果
const resultDialogVisible = ref(false)
const diagnosisResult = ref<DiagnosisResult | null>(null)
const knowledgeGraph = ref<KnowledgeGraph | null>(null)

// 常用症状
const commonSymptoms = ['恶寒', '发热', '头痛', '咳嗽', '胸痛', '痰多', '汗出', '口渴', '咽痛', '流涕']

// 过滤后的症状列表
const filteredSymptoms = computed(() => {
  if (!searchText.value) return allSymptoms.value
  return allSymptoms.value.filter(s => s.symptomName.includes(searchText.value))
})

// 是否可以诊断
const canDiagnose = computed(() => {
  return patientForm.value.patientName.trim() && selectedSymptomNames.value.length > 0
})

// 获取所有症状
onMounted(async () => {
  try {
    const symptoms = await diagnosisApi.getAllSymptoms()
    console.log('Loaded symptoms:', symptoms)
    allSymptoms.value = (symptoms || []).map((item: any) => {
      if (typeof item === 'string') {
        return { symptomCode: item, symptomName: item, symptomType: '未分类' }
      }
      return item
    })
  } catch (error) {
    ElMessage.error('加载症状列表失败')
    console.error(error)
  }
})

// 切换症状选择
const toggleSymptom = (symptomName: string) => {
  const index = selectedSymptomNames.value.indexOf(symptomName)
  if (index > -1) {
    selectedSymptomNames.value.splice(index, 1)
  } else {
    selectedSymptomNames.value.push(symptomName)
  }
}

// 清空选择
const clearSelection = () => {
  selectedSymptomNames.value = []
  searchText.value = ''
}

// 执行辨证诊断
const handleDiagnosis = async () => {
  if (!canDiagnose.value) return

  diagnosing.value = true
  try {
    // 1. 执行辨证
    const result = await diagnosisApi.diagnose(selectedSymptomNames.value)
    diagnosisResult.value = result

    // 2. 获取知识图谱
    const graph = await graphApi.getSubgraph(selectedSymptomNames.value)
    knowledgeGraph.value = graph

    resultDialogVisible.value = true
  } catch (error: any) {
    ElMessage.error('诊断失败：' + error.message)
  } finally {
    diagnosing.value = false
  }
}

// 保存诊断记录
const saveDiagnosis = async () => {
  if (!diagnosisResult.value) return

  saving.value = true
  try {
    const record = await consultationApi.diagnosePatient({
      patientName: patientForm.value.patientName,
      patientIdCard: patientForm.value.patientIdCard,
      patientPhone: patientForm.value.patientPhone,
      symptoms: selectedSymptomNames.value
    })

    ElMessage.success(`诊断记录已保存，记录ID：${record.id}`)
    resultDialogVisible.value = false

    // 重置表单
    patientForm.value.patientName = ''
    patientForm.value.patientIdCard = ''
    patientForm.value.patientPhone = ''
    selectedSymptomNames.value = []
    diagnosisResult.value = null
    knowledgeGraph.value = null
  } catch (error: any) {
    ElMessage.error('保存失败：' + error.message)
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.workstation-page {
  max-width: 1360px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.card-header .title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
}

.patient-card {
  margin-bottom: 20px;
}

.patient-form {
  width: 100%;
}

.symptom-card {
  margin-bottom: 20px;
}

.symptom-selector {
  margin-bottom: 20px;
}

.search-input {
  margin-bottom: 16px;
}

.symptom-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
  max-height: 420px;
  overflow-y: auto;
  padding: 8px;
  background: var(--theme-bg, #f4faf6);
  border-radius: 8px;
}

.symptom-checkbox {
  margin: 0;
  min-width: 116px;
  height: 40px;
}

.symptom-checkbox :deep(.el-checkbox__label) {
  white-space: nowrap;
}

.quick-select {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.quick-select .label {
  font-size: 14px;
  color: #606266;
}

.quick-tag {
  cursor: pointer;
}

.action-bar {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.diagnosis-result {
  max-height: 600px;
  overflow-y: auto;
}

.main-pattern {
  margin-bottom: 20px;
}

.result-section {
  margin-bottom: 24px;
}

.result-section h4 {
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #303133;
}

.result-graph {
  height: 300px;
  background: var(--theme-bg, #f4faf6);
  border-radius: 8px;
}
</style>
