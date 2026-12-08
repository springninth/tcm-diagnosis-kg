<template>
  <el-card class="chat-panel" shadow="hover">
    <template #header>
      <div class="card-header">
        <span class="title">智能对话分析</span>
        <el-tag v-if="extractedSymptoms.length > 0" type="success">
          已识别 {{ extractedSymptoms.length }} 个症状
        </el-tag>
      </div>
    </template>

    <div class="chat-container">
      <div class="messages-area" ref="messagesArea">
        <div v-if="messages.length === 0" class="welcome-message">
          <el-icon :size="48" color="#1a6e4a"><ChatDotRound /></el-icon>
          <h3>您好！我是中医证候智能分析助手</h3>
          <p>请描述您的症状和不适，我会帮您分析并提取关键信息</p>
          <div class="example-questions">
            <p class="example-title">您可以这样描述：</p>
            <el-tag class="example-tag" type="info">我最近总是头晕乏力，腰也很痛</el-tag>
            <el-tag class="example-tag" type="info">睡眠不好，经常失眠多梦</el-tag>
            <el-tag class="example-tag" type="info">食欲不振，还有点恶心</el-tag>
            <el-divider content-position="left">批量输入</el-divider>
            <el-tag class="example-tag" type="warning">头晕,乏力,腰痛,失眠</el-tag>
            <p class="batch-tip">💡 支持使用逗号、顿号、分号分隔多个症状，系统会精确匹配</p>
          </div>
        </div>

        <div v-for="(msg, index) in messages" :key="index" class="message-item" :class="msg.role">
          <div class="message-avatar">
            <el-icon v-if="msg.role === 'user'" :size="24"><User /></el-icon>
            <el-icon v-else :size="24"><Service /></el-icon>
          </div>
          <div class="message-content">
            <div class="message-text">{{ msg.content }}</div>
            <div v-if="msg.symptoms && msg.symptoms.length > 0" class="extracted-symptoms">
              <el-divider content-position="left">识别到的症状</el-divider>
              <el-tag 
                v-for="symptom in msg.symptoms" 
                :key="symptom" 
                type="success" 
                size="small" 
                class="symptom-tag"
                closable
                @close="removeSymptom(symptom)"
              >
                {{ symptom }}
              </el-tag>
            </div>
            <div v-if="msg.suggestions && msg.suggestions.length > 0" class="suggestions">
              <el-divider content-position="left">建议补充</el-divider>
              <div v-for="(suggestion, idx) in msg.suggestions" :key="idx" class="suggestion-item">
                <el-button text @click="useSuggestion(suggestion)" size="small">
                  <el-icon><QuestionFilled /></el-icon>
                  {{ suggestion }}
                </el-button>
              </div>
            </div>
          </div>
        </div>

        <div v-if="loading" class="message-item assistant">
          <div class="message-avatar">
            <el-icon :size="24"><Service /></el-icon>
          </div>
          <div class="message-content">
            <div class="typing-indicator">
              <span></span>
              <span></span>
              <span></span>
            </div>
          </div>
        </div>
      </div>

      <div class="extracted-symptoms-summary" v-if="extractedSymptoms.length > 0">
        <el-divider content-position="left">
          <el-icon><Collection /></el-icon>
          已提取症状汇总
        </el-divider>
        <div class="symptoms-list">
          <el-tag 
            v-for="symptom in extractedSymptoms" 
            :key="symptom" 
            type="success" 
            closable
            @close="removeSymptom(symptom)"
            class="symptom-tag"
          >
            {{ symptom }}
          </el-tag>
        </div>
      </div>

      <div class="input-area">
        <el-input
          v-model="inputMessage"
          type="textarea"
          :rows="3"
          placeholder="请描述您的症状和不适..."
          @keydown.enter.ctrl="sendMessage"
          :disabled="loading"
        />
        <div class="input-actions">
          <el-button 
            type="primary" 
            @click="sendMessage" 
            :loading="loading"
            :disabled="!inputMessage.trim()"
          >
            发送 (Ctrl+Enter)
          </el-button>
          <el-button 
            type="success" 
            @click="startDiagnosis"
            :disabled="extractedSymptoms.length === 0"
          >
            开始诊断 ({{ extractedSymptoms.length }})
          </el-button>
          <el-button @click="clearChat">清空对话</el-button>
        </div>
      </div>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { ref, nextTick } from 'vue'
import { ElMessage } from 'element-plus'
import { ChatDotRound, User, Service, QuestionFilled, Collection } from '@element-plus/icons-vue'
import { chatApi } from '../api'

const emit = defineEmits<{
  diagnose: [symptoms: string[]]
}>()

interface Message {
  role: 'user' | 'assistant'
  content: string
  symptoms?: string[]
  suggestions?: string[]
  timestamp: number
}

const messages = ref<Message[]>([])
const inputMessage = ref('')
const loading = ref(false)
const extractedSymptoms = ref<string[]>([])
const messagesArea = ref<HTMLElement>()

const sendMessage = async () => {
  if (!inputMessage.value.trim() || loading.value) return

  const userMessage = inputMessage.value.trim()
  messages.value.push({
    role: 'user',
    content: userMessage,
    timestamp: Date.now()
  })

  inputMessage.value = ''
  loading.value = true

  await scrollToBottom()

  try {
    const conversationHistory = messages.value
      .filter(m => m.role === 'user')
      .map(m => m.content)

    const result = await chatApi.analyzeMessage(userMessage, conversationHistory)

    messages.value.push({
      role: 'assistant',
      content: result.response,
      symptoms: result.extractedSymptoms,
      suggestions: result.suggestedQuestions,
      timestamp: Date.now()
    })

    if (result.extractedSymptoms.length > 0) {
      result.extractedSymptoms.forEach((symptom: string) => {
        if (!extractedSymptoms.value.includes(symptom)) {
          extractedSymptoms.value.push(symptom)
        }
      })
    }

    if (result.readyForDiagnosis) {
      ElMessage.success('已收集足够信息，可以开始诊断了！')
    }

    await scrollToBottom()
  } catch (error: any) {
    ElMessage.error(error.message || '分析失败，请重试')
    console.error(error)
  } finally {
    loading.value = false
  }
}

const useSuggestion = (suggestion: string) => {
  inputMessage.value = suggestion
}

const removeSymptom = (symptom: string) => {
  const index = extractedSymptoms.value.indexOf(symptom)
  if (index > -1) {
    extractedSymptoms.value.splice(index, 1)
  }
}

const startDiagnosis = () => {
  if (extractedSymptoms.value.length === 0) {
    ElMessage.warning('请先通过对话描述症状')
    return
  }
  emit('diagnose', [...extractedSymptoms.value])
}

const clearChat = () => {
  messages.value = []
  extractedSymptoms.value = []
  inputMessage.value = ''
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesArea.value) {
    messagesArea.value.scrollTop = messagesArea.value.scrollHeight
  }
}

const addSymptomsFromManual = (symptoms: string[]) => {
  let newSymptomsCount = 0
  
  symptoms.forEach((symptom: string) => {
    if (!extractedSymptoms.value.includes(symptom)) {
      extractedSymptoms.value.push(symptom)
      newSymptomsCount++
    }
  })
  
  if (newSymptomsCount > 0) {
    messages.value.push({
      role: 'assistant',
      content: `已从手动选择添加 ${newSymptomsCount} 个新症状。当前共有 ${extractedSymptoms.value.length} 个症状。`,
      timestamp: Date.now()
    })
    scrollToBottom()
  }
}

defineExpose({
  addSymptomsFromManual,
  getExtractedSymptoms: () => [...extractedSymptoms.value]
})
</script>

<style scoped>
.chat-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 18px;
  font-weight: bold;
}

.chat-container {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 250px);
  position: relative;
}

.messages-area {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  padding-bottom: 80px;
  background: #f5f7fa;
  border-radius: 4px;
  margin-bottom: 0;
  min-height: 0;
}

.welcome-message {
  text-align: center;
  padding: 40px 20px;
  color: #909399;
}

.welcome-message h3 {
  margin: 16px 0 8px;
  color: #303133;
}

.example-questions {
  margin-top: 24px;
}

.example-title {
  font-size: 14px;
  color: #606266;
  margin-bottom: 12px;
}

.example-tag {
  margin: 4px;
}

.batch-tip {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
  padding: 8px;
  background: #f0f9ff;
  border-left: 3px solid #1a6e4a;
  border-radius: 4px;
}

.message-item {
  display: flex;
  margin-bottom: 16px;
  animation: fadeIn 0.3s ease-in;
}

@keyframes fadeIn {
  from {
    opacity: 0;
    transform: translateY(10px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.message-item.user {
  flex-direction: row-reverse;
}

.message-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #1a6e4a;
  color: white;
  flex-shrink: 0;
}

.message-item.user .message-avatar {
  background: #67c23a;
}

.message-content {
  max-width: 70%;
  margin: 0 12px;
}

.message-item.user .message-content {
  text-align: right;
}

.message-text {
  background: white;
  padding: 12px 16px;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
  white-space: pre-wrap;
  word-wrap: break-word;
}

.message-item.user .message-text {
  background: #1a6e4a;
  color: white;
}

.extracted-symptoms,
.suggestions {
  margin-top: 12px;
}

.symptom-tag {
  margin: 4px;
}

.suggestion-item {
  margin: 4px 0;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 12px 16px;
  background: white;
  border-radius: 8px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #1a6e4a;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.5;
  }
  30% {
    transform: translateY(-10px);
    opacity: 1;
  }
}

.extracted-symptoms-summary {
  background: #f0f9ff;
  padding: 12px;
  border-radius: 4px;
  margin-top: 8px;
  max-height: 80px;
  overflow-y: auto;
}

.symptoms-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.input-area {
  background: white;
  border-top: 1px solid #dcdfe6;
  padding: 12px;
  position: sticky;
  bottom: 0;
  z-index: 10;
}

.input-actions {
  display: flex;
  gap: 8px;
  margin-top: 8px;
  justify-content: flex-end;
}
</style>
