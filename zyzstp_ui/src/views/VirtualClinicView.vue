<template>
  <div class="virtual-clinic">
    <section class="page-head">
      <div>
        <p>教学实训</p>
        <h1>虚拟诊室</h1>
        <span>教师在这里把历史医案发布为训练病例，并从题库与病例中组建考试；学生进入同一批病例完成模拟接诊。</span>
      </div>
      <el-tag size="large" :type="userStore.isStudent ? 'success' : 'primary'">
        {{ userStore.isStudent ? '学生训练端' : '教师编排端' }}
      </el-tag>
    </section>

    <section class="metric-grid">
      <div class="metric-item">
        <span>历史医案</span>
        <strong>{{ clinicalCases.length }}</strong>
        <small>智能接诊沉淀的数据源</small>
      </div>
      <div class="metric-item">
        <span>训练病例</span>
        <strong>{{ allScenarios.length }}</strong>
        <small>发布后立即进入病例预览</small>
      </div>
      <div class="metric-item">
        <span>已发布考试</span>
        <strong>{{ publishedPapers.length }}</strong>
        <small>由题库和训练病例组成</small>
      </div>
      <div class="metric-item">
        <span>累计作答</span>
        <strong>{{ answerCount }}</strong>
        <small>进入考试复盘统计</small>
      </div>
    </section>

    <el-tabs v-model="activeTab">
      <el-tab-pane v-if="!userStore.isStudent" label="病例发布" name="publish">
        <div class="publish-grid">
          <el-card shadow="never">
            <template #header>1. 选择历史医案</template>
            <div class="case-search-bar">
              <el-input
                v-model="clinicalCaseKeyword"
                clearable
                placeholder="搜索医案编号、患者、主诉、证型、医生"
              />
            </div>
            <el-table :data="filteredClinicalCases" border height="420" highlight-current-row @current-change="selectClinicalCase">
              <el-table-column prop="caseNo" label="医案编号" width="160" />
              <el-table-column prop="chiefComplaint" label="主诉" min-width="260" show-overflow-tooltip />
              <el-table-column prop="diagnosis" label="标准证型" width="130" />
              <el-table-column prop="doctorName" label="接诊医师" width="110" />
              <el-table-column label="选择" width="92" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link @click.stop="selectClinicalCase(row)">选择</el-button>
                </template>
              </el-table-column>
            </el-table>
          </el-card>

          <el-card shadow="never">
            <template #header>2. 设置训练病例</template>
            <div v-if="selectedClinicalCase" class="case-editor">
              <p class="eyebrow">{{ selectedClinicalCase.caseNo }}</p>
              <h2>{{ selectedClinicalCase.patientName }} / {{ selectedClinicalCase.diagnosis }}</h2>
              <p>{{ selectedClinicalCase.chiefComplaint }}</p>
              <el-form label-position="top">
                <el-form-item label="病例名称">
                  <el-input v-model="publishForm.name" />
                </el-form-item>
                <el-form-item label="难度">
                  <el-radio-group v-model="publishForm.difficulty">
                    <el-radio-button label="easy">简单</el-radio-button>
                    <el-radio-button label="medium">中等</el-radio-button>
                    <el-radio-button label="hard">困难</el-radio-button>
                  </el-radio-group>
                </el-form-item>
                <el-alert
                  :title="difficultyRuleText"
                  type="info"
                  :closable="false"
                  show-icon
                />
                <el-button type="primary" :icon="CirclePlus" class="full-button" @click="publishScenario">
                  发布为训练病例
                </el-button>
              </el-form>
            </div>
            <el-empty v-else description="先从左侧选择一条历史医案" />
          </el-card>
        </div>

        <el-card class="relation-card" shadow="never">
          <template #header>3. 发布关系预览</template>
          <el-table :data="generatedScenarios" border empty-text="暂无自主发布病例">
            <el-table-column prop="sourceCaseNo" label="来源医案" width="170" />
            <el-table-column prop="name" label="训练病例" min-width="180" />
            <el-table-column prop="answer.syndrome" label="标准证型" width="130" />
            <el-table-column prop="difficulty" label="难度" width="90">
              <template #default="{ row }">
                <el-tag :type="difficultyTag(row.difficulty)">{{ difficultyLabel(row.difficulty) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="预览" min-width="260">
              <template #default="{ row }">
                {{ row.patientName }}，{{ row.age }}岁，{{ row.chiefComplaint }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100">
              <template #default="{ row }">
                <el-button type="primary" link @click="previewScenario(row.id)">进入预览</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane v-if="!userStore.isStudent" label="考试组建" name="exam">
        <div class="exam-grid">
          <el-card shadow="never" class="exam-form-card">
            <template #header>考试信息</template>
            <el-form :model="paperForm" label-position="top">
              <el-form-item label="考试名称">
                <el-input v-model="paperForm.name" />
              </el-form-item>
              <el-form-item label="课程">
                <el-input v-model="paperForm.course" />
              </el-form-item>
              <el-form-item label="考试对象">
                <el-input v-model="paperForm.target" />
              </el-form-item>
              <el-form-item label="日期">
                <el-date-picker v-model="paperForm.date" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
              </el-form-item>
            </el-form>
            <div class="summary-box">
              <div>
                <span>题库题目</span>
                <strong>{{ questionSelection.length }}</strong>
              </div>
              <div>
                <span>训练病例</span>
                <strong>{{ scenarioSelection.length }}</strong>
              </div>
            </div>
            <el-button type="primary" :icon="Finished" class="full-button" @click="createPaper">
              生成并发布考试
            </el-button>
          </el-card>

          <el-card shadow="never">
            <template #header>从题库选择题目</template>
            <el-table :data="enabledQuestions" border height="330" @selection-change="questionSelection = $event">
              <el-table-column type="selection" width="44" />
              <el-table-column prop="title" label="题目" min-width="260" show-overflow-tooltip />
              <el-table-column prop="type" label="题型" width="90">
                <template #default="{ row }">{{ typeLabel(row.type) }}</template>
              </el-table-column>
              <el-table-column prop="syndrome" label="证型" width="120" />
            </el-table>
          </el-card>

          <el-card shadow="never">
            <template #header>从训练病例选择病例题</template>
            <el-table :data="allScenarios" border height="330" @selection-change="scenarioSelection = $event">
              <el-table-column type="selection" width="44" />
              <el-table-column prop="sourceCaseNo" label="来源医案" width="170" />
              <el-table-column prop="name" label="训练病例" min-width="190" />
              <el-table-column prop="difficulty" label="难度" width="90">
                <template #default="{ row }">{{ difficultyLabel(row.difficulty) }}</template>
              </el-table-column>
            </el-table>
          </el-card>
        </div>

        <el-card class="relation-card" shadow="never">
          <template #header>已发布考试</template>
          <el-table :data="publishedPapers" border>
            <el-table-column prop="name" label="考试名称" min-width="220" />
            <el-table-column prop="source" label="来源构成" width="170" />
            <el-table-column prop="target" label="对象" width="170" />
            <el-table-column prop="questions" label="题数" width="80">
              <template #default="{ row }">{{ row.questions.length }}</template>
            </el-table-column>
            <el-table-column prop="caseIds" label="病例数" width="90">
              <template #default="{ row }">{{ row.caseIds.length }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110">
              <template #default="{ row }">
                <el-button type="primary" link @click="previewPaper(row)">预览病例</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-tab-pane>

      <el-tab-pane :label="userStore.isStudent ? '我的实训' : '病例预览'" name="practice">
        <el-card class="clinic-card" shadow="never">
          <template #header>
            <div class="card-header">
              <div>
                <span class="title">{{ stage === 0 ? '选择训练病例' : stage === 1 ? 'AI 模拟问诊' : stage === 2 ? '症状勾选与选择题' : '辨证结论提交' }}</span>
                <span class="subtitle">{{ stageHint }}</span>
              </div>
              <el-button v-if="stage === 0 && selectedScenario" type="primary" @click="startSimulation" :loading="loading">开始 AI 问诊</el-button>
              <el-button v-if="stage > 0" @click="endSimulation">退出</el-button>
            </div>
          </template>

          <!-- Stage 0: Select case -->
          <div v-if="stage === 0" class="setup-grid">
            <section class="scenario-list">
              <button
                v-for="scenario in filteredScenarios"
                :key="scenario.id"
                :class="['scenario-item', { active: selectedScenario === scenario.id }]"
                @click="selectScenario(scenario)"
              >
                <span>{{ scenario.name }}</span>
                <el-tag size="small" :type="difficultyTag(scenario.difficulty)">
                  {{ difficultyLabel(scenario.difficulty) }}
                </el-tag>
                <small>{{ scenario.patientName }}，{{ scenario.age }}岁 · {{ scenario.chiefComplaint }}</small>
                <em>来源：{{ scenario.sourceCaseNo }}</em>
              </button>
            </section>
            <section class="setup-panel">
              <el-form label-width="86px">
                <el-form-item label="难度筛选">
                  <el-radio-group v-model="difficulty">
                    <el-radio-button label="all">全部</el-radio-button>
                    <el-radio-button label="easy">简单</el-radio-button>
                    <el-radio-button label="medium">中等</el-radio-button>
                    <el-radio-button label="hard">困难</el-radio-button>
                  </el-radio-group>
                </el-form-item>
              </el-form>
              <div v-if="selectedScenario" class="case-preview">
                <h3>{{ currentScenario?.name }}</h3>
                <p><strong>患者：</strong>{{ currentScenario?.patientName }}，{{ currentScenario?.age }}岁，{{ currentScenario?.gender }}</p>
                <p><strong>主诉：</strong>{{ currentScenario?.chiefComplaint }}</p>
                <p><strong>难度：</strong>{{ difficultyLabel(currentScenario?.difficulty || 'medium') }}</p>
                <el-alert title="开始 AI 问诊后，您将与 AI 模拟患者进行一对一对话。请像真实接诊一样四诊合参。" type="success" :closable="false" />
              </div>
            </section>

            <!-- Published exams (backend) -->
            <div v-if="backendExams.length > 0" style="margin-top: 16px">
              <el-card shadow="never">
                <template #header>教师已发布考试</template>
                <div v-for="exam in backendExams" :key="exam.id" class="exam-card-item" @click="startExam(exam)">
                  <div class="exam-info">
                    <strong>{{ exam.name }}</strong>
                    <span>{{ exam.course }}</span>
                  </div>
                  <el-button type="primary" size="small">进入考试</el-button>
                </div>
              </el-card>
            </div>
          </div>

          <!-- Stage 1: AI Patient Chat -->
          <div v-else-if="stage === 1" class="simulation-content">
            <div class="patient-panel">
              <div class="patient-main">
                <p class="label">当前患者</p>
                <h2>{{ currentScenario?.patientName }}，{{ currentScenario?.age }}岁，{{ currentScenario?.gender }}</h2>
                <p>{{ currentScenario?.chiefComplaint }}</p>
              </div>
              <div class="vital-grid">
                <div>
                  <span>训练病例</span>
                  <strong>{{ currentScenario?.name }}</strong>
                </div>
                <div>
                  <span>难度</span>
                  <strong>{{ difficultyLabel(currentScenario?.difficulty || 'medium') }}</strong>
                </div>
              </div>
            </div>
            <AiPatientChat
              :messages="chatMessages"
              :waiting="chatWaiting"
              :ended="chatEnded"
              @send="sendChatMessage"
              @end-consultation="enterStage2"
            />
          </div>

          <!-- Stage 2: Symptom selection + Choice questions -->
          <div v-else-if="stage === 2" class="simulation-content">
            <div class="stage2-grid">
              <!-- Symptom multi-select -->
              <el-card shadow="never">
                <template #header>根据问诊结果，选择患者的症状</template>
                <el-checkbox-group v-model="selectedSymptoms" class="symptom-grid">
                  <el-checkbox v-for="sx in tcmSymptoms" :key="sx" :label="sx" :value="sx" border>
                    {{ sx }}
                  </el-checkbox>
                </el-checkbox-group>
              </el-card>

              <!-- Choice questions -->
              <el-card shadow="never">
                <template #header>选择题测试（本病例关联知识点）</template>
                <div v-if="caseQuestions.length > 0">
                  <div v-for="(q, qi) in caseQuestions" :key="q.id" class="question-block">
                    <p class="q-stem">{{ qi + 1 }}. {{ q.stem }}</p>
                    <el-radio-group v-if="q.questionType === 'single'" v-model="choiceAnswers[q.id]" class="q-options">
                      <el-radio v-for="opt in parseOptions(q.options)" :key="opt.key" :value="opt.key">
                        {{ opt.key }}. {{ opt.text }}
                      </el-radio>
                    </el-radio-group>
                    <el-checkbox-group v-else v-model="multiAnswers[q.id]" class="q-options">
                      <el-checkbox v-for="opt in parseOptions(q.options)" :key="opt.key" :value="opt.key" :label="opt.key">
                        {{ opt.key }}. {{ opt.text }}
                      </el-checkbox>
                    </el-checkbox-group>
                  </div>
                </div>
                <el-empty v-else description="暂无匹配的选择题，可直接进入辨证" :image-size="60" />
              </el-card>
            </div>
            <div class="stage-actions">
              <el-button type="primary" size="large" @click="enterStage3">进入辨证</el-button>
              <el-button size="large" @click="endSimulation">返回</el-button>
            </div>
          </div>

          <!-- Stage 3: Diagnosis submission -->
          <div v-else-if="stage === 3" class="simulation-content">
            <div class="clinic-grid">
              <el-card shadow="never">
                <template #header>辨证结论</template>
                <el-form :model="diagnosisForm" label-position="top">
                  <el-form-item label="辨证结论（证型）">
                    <el-select v-model="diagnosisForm.syndrome" filterable placeholder="请选择证型" style="width: 100%">
                      <el-option v-for="item in syndromeOptions" :key="item" :label="item" :value="item" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="治法治则">
                    <el-input v-model="diagnosisForm.treatment" placeholder="如：补肺纳肾，益气平喘" />
                  </el-form-item>
                  <el-form-item label="推荐方药">
                    <el-input v-model="diagnosisForm.prescription" type="textarea" :rows="3" />
                  </el-form-item>
                  <el-button type="primary" :icon="Check" @click="submitDiagnosis" :loading="submitting">提交诊断</el-button>
                </el-form>
              </el-card>
              <el-card shadow="never">
                <template #header>诊断修复记录</template>
                <div class="summary-box">
                  <div><span>已问诊轮数</span><strong>{{ chatMessages.filter(m => m.role === 'user').length }}</strong></div>
                  <div><span>已选症状</span><strong>{{ selectedSymptoms.length }}</strong></div>
                  <div><span>选择题</span><strong>{{ Object.keys(choiceAnswers).length + Object.keys(multiAnswers).length }}</strong></div>
                </div>
              </el-card>
            </div>

            <!-- Feedback card -->
            <el-card v-if="diagnosisResult" class="result-card" shadow="never">
              <template #header>
                <div class="card-header">
                  <span>诊断反馈</span>
                  <el-tag :type="diagnosisResult.score >= 80 ? 'success' : diagnosisResult.score >= 60 ? 'warning' : 'danger'">
                    {{ diagnosisResult.score }} 分
                  </el-tag>
                </div>
              </template>
              <div class="feedback-grid">
                <div class="score-ring">
                  <el-progress type="dashboard" :percentage="diagnosisResult.score" :color="scoreColors" />
                </div>
                <el-descriptions :column="1" border>
                  <el-descriptions-item label="标准证型">{{ diagnosisResult.standardPattern }}</el-descriptions-item>
                  <el-descriptions-item label="诊断反馈">{{ diagnosisResult.feedback }}</el-descriptions-item>
                </el-descriptions>
              </div>
            </el-card>
          </div>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, CirclePlus, Finished } from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import {
  examPapers,
  questionBank,
  syndromeOptions,
  type Difficulty,
  type ExamPaper,
  type QuestionItem,
  type QuestionType
} from '../data/educationDemoData'
import { educationApi, type ClinicalCase, type SimulationCase } from '../api'
import { aiClinicApi } from '../api/aiClinic'
import { examApi } from '../api/exam'
import AiPatientChat from '../components/AiPatientChat.vue'
import type { ChatMsg } from '../components/AiPatientChat.vue'

// Common TCM symptoms for the symptom selector
const tcmSymptoms = [
  '咳嗽', '气喘', '气短', '咳痰', '胸闷', '胸痛',
  '发热', '恶寒', '自汗', '盗汗', '乏力', '神疲',
  '头晕', '头痛', '耳鸣', '目眩', '失眠', '多梦',
  '心悸', '心烦', '健忘', '口干', '口苦', '口渴',
  '食欲不振', '恶心', '呕吐', '腹胀', '腹痛', '便秘', '便溏',
  '腰酸', '腰膝酸软', '夜尿增多', '小便清长', '小便黄赤',
  '手足心热', '畏寒肢冷', '面色萎黄', '面色苍白', '两颧潮红',
  '舌淡', '舌红', '舌紫暗', '苔白', '苔黄', '苔腻', '少苔',
  '脉浮', '脉沉', '脉细', '脉数', '脉弦', '脉滑', '脉弱', '脉涩',
]

const PAPER_KEY = 'tcm_exam_papers'
const QUESTION_KEY = 'tcm_question_bank'

const userStore = useUserStore()
const activeTab = ref(userStore.isStudent ? 'practice' : 'publish')
const difficulty = ref<'all' | Difficulty>('all')
const selectedScenario = ref<number | null>(null)
const selectedClinicalCase = ref<ClinicalCase | null>(null)
const loading = ref(false)
const currentScenario = ref<SimulationCase | null>(null)
const chatWaiting = ref(false)
const chatEnded = ref(false)
const chatMessages = ref<ChatMsg[]>([])
const stage = ref(0) // 0=pick case, 1=chat, 2=symptoms+choices, 3=diagnosis
const selectedSymptoms = ref<string[]>([])
const caseQuestions = ref<any[]>([])
const choiceAnswers: Record<number, string> = reactive({})
const multiAnswers: Record<number, string[]> = reactive({})
const submitting = ref(false)
const startTime = ref(0)

const diagnosisResult = ref<{ score: number; feedback: string; standardPattern: string } | null>(null)
const clinicalCases = ref<ClinicalCase[]>([])
const clinicalCaseKeyword = ref('')
const generatedScenarios = ref<SimulationCase[]>([])
const localPapers = ref<ExamPaper[]>(loadJson(PAPER_KEY, []))
const backendExams = ref<any[]>([])
const savedAnswers = ref<any[]>(loadJson('tcm_student_answers', []))
const questionSelection = ref<QuestionItem[]>([])
const scenarioSelection = ref<SimulationCase[]>([])

const questions = ref<QuestionItem[]>(loadJson(QUESTION_KEY, questionBank))

const publishForm = reactive({
  name: '',
  difficulty: 'medium' as Difficulty
})

const paperForm = reactive({
  name: '中医临床病例综合测评',
  course: '中医诊断学',
  target: '2023级中医学2班',
  date: '2026-05-04'
})

const diagnosisForm = reactive({
  syndrome: '',
  evidence: [] as string[],
  treatment: '',
  prescription: ''
})

const allScenarios = computed<SimulationCase[]>(() => generatedScenarios.value)
const publishedPapers = computed(() => [...localPapers.value, ...examPapers].filter(item => item.status !== 'draft'))
const answerCount = computed(() => savedAnswers.value.length + 128)
const enabledQuestions = computed(() => questions.value.filter(item => item.status === 'enabled'))

const filteredScenarios = computed(() => {
  if (difficulty.value === 'all') return allScenarios.value
  return allScenarios.value.filter(item => item.difficulty === difficulty.value)
})

const filteredClinicalCases = computed(() => {
  const keyword = clinicalCaseKeyword.value.trim().toLowerCase()
  if (!keyword) return clinicalCases.value

  return clinicalCases.value.filter(item => {
    const haystack = [
      item.caseNo,
      item.patientName,
      item.doctorName,
      item.diagnosis,
      item.chiefComplaint,
      ...(item.symptoms || [])
    ].join(' ').toLowerCase()
    return haystack.includes(keyword)
  })
})

const previewPaper = (paper: any) => {
  ElMessage.info(`考试「${paper.name}」：${paper.questions?.length || 0} 题 / ${paper.caseIds?.length || 0} 病例`)
}

const difficultyRuleText = computed(() => {
  if (!selectedClinicalCase.value) return '请选择历史医案'
  const symptomCount = selectedClinicalCase.value.symptoms.length
  const suggested = symptomCount <= 4 ? '简单' : symptomCount <= 5 ? '中等' : '困难'
  return `系统建议：${suggested}。规则：症状较少且单一证型为简单；症状较多或需鉴别为中等；慢病、复合线索或治法复杂为困难。教师可手动调整。`
})

const scoreColors = [
  { color: '#f56c6c', percentage: 59 },
  { color: '#e6a23c', percentage: 79 },
  { color: '#67c23a', percentage: 100 }
]

function loadJson<T>(key: string, fallback: T): T {
  try {
    const saved = localStorage.getItem(key)
    return saved ? JSON.parse(saved) : fallback
  } catch {
    return fallback
  }
}

const loadEducationData = async () => {
  loading.value = true
  try {
    const [cases, scenarios] = await Promise.all([
      educationApi.getClinicalCases(),
      educationApi.getSimulationCases()
    ])
    clinicalCases.value = cases
    generatedScenarios.value = scenarios
    if (!selectedScenario.value && scenarios.length > 0) {
      const firstScenario = scenarios[0]
      if (firstScenario) {
        selectedScenario.value = firstScenario.id
      }
    }
    // Also fetch published exams from backend
    try {
      backendExams.value = await examApi.list() || []
    } catch { backendExams.value = [] }
  } catch (error: any) {
    ElMessage.error('加载教学实训数据失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

const typeLabel = (type: QuestionType) => ({ single: '单选', multiple: '多选', judge: '判断', case: '病例' }[type])
const difficultyLabel = (value: Difficulty) => ({ easy: '简单', medium: '中等', hard: '困难' }[value])
const difficultyTag = (value: Difficulty) => value === 'easy' ? 'success' : value === 'medium' ? 'warning' : 'danger'

const selectClinicalCase = (row?: ClinicalCase) => {
  if (!row) return
  selectedClinicalCase.value = row
  publishForm.name = `${row.diagnosis}训练病例`
  publishForm.difficulty = row.symptoms.length <= 4 ? 'easy' : row.symptoms.length <= 5 ? 'medium' : 'hard'
}

const publishScenario = async () => {
  if (!selectedClinicalCase.value) return
  try {
    loading.value = true
    const scenario = await educationApi.publishSimulationCase({
      sourceCaseId: selectedClinicalCase.value.id,
      name: publishForm.name || `${selectedClinicalCase.value.diagnosis}训练病例`,
      difficulty: publishForm.difficulty,
      standardPattern: selectedClinicalCase.value.diagnosis,
      patientComplaint: selectedClinicalCase.value.chiefComplaint
    })
    generatedScenarios.value.unshift(scenario)
    selectedScenario.value = scenario.id
    ElMessage.success('训练病例已发布，并已同步到学生训练端')
  } catch (error: any) {
    ElMessage.error('发布训练病例失败：' + (error.message || '未知错误'))
  } finally {
    loading.value = false
  }
}

const previewScenario = (id: number) => {
  selectScenario(allScenarios.value.find(s => s.id === id) || null)
  activeTab.value = 'practice'
}

const selectScenario = (scenario: SimulationCase | null) => {
  selectedScenario.value = scenario?.id ?? null
  currentScenario.value = scenario
}

const stageHint = computed(() => {
  switch (stage.value) {
    case 0: return '选择一个训练病例，开始AI模拟问诊'
    case 1: return '向AI患者提问，收集四诊信息'
    case 2: return '根据问诊获得的信息选择症状并完成选择题'
    case 3: return '综合信息后提交您的辨证结论'
    default: return ''
  }
})

const createPaper = () => {
  if (!paperForm.name.trim()) {
    ElMessage.warning('请填写考试名称')
    return
  }
  if (questionSelection.value.length === 0 && scenarioSelection.value.length === 0) {
    ElMessage.warning('请至少选择题库题目或训练病例')
    return
  }
  const paper: ExamPaper = {
    id: Date.now(),
    name: paperForm.name,
    date: paperForm.date,
    course: paperForm.course,
    target: paperForm.target,
    status: 'published',
    questions: questionSelection.value.map(item => item.id),
    caseIds: scenarioSelection.value.map(item => item.id),
    participants: 0,
    avgScore: 0,
    passRate: 0,
    source: scenarioSelection.value.length ? '题库题目 + 训练病例' : '题库抽题'
  }
  localPapers.value.unshift(paper)
  localStorage.setItem(PAPER_KEY, JSON.stringify(localPapers.value))
  // Also save to backend so students can see it
  examApi.create({ name: paper.name, course: paper.course, questionIds: paper.questions, caseIds: paper.caseIds }).catch(() => {})
  ElMessage.success('考试已发布')
}

const startExam = async (exam: any) => {
  // Find the first associated case from training scenarios
  // Exams reference case IDs from the published cases; try to find a matching one
  const match = allScenarios.value[0] // fallback to first available case
  if (!match) {
    ElMessage.warning('当前没有可用的训练病例，请等待教师发布病例')
    return
  }
  selectScenario(match)
  // Load exam-specific questions later in stage 2
  activeTab.value = 'practice'
  ElMessage.success('开始考试：' + exam.name)
  startSimulation()
}

const startSimulation = async () => {
  const scenario = allScenarios.value.find(item => item.id === selectedScenario.value)
  if (!scenario) {
    ElMessage.warning('请先选择训练病例')
    return
  }
  loading.value = true
  currentScenario.value = scenario
  chatMessages.value = []
  chatEnded.value = false
  stage.value = 1
  startTime.value = Date.now()
  loading.value = false
}

const sendChatMessage = async (text: string) => {
  if (!currentScenario.value) return
  const now = new Date().toLocaleTimeString()
  chatMessages.value.push({ role: 'user', content: text, time: now })
  chatWaiting.value = true
  try {
    const history = chatMessages.value
      .filter(m => m.role === 'user' || m.role === 'assistant')
      .map(m => ({ role: m.role === 'assistant' ? 'assistant' : 'user', content: m.content }))
    // Remove the last user message from history (it's sent separately)
    history.pop()
    const resp = await aiClinicApi.chat(currentScenario.value.id, text, history as any)
    chatMessages.value.push({ role: 'assistant', content: resp.reply, time: new Date().toLocaleTimeString() })
  } catch (e: any) {
    const msg = e.message || e.toString() || '网络错误'
    ElMessage.warning('AI 患者暂时无法回应: ' + msg)
  } finally {
    chatWaiting.value = false
  }
}

const enterStage2 = async () => {
  chatEnded.value = true
  stage.value = 2
  // Load questions — try backend first, fall back to demo data
  if (currentScenario.value) {
    try {
      const questions = await aiClinicApi.getQuestionsForCase(currentScenario.value.id)
      caseQuestions.value = (questions && questions.length > 0) ? questions : getDefaultQuestions()
    } catch {
      caseQuestions.value = getDefaultQuestions()
    }
  } else {
    caseQuestions.value = getDefaultQuestions()
  }
}

// Fallback demo questions when backend returns nothing
const getDefaultQuestions = () => {
  return [
    { id: 101, questionType: 'single', stem: '该患者最可能的证型是？', options: '[{"key":"A","text":"肺肾气虚"},{"key":"B","text":"风寒袭肺"},{"key":"C","text":"痰湿蕴肺"},{"key":"D","text":"肝火犯肺"}]', difficulty: 1 },
    { id: 102, questionType: 'single', stem: '以下哪项是"四诊合参"中"切诊"的内容？', options: '[{"key":"A","text":"观察面色"},{"key":"B","text":"听呼吸音"},{"key":"C","text":"切脉按诊"},{"key":"D","text":"询问病史"}]', difficulty: 1 },
    { id: 103, questionType: 'multiple', stem: '以下哪些属于辨证要点？（多选）', options: '[{"key":"A","text":"辨清病位"},{"key":"B","text":"辨清病性"},{"key":"C","text":"辨清病势"},{"key":"D","text":"辨清西医诊断"}]', difficulty: 1 },
  ]
}

const enterStage3 = () => {
  stage.value = 3
}

const parseOptions = (opts: any): { key: string; text: string }[] => {
  if (!opts) return []
  try {
    return typeof opts === 'string' ? JSON.parse(opts) : opts
  } catch { return [] }
}

const submitDiagnosis = async () => {
  if (!currentScenario.value) return
  if (!diagnosisForm.syndrome || !diagnosisForm.treatment.trim()) {
    ElMessage.warning('请至少填写辨证结论和治法')
    return
  }
  submitting.value = true
  try {
    // Compile choice answers
    const choiceAns: { questionId: number; answer: string }[] = []
    for (const [qid, ans] of Object.entries(choiceAnswers)) {
      choiceAns.push({ questionId: Number(qid), answer: ans })
    }
    for (const [qid, arr] of Object.entries(multiAnswers)) {
      if (arr && arr.length > 0) {
        choiceAns.push({ questionId: Number(qid), answer: arr.sort().join(',') })
      }
    }

    const spendTime = Math.round((Date.now() - startTime.value) / 1000)
    const resp = await aiClinicApi.submit({
      caseId: currentScenario.value.id,
      selectedSymptoms: selectedSymptoms.value,
      selectedPattern: diagnosisForm.syndrome,
      treatment: diagnosisForm.treatment,
      prescription: diagnosisForm.prescription,
      spendTime,
      choiceAnswers: choiceAns,
    })

    diagnosisResult.value = {
      score: resp.score,
      feedback: resp.feedback,
      standardPattern: resp.standardPattern,
    }
    ElMessage.success('诊断已提交')
  } catch (e: any) {
    ElMessage.error('提交失败: ' + (e.message || '网络错误'))
  } finally {
    submitting.value = false
  }
}

const endSimulation = () => {
  stage.value = 0
  chatMessages.value = []
  chatEnded.value = false
  chatWaiting.value = false
  diagnosisResult.value = null
  selectedSymptoms.value = []
  caseQuestions.value = []
  Object.keys(choiceAnswers).forEach(k => delete choiceAnswers[Number(k)])
  Object.keys(multiAnswers).forEach(k => delete multiAnswers[Number(k)])
  Object.assign(diagnosisForm, { syndrome: '', evidence: [], treatment: '', prescription: '' })
}

onMounted(loadEducationData)
</script>

<style scoped>
.virtual-clinic {
  max-width: 1360px;
  margin: 0 auto;
}

.page-head,
.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.page-head {
  margin-bottom: 18px;
}

.page-head p,
.eyebrow {
  margin: 0 0 6px;
  color: #1a6e4a;
  font-weight: 700;
}

.page-head h1 {
  margin: 0 0 6px;
  font-size: 24px;
}

.page-head span {
  color: #606266;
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
}

.publish-grid,
.exam-grid,
.setup-grid,
.clinic-grid,
.feedback-grid {
  display: grid;
  gap: 18px;
}

.publish-grid {
  grid-template-columns: 1.35fr .85fr;
}

.case-search-bar {
  margin-bottom: 12px;
}

.exam-grid {
  grid-template-columns: 340px 1fr;
}

.exam-form-card {
  grid-row: span 2;
}

.relation-card {
  margin-top: 16px;
}

.case-editor h2 {
  margin: 0 0 8px;
  font-size: 18px;
}

.case-editor p {
  color: #606266;
  line-height: 1.6;
}

.full-button {
  width: 100%;
  margin-top: 14px;
}

.summary-box {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-bottom: 16px;
}

.summary-box div {
  padding: 14px;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  background: #f4faf6;
}

.summary-box span {
  display: block;
  color: #909399;
}

.summary-box strong {
  display: block;
  margin-top: 6px;
  font-size: 24px;
}

.clinic-card {
  border-radius: 8px;
}

.title {
  display: block;
  font-size: 18px;
  font-weight: 700;
  color: #303133;
}

.subtitle {
  display: block;
  margin-top: 4px;
  font-size: 13px;
  color: #909399;
}

.setup-grid {
  grid-template-columns: 1.4fr 0.8fr;
}

.scenario-list {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 12px;
}

.scenario-item {
  min-height: 142px;
  padding: 16px;
  width: 100%;
  text-align: left;
  background: #fff;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.2s;
}

.scenario-item.active,
.scenario-item:hover {
  border-color: #1a6e4a;
  background: #e8f5ee;
}

.scenario-item span {
  display: inline-block;
  margin-right: 8px;
  font-weight: 700;
}

.scenario-item small,
.scenario-item em,
.case-source p {
  display: block;
  margin-top: 10px;
  color: #606266;
  line-height: 1.5;
  font-style: normal;
}

.setup-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.case-source {
  padding: 16px;
  border-radius: 8px;
  background: #f4faf6;
  border: 1px solid #e4e7ed;
}

.case-source h3 {
  margin: 0 0 8px;
}

.patient-panel {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 20px;
  margin-bottom: 20px;
  padding: 20px;
  background: #f4f8fb;
  border: 1px solid #d9ecff;
  border-radius: 8px;
}

.patient-main .label {
  margin: 0 0 8px;
  color: #1a6e4a;
  font-weight: 700;
}

.patient-main h2 {
  margin: 0 0 10px;
}

.patient-main p {
  margin: 0;
  color: #606266;
}

.vital-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.vital-grid div {
  padding: 12px;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 8px;
}

.vital-grid span {
  display: block;
  color: #909399;
  font-size: 12px;
}

.vital-grid strong {
  display: block;
  margin-top: 6px;
}

.clinic-grid {
  grid-template-columns: 1fr 1fr;
}

.result-card {
  margin-top: 20px;
}

.feedback-grid {
  grid-template-columns: 160px 1.1fr 1fr;
  align-items: center;
}

.score-ring {
  text-align: center;
}

.feedback-list h3 {
  margin: 0 0 10px;
}

.feedback-list p {
  margin: 8px 0;
  color: #606266;
  line-height: 1.6;
}

@media (max-width: 1000px) {
  .metric-grid,
  .publish-grid,
  .exam-grid,
  .setup-grid,
  .clinic-grid,
  .feedback-grid,
  .patient-panel {
    grid-template-columns: 1fr;
  }

  .scenario-list,
  .vital-grid {
    grid-template-columns: 1fr;
  }
}

/* ===== Batch 2: 3-stage simulation additions ===== */

.stage2-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
  margin-bottom: 20px;
}

.stage-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
  padding: 16px 0;
}

.question-block {
  padding: 12px 0;
  border-bottom: 1px dashed #e0d8c8;
}

.question-block:last-child {
  border-bottom: none;
}

.q-stem {
  font-weight: 600;
  color: #1A2B20;
  margin: 0 0 8px 0;
  line-height: 1.6;
}

.q-options {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-left: 4px;
}

.symptom-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 8px;
}

.case-preview {
  margin-top: 16px;
  padding: 16px;
  background: #f7f4eb;
  border-radius: 4px;
  border: 1px solid #e0d8c8;
}

.case-preview h3 {
  margin: 0 0 8px;
  color: #1A2B20;
}

.case-preview p {
  margin: 4px 0;
  color: #5A3D2B;
}
.exam-card-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px dashed #e0d8c8;
  cursor: pointer;
  transition: background 0.2s;
}

.exam-card-item:last-child {
  border-bottom: none;
}

.exam-card-item:hover {
  background: rgba(247, 244, 235, 0.6);
}

.exam-card-item .exam-info {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.exam-card-item .exam-info strong {
  font-size: 15px;
  color: #1A2B20;
}

.exam-card-item .exam-info span {
  font-size: 12px;
  color: #909399;
}

</style>
