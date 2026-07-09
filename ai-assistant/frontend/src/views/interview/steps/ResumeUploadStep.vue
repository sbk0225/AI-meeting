<template>
  <div class="content-area">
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
</template>

<script setup>
import { UploadFilled } from '@element-plus/icons-vue'

const emit = defineEmits(['file-selected'])

function handleFileChange(file) {
  if (!file.raw) return
  emit('file-selected', file.raw)
}
</script>

<style scoped>
.content-area {
  padding: 32px 24px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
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
</style>
