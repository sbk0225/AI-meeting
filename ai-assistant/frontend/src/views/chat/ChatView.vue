<template>
  <div class="chat-view">
    <div class="chat-container" v-if="store.activeSessionId">
      <!-- 消息列表 -->
      <div ref="msgListRef" class="message-list">
        <div
          v-for="(msg, idx) in store.messages"
          :key="idx"
          class="message-item"
          :class="msg.role"
        >
          <div class="message-avatar">
            {{ msg.role === 'assistant' ? 'AI' : '我' }}
          </div>
          <div class="message-content">
            <div class="message-bubble">{{ msg.content || (msg.role === 'assistant' && store.sending ? '...' : '') }}</div>
          </div>
        </div>
        <div ref="scrollAnchor" class="scroll-anchor" />
      </div>

      <!-- 输入框 -->
      <div class="chat-input-area">
        <ChatInput
          v-model="inputText"
          placeholder="输入你的回答"
          :disabled="store.sending"
          :sending="store.sending"
          @submit="handleSend"
        />
      </div>
    </div>

    <!-- 空状态 -->
    <div v-else class="chat-empty">
      <el-icon :size="48" color="#C0C4CC"><ChatDotSquare /></el-icon>
      <h4>正在创建会话...</h4>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, watch, onMounted, onUnmounted } from 'vue'
import { useChatStore } from '@/stores/chat'
import { ElMessage } from 'element-plus'
import ChatInput from '@/components/ChatInput.vue'

const store = useChatStore()
const inputText = ref('')
const msgListRef = ref(null)
const scrollAnchor = ref(null)

function scrollToBottom() {
  nextTick(() => {
    if (scrollAnchor.value) {
      scrollAnchor.value.scrollIntoView({ behavior: 'smooth' })
    }
  })
}

watch(() => store.messages.length, scrollToBottom)

onMounted(async () => {
  if (store.activeSessionId) return

  await store.fetchSessions()
  if (store.sessions.length > 0) {
    const latestSession = store.sessions[0]
    await store.selectSession(latestSession.session_id)
  } else {
    await store.createSession()
  }
  scrollToBottom()
})

onUnmounted(() => {
  store.cancelStream()
})

async function handleSend() {
  if (!inputText.value.trim() || store.sending) return
  const text = inputText.value.trim()
  inputText.value = ''

  if (!store.activeSessionId) {
    await store.createSession()
  }

  try {
    await store.sendMessage(text)
  } catch (e) {
    ElMessage.error('发送失败')
  }
}
</script>

<style scoped>
.chat-view {
  display: flex;
  flex-direction: column;
  background: #fff;
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
}

.chat-container {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.message-list {
  flex: 1;
  overflow-y: auto;
  padding: 24px 24px 16px;
  display: flex;
  flex-direction: column;
  gap: 20px;
  background: #fff;
}

.message-item {
  display: flex;
  gap: 12px;
  max-width: 80%;
}

.message-item.user {
  flex-direction: row-reverse;
  align-self: flex-end;
}

.message-avatar {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.message-item.assistant .message-avatar {
  background: var(--el-color-primary-light-9);
  color: var(--el-color-primary);
}

.message-item.user .message-avatar {
  background: var(--el-color-primary);
  color: #fff;
}

.message-content {
  min-width: 0;
}

.message-bubble {
  padding: 12px 16px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-item.assistant .message-bubble {
  background: var(--bg-page);
  color: var(--text-primary);
  border-top-left-radius: 4px;
}

.message-item.user .message-bubble {
  background: var(--el-color-primary);
  color: #fff;
  border-top-right-radius: 4px;
}

.scroll-anchor {
  height: 1px;
}

.chat-input-area {
  height: 20vh;
  min-height: 140px;
  max-height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 24px;
  border-top: 1px solid var(--border-color);
  background: #fff;
  flex-shrink: 0;
}

.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: 12px;
}

.chat-empty h4 {
  font-size: 16px;
  color: var(--text-primary);
}
</style>
