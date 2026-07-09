import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '../services/api'

export const useAuthStore = defineStore('auth', () => {
  const user = ref(JSON.parse(sessionStorage.getItem('user') || 'null'))
  const initialized = ref(false)

  function setUser(newUser) {
    user.value = newUser
    if (newUser) {
      sessionStorage.setItem('user', JSON.stringify(newUser))
    } else {
      sessionStorage.removeItem('user')
    }
  }

  async function login(account, password) {
    const result = await authApi.login(account, password)
    setUser(result.user)
    return result
  }

  async function register(formData) {
    return authApi.register(formData)
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      setUser(null)
    }
  }

  async function checkAuth() {
    try {
      const result = await authApi.me()
      setUser(result)
      initialized.value = true
      return true
    } catch {
      setUser(null)
      initialized.value = true
      return false
    }
  }

  const isLoggedIn = () => !!user.value

  return { user, initialized, login, register, logout, checkAuth, isLoggedIn }
})
