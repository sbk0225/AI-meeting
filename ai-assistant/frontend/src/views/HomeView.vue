<script setup>
import { useAuthStore } from '../stores/auth'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'

const authStore = useAuthStore()
const router = useRouter()

const handleLogout = async () => {
  await authStore.logout()
  ElMessage.success('已退出登录')
  router.replace('/login')
}
</script>

<template>
  <div class="home-container">
    <div class="home-card">
      <div class="home-avatar">
        {{ authStore.user?.nickname?.charAt(0) || authStore.user?.username?.charAt(0) || 'U' }}
      </div>
      <h2>欢迎回来，{{ authStore.user?.nickname || authStore.user?.username }}</h2>
      <p class="home-hint">登录成功，功能开发中...</p>
      <el-button type="danger" plain @click="handleLogout">退出登录</el-button>
    </div>
  </div>
</template>

<style scoped>
.home-container {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #F0F2F5;
  padding: 24px;
}

.home-card {
  text-align: center;
  background: #fff;
  padding: 48px 40px;
  border-radius: 12px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.08);
  max-width: 400px;
  width: 100%;
}

.home-avatar {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: #0066FF;
  color: #fff;
  font-size: 24px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
}

h2 {
  margin: 0 0 8px;
  font-size: 20px;
  color: #1A1A1A;
}

.home-hint {
  color: #999;
  margin: 0 0 24px;
  font-size: 14px;
}
</style>
