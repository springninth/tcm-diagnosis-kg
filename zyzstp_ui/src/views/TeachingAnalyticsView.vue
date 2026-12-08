<template>
  <div class="analytics-page">
    <section class="page-head">
      <div>
        <p>教学实训</p>
        <h1>教学统计分析</h1>
        <span>全班学情概览、知识点掌握热力图、成绩分布与学生排名</span>
      </div>
    </section>

    <!-- KPI -->
    <section class="kpi-grid">
      <div class="kpi-card"><span>学生人数</span><strong>{{ overview?.totalStudents || 0 }}</strong></div>
      <div class="kpi-card"><span>总提交次数</span><strong>{{ overview?.totalSubmissions || 0 }}</strong></div>
      <div class="kpi-card"><span>平均分</span><strong>{{ overview?.avgScore || 0 }}</strong></div>
      <div class="kpi-card"><span>通过率</span><strong>{{ overview?.passRate || 0 }}%</strong></div>
    </section>

    <!-- Charts row -->
    <section class="grid two-col">
      <el-card shadow="never">
        <template #header>知识点掌握热力图</template>
        <div ref="heatmapRef" class="chart-box"></div>
        <el-empty v-if="!heatmapData.length" description="暂无数据" :image-size="80" />
      </el-card>
      <el-card shadow="never">
        <template #header>成绩分布</template>
        <div ref="distRef" class="chart-box"></div>
      </el-card>
    </section>

    <section class="grid two-col">
      <!-- Student Ranking -->
      <el-card shadow="never">
        <template #header>学生排行榜</template>
        <el-table :data="ranking" size="small" v-if="ranking.length">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentId" label="学号" width="80" />
          <el-table-column prop="avgScore" label="平均分" width="100">
            <template #default="{ row }">
              <el-tag :type="row.avgScore >= 80 ? 'success' : row.avgScore >= 60 ? 'warning' : 'danger'">{{ row.avgScore }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="count" label="答题数" width="80" />
          <el-table-column label="进度条">
            <template #default="{ row }">
              <el-progress :percentage="Math.min(row.avgScore, 100)" :stroke-width="10" :color="row.avgScore >= 60 ? '#3A5F43' : '#8A2B2B'" />
            </template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无排名数据" :image-size="80" />
      </el-card>

      <!-- Case Stats -->
      <el-card shadow="never">
        <template #header>病例完成统计</template>
        <el-table :data="caseStats" size="small" v-if="caseStats.length">
          <el-table-column prop="caseName" label="病例" min-width="130" show-overflow-tooltip />
          <el-table-column prop="pattern" label="证型" width="100" />
          <el-table-column prop="completions" label="完成" width="60" />
          <el-table-column prop="avgScore" label="均分" width="70" />
          <el-table-column prop="passRate" label="通过率" width="80">
            <template #default="{ row }">{{ row.passRate }}%</template>
          </el-table-column>
        </el-table>
        <el-empty v-else description="暂无病例数据" :image-size="80" />
      </el-card>
    </section>

    <!-- Recent Activity -->
    <el-card shadow="never" style="margin-top: 16px">
      <template #header>近期活动</template>
      <el-timeline v-if="activity.length">
        <el-timeline-item
          v-for="(item, i) in activity"
          :key="i"
          :timestamp="formatTime(item.time)"
          placement="top"
        >
          <strong>{{ item.type }}</strong> — 学生#{{ item.studentId }} 完成「{{ item.caseName }}」
          <el-tag size="small" :type="item.score >= 80 ? 'success' : item.score >= 60 ? 'warning' : 'danger'" style="margin-left: 8px">
            {{ item.score }}分
          </el-tag>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="暂无活动记录" :image-size="80" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref, nextTick } from 'vue'
import { statsApi } from '../api/stats'
import * as echarts from 'echarts'

const overview = ref<any>(null)
const heatmapData = ref<any[]>([])
const ranking = ref<any[]>([])
const caseStats = ref<any[]>([])
const activity = ref<any[]>([])
const distData = ref<{ label: string; count: number }[]>([])

const heatmapRef = ref<HTMLElement>()
const distRef = ref<HTMLElement>()

const formatTime = (t: string) => {
  if (!t) return ''
  return t.slice(0, 16).replace('T', ' ')
}

const loadData = async () => {
  try {
    const [ov, hm, dist, rk, cs, act] = await Promise.all([
      statsApi.classOverview(),
      statsApi.knowledgeHeatmap(),
      statsApi.scoreDistribution(),
      statsApi.studentRanking(),
      statsApi.caseStats(),
      statsApi.recentActivity(12),
    ])
    overview.value = ov
    heatmapData.value = hm || []
    ranking.value = rk || []
    caseStats.value = cs || []
    activity.value = act || []
    distData.value = (dist as any)?.distribution || []

    await nextTick()
    renderCharts()
  } catch { /* demo mode */ }
}

const renderCharts = () => {
  // Heatmap
  if (heatmapRef.value && heatmapData.value.length) {
    const chart = echarts.init(heatmapRef.value)
    const names = heatmapData.value.map((h: any) => h.name)
    const rates = heatmapData.value.map((h: any) => h.rate)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: names, axisLabel: { rotate: 30, fontSize: 10 } },
      yAxis: { type: 'value', name: '正确率(%)', max: 100 },
      series: [{
        type: 'bar', data: rates.map((r: number) => ({
          value: r,
          itemStyle: { color: r >= 80 ? '#3A5F43' : r >= 60 ? '#e6a23c' : '#f56c6c' }
        })),
      }],
      grid: { left: 50, right: 16, top: 16, bottom: 60 },
    })
  }

  // Distribution
  if (distRef.value && distData.value.length) {
    const chart = echarts.init(distRef.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: distData.value.map((d: any) => d.label) },
      yAxis: { type: 'value', name: '人数' },
      series: [{ type: 'bar', data: distData.value.map((d: any) => d.count),
        itemStyle: { color: '#3A5F43' } }],
      grid: { left: 40, right: 16, top: 16, bottom: 30 },
    })
  }
}

onMounted(loadData)
</script>

<style scoped>
.analytics-page { max-width: 1360px; margin: 0 auto; }
.kpi-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.kpi-card { background: var(--theme-paper, #FDFBF5); border: 1px solid #d4ccc0; border-radius: 4px; padding: 18px; text-align: center; }
.kpi-card span { display: block; font-size: 13px; color: #909399; }
.kpi-card strong { display: block; font-size: 28px; color: var(--theme-primary-deep, #1A2B20); margin: 6px 0; }
.grid.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 16px; }
.chart-box { width: 100%; height: 320px; }
@media (max-width: 960px) { .kpi-grid, .grid.two-col { grid-template-columns: 1fr; } }
</style>
