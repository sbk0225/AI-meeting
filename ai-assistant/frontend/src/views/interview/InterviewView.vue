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
      <!-- 中间内容区域（白色背景） -->
      <div class="interview-body">
        <!-- 简历上传页 -->
        <div v-if="currentStep === 0" class="content-area">
          <div class="upload-card">
            <h2>上传您的简历</h2>
            <el-upload
              class="upload-area"
              drag
              :auto-upload="false"
              :on-change="handleFileChange"
              :show-file-list="false"
              accept=".pdf,.docx,.doc,.txt"
            >
              <el-icon class="el-icon--upload"><upload-filled /></el-icon>
              <div class="el-upload__text">
                拖拽文件到此处，或 <em>点击上传</em>
              </div>
              <template #tip>
                <div class="el-upload__tip">支持 PDF、Word、纯文本格式</div>
              </template>
            </el-upload>
          </div>
        </div>

        <!-- 确认信息页 -->
        <div v-if="currentStep === 1" class="content-area">
          <div class="upload-card">
            <h2>确认简历信息</h2>
            <el-card v-if="store.currentResume?.parsed" class="parsed-card">
              <el-form :model="store.currentResume.parsed" label-width="100px">
                <el-form-item label="个人简介">
                  <el-input v-model="store.currentResume.parsed.summary" type="textarea" :rows="2" />
                </el-form-item>
                <el-form-item label="技术栈">
                  <el-select v-model="store.currentResume.parsed.skills" multiple filterable allow-create placeholder="输入技术标签">
                    <el-option v-for="skill in defaultSkills" :key="skill" :label="skill" :value="skill" />
                  </el-select>
                </el-form-item>
                <el-form-item label="工作年限">
                  <el-input-number v-model="store.currentResume.parsed.yearsOfExperience" :min="0" :max="30" />
                </el-form-item>
                <el-form-item label="教育背景">
                  <el-input v-model="store.currentResume.parsed.education" />
                </el-form-item>
              </el-form>
              <el-button type="primary" @click="confirmParsedData" :loading="store.loading">
                确认并继续
              </el-button>
              <el-button @click="currentStep = 0">返回修改</el-button>
            </el-card>
            <el-card v-else class="parsing-card">
              <el-icon class="is-loading"><loading /></el-icon>
              <p>正在解析简历...</p>
            </el-card>
          </div>
        </div>

        <!-- 选择职位页 -->
        <div v-if="currentStep === 2" class="content-area">
          <div class="upload-card">
            <h2>选择面试职位</h2>
            <div class="position-grid">
              <el-card
                v-for="pos in store.positions"
                :key="pos.code"
                class="position-card"
                :class="{ active: selectedPosition === pos.code }"
                @click="selectedPosition = pos.code"
              >
                <h3>{{ pos.name }}</h3>
                <div class="tags">
                  <el-tag v-for="tag in pos.requiredTags?.slice(0, 4)" :key="tag" size="small">{{ tag }}</el-tag>
                </div>
              </el-card>
            </div>
            <el-button type="primary" size="large" :disabled="!selectedPosition" @click="startInterview" :loading="store.loading" style="margin-top: 24px;">
              开始面试
            </el-button>
          </div>
        </div>

        <!-- 对话式面试 -->
        <div v-if="currentStep === 3" class="chat-area" ref="messageListRef">
          <div
            v-for="(msg, idx) in store.messages"
            :key="idx"
            class="message-item"
            :class="msg.role"
          >
            <div class="message-avatar">
              {{ msg.role === 'interviewer' ? '面' : '我' }}
            </div>
            <div class="message-content">
              <div class="message-sender">
                {{ msg.role === 'interviewer' ? '面试官' : '我' }}
              </div>
              <div class="message-bubble" :class="msg.type">
                {{ msg.content }}
              </div>
            </div>
          </div>

          <!-- AI 思考中 -->
          <div v-if="store.submitting" class="message-item interviewer">
            <div class="message-avatar">面</div>
            <div class="message-content">
              <div class="message-sender">面试官</div>
              <div class="message-bubble typing">
                <span class="dot-pulse"></span>
              </div>
            </div>
          </div>

          <!-- 面试完成提示 -->
          <div v-if="store.isCompleted" class="completed-in-chat">
            <el-divider>
              <el-tag type="success" effect="plain">面试已完成</el-tag>
            </el-divider>
            <el-button type="primary" size="large" @click="viewReport" round>
              查看面试报告
            </el-button>
          </div>

          <div ref="scrollAnchorRef" class="scroll-anchor" />
        </div>

        <!-- 面试报告页 -->
        <div v-if="currentStep === 4" class="content-area report-content">
          <el-card v-if="report" class="report-card">
            <div class="score-section">
              <div class="score-circle">
                <span class="score-value">{{ report.totalScore }}</span>
                <span class="score-label">{{ report.level }}</span>
              </div>
            </div>
            <div class="radar-section">
              <h3>能力雷达图</h3>
              <div ref="radarChartRef" class="radar-chart" />
            </div>
            <div class="conclusion-section">
              <h3>面试结论</h3>
              <p class="overall">{{ report.overallEvaluation }}</p>
              <el-row :gutter="20">
                <el-col :span="12">
                  <el-card shadow="never">
                    <template #header><span style="color: #67c23a">亮点总结</span></template>
                    <ul><li v-for="h in report.highlights" :key="h">{{ h }}</li></ul>
                  </el-card>
                </el-col>
                <el-col :span="12">
                  <el-card shadow="never">
                    <template #header><span style="color: #f56c6c">不足之处</span></template>
                    <ul><li v-for="w in report.weaknesses" :key="w">{{ w }}</li></ul>
                  </el-card>
                </el-col>
              </el-row>
            </div>
            <div class="next-steps-section">
              <h3>下一步建议</h3>
              <el-timeline>
                <el-timeline-item v-for="(step, idx) in report.nextSteps" :key="idx" :timestamp="`建议 ${idx + 1}`">{{ step }}</el-timeline-item>
              </el-timeline>
            </div>
            <div class="plan-section">
              <h3>改进计划</h3>
              <div class="markdown-content" v-html="renderedPlan" />
            </div>
          </el-card>
        </div>
      </div>

      <!-- 底部输入框（始终存在） -->
      <div class="interview-footer">
        <div class="input-container">
          <el-input
            ref="inputRef"
            v-model="answerText"
            type="textarea"
            :rows="2"
            :placeholder="inputPlaceholder"
            :disabled="isInputDisabled"
            @keydown.ctrl.enter.exact="handleInputSubmit"
          />
          <div class="send-icon" :class="{ active: !isSendDisabled && !store.submitting }" @click="handleInputSubmit">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <path d="M22 2L11 13"/>
              <path d="M22 2L15 22L11 13L2 9L22 2Z"/>
            </svg>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, onMounted, watch } from 'vue'
import { useInterviewStore } from '@/stores/interview'
import { ElMessage } from 'element-plus'
import { UploadFilled, Loading } from '@element-plus/icons-vue'
import * as echarts from 'echarts'

const store = useInterviewStore()

const currentStep = ref(0)
const selectedPosition = ref('')
const answerText = ref('')
const report = ref(null)
const radarChartRef = ref(null)
const messageListRef = ref(null)
const scrollAnchorRef = ref(null)
const inputRef = ref(null)

// 生成面试进度
const generating = ref(false)
const generatingProgress = ref(0)
let progressTimer = null

const defaultSkills = [
  'Java', 'Spring Boot', 'MySQL', 'Redis', 'Vue', 'React', 'JavaScript',
  'Python', 'Docker', 'Kubernetes', '微服务', '分布式', 'Git'
]

const difficultyMap = {
  junior: '初级',
  mid: '中级',
  senior: '高级'
}

const difficultyLabel = computed(() => {
  return difficultyMap[store.session?.difficulty] || '初级'
})

const inputPlaceholder = computed(() => {
  if (currentStep.value === 4) return "输入 '重新开始' 以开始新的面试"
  return '输入你的回答'
})

const renderedPlan = computed(() => {
  if (!report.value?.improvementPlan) return ''
  return report.value.improvementPlan
    .replace(/^### (.+)$/gm, '<h4>$1</h4>')
    .replace(/^## (.+)$/gm, '<h3>$1</h3>')
    .replace(/^# (.+)$/gm, '<h2>$1</h2>')
    .replace(/\n/g, '<br>')
})

// 输入框是否禁用
const isInputDisabled = computed(() => {
  if (currentStep.value === 0) return true
  if (currentStep.value === 1) return true
  if (currentStep.value === 2) return true
  if (currentStep.value === 3) return store.submitting || store.isCompleted
  if (currentStep.value === 4) return false
  return false
})

// 发送按钮是否禁用
const isSendDisabled = computed(() => {
  if (currentStep.value === 0 || currentStep.value === 1 || currentStep.value === 2) return true
  if (currentStep.value === 3) return !answerText.value.trim() || store.submitting || store.isCompleted
  if (currentStep.value === 4) {
    if (answerText.value.trim() === '重新开始') return false
    return !answerText.value.trim()
  }
  return !answerText.value.trim()
})

// 统一处理输入提交
async function handleInputSubmit() {
  if (currentStep.value === 3 && !store.isCompleted) {
    await submitAnswer()
  } else if (currentStep.value === 4 && answerText.value.trim() === '重新开始') {
    resetInterview()
    answerText.value = ''
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (scrollAnchorRef.value) {
      scrollAnchorRef.value.scrollIntoView({ behavior: 'smooth' })
    }
  })
}

watch(() => store.messages.length, scrollToBottom)
watch(() => store.submitting, scrollToBottom)

onMounted(async () => {
  await store.fetchResumes()
  await store.fetchPositions()
})

async function handleFileChange(file) {
  if (!file.raw) return
  try {
    const resume = await store.uploadResume(file.raw)
    ElMessage.success('简历上传成功')
    await parseAndContinue(resume.id)
  } catch (e) {
    ElMessage.error('上传失败: ' + (e.message || '未知错误'))
  }
}

async function parseAndContinue(resumeId) {
  store.currentResume = store.resumes.find(r => r.id === resumeId)
  currentStep.value = 1
  try {
    const parsed = await store.parseResume(resumeId)
    store.currentResume.parsed = parsed
  } catch (e) {
    ElMessage.error('解析失败: ' + (e.message || '未知错误'))
    currentStep.value = 0
  }
}

async function confirmParsedData() {
  try {
    await store.confirmResume(store.currentResume.id, store.currentResume.parsed)
    currentStep.value = 2
  } catch (e) {
    ElMessage.error('确认失败: ' + (e.message || '未知错误'))
  }
}

async function startInterview() {
  generating.value = true
  generatingProgress.value = 0

  // 模拟进度递增（匀速到 90%）
  progressTimer = setInterval(() => {
    generatingProgress.value += Math.random() * 4 + 1
    if (generatingProgress.value >= 90) {
      generatingProgress.value = 90
    }
  }, 400)

  try {
    await store.createSession(store.currentResume.id, selectedPosition.value)

    // 到达 100%
    clearInterval(progressTimer)
    generatingProgress.value = 100
    await new Promise(r => setTimeout(r, 400))

    generating.value = false
    currentStep.value = 3

    if (store.currentRound) {
      const greeting = `你好！欢迎参加 ${store.session?.position || ''} 面试。我是你今天的面试官，接下来我们聊10个问题。那我们现在开始吧！

${store.currentRound.question}`
      store.addMessage('interviewer', greeting, 'question')
    }

    nextTick(() => {
      if (inputRef.value) inputRef.value.focus()
    })
  } catch (e) {
    clearInterval(progressTimer)
    generating.value = false
    ElMessage.error('创建失败: ' + (e.message || '未知错误'))
  }
}

async function submitAnswer() {
  if (!answerText.value.trim() || store.submitting) return
  const userAnswer = answerText.value.trim()
  answerText.value = ''

  try {
    if (store.isWaitingFollowUp) {
      await store.submitFollowUp(userAnswer)
    } else {
      await store.submitAnswer(userAnswer)
    }
    store.addMessage('candidate', userAnswer, 'answer')
    handleInterviewerResponse()
  } catch (e) {
    ElMessage.error('提交失败: ' + (e.message || '未知错误'))
  }
}

function handleInterviewerResponse() {
  const round = store.currentRound

  if (store.isCompleted) {
    store.addMessage('interviewer', '感谢你参加今天的面试！我已经记录了你的所有回答，正在生成面试报告。请点击下方的"查看面试报告"按钮查看结果。', 'conclusion')
    return
  }

  if (!round) return

  const aiEval = store.session?.current_question?.ai_evaluation
              || store.session?.current_question?.prev_ai_evaluation

  if (aiEval) {
    store.addMessage('interviewer', aiEval, 'evaluation')
  }

  if (store.isWaitingFollowUp && store.session?.current_question?.follow_up_question) {
    store.addMessage('interviewer', store.session.current_question.follow_up_question, 'follow_up')
    nextTick(() => {
      if (inputRef.value) inputRef.value.focus()
    })
    return
  }

  if (!store.isCompleted && round.question) {
    const nextMsg = `好的，那我们来看下一个问题：

${round.question}`
    store.addMessage('interviewer', nextMsg, 'question')
  }

  nextTick(() => {
    if (inputRef.value) inputRef.value.focus()
  })
}

async function viewReport() {
  if (!store.session?.session_id) return
  try {
    report.value = store.session.result
    currentStep.value = 4
    await nextTick()
    renderRadarChart()
  } catch (e) {
    ElMessage.error('获取报告失败: ' + (e.message || '未知错误'))
  }
}

function renderRadarChart() {
  if (!radarChartRef.value) return
  const data = report.value?.radarChart
  if (!data || typeof data !== 'object' || Object.keys(data).length === 0) return
  try {
    const chart = echarts.init(radarChartRef.value)
    const indicators = Object.keys(data).map(key => ({ name: key, max: 100 }))
    chart.setOption({
      radar: { indicator: indicators, radius: '65%' },
      series: [{
        type: 'radar',
        data: [{ value: Object.values(data), name: '能力评估', areaStyle: { color: 'rgba(64, 158, 255, 0.3)' }, lineStyle: { color: '#409eff' }, itemStyle: { color: '#409eff' } }]
      }]
    })
  } catch (e) {
    console.error('雷达图渲染失败:', e)
  }
}

function resetInterview() {
  store.reset()
  currentStep.value = 0
  selectedPosition.value = ''
  answerText.value = ''
  report.value = null
}
</script>

<style scoped>
/* ===== 根容器（全屏） ===== */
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

/* ===== 生成进度遮罩 ===== */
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

/* ===== 统一三部分布局 ===== */
.interview-layout {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* ===== 中间内容区域（白色背景） ===== */
.interview-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: #fff;
}

.content-area {
  padding: 32px 24px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
}

.report-content {
  max-width: 800px;
  margin: 0 auto;
}

.upload-card {
  width: 100%;
  max-width: 600px;
  text-align: center;
}

.upload-card > h2 {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 24px;
  color: var(--text-primary);
}

.upload-area {
  margin: 0 auto;
}

.parsed-card {
  text-align: left;
}

.parsing-card {
  padding: 40px;
  text-align: center;
  color: var(--text-secondary);
}

.position-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px;
  margin: 20px 0;
}

.position-card {
  cursor: pointer;
  transition: all 0.25s;
}

.position-card:hover {
  border-color: #409eff;
}

.position-card.active {
  border-color: #409eff;
  background: #ecf5ff;
}

.position-card h3 {
  margin: 0 0 8px;
  font-size: 15px;
}

.position-card .tags {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}

/* ===== 聊天区域 ===== */
.chat-area {
  padding: 24px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 100%;
}

.message-item {
  display: flex;
  gap: 10px;
  max-width: 80%;
}

.message-item.candidate {
  flex-direction: row-reverse;
  align-self: flex-end;
}

.message-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.message-item.interviewer .message-avatar {
  background: #e8f4ff;
  color: #409eff;
  border: 1px solid #d0e8ff;
}

.message-item.candidate .message-avatar {
  background: #409eff;
  color: #fff;
}

.message-content {
  min-width: 0;
}

.message-sender {
  font-size: 11px;
  color: var(--text-secondary);
  margin-bottom: 4px;
  padding-left: 4px;
}

.message-item.candidate .message-sender {
  text-align: right;
  padding-right: 4px;
}

.message-bubble {
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-item.interviewer .message-bubble {
  background: #f5f7fa;
  color: var(--text-primary);
  border: 1px solid #e4e7ed;
  border-top-left-radius: 4px;
}

.message-item.candidate .message-bubble {
  background: #409eff;
  color: #fff;
  border-top-right-radius: 4px;
}

.message-item.interviewer .message-bubble.question,
.message-item.interviewer .message-bubble.follow_up {
  border-left: 3px solid #409eff;
}

.message-item.interviewer .message-bubble.evaluation {
  border-left: 3px solid #e6a23c;
  background: #fff;
}

.message-item.interviewer .message-bubble.conclusion {
  border-left: 3px solid #67c23a;
  background: #fff;
}

.dot-pulse {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #409eff;
  animation: dotPulse 1.2s infinite ease-in-out;
}

@keyframes dotPulse {
  0%, 80%, 100% { opacity: 0.2; transform: scale(0.8); }
  40% { opacity: 1; transform: scale(1.2); }
}

.completed-in-chat {
  text-align: center;
  padding: 8px 0;
}

.scroll-anchor {
  height: 1px;
}

/* ===== 报告卡片 ===== */
.report-card {
  text-align: left;
}

.score-section {
  text-align: center;
  margin: 20px 0;
}

.score-circle {
  display: inline-flex;
  flex-direction: column;
  align-items: center;
  width: 120px;
  height: 120px;
  border-radius: 50%;
  background: linear-gradient(135deg, #409eff, #67c23a);
  color: white;
  justify-content: center;
}

.score-value { font-size: 36px; font-weight: bold; }
.score-label { font-size: 14px; }

.radar-section { margin: 30px 0; }
.radar-chart { height: 300px; }

.conclusion-section,
.next-steps-section,
.plan-section { margin: 30px 0; }

.overall { line-height: 1.8; color: #606266; }

.markdown-content {
  padding: 16px;
  background: #f5f7fa;
  border-radius: 4px;
  line-height: 1.8;
}

.markdown-content h2,
.markdown-content h3,
.markdown-content h4 {
  margin-top: 16px;
  color: #303133;
}

/* ===== 底部输入框（始终存在） ===== */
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
</style>