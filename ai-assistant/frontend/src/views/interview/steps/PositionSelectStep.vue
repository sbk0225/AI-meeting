<template>
  <div class="content-area">
    <div class="upload-card">
      <h2>选择面试职位</h2>
      <div class="position-grid">
        <el-card
          v-for="pos in positions"
          :key="pos.code"
          class="position-card"
          :class="{ active: modelValue === pos.code }"
          @click="$emit('update:modelValue', pos.code)"
        >
          <h3>{{ pos.name }}</h3>
          <div class="tags">
            <el-tag v-for="tag in pos.requiredTags?.slice(0, 4)" :key="tag" size="small">{{ tag }}</el-tag>
          </div>
        </el-card>
      </div>
      <el-button type="primary" size="large" :disabled="!modelValue" @click="$emit('start')" :loading="loading" style="margin-top: 24px;">
        开始面试
      </el-button>
    </div>
  </div>
</template>

<script setup>
defineProps({
  positions: { type: Array, default: () => [] },
  modelValue: { type: String, default: '' },
  loading: { type: Boolean, default: false },
})

defineEmits(['update:modelValue', 'start'])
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
</style>
