<template>
  <div class="input-container">
    <el-input
      ref="inputRef"
      v-model="modelValue"
      type="textarea"
      :rows="2"
      :placeholder="placeholder"
      :disabled="disabled"
      @keydown.ctrl.enter.exact="$emit('submit')"
    />
    <div class="send-icon" :class="{ active: !disabled && !sending }" @click="$emit('submit')">
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
        <path d="M22 2L11 13"/>
        <path d="M22 2L15 22L11 13L2 9L22 2Z"/>
      </svg>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '' },
  disabled: { type: Boolean, default: false },
  sending: { type: Boolean, default: false },
})

defineEmits(['update:modelValue', 'submit'])

const inputRef = ref(null)

function focus() {
  if (inputRef.value) inputRef.value.focus()
}

defineExpose({ focus })
</script>

<style scoped>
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
