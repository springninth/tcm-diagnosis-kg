import axios from 'axios'
import { useUserStore } from '../stores/user'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 30000,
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

export interface ChatMessage {
  role: 'user' | 'assistant'
  content: string
}

export const aiClinicApi = {
  chat(caseId: number, message: string, history: ChatMessage[]) {
    return apiClient.post('/virtual-clinic/chat', { caseId, message, history }) as Promise<{
      reply: string
      caseId: number
    }>
  },

  submit(data: {
    caseId: number
    selectedSymptoms: string[]
    selectedPattern: string
    treatment: string
    prescription: string
    spendTime: number
    choiceAnswers?: { questionId: number; answer: string }[]
  }) {
    return apiClient.post('/virtual-clinic/submit', data) as Promise<{
      score: number
      feedback: string
      standardPattern: string
    }>
  },

  myAnswers() {
    return apiClient.get('/virtual-clinic/my-answers') as Promise<{
      id: number
      caseId: number
      caseName: string
      score: number
      feedback: string
      isCorrect: number
      createTime: string
    }[]>
  },

  getQuestionsForCase(caseId: number) {
    return apiClient.get(`/virtual-clinic/questions/${caseId}`) as Promise<{
      id: number
      questionType: string
      stem: string
      options: string
      difficulty: number
    }[]>
  }
}

export default apiClient
