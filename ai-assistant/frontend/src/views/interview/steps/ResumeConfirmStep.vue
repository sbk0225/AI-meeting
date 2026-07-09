<template>
  <div class="content-area">
    <div class="upload-card">
      <h2>确认简历信息</h2>
      <el-card v-if="resume?.parsed" class="parsed-card">
        <el-form :model="resume.parsed" label-width="100px">
          <el-form-item label="个人简介">
            <el-input v-model="resume.parsed.summary" type="textarea" :rows="2" />
          </el-form-item>
          <el-form-item label="技术栈">
            <el-select v-model="resume.parsed.skills" multiple filterable allow-create placeholder="输入技术标签">
              <el-option v-for="skill in defaultSkills" :key="skill" :label="skill" :value="skill" />
            </el-select>
          </el-form-item>
          <el-form-item label="工作年限">
            <el-input-number v-model="resume.parsed.yearsOfExperience" :min="0" :max="30" />
          </el-form-item>
          <el-form-item label="教育背景">
            <el-input v-model="resume.parsed.education" />
          </el-form-item>
        </el-form>
        <el-button type="primary" @click="$emit('confirm')" :loading="loading">
          确认并继续
        </el-button>
        <el-button @click="$emit('back')">返回修改</el-button>
      </el-card>
      <el-card v-else class="parsing-card">
        <el-icon class="is-loading"><loading /></el-icon>
        <p>正在解析简历...</p>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { Loading } from '@element-plus/icons-vue'

defineProps({
  resume: { type: Object, default: null },
  loading: { type: Boolean, default: false },
})

defineEmits(['confirm', 'back'])

const defaultSkills = [
  'Java', 'Spring Boot', 'MySQL', 'Redis', 'Vue', 'React', 'JavaScript',
  'Python', 'Docker', 'Kubernetes', '微服务', '分布式', 'Git'
]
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

.parsed-card {
  text-align: left;
}

.parsing-card {
  padding: 40px;
  text-align: center;
  color: var(--text-secondary);
}
</style>
