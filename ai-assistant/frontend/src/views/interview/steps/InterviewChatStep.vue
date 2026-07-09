<template>
  <div class="chat-area" ref="messageListRef">
    <div
      v-for="(msg, idx) in messages"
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
    <div v-if="submitting" class="message-item interviewer">
      <div class="message-avatar">面</div>
      <div class="message-content">
        <div class="message-sender">面试官</div>
        <div class="message-bubble typing">
          <span class="dot-pulse"></span>
        </div>
      </div>
    </div>

    <!-- 面试完成提示 -->
    <div v-if="isCompleted" class="completed-in-chat">
      <el-divider>
        <el-tag type="success" effect="plain">面试已完成</el-tag>
      </el-divider>
      <el-button type="primary" size="large" @click="$emit('view-report')" round>
        查看面试报告
      </el-button>
    </div>

    <div ref="scrollAnchorRef" class="scroll-anchor" />
  </div>
</template>

<script setup>
import { ref, watch, nextTick } from 'vue'

defineProps({
  messages: { type: Array, default: () => [] },
  submitting: { type: Boolean, default: false },
  isCompleted: { type: Boolean, default: false },
})

defineEmits(['view-report'])

const scrollAnchorRef = ref(null)

function scrollToBottom() {
  nextTick(() => {
    if (scrollAnchorRef.value) {
      scrollAnchorRef.value.scrollIntoView({ behavior: 'smooth' })
    }
  })
}

defineExpose({ scrollToBottom })
</script>

<style scoped>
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
</style>
