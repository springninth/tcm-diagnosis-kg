import axios from 'axios'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
})

apiClient.interceptors.response.use(
  (response: any) => {
    const { code, message, data } = response.data
    if (code !== 200) {
      throw new Error(message || '请求失败')
    }
    return data
  },
  (error: any) => {
    console.error('API Error:', error)
    throw error
  }
)

// ============ 认证相关接口 ============

export interface LoginRequest {
  username: string
  password: string
}

// JWT 登录响应（后端 /api/auth/login 返回）
export interface LoginUser {
  token: string
  tokenType: string
  expiresIn: number
  userId: number
  username: string
  realName: string
  avatar?: string
  roles: string[]
  menus: {
    id: number
    parentId: number
    menuName: string
    menuType: number
    icon?: string
    path?: string
    component?: string
    permission?: string
    sortOrder: number
    isVisible: number
    isCache: number
    children?: LoginUser['menus']
  }[]
}

export interface User {
  username: string
  realName: string
  role: string
  phone?: string
  enabled?: boolean
  createTime?: number
}

// 添加请求拦截器自动附加 JWT Token
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error)
)

// 添加响应拦截器处理 401 未授权
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401) {
      // Token 过期或无效，清除本地存储并跳转登录
      localStorage.removeItem('token')
      localStorage.removeItem('userInfo')
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export const authApi = {
  login: (credentials: LoginRequest): Promise<LoginUser> => {
    return apiClient.post('/auth/login', credentials)
  },

  logout: (): Promise<string> => {
    return apiClient.post('/auth/logout')
  },

  getCurrentUser: (): Promise<LoginUser> => {
    return apiClient.get('/auth/current')
  }
}

export const userApi = {
  getAllUsers: (): Promise<User[]> => {
    return apiClient.get('/users')
  },

  createUser: (user: User): Promise<User> => {
    return apiClient.post('/users', user)
  },

  updateUser: (username: string, user: User): Promise<User> => {
    return apiClient.put(`/users/${username}`, user)
  },

  deleteUser: (username: string): Promise<string> => {
    return apiClient.delete(`/users/${username}`)
  },

  resetPassword: (username: string, newPassword: string): Promise<string> => {
    return apiClient.post(`/users/${username}/reset-password`, { newPassword })
  },

  getDoctors: (): Promise<User[]> => {
    return apiClient.get('/users/doctors')
  }
}

export interface SyndromeScore {
  syndromeName: string
  score: number
  diagnosed: boolean
}

export interface DiagnosisResult {
  selectedSymptoms: string[]
  allScores: SyndromeScore[]
  diagnosedSyndromes: SyndromeScore[]
  diagnosedPatterns: string[]
}

export interface GraphNode {
  id: string
  name: string
  category: string
  properties: Record<string, any>
}

export interface GraphEdge {
  source: string
  target: string
  relationship: string
}

export interface KnowledgeGraph {
  nodes: GraphNode[]
  edges: GraphEdge[]
}

export const diagnosisApi = {
  getAllSymptoms: (): Promise<any[]> => {
    return apiClient.get('/diagnosis/symptoms')
  },

  getAllSyndromes: (): Promise<string[]> => {
    return apiClient.get('/diagnosis/syndromes')
  },

  diagnose: (symptoms: string[]): Promise<DiagnosisResult> => {
    return apiClient.post('/diagnosis/analyze', { symptoms })
  }
}

export const graphApi = {
  getSubgraph: (symptoms: string[]): Promise<KnowledgeGraph> => {
    return apiClient.post('/graph/subgraph', symptoms)
  },

  getFullGraph: (): Promise<KnowledgeGraph> => {
    return apiClient.get('/graph/full')
  }
}

export interface ChatAnalysisResult {
  response: string
  extractedSymptoms: string[]
  suggestedQuestions: string[]
  readyForDiagnosis: boolean
}

export const chatApi = {
  analyzeMessage: (message: string, history: string[]): Promise<ChatAnalysisResult> => {
    return apiClient.post('/chat/analyze', { message, history })
  },

  extractSymptoms: (conversationHistory: string[]): Promise<string[]> => {
    return apiClient.post('/chat/extract-symptoms', conversationHistory)
  }
}

// Dashboard相关类型定义
export interface TrendPoint {
  date: string
  primarySymptom: string
  severityScore: number
  primarySyndrome: string
}

export interface TrendData {
  dates: string[]
  primarySymptoms: string[]
  severityScores: number[]
  trendPoints: TrendPoint[]
}

export interface InterventionAdvice {
  syndromeName: string
  dietAdvice: string
  lifestyleAdvice: string
  exerciseAdvice: string
  acupointAdvice: string
  recommendedFoods: string[]
  avoidFoods: string[]
}

export interface FrequencyStat {
  name: string
  count: number
  percentage: number
}

export interface DashboardOverview {
  totalCheckIns: number
  currentStreak: number
  averageSeverity: number
  todayStatus: string
  topSymptoms: FrequencyStat[]
  topSyndromes: FrequencyStat[]
}

export interface HealthLogEntry {
  date: string
  symptoms: string[]
  primarySyndrome: string
  severityScore: number
  allScores: SyndromeScore[]
  diagnosedPatterns: string[]
}

// Dashboard API
export const dashboardApi = {
  get30DayTrend: (patientName?: string): Promise<TrendData> => {
    return apiClient.get('/dashboard/trend-old', { params: { patientName } })
  },

  checkIn: (symptoms: string[], patientName?: string): Promise<HealthLogEntry> => {
    return apiClient.post('/dashboard/checkin', symptoms, { params: { patientName } })
  },

  getTodayIntervention: (patientName?: string): Promise<InterventionAdvice> => {
    return apiClient.get('/dashboard/intervention', { params: { patientName } })
  },

  getInterventionBySyndrome: (syndromeName: string): Promise<InterventionAdvice> => {
    return apiClient.get(`/dashboard/intervention/${encodeURIComponent(syndromeName)}`)
  },

  getOverview: (patientName?: string): Promise<DashboardOverview> => {
    return apiClient.get('/dashboard/overview-old', { params: { patientName } })
  },

  getTodayEntry: (patientName?: string): Promise<HealthLogEntry> => {
    return apiClient.get('/dashboard/today', { params: { patientName } })
  },

  getAllLogs: (): Promise<HealthLogEntry[]> => {
    return apiClient.get('/dashboard/logs')
  },

  resetMockData: (patientName?: string): Promise<string> => {
    return apiClient.post('/dashboard/reset-mock-data', null, { params: { patientName } })
  }
}

// ============ 云平台新接口 ============

export interface DiagnosisRecord {
  id: string
  patientName: string
  patientIdCard?: string
  patientPhone?: string
  doctorName: string
  symptoms: string[]
  diagnosisResult: string
  score: number
  pattern: string
  createTime: string
  allScores: SyndromeScore[]
  diagnosedPatterns: string[]
}

export interface PatientDiagnosisRequest {
  patientName: string
  patientIdCard?: string
  patientPhone?: string
  symptoms: string[]
}

export interface TrendVO {
  dates: string[]
  counts: number[]
}

export interface PatternStatVO {
  name: string
  count: number
}

export interface DashboardOverviewVO {
  todayCount: number
  totalCount: number
  avgDailyCount: number
  topSymptoms: FrequencyStat[]
  recentRecords: DiagnosisRecord[]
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

export interface ScenarioLabelValue {
  title: string
  content: string
}

export interface SimulationCase {
  id: number
  name: string
  patientName: string
  age: number
  gender: string
  description: string
  chiefComplaint: string
  difficulty: 'easy' | 'medium' | 'hard'
  sourceCaseNo: string
  examPaper?: string
  vitals: ScenarioLabelValue[]
  findings: ScenarioLabelValue[]
  answer: {
    syndrome: string
    evidence: string[]
    treatment: string
    prescription: string
  }
}

/** 接诊诊断接口（新） */
export const consultationApi = {
  diagnosePatient: (request: PatientDiagnosisRequest): Promise<DiagnosisRecord> => {
    return apiClient.post('/diagnosis/consultation', request)
  },

  getRecentRecords: (limit: number = 20): Promise<DiagnosisRecord[]> => {
    return apiClient.get('/diagnosis/records', { params: { limit } })
  }
}

/** 数据大屏接口（新） */
export const cloudDashboardApi = {
  get7DayTrend: (doctorName?: string): Promise<TrendVO> => {
    return apiClient.get('/dashboard/trend', { params: { doctorName } })
  },

  getPatternStats: (doctorName?: string): Promise<PatternStatVO[]> => {
    return apiClient.get('/dashboard/pattern-stats', { params: { doctorName } })
  },

  getOverview: (doctorName?: string): Promise<DashboardOverviewVO> => {
    return apiClient.get('/dashboard/overview', { params: { doctorName } })
  },

  getAllRecords: (doctorName?: string): Promise<DiagnosisRecord[]> => {
    return apiClient.get('/dashboard/records', { params: { doctorName } })
  }
}

export const educationApi = {
  getClinicalCases: (): Promise<ClinicalCase[]> => {
    return apiClient.get('/education/clinical-cases')
  },

  getSimulationCases: (): Promise<SimulationCase[]> => {
    return apiClient.get('/education/simulation-cases')
  },

  publishSimulationCase: (payload: {
    sourceCaseId: number
    name: string
    difficulty: 'easy' | 'medium' | 'hard'
    standardPattern?: string
    patientComplaint?: string
  }): Promise<SimulationCase> => {
    return apiClient.post('/education/simulation-cases', payload)
  }
}
