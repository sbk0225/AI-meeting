import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { chatApi } from '../services/chat'

export const useChatStore = defineStore('chat', () => {
  const sessions = ref([])
  const currentSession = ref(null)
  const messages = ref([])
  const loading = ref(false)
  const sending = ref(false)
  const activeSessionId = ref(null)
  const sessionsPage = ref(1)
  const sessionsHasMore = ref(true)

  const currentTitle = computed(() => {
    return currentSession.value?.title || '新对话'
  })

  async function fetchSessions(page = 1, append = false) {
    loading.value = true
    try {
      const data = await chatApi.getSessions(page)
      const items = data.items || []
      if (append) {
        sessions.value = [...sessions.value, ...items]
      } else {
        sessions.value = items
      }
      sessionsPage.value = page
      sessionsHasMore.value = items.length >= 20
    } finally {
      loading.value = false
    }
  }

  async function createSession(title) {
    loading.value = true
    try {
      const data = await chatApi.createSession(title)
      const newSession = {
        session_id: data.session_id,
        title: data.title,
        type: data.type,
      }
      sessions.value.unshift(newSession)
      await selectSession(data.session_id)
      return data
    } finally {
      loading.value = false
    }
  }

  async function selectSession(sessionId) {
    loading.value = true
    try {
      const data = await chatApi.getSession(sessionId)
      currentSession.value = data
      messages.value = data.messages || []
      activeSessionId.value = sessionId
      return data
    } finally {
      loading.value = false
    }
  }

  async function deleteSession(sessionId) {
    await chatApi.deleteSession(sessionId)
    sessions.value = sessions.value.filter(s => s.session_id !== sessionId)
    if (activeSessionId.value === sessionId) {
      currentSession.value = null
      messages.value = []
      activeSessionId.value = null
    }
  }

  async function deleteAllSessions() {
    await chatApi.deleteAllSessions()
    sessions.value = []
    currentSession.value = null
    messages.value = []
    activeSessionId.value = null
  }

  let activeAbortController = null

  async function sendMessage(content) {
    if (!activeSessionId.value) return

    const sessionId = activeSessionId.value

    // 添加用户消息
    const userMsg = { role: 'user', content, timestamp: new Date().toISOString() }
    messages.value.push(userMsg)
    sending.value = true

    // 添加占位的 assistant 消息
    const assistantMsg = { role: 'assistant', content: '', timestamp: new Date().toISOString() }
    messages.value.push(assistantMsg)
    const aiIdx = messages.value.length - 1

    activeAbortController = new AbortController()

    try {
      const response = await chatApi.sendMessageStream(sessionId, content, 'deepseek-v4-flash', activeAbortController.signal)

      if (!response.ok) {
        throw new Error(`请求失败: ${response.status}`)
      }

      const reader = response.body.getReader()
      const decoder = new TextDecoder()
      let buffer = ''
      let fullContent = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) break

        buffer += decoder.decode(value, { stream: true })
        // 解析 SSE 格式：data: ...\n\n
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''

        for (const line of lines) {
          if (line.startsWith('data:')) {
            const chunk = line.slice(5)
            if (chunk && chunk !== '[DONE]') {
              fullContent += chunk
              messages.value[aiIdx] = { ...messages.value[aiIdx], content: fullContent }
            }
          }
        }
      }

      // 更新最后一条消息
      messages.value[aiIdx] = { ...messages.value[aiIdx], content: fullContent }

      // 刷新会话列表（更新标题和时间）
      await fetchSessions(1)
      // 更新本地会话的 title
      const s = sessions.value.find(s => s.session_id === sessionId)
      if (s && currentSession.value) {
        s.title = currentSession.value.title
      }
    } catch (e) {
      // 移除占位消息
      messages.value.splice(aiIdx, 1)
      throw e
    } finally {
      sending.value = false
      activeAbortController = null
    }
  }

  function cancelStream() {
    if (activeAbortController) {
      activeAbortController.abort()
      activeAbortController = null
    }
  }

  function reset() {
    sessions.value = []
    currentSession.value = null
    messages.value = []
    activeSessionId.value = null
  }

  return {
    sessions,
    currentSession,
    messages,
    loading,
    sending,
    activeSessionId,
    sessionsPage,
    sessionsHasMore,
    currentTitle,
    fetchSessions,
    createSession,
    selectSession,
    deleteSession,
    deleteAllSessions,
    sendMessage,
    cancelStream,
    reset,
  }
})