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
        <div class="input-container">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="2"
            placeholder="输入你的回答"
            :disabled="store.sending"
            @keydown.enter.exact="handleSend"
          />
          <div class="send-icon" :class="{ active: inputText.trim() && !store.sending }" @click="handleSend">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M22 2L11 13"/>
              <path d="M22 2L15 22L11 13L2 9L22 2Z"/>
            </svg>
          </div>
        </div>
      </div>
    </div>

    <!-- 加载中 -->
    <div v-else class="chat-empty">
      <el-icon :size="48" color="#C0C4CC"><ChatDotSquare /></el-icon>
      <h4>正在创建会话...</h4>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick, watch, onMounted } from 'vue'
import { useChatStore } from '@/stores/chat'
import { ElMessage } from 'element-plus'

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
watch(() => store.messages.map(m => m.content).join(''), scrollToBottom)

onMounted(async () => {
  await store.fetchSessions()
  // 如果没有当前活动会话
  if (!store.activeSessionId) {
    // 如果有历史记录，选择最近的一个
    if (store.sessions.length > 0) {
      const latestSession = store.sessions[0] // 已按更新时间倒序排列
      await store.selectSession(latestSession.session_id)
    } else {
      // 没有历史记录才创建新对话
      await store.createSession()
    }
    scrollToBottom()
  }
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
    ElMessage.error('发送失败: ' + (e.message || '未知错误'))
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

/* ===== 聊天主区域 ===== */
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

/* 输入区域 */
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

.input-container {
  width: 50%;
  min-width: 320px;
  max-width: 600px;
  position: relative;
}

.input-container :deep(.el-textarea) {
  border: 2px solid var(--border-color) !important;
  border-radius: 24px !important;
  overflow: hidden;
}

.input-container :deep(.el-textarea__wrapper) {
  background: #fff !important;
  border: none !important;
  box-shadow: none !important;
  border-radius: 24px !important;
}

.input-container :deep(.el-textarea__wrapper:hover),
.input-container :deep(.el-textarea__wrapper.is-focus) {
  box-shadow: none !important;
  border-color: var(--el-color-primary);
}

.input-container :deep(.el-textarea__inner) {
  background: transparent;
  border: none;
  font-size: 14px;
  line-height: 1.5;
  padding: 16px 48px 16px 20px;
  box-shadow: none !important;
  resize: none;
  height: 100px;
}

.input-container :deep(.el-textarea__inner:focus) {
  box-shadow: none !important;
}

.send-icon {
  position: absolute;
  right: 12px;
  bottom: 12px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #e0e0e0;
  color: #999;
  cursor: pointer;
  flex-shrink: 0;
  transition: all 0.2s;
}

.send-icon.active {
  background: var(--el-color-primary);
  color: #fff;
}

.send-icon.active:hover {
  background: #0052cc;
}

/* 空状态 */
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

.chat-empty p {
  font-size: 13px;
  color: var(--text-secondary);
  margin-bottom: 8px;
}
</style>