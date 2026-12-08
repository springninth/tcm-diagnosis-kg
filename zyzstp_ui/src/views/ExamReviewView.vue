<template>
  <div class="exam-review-page" v-loading="loading">
    <section class="page-head">
      <div>
        <p>教学反馈</p>
        <h1>考试复盘</h1>
      </div>
    </section>

    <section class="metric-grid">
      <div class="metric-item"><span>总训练次数</span><strong>{{ overview?.totalAnswers || 0 }}</strong></div>
      <div class="metric-item"><span>平均分</span><strong>{{ overview?.avgScore || 0 }}</strong></div>
      <div class="metric-item"><span>通过次数</span><strong>{{ passCount }}</strong></div>
      <div class="metric-item"><span>薄弱知识点</span><strong>{{ overview?.weakPointCount || 0 }}</strong></div>
    </section>

    <!-- 虚拟诊室作答记录 -->
    <el-card shadow="never" style="margin-bottom: 16px">
      <template #header>近期虚拟诊室作答</template>
      <el-table v-if="answers.length > 0" :data="answers" size="small">
        <el-table-column prop="caseName" label="病例" min-width="140" />
        <el-table-column label="得分" width="90">
          <template #default="{ row }">
            <el-tag :type="row.score >= 80 ? 'success' : row.score >= 60 ? 'warning' : 'danger'">{{ row.score }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="feedback" label="反馈" min-width="200" show-overflow-tooltip />
        <el-table-column label="时间" width="170">
          <template #default="{ row }">{{ fmt(row.createTime) }}</template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无作答记录，去虚拟诊室开始训练吧" :image-size="80" />
    </el-card>

    <!-- 错题本 -->
    <el-card shadow="never" style="margin-bottom: 16px">
      <template #header>
        <div class="card-header-row">
          <span>错题本</span>
          <el-tag type="danger">{{ wrongQuestions.length }} 道错题</el-tag>
        </div>
      </template>
      <div v-if="wrongQuestions.length > 0">
        <div v-for="(q, i) in wrongQuestions" :key="i" class="wrong-item">
          <p class="wrong-stem">{{ i + 1 }}. {{ q.stem }}</p>
          <div class="wrong-meta">
            <el-tag size="small" type="danger">你的答案: {{ q.yourAnswer }}</el-tag>
            <el-tag size="small" type="success">正确: {{ q.correctAnswer }}</el-tag>
            <span v-if="q.analysis" class="wrong-analysis">{{ q.analysis }}</span>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无错题，继续加油" :image-size="80" />
    </el-card>

    <!-- 薄弱知识点 -->
    <el-card shadow="never">
      <template #header>薄弱知识点</template>
      <el-table v-if="weakPoints.length > 0" :data="weakPoints" size="small">
        <el-table-column prop="name" label="知识点" />
        <el-table-column prop="wrong" label="错误次数" width="90" />
        <el-table-column prop="total" label="总次数" width="80" />
        <el-table-column label="错误率" width="160">
          <template #default="{ row }">
            <el-progress :percentage="row.rate" :color="row.rate > 50 ? '#f56c6c' : '#e6a23c'" :stroke-width="14" />
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-else description="暂无薄弱知识点数据" :image-size="80" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { statsApi } from '../api/stats'
import { aiClinicApi } from '../api/aiClinic'

const loading = ref(true)
const overview = ref<any>(null)
const answers = ref<any[]>([])
const wrongQuestions = ref<any[]>([])
const weakPoints = ref<any[]>([])

const passCount = computed(() => answers.value.filter(a => a.score >= 60).length)

const fmt = (t: string) => {
  if (!t) return ''
  return t.slice(0, 16).replace('T', ' ')
}

onMounted(async () => {
  try {
    const [ov, myAnswers, wq] = await Promise.all([
      statsApi.myOverview().catch(() => null),
      aiClinicApi.myAnswers().catch(() => []),
      statsApi.myWrongQuestions().catch(() => []),
    ])
    overview.value = ov
    answers.value = myAnswers || []
    wrongQuestions.value = wq || []
    weakPoints.value = ov?.weakPoints || []
  } catch { /* empty */ }
  loading.value = false
})
</script>

<style scoped>
.exam-review-page { max-width: 1360px; margin: 0 auto; }
.metric-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.metric-item { background: var(--theme-paper, #FDFBF5); border: 1px solid #d4ccc0; border-radius: 4px; padding: 18px; text-align: center; }
.metric-item span { display: block; font-size: 13px; color: #909399; }
.metric-item strong { display: block; font-size: 28px; color: var(--theme-primary-deep, #1A2B20); margin: 6px 0; }
.card-header-row { display: flex; justify-content: space-between; align-items: center; }
.wrong-item { padding: 12px 0; border-bottom: 1px dashed #e0d8c8; }
.wrong-item:last-child { border-bottom: none; }
.wrong-stem { font-weight: 600; color: #1A2B20; margin: 0 0 8px; }
.wrong-meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.wrong-analysis { font-size: 13px; color: #909399; }
</style>
