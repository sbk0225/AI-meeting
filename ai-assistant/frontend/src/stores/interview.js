import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { resumeApi, interviewApi } from '../services/interview'

export const useInterviewStore = defineStore('interview', () => {
  // 简历相关状态
  const resumes = ref([])
  const currentResume = ref(null)
  const parsingResume = ref(false)

  // 面试相关状态
  const positions = ref([])
  const session = ref(null)
  const currentRound = ref(null)
  const loading = ref(false)
  const submitting = ref(false)

  // 历史记录
  const historyList = ref([])
  const historyPage = ref(1)
  const historyHasMore = ref(true)

  // 对话消息
  const messages = ref([])

  // 计算属性
  const isWaitingFollowUp = computed(() => {
    if (!currentRound.value) return false
    return currentRound.value.waiting_follow_up === true
  })

  const isCompleted = computed(() => session.value?.status === 'completed')

  const progress = computed(() => {
    if (!session.value) return 0
    return Math.round((session.value.current_round / session.value.total_rounds) * 100)
  })

  // 简历操作
  async function fetchResumes() {
    loading.value = true
    try {
      resumes.value = await resumeApi.list()
    } finally {
      loading.value = false
    }
  }

  async function uploadResume(file) {
    loading.value = true
    try {
      const resume = await resumeApi.upload(file)
      resumes.value.unshift(resume)
      return resume
    } finally {
      loading.value = false
    }
  }

  async function submitTextResume(text) {
    loading.value = true
    try {
      const resume = await resumeApi.parseText(text)
      resumes.value.unshift(resume)
      return resume
    } finally {
      loading.value = false
    }
  }

  async function parseResume(resumeId) {
    parsingResume.value = true
    try {
      const data = await resumeApi.parse(resumeId)
      const resume = resumes.value.find(r => r.id === resumeId)
      if (resume) {
        resume.parsed = data
      }
      return data
    } finally {
      parsingResume.value = false
    }
  }

  async function confirmResume(resumeId, parsedData) {
    loading.value = true
    try {
      const data = await resumeApi.updateParsed(resumeId, parsedData)
      const resume = resumes.value.find(r => r.id === resumeId)
      if (resume) {
        resume.parsed = data
      }
      return data
    } finally {
      loading.value = false
    }
  }

  async function deleteResume(resumeId) {
    await resumeApi.delete(resumeId)
    resumes.value = resumes.value.filter(r => r.id !== resumeId)
  }

  // 面试操作
  async function fetchPositions() {
    loading.value = true
    try {
      positions.value = await interviewApi.getPositions()
    } finally {
      loading.value = false
    }
  }

  async function createSession(resumeId, positionCode) {
    loading.value = true
    try {
      const data = await interviewApi.createSession(resumeId, positionCode)
      session.value = data
      currentRound.value = data.current_question || null
      fetchHistory(1)
      return data
    } finally {
      loading.value = false
    }
  }

  async function fetchSession(sessionId) {
    loading.value = true
    try {
      const data = await interviewApi.getSession(sessionId)
      session.value = data
      currentRound.value = data.current_question || null
      return data
    } finally {
      loading.value = false
    }
  }

  async function submitAnswer(answer) {
    if (!session.value) return null
    submitting.value = true
    try {
      const data = await interviewApi.submitAnswer(session.value.session_id, answer)
      session.value = data
      currentRound.value = data.current_question || null
      fetchHistory(1)
      return data
    } finally {
      submitting.value = false
    }
  }

  async function submitFollowUp(answer) {
    if (!session.value) return null
    submitting.value = true
    try {
      const data = await interviewApi.submitFollowUp(session.value.session_id, answer)
      session.value = data
      currentRound.value = data.current_question || null
      fetchHistory(1)
      return data
    } finally {
      submitting.value = false
    }
  }

  async function fetchHistory(page = 1, append = false) {
    loading.value = true
    try {
      const result = await interviewApi.listSessions(page)
      const items = result.items || []
      if (append) {
        historyList.value = [...historyList.value, ...items]
      } else {
        historyList.value = items
      }
      historyPage.value = page
      historyHasMore.value = items.length >= 20
    } finally {
      loading.value = false
    }
  }

  async function fetchReport(sessionId) {
    loading.value = true
    try {
      return await interviewApi.getReport(sessionId)
    } finally {
      loading.value = false
    }
  }

  // 对话消息管理
  function addMessage(role, content, type = 'message') {
    messages.value.push({
      role,
      content,
      type,
      timestamp: Date.now()
    })
  }

  function clearMessages() {
    messages.value = []
  }

  function reset() {
    session.value = null
    currentRound.value = null
    loading.value = false
    submitting.value = false
    clearMessages()
  }

  return {
    // 状态
    resumes,
    currentResume,
    parsingResume,
    positions,
    session,
    currentRound,
    loading,
    submitting,
    historyList,
    historyPage,
    historyHasMore,
    messages,

    // 计算属性
    isWaitingFollowUp,
    isCompleted,
    progress,

    // 方法
    fetchResumes,
    uploadResume,
    submitTextResume,
    parseResume,
    confirmResume,
    deleteResume,
    fetchPositions,
    createSession,
    fetchSession,
    submitAnswer,
    submitFollowUp,
    fetchHistory,
    fetchReport,
    addMessage,
    clearMessages,
    reset
  }
})
