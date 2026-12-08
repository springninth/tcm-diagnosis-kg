import axios from 'axios'
import { useUserStore } from '../stores/user'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const apiClient = axios.create({ baseURL: API_BASE_URL, timeout: 15000 })

apiClient.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) config.headers.Authorization = `Bearer ${userStore.token}`
  return config
})

apiClient.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload.code !== 200) return Promise.reject(new Error(payload.message || '请求失败'))
    return payload.data
  },
  (error) => Promise.reject(error)
)

export const statsApi = {
  // Student
  myOverview() {
    return apiClient.get('/stats/student/me/overview') as Promise<{
      totalAnswers: number; avgScore: number; recentAvgScore: number; weakPointCount: number
      completedReviews: number; trend: { date: string; count: number; avgScore: number | null }[]
      weakPoints: { name: string; wrong: number; total: number; rate: number }[]
      knowledgeMastery: { name: string; rate: number; total: number }[]
    }>
  },
  myWrongQuestions() {
    return apiClient.get('/stats/student/me/wrong-questions') as Promise<{
      questionId: number; stem: string; yourAnswer: string; correctAnswer: string; analysis: string; date: string
    }[]>
  },
  myRecommendCases() {
    return apiClient.get('/stats/student/me/recommend-cases') as Promise<{
      id: number; name: string; pattern: string; difficulty: number; complaint: string
    }[]>
  },
  // Teacher
  classOverview() {
    return apiClient.get('/stats/teacher/class-overview') as Promise<{
      totalStudents: number; totalSubmissions: number; avgScore: number; passRate: number
    }>
  },
  knowledgeHeatmap() {
    return apiClient.get('/stats/teacher/knowledge-heatmap') as Promise<{
      name: string; correct: number; total: number; rate: number
    }[]>
  },
  scoreDistribution(paperId?: number) {
    return apiClient.get('/stats/teacher/score-distribution', { params: paperId ? { paperId } : {} }) as Promise<{
      distribution: { label: string; count: number }[]; total: number
    }>
  },
  studentRanking() {
    return apiClient.get('/stats/teacher/student-ranking') as Promise<{
      studentId: number; avgScore: number; count: number
    }[]>
  },
  caseStats() {
    return apiClient.get('/stats/teacher/case-stats') as Promise<{
      caseId: number; caseName: string; pattern: string; difficulty: number; completions: number; avgScore: number; passRate: number
    }[]>
  },
  recentActivity(limit = 15) {
    return apiClient.get('/stats/teacher/recent-activity', { params: { limit } }) as Promise<{
      type: string; studentId: number; caseName: string; score: number; time: string
    }[]>
  },
}
