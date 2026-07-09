<script setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useChatStore } from '../stores/chat'
import { useInterviewStore } from '../stores/interview'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ChatDotSquare,
  Edit,
  Search,
  Expand,
  Fold,
  Clock,
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()
const chatStore = useChatStore()
const interviewStore = useInterviewStore()

const collapsed = ref(false)
const searchText = ref('')
const historyTab = ref('chat') // 'chat' | 'interview'

const navItems = [
  { path: '/chat', name: '新对话', icon: ChatDotSquare },
  { path: '/interview', name: 'AI 面试', icon: Edit },
]

const activeNav = computed(() => {
  const matched = navItems.find((item) => {
    if (item.path === '/') return route.path === '/'
    return route.path.startsWith(item.path)
  })
  return matched?.path || '/chat'
})

const chatHistory = computed(() => chatStore.sessions || [])
const interviewHistory = computed(() => interviewStore.historyList || [])

function navigate(path) {
  router.push(path)
}

function navigateToChat(sessionId) {
  if (sessionId) {
    chatStore.selectSession(sessionId)
  }
  router.push('/chat')
}

function navigateToInterview(sessionId) {
  if (sessionId) {
    router.push(`/interview?session=${sessionId}`)
  } else {
    navigate('/interview')
  }
}

function handleSearch() {
  if (!searchText.value.trim()) return
  ElMessage.info('全局搜索功能开发中...')
}

function handleMenuCommand(command) {
  if (command === 'logout') {
    handleLogout()
  } else if (command === 'profile') {
    ElMessage.info('个人中心功能开发中...')
  } else if (command === 'settings') {
    ElMessage.info('设置功能开发中...')
  }
}

function handleLogout() {
  ElMessageBox.confirm('确定要退出登录吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'info',
  }).then(async () => {
    await authStore.logout()
    ElMessage.success('已退出登录')
    router.replace('/login')
  }).catch(() => {})
}

function handleClearChatHistory() {
  ElMessageBox.confirm('确定要清空所有对话记录吗？此操作不可恢复。', '清空对话', {
    confirmButtonText: '确定清空',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(async () => {
    await chatStore.deleteAllSessions()
    ElMessage.success('已清空所有对话记录')
  }).catch(() => {})
}

const userAvatar = computed(() => {
  return authStore.user?.nickname?.charAt(0) || authStore.user?.username?.charAt(0) || 'U'
})

const now = ref(Date.now())
let _timer = null

function formatTime(time) {
  if (!time) return ''
  let d
  if (Array.isArray(time)) {
    const [year, month, day, hour = 0, minute = 0, second = 0] = time
    d = new Date(year, month - 1, day, hour, minute, second)
  } else {
    d = new Date(time)
  }
  if (isNaN(d.getTime())) return ''
  const diff = now.value - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return `${Math.floor(diff / 60000)}分钟前`
  if (diff < 86400000) return `${Math.floor(diff / 3600000)}小时前`
  return `${d.getMonth() + 1}/${d.getDate()}`
}

function statusLabel(status) {
  if (status === 'completed') return '已完成'
  if (status === 'in_progress') return '进行中'
  return '未开始'
}

function handleHistoryScroll(e) {
  const el = e.target
  if (el.scrollHeight - el.scrollTop - el.clientHeight < 50) {
    if (historyTab.value === 'interview' && interviewStore.historyHasMore && !interviewStore.loading) {
      interviewStore.fetchHistory(interviewStore.historyPage + 1, true)
    } else if (historyTab.value === 'chat' && chatStore.sessionsHasMore && !chatStore.loading) {
      chatStore.fetchSessions(chatStore.sessionsPage + 1, true)
    }
  }
}

onMounted(() => {
  chatStore.fetchSessions()
  interviewStore.fetchHistory()
  _timer = setInterval(() => { now.value = Date.now() }, 60000)
})

onUnmounted(() => {
  clearInterval(_timer)
})
</script>

<template>
  <div class="app-layout" :class="{ collapsed }">
    <!-- 侧栏 -->
    <aside class="sidebar">
      <!-- Logo -->
      <div class="sidebar-logo" @click="navigate('/chat')">
        <div class="logo-icon">
          <svg width="28" height="28" viewBox="0 0 40 40" fill="none">
            <rect width="40" height="40" rx="10" fill="#0066FF" />
            <path d="M12 14C12 12.8954 12.8954 12 14 12H20L28 20L20 28H14C12.8954 28 12 27.1046 12 26V14Z" fill="white" />
            <circle cx="20" cy="20" r="3" fill="#0066FF" />
          </svg>
        </div>
        <span v-show="!collapsed" class="logo-text">面试辅助助手</span>
        <el-button
          :icon="collapsed ? Expand : Fold"
          text
          size="small"
          class="collapse-btn"
          @click.stop="collapsed = !collapsed"
        />
      </div>

      <!-- 搜索框 -->
      <div v-show="!collapsed" class="sidebar-search">
        <el-input
          v-model="searchText"
          placeholder="搜索会话、记录..."
          :prefix-icon="Search"
          clearable
          size="small"
          @keyup.enter="handleSearch"
        />
      </div>

      <!-- 导航 -->
      <nav class="sidebar-nav">
        <div
          v-for="item in navItems"
          :key="item.path"
          class="nav-item"
          :class="{ active: activeNav === item.path }"
          @click="navigate(item.path)"
        >
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <span v-show="!collapsed" class="nav-label">{{ item.name }}</span>
        </div>
      </nav>

      <!-- 历史记录 -->
      <div v-show="!collapsed" class="sidebar-history">
        <div class="history-header">
          <el-icon :size="14"><Clock /></el-icon>
          <span>历史记录</span>
          <el-button
            v-if="historyTab === 'chat' && chatHistory.length > 0"
            type="danger"
            text
            size="small"
            class="clear-btn"
            @click="handleClearChatHistory"
          >清空</el-button>
        </div>
        <div class="history-tabs">
          <span
            class="history-tab"
            :class="{ active: historyTab === 'chat' }"
            @click="historyTab = 'chat'"
          >对话</span>
          <span
            class="history-tab"
            :class="{ active: historyTab === 'interview' }"
            @click="historyTab = 'interview'"
          >面试</span>
        </div>
        <div class="history-list" @scroll="handleHistoryScroll">
          <!-- 对话历史 -->
          <template v-if="historyTab === 'chat'">
            <div
              v-for="item in chatHistory"
              :key="item.session_id"
              class="history-item"
              :class="{ active: chatStore.activeSessionId === item.session_id }"
              @click="navigateToChat(item.session_id)"
            >
              <div class="history-item-title">{{ item.title }}</div>
              <div class="history-item-time">{{ formatTime(item.updated_at) }}</div>
            </div>
            <div v-if="chatHistory.length === 0" class="history-empty">暂无对话记录</div>
          </template>

          <!-- 面试历史 -->
          <template v-if="historyTab === 'interview'">
            <div
              v-for="item in interviewHistory"
              :key="item.session_id"
              class="history-item"
              @click="navigateToInterview(item.session_id)"
            >
              <div class="history-item-title">{{ item.position || '未命名面试' }}</div>
              <div class="history-item-time">{{ statusLabel(item.status) }} · {{ formatTime(item.updated_at) }}</div>
            </div>
            <div v-if="interviewHistory.length === 0" class="history-empty">暂无面试记录</div>
          </template>
        </div>
      </div>

      <!-- 底部用户 -->
      <div class="sidebar-footer">
        <el-dropdown trigger="click" @command="handleMenuCommand">
          <span class="sidebar-user">
            <div class="user-avatar-small">{{ userAvatar }}</div>
            <div v-show="!collapsed" class="user-info">
              <div class="user-name">{{ authStore.user?.nickname || authStore.user?.username }}</div>
              <div class="user-status">在线</div>
            </div>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人中心</el-dropdown-item>
              <el-dropdown-item command="settings">设置</el-dropdown-item>
              <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </aside>

    <!-- 主区域 -->
    <div class="main-area">
      <!-- 顶栏 -->
      <header class="topbar">
      </header>

      <!-- 内容区 -->
      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>


<style scoped>
.app-layout {
  display: flex;
  height: 100vh;
  overflow: hidden;
}

/* ===== 侧栏 ===== */
.sidebar {
  width: var(--sidebar-width);
  background: var(--sidebar-bg);
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  transition: width 0.25s ease;
  overflow: hidden;
  border-right: 1px solid var(--border-color);
}

.collapsed .sidebar {
  width: var(--sidebar-collapsed-width);
}

/* Logo */
.sidebar-logo {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 12px 10px;
  cursor: pointer;
  flex-shrink: 0;
  min-height: 48px;
}

.logo-icon {
  flex-shrink: 0;
  display: flex;
  align-items: center;
}

.logo-text {
  color: var(--text-primary);
  font-size: 15px;
  font-weight: 700;
  white-space: nowrap;
  letter-spacing: 0.5px;
}

.collapse-btn {
  margin-left: auto;
  color: var(--sidebar-text);
}
.collapse-btn:hover {
  color: var(--sidebar-text-active);
}

/* 搜索框 */
.sidebar-search {
  padding: 0 12px 8px;
  flex-shrink: 0;
}

.sidebar-search .el-input__wrapper {
  background: var(--bg-page);
  border-radius: 8px;
}

/* 导航 */
.sidebar-nav {
  padding: 4px 12px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex-shrink: 0;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  color: var(--sidebar-text);
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
}

.nav-item:hover {
  background: var(--sidebar-item-hover);
  color: var(--sidebar-text-active);
}

.nav-item.active {
  background: var(--sidebar-item-active);
  color: var(--sidebar-text-active);
}

.nav-label {
  font-size: 14px;
  font-weight: 500;
}

/* ===== 历史记录 ===== */
.sidebar-history {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  padding: 8px 12px;
  border-top: 1px solid var(--border-color);
  margin-top: 4px;
}

.history-header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
  padding: 0 4px 8px;
  flex-shrink: 0;
}

.clear-btn {
  margin-left: auto;
  padding: 2px 6px;
  font-size: 11px;
}

.history-tabs {
  display: flex;
  gap: 4px;
  padding: 0 4px 8px;
  flex-shrink: 0;
}

.history-tab {
  flex: 1;
  text-align: center;
  font-size: 12px;
  padding: 4px 0;
  border-radius: 4px;
  cursor: pointer;
  color: var(--text-secondary);
  background: transparent;
  transition: all 0.2s;
  font-weight: 500;
}

.history-tab:hover {
  color: var(--sidebar-text-active);
  background: var(--sidebar-item-hover);
}

.history-tab.active {
  color: #fff;
  background: var(--el-color-primary);
}

.history-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.history-item {
  padding: 8px 8px;
  border-radius: 6px;
  cursor: pointer;
  transition: background 0.15s;
}

.history-item:hover {
  background: var(--sidebar-item-hover);
}

.history-item.active {
  background: var(--sidebar-item-active);
}

.history-item-title {
  font-size: 12px;
  color: var(--text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  margin-bottom: 2px;
}

.history-item-time {
  font-size: 11px;
  color: var(--text-secondary);
}

.history-empty {
  text-align: center;
  padding: 24px 0;
  font-size: 12px;
  color: var(--text-placeholder);
}

/* 底部用户 */
.sidebar-footer {
  padding: 8px 12px;
  border-top: 1px solid var(--border-color);
  flex-shrink: 0;
}

.sidebar-user {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
  width: 100%;
}

.sidebar-user:hover {
  background: var(--sidebar-item-hover);
}

.user-avatar-small {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--el-color-primary);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.user-info {
  min-width: 0;
}

.user-name {
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 500;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-status {
  color: var(--sidebar-text);
  font-size: 11px;
  margin-top: 1px;
}

/* ===== 主区域 ===== */
.main-area {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

/* 顶栏 */
.topbar {
  height: var(--topbar-height);
  background: var(--bg-white);
  display: flex;
  align-items: center;
  padding: 0 24px;
  border-bottom: 1px solid var(--border-color);
  flex-shrink: 0;
}

.content {
  flex: 1;
  overflow: hidden;
  padding: 0;
  background: var(--bg-page);
  position: relative;
}
</style>