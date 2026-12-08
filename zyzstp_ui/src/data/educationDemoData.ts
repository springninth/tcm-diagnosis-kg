export type QuestionType = 'single' | 'multiple' | 'judge' | 'case'
export type Difficulty = 'easy' | 'medium' | 'hard'
export type ExamStatus = 'draft' | 'published' | 'closed'

export interface QuestionOption {
  label: string
  content: string
  isCorrect?: boolean
}

export interface QuestionItem {
  id: number
  title: string
  type: QuestionType
  difficulty: Difficulty
  category: string
  source: 'manual' | 'case' | 'simulation'
  sourceCaseNo?: string
  syndrome?: string
  knowledgePoints: string[]
  usageCount: number
  accuracyRate: number
  status: 'enabled' | 'disabled'
  options: QuestionOption[]
  answer: string
  analysis: string
}

export interface ClinicalCase {
  id: number
  caseNo: string
  patientName: string
  age: number
  gender: string
  doctorName: string
  visitDate: string
  chiefComplaint: string
  symptoms: string[]
  tonguePulse: string
  diagnosis: string
  treatment: string
  prescription: string
  sourceLabel: string
}

export interface VirtualScenario {
  id: number
  name: string
  patientName: string
  age: number
  gender: string
  description: string
  chiefComplaint: string
  difficulty: Difficulty
  sourceCaseNo: string
  examPaper?: string
  vitals: { label: string; value: string }[]
  findings: { title: string; content: string }[]
  answer: {
    syndrome: string
    evidence: string[]
    treatment: string
    prescription: string
  }
}

export interface ExamPaper {
  id: number
  name: string
  date: string
  course: string
  target: string
  status: ExamStatus
  questions: number[]
  caseIds: number[]
  participants: number
  avgScore: number
  passRate: number
  source: string
}

export interface ExamReview {
  id: number
  name: string
  date: string
  score: number
  accuracy: number
  duration: string
  status: 'completed' | 'in_progress'
  paperSource: string
  summary: string
  sections: { name: string; rate: number }[]
  weakPoints: string[]
  mistakes: { question: string; yourAnswer: string; answer: string; reason: string }[]
  suggestion: string
}

export const clinicalCases: ClinicalCase[] = [
  {
    id: 1,
    caseNo: 'CASE-20260504-001',
    patientName: '张云泽',
    age: 38,
    gender: '男',
    doctorName: '张医生',
    visitDate: '2026-05-04',
    chiefComplaint: '慢性咳喘反复8年，近1月活动后气短加重，伴腰膝酸软。',
    symptoms: ['久咳久喘', '活动后气短', '自汗', '腰膝酸软', '夜尿增多'],
    tonguePulse: '舌淡胖少苔，脉沉细，尺脉弱。',
    diagnosis: '肺肾气虚证',
    treatment: '补肺纳肾，益气平喘',
    prescription: '补肺汤合金匮肾气丸加减',
    sourceLabel: '智能接诊自动归档'
  },
  {
    id: 2,
    caseNo: 'CASE-20260503-004',
    patientName: '林秋',
    age: 48,
    gender: '女',
    doctorName: '王医生',
    visitDate: '2026-05-03',
    chiefComplaint: '反复咳嗽咳痰半年，痰多色白，胸闷，食欲不振。',
    symptoms: ['咳痰', '痰多色白', '胸闷', '食欲不振', '便溏'],
    tonguePulse: '舌淡胖有齿痕，苔白腻，脉濡缓。',
    diagnosis: '脾虚痰湿证',
    treatment: '健脾益气，燥湿化痰',
    prescription: '六君子汤合二陈汤加减',
    sourceLabel: '历史医案脱敏转化'
  },
  {
    id: 3,
    caseNo: 'CASE-20260502-003',
    patientName: '陈若',
    age: 26,
    gender: '女',
    doctorName: '李医生',
    visitDate: '2026-05-02',
    chiefComplaint: '胸胁胀痛2周，情绪烦躁，叹息后稍缓。',
    symptoms: ['胸胁胀痛', '情绪烦躁', '善太息', '睡眠浅', '脉弦'],
    tonguePulse: '舌淡红，苔薄白，脉弦。',
    diagnosis: '肝郁气滞证',
    treatment: '疏肝解郁，理气止痛',
    prescription: '柴胡疏肝散加减',
    sourceLabel: '门诊高频证型'
  },
  {
    id: 4,
    caseNo: 'CASE-20260501-006',
    patientName: '赵明',
    age: 31,
    gender: '男',
    doctorName: '陈医生',
    visitDate: '2026-05-01',
    chiefComplaint: '受凉后发热3天，恶寒明显，头痛，鼻塞流清涕。',
    symptoms: ['恶寒', '发热', '头痛', '鼻塞', '流清涕', '咳嗽轻'],
    tonguePulse: '舌淡红，苔薄白，脉浮紧。',
    diagnosis: '风寒束表证',
    treatment: '辛温解表，宣肺散寒',
    prescription: '荆防败毒散加减',
    sourceLabel: '基础辨证训练'
  },
  {
    id: 5,
    caseNo: 'CASE-20260430-002',
    patientName: '周婉',
    age: 39,
    gender: '女',
    doctorName: '周医生',
    visitDate: '2026-04-30',
    chiefComplaint: '咳嗽痰黄黏稠5天，胸闷口渴，夜间咳甚。',
    symptoms: ['咳嗽', '痰黄黏稠', '胸闷', '口渴', '舌红苔黄'],
    tonguePulse: '舌红，苔黄腻，脉滑数。',
    diagnosis: '痰热壅肺证',
    treatment: '清热化痰，肃肺止咳',
    prescription: '清金化痰汤加减',
    sourceLabel: '近期真实接诊'
  },
  {
    id: 6,
    caseNo: 'CASE-20260429-005',
    patientName: '吴建国',
    age: 67,
    gender: '男',
    doctorName: '王医生',
    visitDate: '2026-04-29',
    chiefComplaint: '久咳久喘十余年，乏力懒言，动则喘促。',
    symptoms: ['久咳久喘', '乏力懒言', '气短', '自汗', '面色少华'],
    tonguePulse: '舌淡，苔薄白，脉虚弱。',
    diagnosis: '肺气虚证',
    treatment: '补益肺气，止咳平喘',
    prescription: '补肺汤加减',
    sourceLabel: '复诊随访医案'
  }
]

export const questionBank: QuestionItem[] = [
  {
    id: 101,
    title: '下列哪一项不是中医四诊的内容？',
    type: 'single',
    difficulty: 'easy',
    category: '中医基础',
    source: 'manual',
    knowledgePoints: ['四诊合参'],
    usageCount: 18,
    accuracyRate: 94,
    status: 'enabled',
    options: [
      { label: 'A', content: '望诊' },
      { label: 'B', content: '问诊' },
      { label: 'C', content: '影像诊断', isCorrect: true },
      { label: 'D', content: '切诊' }
    ],
    answer: 'C',
    analysis: '四诊包括望、闻、问、切，影像诊断属于现代辅助检查。'
  },
  {
    id: 102,
    title: '咳痰白黏、胸闷、纳差便溏，最应考虑的证型是？',
    type: 'single',
    difficulty: 'medium',
    category: '肺系辨证',
    source: 'manual',
    syndrome: '脾虚痰湿证',
    knowledgePoints: ['脾虚痰湿', '肺脾同病'],
    usageCount: 22,
    accuracyRate: 72,
    status: 'enabled',
    options: [
      { label: 'A', content: '风寒束表证' },
      { label: 'B', content: '脾虚痰湿证', isCorrect: true },
      { label: 'C', content: '痰热壅肺证' },
      { label: 'D', content: '肺肾气虚证' }
    ],
    answer: 'B',
    analysis: '痰白量多、纳差便溏、苔白腻提示脾虚生痰、痰湿阻肺。'
  },
  {
    id: 103,
    title: '久咳久喘、活动后气短、腰膝酸软、夜尿增多，应优先辨为？',
    type: 'single',
    difficulty: 'hard',
    category: '慢病辨证',
    source: 'case',
    sourceCaseNo: 'CASE-20260504-001',
    syndrome: '肺肾气虚证',
    knowledgePoints: ['肺肾气虚', '肾不纳气'],
    usageCount: 15,
    accuracyRate: 61,
    status: 'enabled',
    options: [
      { label: 'A', content: '肺气虚证' },
      { label: 'B', content: '肺肾气虚证', isCorrect: true },
      { label: 'C', content: '肾阴虚证' },
      { label: 'D', content: '风寒束表证' }
    ],
    answer: 'B',
    analysis: '咳喘久病在肺，腰膝酸软和夜尿增多提示肾虚不纳气。'
  },
  {
    id: 104,
    title: '胸胁胀痛随情绪波动明显，叹息后稍缓，其核心病机是？',
    type: 'single',
    difficulty: 'medium',
    category: '肝胆辨证',
    source: 'case',
    sourceCaseNo: 'CASE-20260502-003',
    syndrome: '肝郁气滞证',
    knowledgePoints: ['肝郁气滞', '情志致病'],
    usageCount: 19,
    accuracyRate: 76,
    status: 'enabled',
    options: [
      { label: 'A', content: '痰湿内阻' },
      { label: 'B', content: '肝郁气滞', isCorrect: true },
      { label: 'C', content: '血瘀阻络' },
      { label: 'D', content: '阴虚火旺' }
    ],
    answer: 'B',
    analysis: '情志诱发、胸胁胀痛和善太息是肝郁气滞的关键线索。'
  },
  {
    id: 105,
    title: '舌淡胖有齿痕、苔白腻，多提示湿邪与脾虚相关。',
    type: 'judge',
    difficulty: 'easy',
    category: '舌诊',
    source: 'manual',
    knowledgePoints: ['舌诊', '脾虚湿盛'],
    usageCount: 24,
    accuracyRate: 88,
    status: 'enabled',
    options: [
      { label: 'A', content: '正确', isCorrect: true },
      { label: 'B', content: '错误' }
    ],
    answer: '正确',
    analysis: '舌胖齿痕常见于脾虚，苔白腻常提示痰湿或湿浊。'
  },
  {
    id: 106,
    title: '风寒束表证的常见表现包括哪些？',
    type: 'multiple',
    difficulty: 'easy',
    category: '外感辨证',
    source: 'manual',
    syndrome: '风寒束表证',
    knowledgePoints: ['风寒束表', '表证'],
    usageCount: 21,
    accuracyRate: 83,
    status: 'enabled',
    options: [
      { label: 'A', content: '恶寒', isCorrect: true },
      { label: 'B', content: '流清涕', isCorrect: true },
      { label: 'C', content: '苔薄白', isCorrect: true },
      { label: 'D', content: '舌红少苔' }
    ],
    answer: 'A、B、C',
    analysis: '恶寒、清涕、苔薄白、脉浮紧符合风寒束表。'
  },
  {
    id: 107,
    title: '病例分析：患者咳嗽痰黄黏稠，胸闷口渴，舌红苔黄腻，脉滑数。请写出证型、诊断依据和治法。',
    type: 'case',
    difficulty: 'hard',
    category: '病例分析',
    source: 'case',
    sourceCaseNo: 'CASE-20260430-002',
    syndrome: '痰热壅肺证',
    knowledgePoints: ['痰热壅肺', '病例分析', '治法方药'],
    usageCount: 11,
    accuracyRate: 58,
    status: 'enabled',
    options: [],
    answer: '痰热壅肺证；依据为痰黄黏稠、胸闷、口渴、舌红苔黄腻、脉滑数；治法清热化痰，肃肺止咳。',
    analysis: '本题来自近期接诊医案，重点考查从症状组合到治法的完整表达。'
  },
  {
    id: 108,
    title: '病例分析：患者受凉后发热恶寒、头痛、鼻塞流清涕、苔薄白、脉浮紧。请给出辨证结论。',
    type: 'case',
    difficulty: 'medium',
    category: '病例分析',
    source: 'case',
    sourceCaseNo: 'CASE-20260501-006',
    syndrome: '风寒束表证',
    knowledgePoints: ['风寒束表', '外感病'],
    usageCount: 16,
    accuracyRate: 81,
    status: 'enabled',
    options: [],
    answer: '风寒束表证。',
    analysis: '受凉、恶寒重、流清涕、苔薄白、脉浮紧共同指向风寒束表。'
  },
  {
    id: 109,
    title: '肺肾气虚证中“肾不纳气”的关键线索通常包括哪些？',
    type: 'multiple',
    difficulty: 'hard',
    category: '慢病辨证',
    source: 'simulation',
    syndrome: '肺肾气虚证',
    knowledgePoints: ['肺肾气虚', '肾不纳气'],
    usageCount: 13,
    accuracyRate: 55,
    status: 'enabled',
    options: [
      { label: 'A', content: '活动后气短', isCorrect: true },
      { label: 'B', content: '腰膝酸软', isCorrect: true },
      { label: 'C', content: '夜尿增多', isCorrect: true },
      { label: 'D', content: '痰黄口渴' }
    ],
    answer: 'A、B、C',
    analysis: '肾不纳气常见喘促日久、动则加重，并伴腰膝酸软、夜尿增多等肾虚表现。'
  },
  {
    id: 110,
    title: '痰热壅肺证与脾虚痰湿证的鉴别重点是什么？',
    type: 'single',
    difficulty: 'medium',
    category: '证型鉴别',
    source: 'manual',
    knowledgePoints: ['痰热壅肺', '脾虚痰湿', '证型鉴别'],
    usageCount: 17,
    accuracyRate: 69,
    status: 'enabled',
    options: [
      { label: 'A', content: '是否有情绪诱发' },
      { label: 'B', content: '痰色、口渴、舌苔与脉象差异', isCorrect: true },
      { label: 'C', content: '是否有鼻塞' },
      { label: 'D', content: '是否有腰膝酸软' }
    ],
    answer: 'B',
    analysis: '痰黄黏稠、口渴、舌红苔黄腻偏痰热；痰白量多、纳差便溏、苔白腻偏痰湿。'
  }
]

const lungKidneyCase = clinicalCases[0]!
const phlegmDampCase = clinicalCases[1]!
const liverQiCase = clinicalCases[2]!
const windColdCase = clinicalCases[3]!

export const virtualScenarios: VirtualScenario[] = [
  {
    id: 201,
    name: '慢性咳喘复诊',
    patientName: '张云泽',
    age: 38,
    gender: '男',
    description: '来自智能接诊归档医案，考查肺肾同病与肾不纳气。',
    chiefComplaint: lungKidneyCase.chiefComplaint,
    difficulty: 'hard',
    sourceCaseNo: lungKidneyCase.caseNo,
    examPaper: '中医肺系病辨证阶段测评',
    vitals: [
      { label: '血氧', value: '93%' },
      { label: '脉象', value: '沉细' },
      { label: '舌象', value: '淡胖少苔' }
    ],
    findings: [
      { title: '问诊', content: '久咳久喘，动则气短，自汗，夜尿增多。' },
      { title: '望诊', content: '面色少华，舌淡胖，苔薄。' },
      { title: '切诊', content: '脉沉细，尺脉偏弱。' }
    ],
    answer: {
      syndrome: lungKidneyCase.diagnosis,
      evidence: lungKidneyCase.symptoms,
      treatment: lungKidneyCase.treatment,
      prescription: lungKidneyCase.prescription
    }
  },
  {
    id: 202,
    name: '脾虚痰湿咳嗽',
    patientName: '林秋',
    age: 48,
    gender: '女',
    description: '由历史医案脱敏生成，训练痰湿与外感证鉴别。',
    chiefComplaint: phlegmDampCase.chiefComplaint,
    difficulty: 'medium',
    sourceCaseNo: phlegmDampCase.caseNo,
    examPaper: '临床病例综合训练',
    vitals: [
      { label: '血氧', value: '96%' },
      { label: '脉象', value: '濡缓' },
      { label: '舌象', value: '淡胖齿痕' }
    ],
    findings: [
      { title: '问诊', content: '晨起痰多，饭后腹胀，食欲不振，大便偏溏。' },
      { title: '望诊', content: '体型偏胖，舌淡胖，有齿痕，苔白腻。' },
      { title: '闻诊', content: '咳声重浊，痰声明显。' }
    ],
    answer: {
      syndrome: phlegmDampCase.diagnosis,
      evidence: phlegmDampCase.symptoms,
      treatment: phlegmDampCase.treatment,
      prescription: phlegmDampCase.prescription
    }
  },
  {
    id: 203,
    name: '情志胸胁胀痛',
    patientName: '陈若',
    age: 26,
    gender: '女',
    description: '门诊高频证型病例，考查情志、胁肋和气机线索。',
    chiefComplaint: liverQiCase.chiefComplaint,
    difficulty: 'medium',
    sourceCaseNo: liverQiCase.caseNo,
    examPaper: '中医诊断学期中考试',
    vitals: [
      { label: '心率', value: '84次/分' },
      { label: '脉象', value: '弦' },
      { label: '舌象', value: '淡红' }
    ],
    findings: [
      { title: '问诊', content: '近期压力大，情绪烦躁，叹息后胸胁胀痛略缓。' },
      { title: '望诊', content: '舌淡红，苔薄白。' },
      { title: '切诊', content: '胁肋部按之胀痛，脉弦。' }
    ],
    answer: {
      syndrome: liverQiCase.diagnosis,
      evidence: liverQiCase.symptoms,
      treatment: liverQiCase.treatment,
      prescription: liverQiCase.prescription
    }
  },
  {
    id: 204,
    name: '外感风寒初起',
    patientName: '赵明',
    age: 31,
    gender: '男',
    description: '基础外感病例，适合入门辨证训练和快速测评。',
    chiefComplaint: windColdCase.chiefComplaint,
    difficulty: 'easy',
    sourceCaseNo: windColdCase.caseNo,
    examPaper: '外感病基础训练',
    vitals: [
      { label: '体温', value: '38.2 C' },
      { label: '脉象', value: '浮紧' },
      { label: '舌象', value: '苔薄白' }
    ],
    findings: [
      { title: '问诊', content: '恶寒重，发热轻，头痛，鼻塞流清涕，汗出不多。' },
      { title: '望诊', content: '舌淡红，苔薄白而润。' },
      { title: '切诊', content: '脉浮紧，按之有力。' }
    ],
    answer: {
      syndrome: windColdCase.diagnosis,
      evidence: windColdCase.symptoms,
      treatment: windColdCase.treatment,
      prescription: windColdCase.prescription
    }
  }
]

export const examPapers: ExamPaper[] = [
  {
    id: 301,
    name: '中医肺系病辨证阶段测评',
    date: '2026-05-04',
    course: '中医诊断学',
    target: '2023级中医学2班',
    status: 'published',
    questions: [102, 103, 107, 109, 110],
    caseIds: [1, 2, 5],
    participants: 42,
    avgScore: 78,
    passRate: 86,
    source: '题库题目 + 历史医案'
  },
  {
    id: 302,
    name: '临床病例综合训练',
    date: '2026-04-28',
    course: '中医内科学',
    target: '实习轮转学生',
    status: 'closed',
    questions: [104, 105, 106, 108],
    caseIds: [2, 3, 4],
    participants: 36,
    avgScore: 82,
    passRate: 91,
    source: '脱敏医案 + 手工题'
  },
  {
    id: 303,
    name: '外感病基础训练',
    date: '2026-05-06',
    course: '伤寒论基础',
    target: '2024级中医学1班',
    status: 'draft',
    questions: [101, 106, 108],
    caseIds: [4],
    participants: 0,
    avgScore: 0,
    passRate: 0,
    source: '题库抽题'
  }
]

export const examReviews: ExamReview[] = [
  {
    id: 401,
    name: '中医肺系病辨证阶段测评',
    date: '2026-05-04',
    score: 78,
    accuracy: 79,
    duration: '46分钟',
    status: 'completed',
    paperSource: '题库题目 + 历史医案',
    summary: '基础症状提取较稳定，但肺肾气虚与肺气虚鉴别仍是主要失分点。',
    sections: [
      { name: '单选题', rate: 84 },
      { name: '多选题', rate: 71 },
      { name: '病例分析', rate: 68 },
      { name: '治法方药', rate: 73 }
    ],
    weakPoints: ['肺肾气虚', '肾不纳气', '痰热与痰湿鉴别'],
    mistakes: [
      { question: '久咳久喘、腰膝酸软提示？', yourAnswer: '肺气虚证', answer: '肺肾气虚证', reason: '只看到肺虚，漏掉肾不纳气线索。' },
      { question: '痰黄黏稠、口渴、苔黄腻应辨为？', yourAnswer: '脾虚痰湿证', answer: '痰热壅肺证', reason: '未抓住痰黄、口渴、苔黄腻的热象。' }
    ],
    suggestion: '下一轮训练建议增加慢性咳喘复诊病例，并把肺气虚、肺肾气虚、痰热壅肺放在同卷对比。'
  },
  {
    id: 402,
    name: '临床病例综合训练',
    date: '2026-04-28',
    score: 85,
    accuracy: 86,
    duration: '51分钟',
    status: 'completed',
    paperSource: '脱敏医案 + 手工题',
    summary: '四诊信息提取准确，病例表达完整度较好，治法方药匹配仍有提升空间。',
    sections: [
      { name: '证型判断', rate: 88 },
      { name: '诊断依据', rate: 84 },
      { name: '治法方药', rate: 78 }
    ],
    weakPoints: ['治法方药匹配', '虚实夹杂', '舌脉合参'],
    mistakes: [
      { question: '胸胁胀痛与情志相关的核心病机？', yourAnswer: '痰湿内阻', answer: '肝郁气滞', reason: '未抓住情志诱发和胁肋胀痛。' }
    ],
    suggestion: '可将情志胸胁胀痛病例转入虚拟诊室二次训练，要求学生补全治法与代表方。'
  },
  {
    id: 403,
    name: '外感病基础训练',
    date: '2026-05-06',
    score: 0,
    accuracy: 0,
    duration: '-',
    status: 'in_progress',
    paperSource: '题库抽题',
    summary: '考试未完成，暂无复盘数据。',
    sections: [],
    weakPoints: ['待完成考试后生成'],
    mistakes: [],
    suggestion: '完成后系统将按证型、症状依据和治法三个维度生成复盘。'
  }
]

export const teachingSignals = [
  { name: '肺肾气虚', wrongRate: 39, source: 'CASE-20260504-001', action: '增加肾不纳气鉴别题' },
  { name: '痰热与痰湿鉴别', wrongRate: 31, source: 'CASE-20260430-002', action: '安排对照病例训练' },
  { name: '治法方药匹配', wrongRate: 27, source: '题库病例分析题', action: '补充代表方选择题' },
  { name: '舌脉合参', wrongRate: 22, source: '学生答题记录', action: '生成舌脉组合专项练习' }
]

export const syndromeOptions = [
  '风寒束表证',
  '风热犯肺证',
  '脾虚痰湿证',
  '肝郁气滞证',
  '肺肾气虚证',
  '肺气虚证',
  '痰热壅肺证',
  '气阴两虚证'
]
