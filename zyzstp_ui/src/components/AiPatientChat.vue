<template>
  <div class="ai-patient-chat">
    <div class="chat-messages" ref="msgContainer">
      <!-- System hint -->
      <div class="system-hint">
        <el-icon><InfoFilled /></el-icon>
        <span>您正在与AI模拟患者进行问诊。请像真实接诊一样询问病情。</span>
      </div>

      <!-- Messages -->
      <div v-for="(msg, i) in messages" :key="i" class="message-row" :class="msg.role">
        <div class="message-avatar">
          <el-icon v-if="msg.role === 'user'" :size="20"><UserFilled /></el-icon>
          <el-icon v-else :size="20"><ChatDotRound /></el-icon>
        </div>
        <div class="message-bubble">
          <div class="message-text">{{ msg.content }}</div>
          <div class="message-time">{{ msg.time }}</div>
        </div>
      </div>

      <!-- Typing indicator -->
      <div v-if="waiting" class="message-row assistant">
        <div class="message-avatar">
          <el-icon :size="20"><ChatDotRound /></el-icon>
        </div>
        <div class="message-bubble typing">
          <span class="dot"></span><span class="dot"></span><span class="dot"></span>
        </div>
      </div>
    </div>

    <div class="chat-input-area">
      <el-input
        v-model="inputText"
        placeholder="请输入问诊话术..."
        :disabled="waiting || ended"
        @keyup.enter="sendMessage"
        size="large"
      >
        <template #suffix>
          <el-button
            type="primary"
            :icon="Promotion"
            :disabled="!inputText.trim() || waiting || ended"
            @click="sendMessage"
            circle
            size="small"
          />
        </template>
      </el-input>

      <div class="chat-actions">
        <el-button
          type="success"
          :disabled="messages.length < 2"
          @click="$emit('endConsultation')"
          size="default"
        >
          问诊结束，进入辨证
        </el-button>
        <span class="message-count">已交流 {{ messages.length }} 轮</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, nextTick, watch } from 'vue'
import { InfoFilled, UserFilled, ChatDotRound, Promotion } from '@element-plus/icons-vue'

export interface ChatMsg {
  role: 'user' | 'assistant'
  content: string
  time: string
}

const props = defineProps<{
  messages: ChatMsg[]
  waiting: boolean
  ended: boolean
}>()

const emit = defineEmits<{
  send: [text: string]
  endConsultation: []
}>()

const inputText = ref('')
const msgContainer = ref<HTMLElement>()

const scrollToBottom = async () => {
  await nextTick()
  if (msgContainer.value) {
    msgContainer.value.scrollTop = msgContainer.value.scrollHeight
  }
}

watch(() => props.messages.length, scrollToBottom)
watch(() => props.waiting, scrollToBottom)

const sendMessage = () => {
  const text = inputText.value.trim()
  if (!text || props.waiting || props.ended) return
  emit('send', text)
  inputText.value = ''
}
</script>

<style scoped>
.ai-patient-chat {
  display: flex;
  flex-direction: column;
  height: 480px;
  border: 1px solid #d4ccc0;
  border-radius: 4px;
  background: var(--theme-paper, #FDFBF5);
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.system-hint {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  background: #f7f4eb;
  border: 1px solid #e0d8c8;
  border-radius: 4px;
  font-size: 13px;
  color: #5A3D2B;
  margin-bottom: 4px;
}

.message-row {
  display: flex;
  gap: 10px;
  max-width: 85%;
}

.message-row.user {
  align-self: flex-end;
  flex-direction: row-reverse;
}

.message-row.assistant {
  align-self: flex-start;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.message-row.assistant .message-avatar {
  background: #3A5F43;
  color: #fff;
}

.message-row.user .message-avatar {
  background: #8A2B2B;
  color: #fff;
}

.message-bubble {
  padding: 10px 14px;
  border-radius: 4px;
  font-size: 14px;
  line-height: 1.6;
  position: relative;
}

.message-row.assistant .message-bubble {
  background: #fff;
  border: 1px solid #d4ccc0;
  color: #1A2B20;
}

.message-row.user .message-bubble {
  background: #3A5F43;
  color: #fff;
}

.message-time {
  font-size: 11px;
  color: #999;
  margin-top: 4px;
  text-align: right;
}

.message-row.user .message-time {
  color: rgba(255,255,255,0.7);
}

.typing .dot {
  display: inline-block;
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #B8A892;
  margin: 0 2px;
  animation: blink 1.4s infinite both;
}

.typing .dot:nth-child(2) { animation-delay: 0.2s; }
.typing .dot:nth-child(3) { animation-delay: 0.4s; }

@keyframes blink {
  0%, 80%, 100% { opacity: 0.2; }
  40% { opacity: 1; }
}

.chat-input-area {
  padding: 12px 16px;
  border-top: 1px solid #d4ccc0;
  background: #f7f4eb;
}

.chat-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.message-count {
  font-size: 12px;
  color: #999;
}
</style>
