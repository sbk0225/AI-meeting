<template>
  <div class="content-area report-content">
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
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick, watch } from 'vue'
import * as echarts from 'echarts'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const props = defineProps({
  report: { type: Object, default: null },
})

const radarChartRef = ref(null)
let radarChart = null

const renderedPlan = computed(() => {
  if (!props.report?.improvementPlan) return ''
  const rawHtml = marked(props.report.improvementPlan)
  return DOMPurify.sanitize(rawHtml)
})

function renderRadarChart() {
  if (!radarChartRef.value) return
  const data = props.report?.radarChart
  if (!data || typeof data !== 'object' || Object.keys(data).length === 0) return
  try {
    if (radarChart) radarChart.dispose()
    radarChart = echarts.init(radarChartRef.value)
    const indicators = Object.keys(data).map(key => ({ name: key, max: 100 }))
    radarChart.setOption({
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

watch(() => props.report, () => {
  if (props.report) {
    nextTick(renderRadarChart)
  }
}, { immediate: true })

onUnmounted(() => {
  if (radarChart) {
    radarChart.dispose()
    radarChart = null
  }
})
</script>

<style scoped>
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
</style>
