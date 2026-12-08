<template>
  <div class="trend-chart-container" ref="chartRef"></div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'
import type { TrendData } from '../api'

const props = defineProps<{
  data: TrendData | null
}>()

const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

const initChart = () => {
  if (!chartRef.value) return

  chartInstance = echarts.init(chartRef.value, 'dark')
  window.addEventListener('resize', handleResize)
}

const handleResize = () => {
  chartInstance?.resize()
}

const renderChart = () => {
  if (!chartInstance || !props.data || !props.data.dates.length) return

  const dates = props.data.dates.map(d => d.slice(5)) // 只显示 MM-DD
  const scores = props.data.severityScores

  // 根据得分确定颜色
  const getColor = (score: number) => {
    if (score < 20) return '#67c23a' // 绿色 - 轻度
    if (score < 35) return '#e6a23c' // 黄色 - 中度
    return '#f56c6c' // 红色 - 重度
  }

  const option: echarts.EChartsOption = {
    backgroundColor: 'transparent',
    title: {
      text: '30天证候严重度趋势',
      left: 'center',
      top: 5,
      textStyle: {
        fontSize: 16,
        fontWeight: 'bold',
        color: '#e0e0e0'
      }
    },
    tooltip: {
      trigger: 'axis',
      backgroundColor: 'rgba(20, 28, 58, 0.9)',
      borderColor: '#409eff',
      borderWidth: 1,
      textStyle: {
        color: '#e0e0e0'
      },
      formatter: (params: any) => {
        const index = params[0].dataIndex
        const point = props.data?.trendPoints?.[index]
        if (!point) return ''
        return `
          <div style="padding: 10px;">
            <div style="font-weight: bold; margin-bottom: 8px; color: #409eff;">${point.date}</div>
            <div>证候得分: <span style="color: ${getColor(point.severityScore)}; font-weight: bold;">${point.severityScore}</span></div>
            <div>主要证型: ${point.primarySyndrome}</div>
            <div>主要症状: ${point.primarySymptom}</div>
          </div>
        `
      }
    },
    grid: {
      left: '50',
      right: '30',
      bottom: '30',
      top: '50',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: dates,
      axisLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.3)'
        }
      },
      axisLabel: {
        color: 'rgba(255, 255, 255, 0.7)',
        fontSize: 11
      }
    },
    yAxis: {
      type: 'value',
      name: '严重度得分',
      nameTextStyle: {
        color: 'rgba(255, 255, 255, 0.7)',
        fontSize: 12
      },
      axisLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.3)'
        }
      },
      axisLabel: {
        color: 'rgba(255, 255, 255, 0.7)'
      },
      splitLine: {
        lineStyle: {
          color: 'rgba(255, 255, 255, 0.1)',
          type: 'dashed'
        }
      }
    },
    visualMap: {
      show: false,
      dimension: 1,
      pieces: [
        { lte: 20, color: '#67c23a' },
        { gt: 20, lte: 35, color: '#e6a23c' },
        { gt: 35, color: '#f56c6c' }
      ]
    },
    series: [
      {
        name: '证候得分',
        type: 'line',
        smooth: true,
        symbol: 'circle',
        symbolSize: 8,
        lineStyle: {
          width: 3,
          shadowColor: 'rgba(64, 158, 255, 0.5)',
          shadowBlur: 10
        },
        itemStyle: {
          borderWidth: 2,
          borderColor: '#fff'
        },
        areaStyle: {
          color: new (echarts as any).graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(64, 158, 255, 0.4)' },
            { offset: 1, color: 'rgba(64, 158, 255, 0.05)' }
          ])
        },
        data: scores,
        markLine: {
          silent: true,
          lineStyle: {
            color: 'rgba(255, 255, 255, 0.3)',
            type: 'dashed'
          },
          data: [
            { yAxis: 20, label: { formatter: '轻度阈值', color: 'rgba(255,255,255,0.6)' } },
            { yAxis: 35, label: { formatter: '重度阈值', color: 'rgba(255,255,255,0.6)' } }
          ]
        }
      }
    ]
  }

  chartInstance.setOption(option)
}

watch(() => props.data, () => {
  nextTick(() => {
    renderChart()
  })
}, { deep: true })

onMounted(() => {
  initChart()
  renderChart()
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
})
</script>

<style scoped>
.trend-chart-container {
  width: 100%;
  height: 100%;
  min-height: 200px;
}
</style>
