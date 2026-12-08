<template>
  <div class="case-history-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <div>
            <span class="title">历史医案</span>
            <span class="subtitle">诊疗记录、症状、证型和处方建议归档</span>
          </div>
          <div class="header-actions">
            <el-input
              v-model="keyword"
              clearable
              placeholder="搜索患者/证型/症状"
              style="width: 240px"
            />
            <el-button :icon="Refresh" @click="loadRecords" :loading="loading">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredRecords" v-loading="loading" border empty-text="暂无历史诊疗记录">
        <el-table-column prop="patientName" label="患者" width="110" />
        <el-table-column prop="doctorName" label="接诊医师" width="120" />
        <el-table-column label="症状" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag
              v-for="symptom in normalizeSymptoms(row.symptoms).slice(0, 4)"
              :key="symptom"
              class="symptom-tag"
              size="small"
            >
              {{ symptom }}
            </el-tag>
            <span v-if="normalizeSymptoms(row.symptoms).length > 4" class="more-text">
              等 {{ normalizeSymptoms(row.symptoms).length }} 项
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="diagnosisResult" label="诊断结果" min-width="180" show-overflow-tooltip />
        <el-table-column prop="pattern" label="证型" min-width="160" show-overflow-tooltip />
        <el-table-column prop="score" label="置信分" width="90" align="center">
          <template #default="{ row }">{{ row.score ?? '-' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="接诊时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="detailVisible" title="医案详情" width="720px">
      <div v-if="currentRecord" class="detail-panel">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="患者">{{ currentRecord.patientName }}</el-descriptions-item>
          <el-descriptions-item label="接诊医师">{{ currentRecord.doctorName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="身份证号">{{ currentRecord.patientIdCard || '-' }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ currentRecord.patientPhone || '-' }}</el-descriptions-item>
          <el-descriptions-item label="接诊时间">{{ formatTime(currentRecord.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="置信分">{{ currentRecord.score ?? '-' }}</el-descriptions-item>
        </el-descriptions>

        <section>
          <h3>主诉症状</h3>
          <el-tag v-for="symptom in normalizeSymptoms(currentRecord.symptoms)" :key="symptom" class="symptom-tag">
            {{ symptom }}
          </el-tag>
        </section>

        <section>
          <h3>辨证结果</h3>
          <p>{{ currentRecord.diagnosisResult || currentRecord.pattern || '暂无结果' }}</p>
          <el-tag
            v-for="pattern in currentRecord.diagnosedPatterns || []"
            :key="pattern"
            type="warning"
            class="symptom-tag"
          >
            {{ pattern }}
          </el-tag>
        </section>

        <section v-if="currentRecord.allScores?.length">
          <h3>证候评分</h3>
          <el-table :data="currentRecord.allScores" size="small" max-height="220">
            <el-table-column prop="syndromeName" label="证候" />
            <el-table-column prop="score" label="得分" width="100" align="center" />
            <el-table-column prop="diagnosed" label="是否命中" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.diagnosed ? 'success' : 'info'" size="small">
                  {{ row.diagnosed ? '是' : '否' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </section>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { cloudDashboardApi } from '../api'
import type { DiagnosisRecord } from '../api'

const route = useRoute()
const loading = ref(false)
const records = ref<DiagnosisRecord[]>([])
const keyword = ref('')
const detailVisible = ref(false)
const currentRecord = ref<DiagnosisRecord | null>(null)

const routePatientName = computed(() => route.params.patientName as string | undefined)

const filteredRecords = computed(() => {
  const key = keyword.value.trim().toLowerCase()
  return records.value.filter(record => {
    const patientMatched = !routePatientName.value || record.patientName === routePatientName.value
    if (!patientMatched) return false
    if (!key) return true
    const haystack = [
      record.patientName,
      record.doctorName,
      record.diagnosisResult,
      record.pattern,
      ...normalizeSymptoms(record.symptoms)
    ].join(' ').toLowerCase()
    return haystack.includes(key)
  })
})

const normalizeSymptoms = (symptoms: unknown): string[] => {
  if (!symptoms) return []
  if (Array.isArray(symptoms)) {
    return symptoms.map(item => {
      if (typeof item === 'string') return item
      if (item && typeof item === 'object') {
        const symptom = item as { symptomName?: string; name?: string; label?: string }
        return symptom.symptomName || symptom.name || symptom.label || ''
      }
      return ''
    }).filter(Boolean)
  }
  if (typeof symptoms === 'string') {
    try {
      return normalizeSymptoms(JSON.parse(symptoms))
    } catch {
      return symptoms.split(/[、,，;；]/).map(item => item.trim()).filter(Boolean)
    }
  }
  return []
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return new Date(timeStr).toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

const openDetail = (record: DiagnosisRecord) => {
  currentRecord.value = record
  detailVisible.value = true
}

const loadRecords = async () => {
  loading.value = true
  try {
    records.value = await cloudDashboardApi.getAllRecords()
  } catch (error: any) {
    ElMessage.error('加载历史医案失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

onMounted(loadRecords)
</script>

<style scoped>
.case-history-page {
  max-width: 1280px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.title {
  display: block;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.subtitle {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  color: #909399;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.symptom-tag {
  margin: 2px 6px 2px 0;
}

.more-text {
  color: #909399;
  font-size: 12px;
}

.detail-panel {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

section h3 {
  margin: 0 0 10px;
  font-size: 15px;
  color: #303133;
}

section p {
  margin: 0;
  color: #606266;
}

@media (max-width: 800px) {
  .card-header,
  .header-actions {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
