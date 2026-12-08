<template>
  <div class="checkin-card">
    <div class="card-header">
      <div class="title">
        <el-icon><Calendar /></el-icon>
        <span>今日健康打卡</span>
      </div>
      <el-tag v-if="selectedSymptoms.length > 0" type="success" effect="dark">
        已选 {{ selectedSymptoms.length }} 项
      </el-tag>
      <el-tag v-else type="info" effect="dark">
        今日未打卡
      </el-tag>
    </div>

    <div class="checkin-body">
      <p class="checkin-hint">请选择今日出现的症状（多选）：</p>

      <el-input
        v-model="searchText"
        placeholder="搜索症状..."
        clearable
        class="search-input"
        prefix-icon="Search"
        size="small"
      />

      <div class="symptom-list">
        <el-checkbox-group v-model="selectedSymptoms">
          <el-checkbox
            v-for="symptom in filteredSymptoms"
            :key="symptom"
            :label="symptom"
            class="symptom-item"
            border
          >
            {{ symptom }}
          </el-checkbox>
        </el-checkbox-group>
      </div>

      <!-- 底部固定的操作区 -->
      <div class="actions-fixed">
        <div class="quick-tags" v-if="!searchText && selectedSymptoms.length === 0">
          <span class="quick-label">快速选择:</span>
          <el-tag
            v-for="symptom in commonSymptoms.slice(0, 6)"
            :key="symptom"
            size="small"
            class="quick-tag"
            effect="plain"
            type="info"
            @click="toggleSymptom(symptom)"
          >
            {{ symptom }}
          </el-tag>
        </div>

        <div class="selected-preview" v-if="selectedSymptoms.length > 0">
          <span class="preview-label">已选症状:</span>
          <span class="preview-count">{{ selectedSymptoms.length }}个</span>
        </div>

        <div class="actions-row">
          <el-button
            type="danger"
            plain
            size="default"
            @click="clearSelection"
            :disabled="selectedSymptoms.length === 0"
          >
            清空
          </el-button>
          <el-button
            type="success"
            size="large"
            @click="handleCheckIn"
            :disabled="selectedSymptoms.length === 0 || loading"
            :loading="loading"
            class="checkin-btn"
          >
            <el-icon><Check /></el-icon>
            <span>确认打卡</span>
          </el-button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, Check } from '@element-plus/icons-vue'
import { diagnosisApi, dashboardApi } from '../api'

const props = defineProps<{
  patientName?: string
}>()

const emit = defineEmits<{
  checkIn: [result: any]
}>()

const allSymptoms = ref<string[]>([])
const selectedSymptoms = ref<string[]>([])
const searchText = ref('')
const loading = ref(false)

// 常见症状快速选择
const commonSymptoms = computed(() => {
  const common = ['咳嗽', '咳痰', '气喘', '胸闷', '气短', '乏力', '畏寒', '发热']
  return common.filter(s => allSymptoms.value.includes(s))
})

const filteredSymptoms = computed(() => {
  if (!searchText.value) {
    return allSymptoms.value
  }
  return allSymptoms.value.filter(symptom =>
    symptom.toLowerCase().includes(searchText.value.toLowerCase())
  )
})

const loadSymptoms = async () => {
  try {
    const symptoms = await diagnosisApi.getAllSymptoms()
    allSymptoms.value = symptoms
      .map(normalizeSymptomName)
      .filter((name): name is string => Boolean(name))
  } catch (error) {
    ElMessage.error('加载症状列表失败')
    console.error(error)
  }
}

const normalizeSymptomName = (symptom: unknown) => {
  if (typeof symptom === 'string') return symptom
  if (symptom && typeof symptom === 'object') {
    const item = symptom as { symptomName?: string; name?: string; label?: string }
    return item.symptomName || item.name || item.label || ''
  }
  return ''
}

const toggleSymptom = (symptom: string) => {
  const index = selectedSymptoms.value.indexOf(symptom)
  if (index > -1) {
    selectedSymptoms.value.splice(index, 1)
  } else {
    selectedSymptoms.value.push(symptom)
  }
}

const clearSelection = () => {
  selectedSymptoms.value = []
}

const handleCheckIn = async () => {
  if (selectedSymptoms.value.length === 0) {
    ElMessage.warning('请至少选择一个症状')
    return
  }
  loading.value = true
  try {
    const result = await dashboardApi.checkIn([...selectedSymptoms.value], props.patientName)
    ElMessage.success('打卡成功！')
    emit('checkIn', result)
    selectedSymptoms.value = [] // 清空选择
  } catch (error: any) {
    ElMessage.error(error.message || '打卡失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadSymptoms()
})

defineExpose({
  clearSelection
})
</script>

<style scoped>
.checkin-card {
  background: linear-gradient(135deg, rgba(30, 40, 70, 0.8) 0%, rgba(20, 28, 58, 0.9) 100%);
  border-radius: 12px;
  padding: 16px;
  min-height: 100%;
  display: flex;
  flex-direction: column;
  border: 1px solid rgba(64, 158, 255, 0.2);
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.3);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  padding-bottom: 12px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  flex-shrink: 0;
}

.title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #e0e0e0;
}

.checkin-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow-y: auto;
  overflow-x: hidden;
  max-height: calc(100vh - 200px);
}

.checkin-hint {
  margin: 0 0 10px 0;
  font-size: 13px;
  color: rgba(255, 255, 255, 0.6);
  flex-shrink: 0;
}

.search-input {
  margin-bottom: 10px;
  flex-shrink: 0;
}

.search-input :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.1);
  box-shadow: none;
  border: 1px solid rgba(255, 255, 255, 0.2);
}

.search-input :deep(.el-input__inner) {
  color: #e0e0e0;
}

.symptom-list {
  flex: 1;
  min-height: 150px;
  max-height: 300px;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 8px 0;
  margin-bottom: 12px;
}

/* 症状列表滚动条 */
.symptom-list::-webkit-scrollbar {
  width: 4px;
}

.symptom-list::-webkit-scrollbar-track {
  background: rgba(255, 255, 255, 0.05);
}

.symptom-list::-webkit-scrollbar-thumb {
  background: rgba(64, 158, 255, 0.3);
  border-radius: 2px;
}

.symptom-item {
  display: block;
  margin: 6px 0;
  padding: 6px 10px;
  border-radius: 6px;
  transition: all 0.2s;
  color: rgba(255, 255, 255, 0.8);
  background: rgba(255, 255, 255, 0.05);
  border-color: rgba(255, 255, 255, 0.1);
}

.symptom-item:hover {
  background: rgba(64, 158, 255, 0.15);
  border-color: rgba(64, 158, 255, 0.3);
}

.symptom-item.is-checked {
  background: rgba(64, 158, 255, 0.25);
  border-color: #409eff;
  color: #fff;
}

/* 底部固定操作区 */
.actions-fixed {
  flex-shrink: 0;
  background: rgba(20, 28, 58, 0.8);
  border-radius: 8px;
  padding: 12px;
  border: 1px solid rgba(64, 158, 255, 0.2);
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
}

.quick-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}

.quick-tag {
  cursor: pointer;
  transition: all 0.2s;
}

.quick-tag:hover {
  transform: scale(1.05);
}

.selected-preview {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: rgba(64, 158, 255, 0.15);
  border-radius: 6px;
  margin-bottom: 10px;
}

.preview-label {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.7);
}

.preview-count {
  font-size: 14px;
  font-weight: 600;
  color: #67c23a;
}

.actions-row {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.checkin-btn {
  font-size: 15px;
  font-weight: 600;
  padding: 10px 24px;
  box-shadow: 0 4px 15px rgba(103, 194, 58, 0.3);
}

.checkin-btn:not(:disabled):hover {
  box-shadow: 0 6px 20px rgba(103, 194, 58, 0.4);
  transform: translateY(-1px);
}
</style>
