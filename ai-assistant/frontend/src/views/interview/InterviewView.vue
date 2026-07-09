<template>
  <div class="interview-root">
    <!-- 生成面试题目的进度遮罩 -->
    <div v-if="generating" class="generating-overlay">
      <div class="generating-card">
        <h3>正在生成面试题目</h3>
        <p>AI 正在根据您的简历和职位要求生成个性化面试题...</p>
        <el-progress :percentage="generatingProgress" :stroke-width="10" striped striped-flow />
        <span class="generating-hint">约需 1-2 分钟</span>
      </div>
    </div>

    <!-- 统一三部分布局 -->
    <div class="interview-layout">
      <!-- 中间内容区域 -->
      <div class="interview-body">
        <ResumeUploadStep v-if="currentStep === 0" @file-selected="handleFileSelected" />
        <ResumeConfirmStep v-if="currentStep === 1" :resume="store.currentResume" :loading="store.loading" @confirm="confirmParsedData" @back="currentStep = 0" />
        <PositionSelectStep v-if="currentStep === 2" v-model="selectedPosition" :positions="store.positions" :loading="store.loading" @start="startInterview" />
        <InterviewChatStep v-if="currentStep === 3" ref="chatStepRef" :messages="store.messages" :submitting="store.submitting" :is-completed="store.isCompleted" @view-report="viewReport" />
        <InterviewReportStep v-if="currentStep === 4" :report="report" />
      </div>

      <!-- 底部输入框 -->
      <div class="interview-footer">
        <ChatInput
          ref="chatInputRef"
          v-model="answerText"
          :placeholder="inputPlaceholder"
          :disabled="isInputDisabled"
          :sending="store.submitting"
          @submit="handleInputSubmit"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, onUnmounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useInterviewStore } from '@/stores/interview'
import { ElMessage } from 'element-plus'
import ChatInput from '@/components/ChatInput.vue'
import ResumeUploadStep from './steps/ResumeUploadStep.vue'
import ResumeConfirmStep from './steps/ResumeConfirmStep.vue'
import PositionSelectStep from './steps/PositionSelectStep.vue'
import InterviewChatStep from './steps/InterviewChatStep.vue'
import InterviewReportStep from './steps/InterviewReportStep.vue'

const route = useRoute()
const store = useInterviewStore()

const currentStep = ref(0)
const selectedPosition = ref('')
const answerText = ref('')
const report = ref(null)
const chatStepRef = ref(null)
const chatInputRef = ref(null)

// 生成面试进度
const generating = ref(false)
const generatingProgress = ref(0)
let progressTimer = null

const inputPlaceholder = computed(() => {
  if (currentStep.value === 4) return "输入 '重新开始' 以开始新的面试"
  return '输入你的回答'
})

const isInputDisabled = computed(() => {
  if (currentStep.value <= 2) return true
  if (currentStep.value === 3) return store.submitting || store.isCompleted
  return false
})

watch(() => store.messages.length, () => chatStepRef.value?.scrollToBottom())
watch(() => store.submitting, () => chatStepRef.value?.scrollToBottom())

onMounted(async () => {
  await store.fetchResumes()
  await store.fetchPositions()

  const sessionId = route.query.session
  if (sessionId) {
    try {
      const data = await store.fetchSession(sessionId)
      if (data.status === 'completed') {
        store.session = data
        store.currentRound = data.current_question || null
        currentStep.value = 4
        report.value = await store.fetchReport(sessionId)
      } else if (data.status === 'in_progress' || data.status === 'pending') {
        currentStep.value = 3
        if (store.currentRound) {
          store.addMessage('interviewer', store.currentRound.question, 'question')
        }
      }
    } catch (e) {
      ElMessage.error('加载面试记录失败')
    }
  }
})

async function handleFileSelected(file) {
  try {
    const resume = await store.uploadResume(file)
    ElMessage.success('简历上传成功')
    await parseAndContinue(resume.id)
  } catch (e) {
    ElMessage.error('上传失败')
  }
}

async function parseAndContinue(resumeId) {
  store.currentResume = store.resumes.find(r => r.id === resumeId)
  if (!store.currentResume) {
    ElMessage.error('简历信息获取失败，请重试')
    return
  }
  currentStep.value = 1
  try {
    const parsed = await store.parseResume(resumeId)
    store.currentResume.parsed = parsed
  } catch (e) {
    ElMessage.error('解析失败')
    currentStep.value = 0
  }
}

async function confirmParsedData() {
  try {
    await store.confirmResume(store.currentResume.id, store.currentResume.parsed)
    currentStep.value = 2
  } catch (e) {
    ElMessage.error('确认失败')
  }
}

async function startInterview() {
  generating.value = true
  generatingProgress.value = 0

  progressTimer = setInterval(() => {
    generatingProgress.value += Math.random() * 4 + 1
    if (generatingProgress.value >= 90) generatingProgress.value = 90
  }, 400)

  try {
    await store.createSession(store.currentResume.id, selectedPosition.value)
    clearInterval(progressTimer)
    generatingProgress.value = 100
    await new Promise(r => setTimeout(r, 400))

    generating.value = false
    currentStep.value = 3

    if (store.currentRound) {
      const greeting = `你好！欢迎参加 ${store.session?.position || ''} 面试。我是你今天的面试官，接下来我们聊10个问题。那我们现在开始吧！\n\n${store.currentRound.question}`
      store.addMessage('interviewer', greeting, 'question')
    }

    nextTick(() => chatInputRef.value?.focus())
  } catch (e) {
    clearInterval(progressTimer)
    generating.value = false
    ElMessage.error('创建失败')
  }
}

async function handleInputSubmit() {
  if (currentStep.value === 3 && !store.isCompleted) {
    await submitAnswer()
  } else if (currentStep.value === 4 && answerText.value.trim() === '重新开始') {
    resetInterview()
    answerText.value = ''
  }
}

async function submitAnswer() {
  if (!answerText.value.trim() || store.submitting) return
  const userAnswer = answerText.value.trim()
  answerText.value = ''

  store.addMessage('candidate', userAnswer, 'answer')

  try {
    if (store.isWaitingFollowUp) {
      await store.submitFollowUp(userAnswer)
    } else {
      await store.submitAnswer(userAnswer)
    }
    handleInterviewerResponse()
  } catch (e) {
    ElMessage.error('提交失败')
  }
}

function handleInterviewerResponse() {
  const round = store.currentRound
  if (!round && !store.isCompleted) return

  const aiEval = store.session?.current_question?.ai_evaluation
              || store.session?.current_question?.prev_ai_evaluation

  if (aiEval) {
    store.addMessage('interviewer', aiEval, 'evaluation')
  }

  if (store.isCompleted) {
    store.addMessage('interviewer', '感谢你参加今天的面试！我已经记录了你的所有回答，正在生成面试报告。请点击下方的"查看面试报告"按钮查看结果。', 'conclusion')
    return
  }

  if (store.isWaitingFollowUp && store.session?.current_question?.follow_up_question) {
    store.addMessage('interviewer', store.session.current_question.follow_up_question, 'follow_up')
    nextTick(() => chatInputRef.value?.focus())
    return
  }

  if (round.question) {
    const nextMsg = `好的，那我们来看下一个问题：\n\n${round.question}`
    store.addMessage('interviewer', nextMsg, 'question')
  }

  nextTick(() => chatInputRef.value?.focus())
}

async function viewReport() {
  if (!store.session?.session_id) return
  try {
    report.value = await store.fetchReport(store.session.session_id)
    currentStep.value = 4
  } catch (e) {
    ElMessage.error('获取报告失败')
  }
}

function resetInterview() {
  store.reset()
  currentStep.value = 0
  selectedPosition.value = ''
  answerText.value = ''
  report.value = null
}

onUnmounted(() => {
  if (progressTimer) {
    clearInterval(progressTimer)
    progressTimer = null
  }
})
</script>

<style scoped>
.interview-root {
  display: flex;
  flex-direction: column;
  background: var(--bg-page);
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
}

.generating-overlay {
  position: absolute;
  inset: 0;
  background: rgba(255,255,255,0.85);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 100;
}

.generating-card {
  background: #fff;
  border-radius: 16px;
  padding: 48px 40px;
  text-align: center;
  min-width: 400px;
  box-shadow: 0 8px 40px rgba(0,0,0,0.08);
}

.generating-card h3 {
  font-size: 18px;
  font-weight: 600;
  margin-bottom: 8px;
  color: var(--text-primary);
}

.generating-card p {
  font-size: 14px;
  color: var(--text-secondary);
  margin-bottom: 32px;
}

.generating-card .generating-hint {
  display: block;
  margin-top: 12px;
  font-size: 12px;
  color: var(--text-placeholder);
}

.interview-layout {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.interview-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: #fff;
}

.interview-footer {
  height: 20vh;
  min-height: 140px;
  max-height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 24px;
  background: #fff;
  border-top: 1px solid var(--border-color);
  flex-shrink: 0;
}
</style>
