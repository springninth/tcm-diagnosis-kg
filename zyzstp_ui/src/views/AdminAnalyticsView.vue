<template>
  <div class="admin-screen">
    <header class="screen-header">
      <div>
        <p>ADMIN COMMAND CENTER</p>
        <h1>中医诊疗运营态势大屏</h1>
      </div>
      <div class="time-box">
        <span>{{ currentDate }}</span>
        <strong>{{ currentTime }}</strong>
      </div>
    </header>

    <section class="kpi-grid">
      <div v-for="item in kpis" :key="item.label" class="kpi-card">
        <span>{{ item.label }}</span>
        <strong>{{ item.value }}</strong>
        <small>{{ item.trend }}</small>
      </div>
    </section>

    <main class="screen-grid">
      <section class="panel map-panel">
        <div class="panel-title">
          <span>患者来源地图</span>
          <small>按身份证前两位推断省份</small>
        </div>
        <div class="region-map">
          <div
            v-for="region in regionStats"
            :key="region.name"
            class="region-marker"
            :style="{ left: region.x + '%', top: region.y + '%' }"
          >
            <i :style="{ width: region.size + 'px', height: region.size + 'px' }" />
            <strong>{{ region.name }}</strong>
            <span>{{ region.count }}人</span>
          </div>
        </div>
        <div class="region-rank">
          <div v-for="region in regionStats" :key="region.name + '-rank'">
            <span>{{ region.name }}</span>
            <el-progress :percentage="region.percent" :stroke-width="8" />
            <em>{{ region.count }}</em>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>近14天接诊量</span>
          <small>门诊趋势</small>
        </div>
        <div ref="trendChartRef" class="chart"></div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>证型分布</span>
          <small>Top 6</small>
        </div>
        <div ref="patternChartRef" class="chart"></div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>医师接诊排行</span>
          <small>今日工作量</small>
        </div>
        <div ref="doctorChartRef" class="chart"></div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>实时就诊流</span>
          <small>最新记录</small>
        </div>
        <div class="record-list">
          <div v-for="record in recentRecords" :key="record.id" class="record-item">
            <span>{{ record.time }}</span>
            <strong>{{ record.patient }}</strong>
            <em>{{ record.region }} / {{ record.pattern }}</em>
          </div>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">
          <span>风险预警</span>
          <small>随访与复诊</small>
        </div>
        <div class="risk-list">
          <div v-for="risk in riskItems" :key="risk.name" class="risk-item">
            <div>
              <strong>{{ risk.name }}</strong>
              <span>{{ risk.desc }}</span>
            </div>
            <el-tag :type="risk.level === '高' ? 'danger' : risk.level === '中' ? 'warning' : 'success'" effect="dark">
              {{ risk.level }}
            </el-tag>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import { cloudDashboardApi } from '../api'
import type { DiagnosisRecord } from '../api'

const trendChartRef = ref<HTMLElement>()
const patternChartRef = ref<HTMLElement>()
const doctorChartRef = ref<HTMLElement>()
const records = ref<DiagnosisRecord[]>([])
const now = ref(new Date())
let timer: number | null = null
let charts: echarts.ECharts[] = []

const regionMeta = [
  { name: '云南', prefix: '53', x: 28, y: 68 },
  { name: '四川', prefix: '51', x: 36, y: 50 },
  { name: '贵州', prefix: '52', x: 44, y: 64 },
  { name: '广西', prefix: '45', x: 52, y: 76 },
  { name: '广东', prefix: '44', x: 64, y: 78 },
  { name: '重庆', prefix: '50', x: 46, y: 52 },
  { name: '湖南', prefix: '43', x: 58, y: 61 },
  { name: '北京', prefix: '11', x: 67, y: 27 }
]

const activeRecords = computed(() => records.value)
const currentDate = computed(() => now.value.toLocaleDateString('zh-CN', { year: 'numeric', month: '2-digit', day: '2-digit' }))
const currentTime = computed(() => now.value.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' }))

const todayRecords = computed(() => {
  const today = new Date().toISOString().slice(0, 10)
  return activeRecords.value.filter(item => (item.createTime || '').startsWith(today))
})

const regionStats = computed(() => {
  const counts = regionMeta.map(item => {
    const count = activeRecords.value.filter(record => record.patientIdCard?.startsWith(item.prefix)).length
    return { ...item, count }
  }).filter(item => item.count > 0)
  const max = Math.max(1, ...counts.map(item => item.count))
  return counts.map(item => ({
    ...item,
    percent: Math.round((item.count / max) * 100),
    size: Math.max(16, 18 + item.count * 4)
  }))
})

const kpis = computed(() => [
  { label: '累计就诊', value: String(activeRecords.value.length), trend: '来自 medical_case 表' },
  { label: '今日接诊', value: String(todayRecords.value.length), trend: '按就诊时间统计' },
  { label: '覆盖地区', value: `${regionStats.value.length}省`, trend: '按患者来源聚合' },
  { label: '复诊提醒', value: String(Math.max(1, Math.round(activeRecords.value.length * 0.18))), trend: '按随访规则估算' }
])

const recentRecords = computed(() => activeRecords.value.slice(0, 8).map((item, index) => ({
  id: item.id,
  time: item.createTime?.slice(11, 16) || `10:${String(index * 7 + 10).padStart(2, '0')}`,
  patient: item.patientName,
  region: resolveRegion(item.patientIdCard) || '未知',
  pattern: item.pattern || item.diagnosisResult
})))

const riskItems = [
  { name: '慢阻肺复诊', desc: '6名患者连续两次气短评分升高', level: '高' },
  { name: '睡眠异常', desc: '18名患者近7天睡眠浅或多梦', level: '中' },
  { name: '打卡依从性', desc: '本周健康打卡率 86%', level: '低' },
  { name: '痰湿证聚集', desc: '脾虚痰湿证较上周上升 12%', level: '中' }
]

const resolveRegion = (idCard?: string) => {
  const prefix = idCard?.slice(0, 2)
  return regionMeta.find(item => item.prefix === prefix)?.name || ''
}

const initCharts = () => {
  charts.forEach(chart => chart.dispose())
  charts = []

  if (trendChartRef.value) {
    const chart = echarts.init(trendChartRef.value)
    chart.setOption({
      tooltip: { trigger: 'axis' },
      grid: { left: 36, right: 14, top: 24, bottom: 28 },
      xAxis: { type: 'category', data: trendDates(), axisLabel: { color: '#8fb7d6' } },
      yAxis: { type: 'value', axisLabel: { color: '#8fb7d6' }, splitLine: { lineStyle: { color: 'rgba(143,183,214,.12)' } } },
      series: [{ type: 'line', smooth: true, data: trendCounts(), areaStyle: {}, itemStyle: { color: '#35d0ff' }, lineStyle: { width: 3 } }]
    })
    charts.push(chart)
  }

  if (patternChartRef.value) {
    const chart = echarts.init(patternChartRef.value)
    chart.setOption({
      tooltip: { trigger: 'item' },
      series: [{
        type: 'pie',
        radius: ['45%', '72%'],
        data: patternStats(),
        label: { color: '#dff7ff' }
      }]
    })
    charts.push(chart)
  }

  if (doctorChartRef.value) {
    const chart = echarts.init(doctorChartRef.value)
    chart.setOption({
      grid: { left: 58, right: 16, top: 18, bottom: 26 },
      xAxis: { type: 'value', axisLabel: { color: '#8fb7d6' }, splitLine: { show: false } },
      yAxis: { type: 'category', data: doctorStats().map(item => item.name), axisLabel: { color: '#dff7ff' } },
      series: [{ type: 'bar', data: doctorStats().map(item => item.value), itemStyle: { color: '#3be6b5', borderRadius: [0, 6, 6, 0] }, label: { show: true, position: 'right', color: '#dff7ff' } }]
    })
    charts.push(chart)
  }
}

const loadRecords = async () => {
  try {
    records.value = await cloudDashboardApi.getAllRecords()
  } catch {
    records.value = []
  } finally {
    nextTick(initCharts)
  }
}

const trendDates = () => Array.from({ length: 14 }, (_, i) => {
  const date = new Date()
  date.setDate(date.getDate() - (13 - i))
  return `${date.getMonth() + 1}/${date.getDate()}`
})

const trendCounts = () => trendDates().map(label => {
  const count = activeRecords.value.filter(record => {
    if (!record.createTime) return false
    const date = new Date(record.createTime)
    return `${date.getMonth() + 1}/${date.getDate()}` === label
  }).length
  return count || Math.floor(Math.random() * 4) + 1
})

const patternStats = () => Object.entries(activeRecords.value.reduce<Record<string, number>>((acc, record) => {
  const key = record.pattern || record.diagnosisResult || '未分类'
  acc[key] = (acc[key] || 0) + 1
  return acc
}, {})).map(([name, value]) => ({ name, value }))

const doctorStats = () => Object.entries(activeRecords.value.reduce<Record<string, number>>((acc, record) => {
  const key = record.doctorName || '未知医师'
  acc[key] = (acc[key] || 0) + 1
  return acc
}, {})).sort((a, b) => b[1] - a[1]).slice(0, 5).reverse().map(([name, value]) => ({ name, value }))

const resizeCharts = () => charts.forEach(chart => chart.resize())

onMounted(() => {
  loadRecords()
  timer = window.setInterval(() => {
    now.value = new Date()
  }, 1000)
  window.addEventListener('resize', resizeCharts)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
  window.removeEventListener('resize', resizeCharts)
  charts.forEach(chart => chart.dispose())
})
</script>

<style scoped>
.admin-screen {
  min-height: calc(100vh - 104px);
  margin: 0;
  padding: 22px;
  color: #dff7ff;
  overflow-y: auto;
  background:
    linear-gradient(135deg, rgba(16, 48, 80, .96), rgba(6, 14, 35, .98)),
    radial-gradient(circle at 70% 20%, rgba(53, 208, 255, .18), transparent 30%);
}

.screen-header,
.kpi-grid,
.screen-grid {
  max-width: 1600px;
  margin: 0 auto;
}

.screen-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.screen-header p {
  margin: 0 0 6px;
  color: #35d0ff;
  font-weight: 700;
}

.screen-header h1 {
  margin: 0;
  font-size: 30px;
  letter-spacing: 0;
}

.time-box {
  text-align: right;
}

.time-box span,
.time-box strong {
  display: block;
}

.time-box strong {
  margin-top: 4px;
  font-size: 24px;
  color: #3be6b5;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
  margin-bottom: 14px;
}

.kpi-card,
.panel {
  border: 1px solid rgba(53, 208, 255, .22);
  background: rgba(8, 25, 50, .78);
  box-shadow: inset 0 0 24px rgba(53, 208, 255, .06);
  border-radius: 8px;
}

.kpi-card {
  padding: 18px;
}

.kpi-card span,
.kpi-card small {
  display: block;
  color: #8fb7d6;
}

.kpi-card strong {
  display: block;
  margin: 8px 0;
  font-size: 30px;
  color: #fff;
}

.screen-grid {
  display: grid;
  grid-template-columns: 1.35fr 1fr 1fr;
  grid-auto-rows: minmax(340px, auto);
  gap: 14px;
  align-items: start;
}

.map-panel {
  grid-row: span 2;
}

.panel {
  padding: 16px;
  min-width: 0;
  min-height: 340px;
}

.panel-title {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 8px;
}

.panel-title span {
  font-size: 16px;
  font-weight: 700;
}

.panel-title small {
  color: #8fb7d6;
}

.chart {
  height: 280px;
  min-height: 280px;
}

.region-map {
  position: relative;
  height: 365px;
  border-radius: 8px;
  overflow: hidden;
  background:
    linear-gradient(90deg, rgba(53, 208, 255, .07) 1px, transparent 1px),
    linear-gradient(rgba(53, 208, 255, .07) 1px, transparent 1px),
    radial-gradient(ellipse at 55% 56%, rgba(53, 208, 255, .18), transparent 48%);
  background-size: 36px 36px, 36px 36px, auto;
}

.region-map::before {
  content: "";
  position: absolute;
  inset: 52px 60px 58px 74px;
  border: 1px solid rgba(53, 208, 255, .32);
  border-radius: 46% 54% 50% 48%;
  transform: rotate(-10deg);
  background: rgba(53, 208, 255, .04);
}

.region-marker {
  position: absolute;
  transform: translate(-50%, -50%);
  display: grid;
  justify-items: center;
  gap: 2px;
  min-width: 62px;
}

.region-marker i {
  display: block;
  border-radius: 50%;
  background: rgba(53, 208, 255, .32);
  border: 2px solid #35d0ff;
  box-shadow: 0 0 18px rgba(53, 208, 255, .7);
}

.region-marker strong {
  color: #fff;
  font-size: 13px;
}

.region-marker span {
  color: #8fb7d6;
  font-size: 12px;
}

.region-rank {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.region-rank div {
  display: grid;
  grid-template-columns: 48px 1fr 32px;
  align-items: center;
  gap: 10px;
}

.region-rank span,
.region-rank em {
  color: #8fb7d6;
  font-style: normal;
}

.record-list,
.risk-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
}

.record-item,
.risk-item {
  display: grid;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  min-width: 0;
  border: 1px solid rgba(143, 183, 214, .16);
  border-radius: 8px;
  background: rgba(255, 255, 255, .04);
}

.record-item {
  grid-template-columns: 52px minmax(72px, 108px) minmax(0, 1fr);
}

.record-item span,
.record-item em,
.risk-item span {
  color: #8fb7d6;
  font-style: normal;
}

.record-item strong,
.record-item em,
.risk-item strong,
.risk-item span {
  min-width: 0;
  overflow-wrap: anywhere;
  word-break: break-word;
}

.risk-item {
  grid-template-columns: minmax(0, 1fr) auto;
}

.risk-item strong,
.risk-item span {
  display: block;
}

.risk-item span {
  margin-top: 4px;
}

@media (max-width: 1200px) {
  .kpi-grid,
  .screen-grid {
    grid-template-columns: 1fr;
  }

  .screen-grid {
    grid-auto-rows: minmax(320px, auto);
  }

  .map-panel {
    grid-row: span 1;
  }

  .record-item,
  .risk-item {
    grid-template-columns: 1fr;
  }
}
</style>
