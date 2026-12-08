import axios from 'axios'
import { useUserStore } from '../stores/user'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 15000,
})

apiClient.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) {
    config.headers.Authorization = `Bearer ${userStore.token}`
  }
  return config
})

apiClient.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload.code !== 200) {
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return payload.data
  },
  (error) => {
    if (error.response?.status === 401) {
      localStorage.clear()
      window.location.href = '/login'
    }
    return Promise.reject(error)
  }
)

export interface QuestionItem {
  id?: number
  questionType: string
  stem: string
  options?: string
  correctAnswer?: string
  analysis?: string
  difficulty: number
  knowledgePoints?: string
  syndrome?: string
}

export const questionApi = {
  list(params: { page?: number; pageSize?: number; type?: string; syndrome?: string; keyword?: string } = {}) {
    return apiClient.get('/questions', { params }) as Promise<{
      records: QuestionItem[]
      total: number
      page: number
      pageSize: number
    }>
  },

  getById(id: number) {
    return apiClient.get(`/questions/${id}`) as Promise<QuestionItem>
  },

  create(question: QuestionItem) {
    return apiClient.post('/questions', question) as Promise<QuestionItem>
  },

  update(id: number, question: QuestionItem) {
    return apiClient.put(`/questions/${id}`, question) as Promise<QuestionItem>
  },

  delete(id: number) {
    return apiClient.delete(`/questions/${id}`)
  },

  getBySyndrome(syndrome: string) {
    return apiClient.get(`/questions/by-syndrome/${encodeURIComponent(syndrome)}`) as Promise<{
      id: number
      questionType: string
      stem: string
      options: string
      difficulty: number
    }[]>
  },

  checkAnswers(answers: { questionId: number; answer: string }[]) {
    return apiClient.post('/questions/check-answers', { answers }) as Promise<{
      correct: number
      total: number
      details: { questionId: number; correct: boolean; correctAnswer: string; analysis: string }[]
    }>
  },
}

export const examApi = {
  list() {
    return apiClient.get('/exams') as Promise<{
      id: number; name: string; course: string; totalScore: number; durationMin: number; status: string; createTime: string
    }[]>
  },
  create(data: { name: string; course: string; questionIds: number[]; caseIds: number[] }) {
    return apiClient.post('/exams', data) as Promise<{
      id: number; name: string; questionCount: number; caseCount: number
    }>
  },
}

export default apiClient
