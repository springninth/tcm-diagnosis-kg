<template>
  <div class="learning-page" v-loading="loading">
    <section class="page-head">
      <div>
        <p>教学实训</p>
        <h1>我的学习</h1>
        <span>系统根据您的虚拟诊室训练记录，自动分析薄弱知识点并推荐个性化学习路径</span>
      </div>
    </section>

    <!-- KPI Cards -->
    <section class="kpi-grid">
      <div class="kpi-card">
        <span>累计训练</span>
        <strong>{{ overview?.totalAnswers || 0 }}</strong>
        <small>虚拟诊室 + 考试答题</small>
      </div>
      <div class="kpi-card">
        <span>平均得分</span>
        <strong>{{ overview?.avgScore || 0 }}</strong>
        <small>近7日均分 {{ overview?.recentAvgScore || 0 }}</small>
      </div>
      <div class="kpi-card">
        <span>薄弱知识点</span>
        <strong>{{ overview?.weakPointCount || 0 }}</strong>
        <small>需重点关注</small>
      </div>
      <div class="kpi-card">
        <span>已完成复盘</span>
        <strong>{{ overview?.completedReviews || 0 }}</strong>
        <small>虚拟诊室提交记录</small>
      </div>
    </section>

    <section class="grid two-col">
      <!-- Knowledge Radar -->
      <el-card shadow="never">
        <template #header>知识点掌握度</template>
        <div ref="radarRef" class="chart-box"></div>
        <el-empty v-if="!masteryData.length" description="暂无训练数据" :image-size="80" />
      </el-card>

      <!-- 30-day Trend -->
      <el-card shadow="never">
        <template #header>近30天分数趋势</template>
        <div ref="trendRef" class="chart-box"></div>
        <el-empty v-if="!trendHasData" description="暂无趋势数据" :image-size="80" />
      </el-card>
    </section>

    <section class="grid two-col">
      <!-- Weak Points -->
      <el-card shadow="never">
        <template #header>
          <div class="card-header-row">
            <span>薄弱知识点</span>
            <el-button v-if="weakPoints.length" size="small" type="primary" @click="goPractice">去虚拟诊室练习</el-button>
          </div>
        </template>
        <el-table v-if="weakPoints.length" :data="weakPoints" size="small">
          <el-table-column prop="name" label="知识点" />
          <el-table-column prop="wrong" label="错误" width="70" />
          <el-table-column prop="total" label="总次数" width="70" />
          <el-table-column label="错误率" width="120">
            <template #default="{ row }">
              <el-progress :percentage="row.rate" :color="row.rate > 50 ? '#f56c6c' : '#e6a23c'" :stroke-width="14" />
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无薄弱点数据，继续加油" :image-size="80" />
      </el-card>

      <!-- Recommend Cases -->
      <el-card shadow="never">
        <template #header>个性化病例推荐</template>
        <div v-if="recommendCases.length" class="recommend-list">
          <div v-for="c in recommendCases" :key="c.id" class="recommend-item">
            <div>
              <strong>{{ c.name }}</strong>
              <span>{{ c.pattern }} · {{ diffLabel(c.difficulty) }}</span>
              <small>{{ c.complaint }}</small>
            </div>
            <el-button size="small" type="primary" @click="goToCase(c.id)">去训练</el-button>
          </div>
        </div>
        <el-empty v-else description="完成更多训练后获取推荐" :image-size="80" />
      </el-card>
    </section>

    <!-- Wrong Questions -->
    <el-card shadow="never" style="margin-top: 16px">
      <template #header>错题本</template>
      <div v-if="wrongQuestions.length">
        <div v-for="(q, i) in wrongQuestions" :key="i" class="wrong-item">
          <p class="wrong-stem">{{ i + 1 }}. {{ q.stem }}</p>
          <div class="wrong-meta">
            <el-tag size="small" type="danger">你的答案: {{ q.yourAnswer }}</el-tag>
            <el-tag size="small" type="success">正确: {{ q.correctAnswer }}</el-tag>
            <span v-if="q.analysis" class="wrong-analysis">{{ q.analysis }}</span>
          </div>
        </div>
      </div>
      <el-empty v-else description="暂无错题记录" :image-size="80" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { statsApi } from '../api/stats'
import * as echarts from 'echarts'

const router = useRouter()
const loading = ref(true)
const overview = ref<any>(null)
const weakPoints = ref<any[]>([])
const wrongQuestions = ref<any[]>([])
const recommendCases = ref<any[]>([])
const masteryData = ref<any[]>([])
const trendHasData = ref(false)
const radarRef = ref<HTMLElement>()
const trendRef = ref<HTMLElement>()

const diffLabel = (d: number) => d === 1 ? '简单' : d === 3 ? '困难' : '中等'

const goPractice = () => router.push('/education/simulation')
const goToCase = (_id: number) => router.push('/education/simulation')

const loadData = async () => {
  loading.value = true
  try {
    const ov = await statsApi.myOverview()
    overview.value = ov
    weakPoints.value = ov.weakPoints || []
    masteryData.value = ov.knowledgeMastery || []
    trendHasData.value = (ov.trend || []).some((t: any) => t.avgScore != null)

    const [wq, rc] = await Promise.all([
      statsApi.myWrongQuestions().catch(() => []),
      statsApi.myRecommendCases().catch(() => []),
    ])
    wrongQuestions.value = wq || []
    recommendCases.value = rc || []

    await nextTick()
    renderCharts()
  } catch {
    // Backend unavailable — show empty state with hints
    overview.value = { totalAnswers: 0, avgScore: 0, recentAvgScore: 0, weakPointCount: 0, completedReviews: 0, trend: [], weakPoints: [], knowledgeMastery: [] }
  } finally {
    loading.value = false
  }
}

const renderCharts = () => {
  // Radar
  if (radarRef.value && masteryData.value.length) {
    const chart = echarts.init(radarRef.value)
    chart.setOption({
      radar: {
        indicator: masteryData.value.map((m: any) => ({ name: m.name, max: 100 })),
        center: ['50%', '55%'],
        radius: '70%',
      },
      series: [{
        type: 'radar',
        data: [{ value: masteryData.value.map((m: any) => m.rate), name: '掌握度', areaStyle: { color: 'rgba(58,95,67,0.25)' } }],
        lineStyle: { color: '#3A5F43' },
        itemStyle: { color: '#3A5F43' },
      }],
    })
  }

  // Trend
  if (trendRef.value && overview.value?.trend) {
    const chart = echarts.init(trendRef.value)
    const dates = overview.value.trend.map((t: any) => t.date.slice(5))
    const scores = overview.value.trend.map((t: any) => t.avgScore)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: dates, axisLabel: { interval: 6, rotate: 30, fontSize: 10 } },
      yAxis: { type: 'value', min: 0, max: 100 },
      series: [{
        type: 'line', data: scores, smooth: true,
        lineStyle: { color: '#3A5F43' },
        itemStyle: { color: '#3A5F43' },
        areaStyle: { color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(58,95,67,0.3)' },
          { offset: 1, color: 'rgba(58,95,67,0.02)' },
        ]) },
      }],
      grid: { left: 40, right: 16, top: 16, bottom: 40 },
    })
  }
}

onMounted(loadData)
</script>

<style scoped>
.learning-page { max-width: 1360px; margin: 0 auto; }
.kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.kpi-card { background: var(--theme-paper, #FDFBF5); border: 1px solid #d4ccc0; border-radius: 4px; padding: 18px; text-align: center; }
.kpi-card span { display: block; font-size: 13px; color: #909399; }
.kpi-card strong { display: block; font-size: 28px; color: var(--theme-primary-deep, #1A2B20); margin: 6px 0; }
.kpi-card small { font-size: 12px; color: #b0a08a; }
.grid.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 16px; }
.chart-box { width: 100%; height: 340px; }
.card-header-row { display: flex; justify-content: space-between; align-items: center; }
.recommend-item { display: flex; justify-content: space-between; align-items: center; padding: 12px 0; border-bottom: 1px dashed #e0d8c8; }
.recommend-item:last-child { border-bottom: none; }
.recommend-item strong { display: block; color: #1A2B20; }
.recommend-item span { font-size: 12px; color: #5A3D2B; margin-right: 8px; }
.recommend-item small { display: block; font-size: 12px; color: #999; margin-top: 2px; }
.wrong-item { padding: 12px 0; border-bottom: 1px dashed #e0d8c8; }
.wrong-item:last-child { border-bottom: none; }
.wrong-stem { font-weight: 600; color: #1A2B20; margin: 0 0 8px; }
.wrong-meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.wrong-analysis { font-size: 13px; color: #909399; }
@media (max-width: 960px) { .kpi-grid { grid-template-columns: repeat(2, 1fr); } .grid.two-col { grid-template-columns: 1fr; } }
</style>
