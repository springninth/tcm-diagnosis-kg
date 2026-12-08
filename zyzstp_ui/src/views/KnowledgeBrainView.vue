<template>
  <div class="brain-page">
    <section class="hero">
      <div>
        <p class="eyebrow">KNOWLEDGE GRAPH CENTER</p>
        <h1>知识图谱展示中心</h1>
        <p class="summary">
          基于 Cytoscape 导出的原始结构化图谱，展示血液透析中医辨证场景中的症候、证素、证名与病名关联网络。
        </p>
      </div>

      <div class="hero-actions">
        <el-button type="primary" :loading="loading" @click="loadGraph">
          <el-icon><TrendCharts /></el-icon>
          重新载入
        </el-button>
        <el-button plain @click="resetView">重置视角</el-button>
      </div>

      <div class="hero-stats">
        <div v-for="card in statCards" :key="card.label" class="stat-card">
          <span>{{ card.label }}</span>
          <strong>{{ card.value }}</strong>
          <small>{{ card.note }}</small>
        </div>
      </div>
    </section>

    <section class="graph-shell">
      <div class="graph-header">
        <div>
          <h2>交互式图谱视图</h2>
          <p>保留原始 Cytoscape 坐标布局，可搜索、可点击、可缩放、可聚焦邻域关系。</p>
        </div>
        <div class="graph-meta">
          <span>{{ displayNodes.length }} 节点</span>
          <span>{{ displayEdges.length }} 关系</span>
        </div>
      </div>

      <div class="toolbar">
        <el-input
          v-model="searchKeyword"
          clearable
          class="search-input"
          placeholder="搜索症候、证素、证名"
          @keyup.enter="locateFirstMatch"
        />
        <el-button type="primary" plain @click="locateFirstMatch">定位实体</el-button>
        <el-button plain @click="clearSelection">清除选中</el-button>
      </div>

      <div v-if="searchCandidates.length" class="search-candidates">
        <button
          v-for="node in searchCandidates"
          :key="node.id"
          class="candidate-chip"
          @click="selectNode(node.id)"
        >
          {{ formatNodeName(node) }}
          <span>{{ node.category }}</span>
        </button>
      </div>

      <div class="category-row">
        <button
          v-for="item in categoryFilters"
          :key="item.name"
          class="category-pill"
          :class="{ active: activeCategory === item.name }"
          @click="switchCategory(item.name)"
        >
          <i :style="{ background: item.color }"></i>
          {{ item.name }}
          <span>{{ item.count }}</span>
        </button>
      </div>

      <div class="main-grid">
        <article class="graph-stage">
          <div class="stage-topbar">
            <span class="hint">滚轮缩放 · 拖动画布 · 点击节点查看关系</span>
            <span class="network-badge">{{ networkName }}</span>
          </div>

          <div class="graph-board">
            <svg
              ref="svgRef"
              class="graph-svg"
              :viewBox="viewBoxText"
              role="img"
              aria-label="真实知识图谱交互视图"
              @wheel.prevent="handleWheel"
              @pointerdown="startPan"
              @pointermove="movePan"
              @pointerup="endPan"
              @pointerleave="endPan"
              @click="clearSelection"
            >
              <defs>
                <pattern id="tech-grid" width="120" height="120" patternUnits="userSpaceOnUse">
                  <path d="M 120 0 L 0 0 0 120" fill="none" stroke="rgba(86, 214, 255, 0.12)" stroke-width="1" />
                </pattern>
                <radialGradient id="node-highlight" cx="50%" cy="50%" r="50%">
                  <stop offset="0%" stop-color="#ffffff" stop-opacity="0.95" />
                  <stop offset="100%" stop-color="#ffffff" stop-opacity="0" />
                </radialGradient>
                <filter id="node-glow" x="-80%" y="-80%" width="260%" height="260%">
                  <feGaussianBlur stdDeviation="10" result="blur" />
                  <feMerge>
                    <feMergeNode in="blur" />
                    <feMergeNode in="SourceGraphic" />
                  </feMerge>
                </filter>
              </defs>

              <rect
                :x="viewBox.x - 600"
                :y="viewBox.y - 600"
                :width="viewBox.width + 1200"
                :height="viewBox.height + 1200"
                fill="url(#tech-grid)"
              />

              <g class="edge-layer">
                <line
                  v-for="edge in displayEdges"
                  :key="edge.id"
                  :x1="edge.sourceNode.x"
                  :y1="edge.sourceNode.y"
                  :x2="edge.targetNode.x"
                  :y2="edge.targetNode.y"
                  :class="edgeClass(edge)"
                />
              </g>

              <g class="node-layer">
                <g
                  v-for="node in displayNodes"
                  :key="node.id"
                  class="node"
                  :transform="`translate(${node.x}, ${node.y})`"
                  @pointerdown.stop
                  @mouseenter="hoveredNodeId = node.id"
                  @mouseleave="hoveredNodeId = ''"
                  @click.stop="selectNode(node.id)"
                >
                  <circle class="node-halo" :r="nodeRadius(node) + 16" :fill="nodeColor(node.category)" />
                  <circle class="node-core" :r="nodeRadius(node)" :fill="nodeColor(node.category)" :class="nodeClass(node)" />
                  <circle class="node-shine" :r="Math.max(6, nodeRadius(node) * 0.4)" fill="url(#node-highlight)" />
                  <text
                    v-if="shouldShowLabel(node)"
                    class="node-label"
                    :y="nodeRadius(node) + 24"
                  >
                    {{ shortNodeName(node) }}
                  </text>
                </g>
              </g>
            </svg>

            <div v-if="graphError" class="graph-overlay">
              <strong>图谱数据加载失败</strong>
              <p>{{ graphError }}</p>
            </div>

            <div class="graph-footer">
              <span>当前焦点：{{ selectedNode ? formatNodeName(selectedNode) : '总览视图' }}</span>
              <span>缩放 {{ zoomPercent }}%</span>
            </div>
          </div>
        </article>

        <aside class="detail-panel">
          <div class="panel-block detail-head">
            <span class="panel-tag">ENTITY</span>
            <h3>{{ selectedNode ? formatNodeName(selectedNode) : '请选择图谱节点' }}</h3>
            <p v-if="selectedNode">
              {{ selectedNode.category }} · 连接度 {{ selectedNode.degree }}
            </p>
            <p v-else>点击图谱中的节点后，这里会显示它的邻域关系、证候联动和来源类别。</p>
          </div>

          <div class="panel-block" v-if="selectedNode">
            <div class="block-title">关系分布</div>
            <div class="stat-grid">
              <div class="mini-stat">
                <strong>{{ selectedNeighborCount }}</strong>
                <span>邻接实体</span>
              </div>
              <div class="mini-stat">
                <strong>{{ selectedRelationSummary.length }}</strong>
                <span>关系类型</span>
              </div>
            </div>
          </div>

          <div class="panel-block" v-if="selectedNode && selectedAssociationItems.length">
            <div class="block-title">证候联动</div>
            <div class="association-list">
              <span v-for="item in selectedAssociationItems" :key="item" class="association-chip">{{ item }}</span>
            </div>
          </div>

          <div class="panel-block" v-if="selectedNode && selectedRelationSummary.length">
            <div class="block-title">关系类型</div>
            <div class="relation-list">
              <div v-for="item in selectedRelationSummary" :key="item.name" class="relation-item">
                <span>{{ item.name }}</span>
                <strong>{{ item.count }}</strong>
              </div>
            </div>
          </div>

          <div class="panel-block" v-if="selectedNeighborGroups.length">
            <div class="block-title">邻域实体</div>
            <div class="neighbor-groups">
              <div v-for="group in selectedNeighborGroups" :key="group.name" class="neighbor-group">
                <div class="neighbor-title">
                  <i :style="{ background: nodeColor(group.name) }"></i>
                  {{ group.name }}
                  <span>{{ group.items.length }}</span>
                </div>
                <div class="neighbor-tags">
                  <span v-for="item in group.items.slice(0, 10)" :key="item.id" class="neighbor-tag" @click="selectNode(item.id)">
                    {{ formatNodeName(item) }}
                  </span>
                </div>
              </div>
            </div>
          </div>

          <div class="panel-block">
            <div class="block-title">知识工程链路</div>
            <div class="flow-list">
              <div v-for="(item, index) in flowNodes" :key="item.title" class="flow-item">
                <span>{{ String(index + 1).padStart(2, '0') }}</span>
                <div>
                  <strong>{{ item.title }}</strong>
                  <p>{{ item.desc }}</p>
                </div>
              </div>
            </div>
          </div>
        </aside>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { TrendCharts } from '@element-plus/icons-vue'

type DemoNode = {
  id: string
  name: string
  category: string
  degree: number
  refid: string
  x: number
  y: number
}

type DemoEdge = {
  id: string
  source: string
  target: string
  relation: string
  weight: number
}

type DemoGraph = {
  meta: {
    networkName: string
    nodeCount: number
    edgeCount: number
    bounds: {
      minX: number
      maxX: number
      minY: number
      maxY: number
    }
  }
  nodes: DemoNode[]
  edges: DemoEdge[]
  symptomToPatterns: Record<string, string[]>
  patternToSymptoms: Record<string, string[]>
}

type ViewBoxState = {
  x: number
  y: number
  width: number
  height: number
}

const loading = ref(false)
const graphError = ref('')
const demoGraph = ref<DemoGraph | null>(null)

const svgRef = ref<SVGSVGElement | null>(null)
const searchKeyword = ref('')
const activeCategory = ref('全部')
const selectedNodeId = ref('')
const hoveredNodeId = ref('')
const viewBox = ref<ViewBoxState>({ x: 0, y: 0, width: 1000, height: 640 })
const dragState = ref<{ startX: number; startY: number; originX: number; originY: number; dragging: boolean } | null>(null)

const categoryColors: Record<string, string> = {
  全部: '#58d2ff',
  症候: '#7b8fff',
  症素: '#36d8c8',
  症名: '#ffbe62',
  证名: '#ff7f93',
  西医病名: '#9d88ff',
  中医病名: '#90de64',
  知识实体: '#7aa8ff'
}

const flowNodes = [
  { title: '知识采集', desc: '提取文献、教材、医案、矩阵与词表中的核心辨证知识。' },
  { title: '术语归一', desc: '统一症候、证素、证名的命名表达，减少实体重复。' },
  { title: '本体设计', desc: '构建症候、证素、证名、病名之间的实体层与关系层。' },
  { title: '关系抽取', desc: '沉淀“对应、关联、归属”等结构化知识边。' },
  { title: '图谱构建', desc: '生成 Cytoscape 结构化网络，并保留原始空间布局。' },
  { title: '推理应用', desc: '服务辨证分析、路径解释、教学演示与案例复盘。' }
]

const networkName = computed(() => demoGraph.value?.meta.networkName || '总网络')

const nodes = computed(() => demoGraph.value?.nodes ?? [])
const edges = computed(() => demoGraph.value?.edges ?? [])

const nodesById = computed(() => {
  const map = new Map<string, DemoNode>()
  nodes.value.forEach(node => map.set(node.id, node))
  return map
})

const adjacencyMap = computed(() => {
  const map = new Map<string, Set<string>>()
  for (const edge of edges.value) {
    if (!map.has(edge.source)) map.set(edge.source, new Set())
    if (!map.has(edge.target)) map.set(edge.target, new Set())
    map.get(edge.source)?.add(edge.target)
    map.get(edge.target)?.add(edge.source)
  }
  return map
})

const edgeMap = computed(() => {
  const map = new Map<string, DemoEdge[]>()
  for (const edge of edges.value) {
    if (!map.has(edge.source)) map.set(edge.source, [])
    if (!map.has(edge.target)) map.set(edge.target, [])
    map.get(edge.source)?.push(edge)
    map.get(edge.target)?.push(edge)
  }
  return map
})

const categoryFilters = computed(() => {
  const counts = new Map<string, number>()
  for (const node of nodes.value) {
    counts.set(node.category, (counts.get(node.category) ?? 0) + 1)
  }

  return [
    { name: '全部', count: nodes.value.length, color: categoryColors['全部'] }
  ].concat(
    Array.from(counts.entries())
      .sort((a, b) => b[1] - a[1])
      .map(([name, count]) => ({
        name,
        count,
        color: nodeColor(name)
      }))
  )
})

const statCards = computed(() => {
  const meta = demoGraph.value?.meta
  const categoryCount = categoryFilters.value.filter(item => item.name !== '全部').length
  const highDegree = nodes.value.filter(node => node.degree >= 30).length

  return [
    { label: '总网络节点', value: String(meta?.nodeCount ?? 0), note: 'Cytoscape 实体数' },
    { label: '总网络关系', value: String(meta?.edgeCount ?? 0), note: '结构化知识边' },
    { label: '节点类型', value: String(categoryCount), note: '实体类别层次' },
    { label: '高连接节点', value: String(highDegree), note: '连接度 ≥ 30' }
  ]
})

const searchCandidates = computed(() => {
  const keyword = searchKeyword.value.trim()
  if (!keyword) return []

  return nodes.value
    .filter(node => !isBrokenName(node.name) && node.name.includes(keyword))
    .sort((a, b) => b.degree - a.degree)
    .slice(0, 8)
})

const selectedNode = computed(() => {
  return selectedNodeId.value ? nodesById.value.get(selectedNodeId.value) ?? null : null
})

const selectedNeighborIds = computed(() => {
  if (!selectedNode.value) return []
  return Array.from(adjacencyMap.value.get(selectedNode.value.id) ?? [])
})

const selectedNeighborCount = computed(() => selectedNeighborIds.value.length)

const selectedRelationSummary = computed(() => {
  if (!selectedNode.value) return []
  const counts = new Map<string, number>()
  for (const edge of edgeMap.value.get(selectedNode.value.id) ?? []) {
    const relation = normalizeRelation(edge.relation)
    counts.set(relation, (counts.get(relation) ?? 0) + 1)
  }
  return Array.from(counts.entries())
    .sort((a, b) => b[1] - a[1])
    .map(([name, count]) => ({ name, count }))
})

const selectedNeighborGroups = computed(() => {
  if (!selectedNode.value) return []
  const groups = new Map<string, DemoNode[]>()
  for (const id of selectedNeighborIds.value) {
    const node = nodesById.value.get(id)
    if (!node) continue
    if (!groups.has(node.category)) groups.set(node.category, [])
    groups.get(node.category)?.push(node)
  }

  return Array.from(groups.entries())
    .map(([name, items]) => ({
      name,
      items: items.sort((a, b) => b.degree - a.degree)
    }))
    .sort((a, b) => b.items.length - a.items.length)
})

const selectedAssociationItems = computed(() => {
  if (!selectedNode.value || !demoGraph.value) return []
  const nodeName = selectedNode.value.name
  const symptomMap = demoGraph.value.symptomToPatterns[nodeName] ?? []
  const patternMap = demoGraph.value.patternToSymptoms[nodeName] ?? []
  return (symptomMap.length ? symptomMap : patternMap).slice(0, 12)
})

const displayNodeIds = computed(() => {
  const pool = new Set<string>()
  const degreeSorted = [...nodes.value].sort((a, b) => b.degree - a.degree)

  const addNode = (id: string) => {
    if (nodesById.value.has(id)) pool.add(id)
  }

  const addNeighborhood = (seedId: string, maxNeighbors = 22) => {
    addNode(seedId)
    const neighbors = Array.from(adjacencyMap.value.get(seedId) ?? [])
      .map(id => nodesById.value.get(id))
      .filter((node): node is DemoNode => Boolean(node))
      .sort((a, b) => b.degree - a.degree)
      .slice(0, maxNeighbors)
    neighbors.forEach(node => addNode(node.id))
  }

  if (selectedNode.value) {
    addNeighborhood(selectedNode.value.id, 40)
    for (const neighborId of selectedNeighborIds.value.slice(0, 8)) {
      addNeighborhood(neighborId, 10)
    }
    return pool
  }

  const seeds = degreeSorted.filter(node => activeCategory.value === '全部' || node.category === activeCategory.value)
  seeds.slice(0, activeCategory.value === '全部' ? 28 : 20).forEach(node => addNeighborhood(node.id, 18))
  return pool
})

const displayNodes = computed(() => {
  return [...displayNodeIds.value]
    .map(id => nodesById.value.get(id))
    .filter((node): node is DemoNode => Boolean(node))
    .sort((a, b) => b.degree - a.degree)
})

const displayEdges = computed(() => {
  const idSet = displayNodeIds.value
  return edges.value
    .filter(edge => idSet.has(edge.source) && idSet.has(edge.target))
    .map(edge => ({
      ...edge,
      sourceNode: nodesById.value.get(edge.source)!,
      targetNode: nodesById.value.get(edge.target)!
    }))
})

const displayBounds = computed(() => {
  if (!displayNodes.value.length) {
    return { minX: -600, maxX: 600, minY: -400, maxY: 400 }
  }

  const xs = displayNodes.value.map(node => node.x)
  const ys = displayNodes.value.map(node => node.y)
  return {
    minX: Math.min(...xs),
    maxX: Math.max(...xs),
    minY: Math.min(...ys),
    maxY: Math.max(...ys)
  }
})

const viewBoxText = computed(() => `${viewBox.value.x} ${viewBox.value.y} ${viewBox.value.width} ${viewBox.value.height}`)
const zoomPercent = computed(() => Math.round((1800 / viewBox.value.width) * 100))

const loadGraph = async () => {
  loading.value = true
  graphError.value = ''

  try {
    const response = await fetch('/knowledge-graph-demo.json', { cache: 'no-store' })
    if (!response.ok) {
      throw new Error(`图谱文件读取失败：${response.status}`)
    }
    const payload = (await response.json()) as DemoGraph
    demoGraph.value = payload

    const defaultNode =
      payload.nodes.find(node => node.name.includes('喘息')) ??
      [...payload.nodes].filter(node => !isBrokenName(node.name)).sort((a, b) => b.degree - a.degree)[0]

    selectedNodeId.value = defaultNode?.id ?? ''
    await nextTick()
    resetView()
  } catch (error: any) {
    graphError.value = error?.message || '图谱文件加载失败'
    ElMessage.error(graphError.value)
  } finally {
    loading.value = false
  }
}

const locateFirstMatch = () => {
  const first = searchCandidates.value[0]
  if (!first) return
  selectNode(first.id)
}

const selectNode = (nodeId: string) => {
  selectedNodeId.value = nodeId
}

const clearSelection = () => {
  selectedNodeId.value = ''
}

const switchCategory = (category: string) => {
  activeCategory.value = category
  if (selectedNode.value && category !== '全部' && selectedNode.value.category !== category) {
    selectedNodeId.value = ''
  }
}

const nodeColor = (category: string) => {
  return categoryColors[category] || categoryColors['知识实体']
}

const isBrokenName = (name: string) => {
  return !name || /[�]/.test(name) || /^\?+$/.test(name) || /\?{2,}/.test(name)
}

const formatNodeName = (node: DemoNode) => {
  return isBrokenName(node.name) ? `${node.category} · ${node.refid}` : node.name
}

const shortNodeName = (node: DemoNode) => {
  const label = formatNodeName(node)
  return label.length > 8 ? `${label.slice(0, 8)}…` : label
}

const nodeRadius = (node: DemoNode) => {
  return Math.max(10, Math.min(34, 8 + Math.sqrt(node.degree) * 2.1))
}

const shouldShowLabel = (node: DemoNode) => {
  if (selectedNodeId.value === node.id || hoveredNodeId.value === node.id) return true
  if (isBrokenName(node.name)) return false
  return node.degree >= 40
}

const normalizeRelation = (relation: string) => {
  if (relation.includes('症?对应的证名')) return '症候对应证名'
  if (relation.includes('症?对应的中医病名')) return '症候对应中医病名'
  if (relation.includes('症?对应的西医病名')) return '症候对应西医病名'
  if (relation.includes('症素对应的证候是')) return '症素对应症候'
  return relation.replace(/\?/g, '')
}

const edgeClass = (edge: { source: string; target: string }) => {
  const isSelected = selectedNodeId.value && (edge.source === selectedNodeId.value || edge.target === selectedNodeId.value)
  const isHovered = hoveredNodeId.value && (edge.source === hoveredNodeId.value || edge.target === hoveredNodeId.value)
  return {
    edge: true,
    selected: Boolean(isSelected),
    hovered: Boolean(isHovered)
  }
}

const nodeClass = (node: DemoNode) => {
  return {
    selected: selectedNodeId.value === node.id,
    hovered: hoveredNodeId.value === node.id
  }
}

const resetView = () => {
  const bounds = displayBounds.value
  const margin = 180
  const width = Math.max(1200, bounds.maxX - bounds.minX + margin * 2)
  const height = Math.max(780, bounds.maxY - bounds.minY + margin * 2)
  viewBox.value = {
    x: bounds.minX - margin,
    y: bounds.minY - margin,
    width,
    height
  }
}

const handleWheel = (event: WheelEvent) => {
  if (!svgRef.value) return
  const rect = svgRef.value.getBoundingClientRect()
  const cursorX = viewBox.value.x + (event.clientX - rect.left) / rect.width * viewBox.value.width
  const cursorY = viewBox.value.y + (event.clientY - rect.top) / rect.height * viewBox.value.height
  const scale = event.deltaY > 0 ? 1.12 : 0.88
  const nextWidth = Math.max(420, Math.min(9000, viewBox.value.width * scale))
  const nextHeight = Math.max(300, Math.min(6400, viewBox.value.height * scale))

  viewBox.value = {
    x: cursorX - (cursorX - viewBox.value.x) * (nextWidth / viewBox.value.width),
    y: cursorY - (cursorY - viewBox.value.y) * (nextHeight / viewBox.value.height),
    width: nextWidth,
    height: nextHeight
  }
}

const startPan = (event: PointerEvent) => {
  dragState.value = {
    startX: event.clientX,
    startY: event.clientY,
    originX: viewBox.value.x,
    originY: viewBox.value.y,
    dragging: true
  }
}

const movePan = (event: PointerEvent) => {
  if (!dragState.value?.dragging || !svgRef.value) return
  const rect = svgRef.value.getBoundingClientRect()
  const dx = (event.clientX - dragState.value.startX) / rect.width * viewBox.value.width
  const dy = (event.clientY - dragState.value.startY) / rect.height * viewBox.value.height
  viewBox.value = {
    ...viewBox.value,
    x: dragState.value.originX - dx,
    y: dragState.value.originY - dy
  }
}

const endPan = () => {
  dragState.value = null
}

watch([displayNodes, activeCategory, selectedNodeId], async () => {
  await nextTick()
  resetView()
})

onMounted(() => {
  loadGraph()
})
</script>

<style scoped>
.brain-page {
  display: grid;
  gap: 18px;
  color: #dbeeff;
}

.hero {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(420px, 0.9fr);
  gap: 18px;
  align-items: center;
  padding: 24px 26px;
  border-radius: 14px;
  background:
    linear-gradient(135deg, rgba(8, 18, 38, 0.98), rgba(14, 54, 78, 0.96)),
    linear-gradient(90deg, rgba(84, 225, 255, 0.06) 1px, transparent 1px);
  background-size: auto, 44px 44px;
  border: 1px solid rgba(101, 215, 255, 0.18);
  box-shadow: 0 18px 42px rgba(7, 16, 34, 0.24);
}

.eyebrow {
  margin: 0 0 8px;
  color: #74e5ff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.hero h1 {
  margin: 0;
  font-size: 32px;
  line-height: 1.1;
  color: #f4fbff;
}

.summary {
  margin: 10px 0 0;
  color: rgba(228, 245, 255, 0.75);
  line-height: 1.7;
}

.hero-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.hero-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}

.stat-card {
  padding: 14px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.07);
  border: 1px solid rgba(131, 205, 255, 0.14);
}

.stat-card span,
.stat-card small {
  display: block;
}

.stat-card span {
  font-size: 12px;
  color: rgba(226, 243, 255, 0.68);
}

.stat-card strong {
  display: block;
  margin: 7px 0 4px;
  font-size: 24px;
  color: #ffffff;
}

.stat-card small {
  color: rgba(226, 243, 255, 0.55);
}

.graph-shell {
  padding: 18px;
  border-radius: 14px;
  background:
    linear-gradient(180deg, rgba(6, 14, 29, 0.98), rgba(9, 20, 39, 0.98)),
    linear-gradient(90deg, rgba(91, 224, 255, 0.05) 1px, transparent 1px);
  background-size: auto, 52px 52px;
  border: 1px solid rgba(92, 213, 255, 0.16);
}

.graph-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 12px;
}

.graph-header h2 {
  margin: 0;
  font-size: 26px;
  color: #f5fbff;
}

.graph-header p {
  margin: 6px 0 0;
  color: rgba(218, 240, 255, 0.62);
}

.graph-meta {
  display: flex;
  gap: 10px;
}

.graph-meta span {
  padding: 7px 12px;
  border-radius: 999px;
  color: #bfefff;
  background: rgba(91, 224, 255, 0.08);
  border: 1px solid rgba(91, 224, 255, 0.14);
  font-size: 12px;
}

.toolbar {
  display: flex;
  gap: 10px;
  margin-top: 16px;
}

.search-input {
  max-width: 360px;
}

.search-candidates {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 12px;
}

.candidate-chip {
  padding: 8px 12px;
  border: 1px solid rgba(117, 204, 255, 0.18);
  border-radius: 999px;
  color: #d7f5ff;
  background: rgba(17, 35, 64, 0.78);
  cursor: pointer;
}

.candidate-chip span {
  margin-left: 8px;
  color: rgba(125, 221, 255, 0.72);
  font-size: 12px;
}

.category-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 16px;
}

.category-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 14px;
  border-radius: 999px;
  border: 1px solid rgba(123, 200, 255, 0.14);
  background: rgba(17, 35, 64, 0.82);
  color: #d8f3ff;
  cursor: pointer;
}

.category-pill i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.category-pill span {
  color: rgba(142, 230, 255, 0.74);
}

.category-pill.active {
  background: linear-gradient(135deg, rgba(39, 124, 255, 0.3), rgba(61, 232, 255, 0.24));
  border-color: rgba(111, 228, 255, 0.4);
}

.main-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.45fr) minmax(360px, 0.72fr);
  gap: 16px;
  margin-top: 16px;
}

.graph-stage,
.detail-panel {
  border-radius: 12px;
}

.graph-stage {
  padding: 14px;
  background: linear-gradient(180deg, rgba(5, 11, 24, 0.88), rgba(10, 24, 45, 0.92));
  border: 1px solid rgba(87, 201, 255, 0.12);
}

.stage-topbar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.hint,
.network-badge {
  font-size: 12px;
}

.hint {
  color: rgba(198, 233, 255, 0.64);
}

.network-badge {
  padding: 6px 10px;
  border-radius: 999px;
  color: #76e6ff;
  background: rgba(89, 215, 255, 0.08);
  border: 1px solid rgba(89, 215, 255, 0.14);
}

.graph-board {
  position: relative;
  min-height: 760px;
  border-radius: 10px;
  overflow: hidden;
  background:
    radial-gradient(circle at center, rgba(49, 204, 255, 0.18), transparent 32%),
    linear-gradient(180deg, #050d1d 0%, #091529 100%);
  border: 1px solid rgba(77, 185, 255, 0.14);
}

.graph-svg {
  width: 100%;
  height: 760px;
  display: block;
  cursor: grab;
}

.graph-svg:active {
  cursor: grabbing;
}

.edge-layer line {
  stroke: rgba(99, 190, 255, 0.16);
  stroke-width: 2.2;
}

.edge-layer line.selected {
  stroke: rgba(80, 232, 255, 0.82);
  stroke-width: 3.8;
}

.edge-layer line.hovered {
  stroke: rgba(255, 205, 90, 0.7);
  stroke-width: 3;
}

.node {
  filter: url(#node-glow);
}

.node-halo {
  opacity: 0.12;
}

.node-core {
  stroke: rgba(255, 255, 255, 0.36);
  stroke-width: 1.5;
  transition: stroke 0.2s ease, stroke-width 0.2s ease;
}

.node-core.selected {
  stroke: rgba(255, 255, 255, 0.96);
  stroke-width: 3;
}

.node-core.hovered {
  stroke: rgba(255, 214, 112, 0.92);
  stroke-width: 3;
}

.node-label {
  fill: #f7fbff;
  font-size: 18px;
  font-weight: 700;
  text-anchor: middle;
  paint-order: stroke;
  stroke: rgba(4, 9, 18, 0.95);
  stroke-width: 5px;
}

.graph-overlay {
  position: absolute;
  inset: 0;
  display: grid;
  place-content: center;
  gap: 8px;
  padding: 24px;
  color: #eff9ff;
  background: rgba(5, 13, 29, 0.78);
  text-align: center;
}

.graph-overlay strong {
  font-size: 18px;
}

.graph-overlay p {
  margin: 0;
  max-width: 360px;
  color: rgba(239, 249, 255, 0.74);
  line-height: 1.7;
}

.graph-footer {
  position: absolute;
  left: 14px;
  right: 14px;
  bottom: 14px;
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  color: #d6f7ff;
  background: rgba(6, 14, 28, 0.76);
  border: 1px solid rgba(96, 211, 255, 0.12);
}

.detail-panel {
  display: grid;
  gap: 12px;
}

.panel-block {
  padding: 14px;
  border-radius: 12px;
  background: linear-gradient(180deg, rgba(15, 28, 52, 0.86), rgba(10, 19, 36, 0.92));
  border: 1px solid rgba(93, 196, 255, 0.12);
}

.panel-tag {
  display: inline-block;
  margin-bottom: 8px;
  color: #76e6ff;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
}

.detail-head h3 {
  margin: 0;
  font-size: 24px;
  color: #f5fbff;
}

.detail-head p {
  margin: 6px 0 0;
  color: rgba(211, 235, 255, 0.7);
  line-height: 1.65;
}

.block-title {
  margin-bottom: 12px;
  color: #f5fbff;
  font-size: 15px;
  font-weight: 700;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}

.mini-stat {
  padding: 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(95, 201, 255, 0.08);
}

.mini-stat strong {
  display: block;
  color: #ffffff;
  font-size: 22px;
}

.mini-stat span {
  color: rgba(210, 236, 255, 0.62);
  font-size: 12px;
}

.association-list,
.neighbor-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.association-chip,
.neighbor-tag {
  padding: 7px 10px;
  border-radius: 999px;
  color: #d9f6ff;
  background: rgba(96, 215, 255, 0.08);
  border: 1px solid rgba(96, 215, 255, 0.12);
  font-size: 12px;
}

.neighbor-tag {
  cursor: pointer;
}

.relation-list,
.neighbor-groups,
.flow-list {
  display: grid;
  gap: 10px;
}

.relation-item,
.flow-item,
.neighbor-group {
  padding: 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(95, 201, 255, 0.08);
}

.relation-item {
  display: flex;
  justify-content: space-between;
  gap: 10px;
}

.relation-item span {
  color: rgba(216, 241, 255, 0.72);
}

.relation-item strong {
  color: #ffffff;
}

.neighbor-title {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 10px;
  color: #f3fbff;
  font-weight: 700;
}

.neighbor-title i {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}

.neighbor-title span {
  margin-left: auto;
  color: rgba(142, 229, 255, 0.72);
  font-size: 12px;
}

.flow-item {
  display: grid;
  grid-template-columns: 28px 1fr;
  gap: 10px;
}

.flow-item span {
  color: #6ce7ff;
  font-size: 12px;
  font-weight: 700;
}

.flow-item strong {
  display: block;
  color: #f5fbff;
}

.flow-item p {
  margin: 6px 0 0;
  color: rgba(212, 236, 255, 0.66);
  line-height: 1.6;
}

@media (max-width: 1440px) {
  .hero {
    grid-template-columns: 1fr;
  }

  .hero-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1220px) {
  .main-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 840px) {
  .toolbar {
    flex-wrap: wrap;
  }

  .hero-stats {
    grid-template-columns: 1fr;
  }

  .graph-board,
  .graph-svg {
    min-height: 560px;
    height: 560px;
  }

  .graph-footer {
    flex-direction: column;
  }
}
</style>
