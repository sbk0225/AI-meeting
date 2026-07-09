import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  // ===== 认证页面（无侧栏布局） =====
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/AuthView.vue'),
    meta: { tab: 'login', requiresAuth: false },
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('../views/AuthView.vue'),
    meta: { tab: 'register', requiresAuth: false },
  },

  // ===== 应用页面（带侧栏布局） =====
  {
    path: '/',
    component: () => import('../layouts/AppLayout.vue'),
    redirect: '/chat',
    children: [
      {
        path: 'chat',
        name: 'Chat',
        component: () => import('../views/chat/ChatView.vue'),
        meta: { requiresAuth: true, title: 'AI 对话' },
      },
      {
        path: 'interview',
        name: 'Interview',
        component: () => import('../views/interview/InterviewView.vue'),
        meta: { requiresAuth: true, title: 'AI 面试' },
      },
    ],
  },

  // ===== 兜底 =====
  { path: '/:pathMatch(.*)*', redirect: '/login' },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

// Navigation guard
router.beforeEach(async (to, _from, next) => {
  const { useAuthStore } = await import('../stores/auth')
  const authStore = useAuthStore()

  // 首次加载时检查登录状态
  if (!authStore.initialized) {
    await authStore.checkAuth()
  }

  const loggedIn = authStore.isLoggedIn()

  // 需要登录但未登录 → 跳转登录
  if (to.meta.requiresAuth && !loggedIn) {
    next('/login')
    return
  }

  // 已登录访问登录/注册页 → 跳转对话页
  if (loggedIn && (to.path === '/login' || to.path === '/register')) {
    next('/chat')
    return
  }

  next()
})

export default router
