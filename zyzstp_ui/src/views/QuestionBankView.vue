<template>
  <div class="question-page">
    <section class="page-head">
      <div>
        <p>系统管理</p>
        <h1>题库管理</h1>
        <span>只维护题目信息，组卷与病例编排已移至虚拟诊室。</span>
      </div>
      <div class="head-actions">
        <el-button :icon="Download" @click="downloadTemplate">下载模板</el-button>
        <el-button :icon="Upload" @click="triggerImport">导入题库</el-button>
        <el-button :icon="Download" @click="exportQuestions">导出题库</el-button>
        <el-button type="primary" :icon="Plus" @click="handleAdd">新增题目</el-button>
        <input ref="fileInputRef" class="hidden-input" type="file" accept=".csv,.json" @change="handleImport" />
      </div>
    </section>

    <section class="metric-grid">
      <div class="metric-item">
        <span>题目总量</span>
        <strong>{{ questions.length }}</strong>
        <small>单选、多选、判断、病例分析</small>
      </div>
      <div class="metric-item">
        <span>病例题</span>
        <strong>{{ caseQuestionCount }}</strong>
        <small>可被虚拟诊室组卷引用</small>
      </div>
      <div class="metric-item">
        <span>知识点</span>
        <strong>{{ knowledgePointCount }}</strong>
        <small>用于考试复盘聚合</small>
      </div>
      <div class="metric-item">
        <span>平均正确率</span>
        <strong>{{ averageAccuracy }}%</strong>
        <small>只作为题目质量参考</small>
      </div>
    </section>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>题目信息库</span>
          <el-alert
            title="导入模板字段：题型、难度、分类、题干、选项A、选项B、选项C、选项D、答案、解析、知识点"
            type="info"
            :closable="false"
            show-icon
          />
        </div>
      </template>

      <div class="toolbar">
        <el-form :inline="true" :model="searchForm">
          <el-form-item label="题型">
            <el-select v-model="searchForm.type" placeholder="全部题型" clearable style="width: 130px">
              <el-option label="单选题" value="single" />
              <el-option label="多选题" value="multiple" />
              <el-option label="判断题" value="judge" />
              <el-option label="病例分析" value="case" />
            </el-select>
          </el-form-item>
          <el-form-item label="难度">
            <el-select v-model="searchForm.difficulty" placeholder="全部难度" clearable style="width: 130px">
              <el-option label="简单" value="easy" />
              <el-option label="中等" value="medium" />
              <el-option label="困难" value="hard" />
            </el-select>
          </el-form-item>
          <el-form-item label="关键词">
            <el-input v-model="searchForm.keyword" placeholder="题干、证型、知识点" clearable style="width: 240px" />
          </el-form-item>
        </el-form>
      </div>

      <el-table :data="filteredQuestions" border height="560">
        <el-table-column type="index" width="50" />
        <el-table-column prop="title" label="题目内容" min-width="300" show-overflow-tooltip />
        <el-table-column prop="type" label="题型" width="100">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.type)">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="90">
          <template #default="{ row }">
            <el-tag :type="difficultyTag(row.difficulty)" size="small">{{ difficultyLabel(row.difficulty) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="category" label="分类" width="130" />
        <el-table-column label="知识点" min-width="180">
          <template #default="{ row }">
            <el-tag v-for="point in row.knowledgePoints.slice(0, 2)" :key="point" class="tag-item" size="small">
              {{ point }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="accuracyRate" label="正确率" width="120">
          <template #default="{ row }">{{ row.accuracyRate }}%</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-switch v-model="row.status" active-value="enabled" inactive-value="disabled" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="handleEdit(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑题目' : '新增题目'" width="760px">
      <el-form :model="questionForm" label-width="92px">
        <el-form-item label="题型">
          <el-radio-group v-model="questionForm.type">
            <el-radio label="single">单选题</el-radio>
            <el-radio label="multiple">多选题</el-radio>
            <el-radio label="judge">判断题</el-radio>
            <el-radio label="case">病例分析</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="难度">
          <el-radio-group v-model="questionForm.difficulty">
            <el-radio-button label="easy">简单</el-radio-button>
            <el-radio-button label="medium">中等</el-radio-button>
            <el-radio-button label="hard">困难</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="questionForm.category" placeholder="如：病例分析、肺系辨证" />
        </el-form-item>
        <el-form-item label="题目">
          <el-input v-model="questionForm.title" type="textarea" :rows="3" placeholder="请输入题目内容" />
        </el-form-item>
        <el-form-item label="选项" v-if="questionForm.type !== 'case'">
          <div v-for="option in questionForm.options" :key="option.label" class="option-item">
            <el-input v-model="option.content" placeholder="选项内容">
              <template #prepend>{{ option.label }}.</template>
            </el-input>
            <el-checkbox v-model="option.isCorrect">正确答案</el-checkbox>
          </div>
        </el-form-item>
        <el-form-item label="答案">
          <el-input v-model="questionForm.answer" placeholder="请输入标准答案" />
        </el-form-item>
        <el-form-item label="知识点">
          <el-input v-model="knowledgePointText" placeholder="多个知识点用中文顿号或逗号分隔" />
        </el-form-item>
        <el-form-item label="解析">
          <el-input v-model="questionForm.analysis" type="textarea" :rows="3" placeholder="请输入答案解析" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="submitQuestion">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, Plus, Upload } from '@element-plus/icons-vue'
import { questionBank, type Difficulty, type QuestionItem, type QuestionType } from '../data/educationDemoData'
import { questionApi } from '../api/exam'

const fileInputRef = ref<HTMLInputElement>()
const loading = ref(false)

const loadQuestions = async () => {
  try {
    loading.value = true
    const resp = await questionApi.list({ pageSize: 200 })
    const records = (resp as any).records || []
    // Map backend fields to frontend QuestionItem format
    return records.map((item: any) => ({
      id: item.id,
      title: item.stem || '',
      type: item.questionType || 'single',
      difficulty: item.difficulty === 1 ? 'easy' : item.difficulty === 3 ? 'hard' : 'medium',
      category: item.syndrome || '未分类',
      knowledgePoints: item.knowledgePoints ? JSON.parse(item.knowledgePoints) : [],
      options: item.options ? (() => {
        try {
          const opts = JSON.parse(item.options)
          return opts.map((o: any, i: number) => ({
            label: o.key || String.fromCharCode(65 + i),
            content: o.text || '',
            isCorrect: item.correctAnswer ? item.correctAnswer.split(',').includes(o.key) : false
          }))
        } catch { return [] }
      })() : [],
      answer: item.correctAnswer || '',
      analysis: item.analysis || '',
      source: 'manual',
      usageCount: 0,
      accuracyRate: 100,
      status: 'enabled' as const
    }))
  } catch {
    return questionBank.map(item => ({ ...item, options: item.options.map(o => ({ ...o })) }))
  } finally {
    loading.value = false
  }
}

const questions = ref<QuestionItem[]>([])

onMounted(async () => {
  questions.value = await loadQuestions()
})

const searchForm = reactive({
  type: '',
  difficulty: '',
  keyword: ''
})

const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const knowledgePointText = ref('')
const questionForm = reactive<QuestionItem>({
  id: 0,
  title: '',
  type: 'single',
  difficulty: 'easy',
  category: '中医基础',
  source: 'manual',
  knowledgePoints: [],
  usageCount: 0,
  accuracyRate: 100,
  status: 'enabled',
  options: [
    { label: 'A', content: '', isCorrect: false },
    { label: 'B', content: '', isCorrect: false },
    { label: 'C', content: '', isCorrect: false },
    { label: 'D', content: '', isCorrect: false }
  ],
  answer: '',
  analysis: ''
})

const filteredQuestions = computed(() => {
  const keyword = searchForm.keyword.trim().toLowerCase()
  return questions.value.filter(item => {
    const typeMatched = !searchForm.type || item.type === searchForm.type
    const diffMatched = !searchForm.difficulty || item.difficulty === searchForm.difficulty
    const text = [item.title, item.category, item.syndrome, item.answer, ...item.knowledgePoints].join(' ').toLowerCase()
    return typeMatched && diffMatched && (!keyword || text.includes(keyword))
  })
})

const caseQuestionCount = computed(() => questions.value.filter(item => item.type === 'case').length)
const knowledgePointCount = computed(() => new Set(questions.value.flatMap(item => item.knowledgePoints)).size)
const averageAccuracy = computed(() => Math.round(questions.value.reduce((sum, item) => sum + item.accuracyRate, 0) / Math.max(1, questions.value.length)))

const typeLabel = (type: QuestionType) => ({ single: '单选', multiple: '多选', judge: '判断', case: '病例' }[type])
const typeTag = (type: QuestionType) => ({ single: 'primary', multiple: 'success', judge: 'warning', case: 'danger' }[type])
const difficultyLabel = (value: Difficulty) => ({ easy: '简单', medium: '中等', hard: '困难' }[value])
const difficultyTag = (value: Difficulty) => value === 'easy' ? 'success' : value === 'medium' ? 'warning' : 'danger'

const saveQuestions = () => {
  localStorage.setItem('tcm_question_bank', JSON.stringify(questions.value))
}

const resetQuestionForm = () => {
  Object.assign(questionForm, {
    id: 0,
    title: '',
    type: 'single',
    difficulty: 'easy',
    category: '中医基础',
    source: 'manual',
    knowledgePoints: [],
    usageCount: 0,
    accuracyRate: 100,
    status: 'enabled',
    options: [
      { label: 'A', content: '', isCorrect: false },
      { label: 'B', content: '', isCorrect: false },
      { label: 'C', content: '', isCorrect: false },
      { label: 'D', content: '', isCorrect: false }
    ],
    answer: '',
    analysis: ''
  })
  knowledgePointText.value = ''
}

const handleAdd = () => {
  isEdit.value = false
  editingId.value = null
  resetQuestionForm()
  dialogVisible.value = true
}

const handleEdit = (row: QuestionItem) => {
  isEdit.value = true
  editingId.value = row.id
  Object.assign(questionForm, {
    ...row,
    options: row.options.map(option => ({ ...option }))
  })
  knowledgePointText.value = row.knowledgePoints.join('、')
  dialogVisible.value = true
}

const handleDelete = async (row: QuestionItem) => {
  await ElMessageBox.confirm(`确定删除题目“${row.title}”？`, '确认删除')
  questions.value = questions.value.filter(item => item.id !== row.id)
  saveQuestions()
  ElMessage.success('已删除题目')
}

const submitQuestion = () => {
  if (!questionForm.title.trim()) {
    ElMessage.warning('请填写题目内容')
    return
  }
  const normalized: QuestionItem = {
    ...questionForm,
    knowledgePoints: knowledgePointText.value.split(/[、,，]/).map(item => item.trim()).filter(Boolean),
    options: questionForm.type === 'case' ? [] : questionForm.options.map(option => ({ ...option }))
  }

  if (isEdit.value && editingId.value) {
    const index = questions.value.findIndex(item => item.id === editingId.value)
    if (index >= 0) questions.value[index] = normalized
  } else {
    questions.value.unshift({ ...normalized, id: Date.now() })
  }
  saveQuestions()
  dialogVisible.value = false
  ElMessage.success(isEdit.value ? '题目已更新' : '题目已新增')
}

const downloadFile = (filename: string, content: string, type = 'text/csv;charset=utf-8') => {
  const blob = new Blob(['\ufeff' + content], { type })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}

const downloadTemplate = () => {
  const header = '题型,难度,分类,题干,选项A,选项B,选项C,选项D,答案,解析,知识点'
  const sample = 'single,medium,肺系辨证,咳痰白黏、胸闷、纳差便溏最应考虑的证型是？,风寒束表证,脾虚痰湿证,痰热壅肺证,肺肾气虚证,B,痰白量多伴纳差便溏提示脾虚痰湿,脾虚痰湿、肺脾同病'
  downloadFile('题库导入模板.csv', `${header}\n${sample}`)
}

const exportQuestions = () => {
  const header = '题型,难度,分类,题干,选项A,选项B,选项C,选项D,答案,解析,知识点'
  const rows = questions.value.map(item => [
    item.type,
    item.difficulty,
    item.category,
    item.title,
    item.options[0]?.content || '',
    item.options[1]?.content || '',
    item.options[2]?.content || '',
    item.options[3]?.content || '',
    item.answer,
    item.analysis,
    item.knowledgePoints.join('、')
  ].map(csvSafe).join(','))
  downloadFile('题库导出.csv', [header, ...rows].join('\n'))
}

const csvSafe = (value: string) => `"${String(value || '').replace(/"/g, '""')}"`

const triggerImport = () => fileInputRef.value?.click()

const handleImport = async (event: Event) => {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  const text = await file.text()
  try {
    const imported = file.name.endsWith('.json') ? JSON.parse(text) : parseCsv(text)
    questions.value = [...imported, ...questions.value]
    saveQuestions()
    ElMessage.success(`已导入 ${imported.length} 道题`)
  } catch (error: any) {
    ElMessage.error(`导入失败：${error.message || '模板格式不正确'}`)
  } finally {
    if (fileInputRef.value) fileInputRef.value.value = ''
  }
}

const parseCsv = (text: string): QuestionItem[] => {
  const lines = text.replace(/^\ufeff/, '').split(/\r?\n/).filter(Boolean)
  return lines.slice(1).map((line, index) => {
    const cols = line.split(',').map(item => item.replace(/^"|"$/g, '').replace(/""/g, '"').trim())
    const type = (cols[0] || 'single') as QuestionType
    const options = type === 'case' ? [] : ['A', 'B', 'C', 'D'].map((label, optionIndex) => ({
      label,
      content: cols[4 + optionIndex] || '',
      isCorrect: (cols[8] || '').includes(label)
    }))
    return {
      id: Date.now() + index,
      type,
      difficulty: (cols[1] || 'easy') as Difficulty,
      category: cols[2] || '未分类',
      title: cols[3] || '',
      options,
      answer: cols[8] || '',
      analysis: cols[9] || '',
      knowledgePoints: (cols[10] || '').split(/[、，]/).map(item => item.trim()).filter(Boolean),
      source: 'manual' as const,
      usageCount: 0,
      accuracyRate: 100,
      status: 'enabled' as const
    }
  }).filter(item => item.title)
}
</script>

<style scoped>
.question-page {
  max-width: 1360px;
  margin: 0 auto;
}

.page-head,
.head-actions,
.toolbar,
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.page-head {
  margin-bottom: 18px;
}

.page-head p {
  margin: 0 0 6px;
  color: #1a6e4a;
  font-weight: 700;
}

.page-head h1 {
  margin: 0 0 6px;
  font-size: 24px;
  color: #303133;
}

.page-head span {
  color: #606266;
}

.head-actions {
  flex-wrap: wrap;
  justify-content: flex-end;
}

.hidden-input {
  display: none;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 16px;
}

.metric-item {
  min-height: 108px;
  padding: 18px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #fff;
}

.metric-item span,
.metric-item small {
  display: block;
  color: #909399;
}

.metric-item strong {
  display: block;
  margin: 8px 0;
  font-size: 30px;
  color: #303133;
}

.card-header {
  align-items: flex-start;
}

.card-header > span {
  min-width: 88px;
  font-weight: 700;
}

.option-item {
  display: grid;
  grid-template-columns: 1fr 110px;
  gap: 10px;
  width: 100%;
  margin-bottom: 10px;
}

.tag-item {
  margin: 0 6px 6px 0;
}

@media (max-width: 1000px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }

  .page-head,
  .card-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
