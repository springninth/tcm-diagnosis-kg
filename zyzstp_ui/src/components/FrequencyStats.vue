<template>
  <div class="stats-container">
    <div class="stats-section">
      <h4 class="section-title">
        <el-icon><Warning /></el-icon>
        本月高频症状 TOP5
      </h4>
      <div class="chart-wrapper" ref="symptomsChartRef"></div>
    </div>
    <div class="stats-section">
      <h4 class="section-title">
        <el-icon><FirstAidKit /></el-icon>
        本月高频证素 TOP5
      </h4>
      <div class="chart-wrapper" ref="syndromesChartRef"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import { Warning, FirstAidKit } from '@element-plus/icons-vue'
import type { DashboardOverview } from '../api'

const props = defineProps<{
  data: DashboardOverview | null
}>()

const symptomsChartRef = ref<HTMLElement>()
const syndromesChartRef = ref<HTMLElement>()
let symptomsChart: echarts.ECharts | null = null
let syndromesChart: echarts.ECharts | null = null

const initCharts = () => {
  if (symptomsChartRef.value) {
    symptomsChart = echarts.init(symptomsChartRef.value, 'dark')
  }
  if (syndromesChartRef.value) {
    syndromesChart = echarts.init(syndromesChartRef.value, 'dark')
  }
  window.addEventListener('resize', handleResize)
}

const handleResize = () => {
  symptomsChart?.resize()
  syndromesChart?.resize()
}

const getBarOption = (data: { name: string; count: number; percentage: number }[], color: string): echarts.EChartsOption => {
  const names = data.map(d => d.name)
  const values = data.map(d => d.count)

  return {
    backgroundColor: 'transparent',
    grid: {
      left: '3%',
      right: '8%',
      bottom: '5%',
      top: '5%',
      containLabel: true
    },
    xAxis: {
      type: 'value',
      axisLine: { show: false },
      axisLabel: { show: false },
      splitLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.1)',
          type: 'dashed'
        }
      }
    },
    yAxis: {
      type: 'category',
      data: names.reverse(),
      axisLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.3)'
        }
      },
      axisLabel: {
        color: 'rgba(255, 255, 255, 0.8)',
        fontSize: 12,
        width: 80,
        overflow: 'truncate'
      }
    },
    series: [
      {
        type: 'bar',
        data: values.reverse().map((v) => ({
          value: v,
          itemStyle: {
            color: new (echarts as any).graphic.LinearGradient(0, 0, 1, 0, [
              { offset: 0, color: color },
              { offset: 1, color: adjustColor(color, 20) }
            ]),
            borderRadius: [0, 4, 4, 0]
          }
        })),
        barWidth: 16,
        label: {
          show: true,
          position: 'right',
          color: '#fff',
          formatter: '{c}次'
        }
      }
    ]
  }
}

const adjustColor = (color: string, percent: number) => {
  // 简单的颜色变亮函数
  const num = parseInt(color.replace('#', ''), 16)
  const amt = Math.round(2.55 * percent)
  const R = (num >> 16) + amt
  const G = ((num >> 8) & 0x00ff) + amt
  const B = (num & 0x0000ff) + amt
  return '#' + (0x1000000 + (R < 255 ? (R < 1 ? 0 : R) : 255) * 0x10000 +
    (G < 255 ? (G < 1 ? 0 : G) : 255) * 0x100 +
    (B < 255 ? (B < 1 ? 0 : B) : 255))
    .toString(16).slice(1)
}

const renderCharts = () => {
  if (!props.data) return

  if (props.data.topSymptoms?.length && symptomsChart) {
    symptomsChart.setOption(getBarOption(props.data.topSymptoms, '#f56c6c'))
  }

  if (props.data.topSyndromes?.length && syndromesChart) {
    syndromesChart.setOption(getBarOption(props.data.topSyndromes, '#409eff'))
  }
}

watch(() => props.data, () => {
  nextTick(() => {
    renderCharts()
  })
}, { deep: true })

onMounted(() => {
  initCharts()
  renderCharts()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  symptomsChart?.dispose()
  syndromesChart?.dispose()
})
</script>

<style scoped>
.stats-container {
  display: flex;
  flex-direction: column;
  gap: 16px;
  height: 100%;
}

.stats-section {
  flex: 1;
  background: rgba(30, 40, 70, 0.5);
  border-radius: 8px;
  padding: 12px;
  display: flex;
  flex-direction: column;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0 0 12px 0;
  font-size: 14px;
  color: #e0e0e0;
  font-weight: 500;
}

.chart-wrapper {
  flex: 1;
  min-height: 100px;
  height: 100%;
}
</style>
