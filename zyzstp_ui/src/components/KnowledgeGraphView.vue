<template>
  <div class="knowledge-graph">
    <div v-if="!hasGraph" class="empty-state">
      <el-empty description="完成今日打卡后将显示病机知识图谱" :image-size="60">
        <template #description>
          <p class="empty-text">完成今日打卡后将显示病机知识图谱</p>
        </template>
      </el-empty>
    </div>

    <div class="chart-shell">
      <div ref="chartContainer" class="chart-container"></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import type { KnowledgeGraph } from '../api'

const props = defineProps<{
  graph: KnowledgeGraph | null
}>()

const chartContainer = ref<HTMLElement | null>(null)
let chartInstance: echarts.ECharts | null = null

const hasGraph = ref(false)

const getCategoryColor = (category: string): string => {
  const colorMap: { [key: string]: string } = {
    '证候': '#409eff',
    '证素': '#f56c6c',
    '症状': '#67c23a',
    '药物': '#e6a23c',
    '方剂': '#c45656',
    '穴位': '#909399',
    '治法': '#a855f7'
  }

  for (const key in colorMap) {
    if (category.includes(key)) {
      return colorMap[key] || '#409eff'
    }
  }
  return '#409eff'
}

const getCategorySize = (category: string): number => {
  if (category.includes('证候') || category.includes('证素')) {
    return 50
  } else if (category.includes('症状')) {
    return 30
  }
  return 35
}

const ensureChart = () => {
  if (!chartContainer.value) return false
  if (!chartInstance) {
    chartInstance = echarts.init(chartContainer.value)
    window.addEventListener('resize', handleResize)
  }
  return true
}

const initChart = () => {
  console.log('=== initChart 被调用 ===')
  console.log('chartContainer.value:', chartContainer.value)
  ensureChart()
  console.log('ECharts 实例创建成功:', !!chartInstance)
}

const handleResize = () => {
  chartInstance?.resize()
}

const renderGraph = (graph: KnowledgeGraph) => {
  console.log('=== renderGraph 被调用 ===')
  console.log('chartInstance 存在:', !!chartInstance)
  console.log('chartContainer 元素:', chartContainer.value)
  console.log('graph 数据:', graph)
  
  if (!ensureChart() || !graph) {
    console.log('图表实例或图谱数据为空')
    return
  }

  console.log('开始渲染知识图谱，节点数:', graph.nodes?.length, '边数:', graph.edges?.length)

  if (!graph.nodes || graph.nodes.length === 0) {
    console.warn('图谱节点为空')
    hasGraph.value = false
    return
  }

  const nodes = graph.nodes.map(node => ({
    id: node.id,
    name: node.name || node.id || 'Unknown',
    category: node.category || 'Unknown',
    symbolSize: getCategorySize(node.category || ''),
    itemStyle: {
      color: getCategoryColor(node.category || ''),
      borderColor: 'rgba(255,255,255,0.55)',
      borderWidth: 1
    }
  }))

  const edges = (graph.edges || []).map(edge => ({
    source: edge.source,
    target: edge.target,
    lineStyle: {
      curveness: 0.3,
      color: 'rgba(169, 208, 255, 0.42)',
      width: 1
    }
  }))

  const categories = Array.from(new Set(graph.nodes.map(n => n.category)))
    .map(cat => ({
      name: cat,
      itemStyle: {
        color: getCategoryColor(cat)
      }
    }))

  const option: echarts.EChartsOption = {
    backgroundColor: '#0b1733',
    tooltip: {
      trigger: 'item',
      backgroundColor: 'rgba(20, 28, 58, 0.9)',
      borderColor: '#409eff',
      textStyle: {
        color: '#e0e0e0'
      },
      formatter: (params: any) => {
        if (params.dataType === 'node') {
          return `<div style="padding: 8px;"><b style="color: #8dd6ff;">${params.data.name}</b><br/><span style="color: #c9d8ff; font-size: 12px;">类别: ${params.data.category}</span></div>`
        } else if (params.dataType === 'edge') {
          return `<div style="padding: 8px;"><span style="color: #c9d8ff;">${params.data.label?.formatter || '关联'}</span></div>`
        }
        return ''
      }
    },
    legend: [{
      data: categories.map(c => c.name),
      orient: 'horizontal',
      left: 'center',
      top: 5,
      textStyle: {
        color: 'rgba(230, 240, 255, 0.95)',
        fontSize: 10
      },
      itemWidth: 12,
      itemHeight: 12
    }],
    series: [{
      type: 'graph',
      layout: 'force',
      data: nodes,
      links: edges,
      categories: categories,
      roam: true,
      draggable: true,
      edgeSymbol: ['none', 'arrow'],
      edgeSymbolSize: 8,
      label: {
        show: false,
        position: 'right',
        formatter: '{b}',
        fontSize: 10,
        fontWeight: 'bold',
        color: '#f3fbff'
      },
      emphasis: {
        label: {
          show: true,
          color: '#ffffff'
        },
        focus: 'adjacency',
        lineStyle: {
          width: 3
        }
      },
      labelLayout: {
        hideOverlap: true
      },
      scaleLimit: {
        min: 0.5,
        max: 3
      },
      force: {
        repulsion: 1200,
        gravity: 0.03,
        edgeLength: 130,
        layoutAnimation: true,
        friction: 0.6
      }
    }]
  }

  console.log('准备设置 ECharts option...')
  const instance = chartInstance
  if (!instance) return
  instance.clear()
  instance.setOption(option, true)
  
  setTimeout(() => {
    chartInstance?.resize()
    console.log('✅ 知识图谱渲染完成并调整大小！')
  }, 50)
}


watch(() => props.graph, (newGraph) => {
  console.log('知识图谱数据变化:', newGraph)
  if (newGraph && newGraph.nodes && newGraph.nodes.length > 0) {
    console.log('准备渲染图谱，节点数量:', newGraph.nodes.length)
    hasGraph.value = true
    nextTick(() => {
      requestAnimationFrame(() => {
        initChart()
        chartInstance?.resize()
        setTimeout(() => {
          renderGraph(newGraph)
          chartInstance?.resize()
        }, 120)
      })
    })
  } else {
    console.log('图谱数据为空或无效')
    hasGraph.value = false
    chartInstance?.clear()
  }
}, { deep: true, immediate: true })

onMounted(() => {
  initChart()
  if (props.graph && props.graph.nodes?.length) {
    renderGraph(props.graph)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chartInstance?.dispose()
})
</script>

<style scoped>
.knowledge-graph {
  height: 100%;
  display: flex;
  flex-direction: column;
  background: transparent;
  min-height: 0;
  position: relative;
}

.empty-state {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2;
  background: linear-gradient(180deg, rgba(8, 16, 41, 0.42), rgba(8, 16, 41, 0.1));
  border-radius: 18px;
}

.empty-text {
  color: rgba(230, 240, 255, 0.6);
  font-size: 13px;
  margin-top: 8px;
}

.chart-shell {
  flex: 1;
  min-height: 0;
  border-radius: 18px;
  overflow: hidden;
  background:
    radial-gradient(circle at top, rgba(63, 153, 255, 0.24), transparent 32%),
    linear-gradient(180deg, #0b1733 0%, #091228 100%);
  border: 1px solid rgba(91, 156, 255, 0.18);
}

.chart-container {
  width: 100%;
  height: 100%;
  min-height: 200px;
  background: transparent;
}
</style>
