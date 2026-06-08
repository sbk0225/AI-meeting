<script setup>
import { ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import LoginForm from '../components/LoginForm.vue'
import RegisterForm from '../components/RegisterForm.vue'

const route = useRoute()
const router = useRouter()

const activeTab = ref(route.meta?.tab || 'login')

watch(activeTab, (val) => {
  router.replace({ name: val === 'login' ? 'Login' : 'Register' })
})

watch(
  () => route.meta?.tab,
  (val) => {
    if (val) activeTab.value = val
  },
)

const loginFormRef = ref(null)
const registerFormRef = ref(null)

const onTabChange = (tabName) => {
  activeTab.value = tabName
}

const onRegisterSuccess = () => {
  ElMessage.success('注册成功，请登录')
  activeTab.value = 'login'
}
</script>

<template>
  <div class="auth-container">
    <el-card class="auth-card" shadow="never">
      <div class="auth-header">
        <div class="auth-logo">
          <svg width="40" height="40" viewBox="0 0 40 40" fill="none">
            <rect width="40" height="40" rx="10" fill="#0066FF" />
            <path
              d="M12 14C12 12.8954 12.8954 12 14 12H20L28 20L20 28H14C12.8954 28 12 27.1046 12 26V14Z"
              fill="white"
            />
            <circle cx="20" cy="20" r="3" fill="#0066FF" />
          </svg>
        </div>
        <h1 class="auth-title">面试辅助助手</h1>
        <p class="auth-subtitle">AI 模拟面试 · 智能对话 · 实时语音</p>
      </div>

      <el-tabs
        :model-value="activeTab"
        class="auth-tabs"
        @tab-change="onTabChange"
      >
        <el-tab-pane label="登录" name="login">
          <LoginForm ref="loginFormRef" />
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <RegisterForm ref="registerFormRef" @success="onRegisterSuccess" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <p class="auth-footer">面试辅助助手 v1.0</p>
  </div>
</template>

<style scoped>
.auth-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  background: #F0F2F5;
  padding: 24px;
}

.auth-card {
  width: 100%;
  max-width: 440px;
  padding: 8px 8px 4px;
}

.auth-header {
  text-align: center;
  padding: 16px 0 8px;
}

.auth-logo {
  margin-bottom: 16px;
  display: inline-block;
}

.auth-title {
  font-size: 22px;
  font-weight: 700;
  color: #1A1A1A;
  margin: 0 0 8px;
  letter-spacing: 0.5px;
}

.auth-subtitle {
  font-size: 14px;
  color: #999;
  margin: 0;
}

.auth-tabs {
  padding: 0 8px;
}

.auth-tabs :deep(.el-tabs__nav-wrap) {
  display: flex;
  justify-content: center;
}

.auth-footer {
  margin-top: 24px;
  font-size: 12px;
  color: #999;
}
</style>
