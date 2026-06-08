import { defineStore } from 'pinia'
import { ref } from 'vue'
import { authApi } from '../services/api'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(JSON.parse(localStorage.getItem('user') || 'null'))

  function setAuth(newToken, newUser) {
    token.value = newToken
    user.value = newUser
    localStorage.setItem('token', newToken)
    localStorage.setItem('user', JSON.stringify(newUser))
  }

  async function login(account, password) {
    const result = await authApi.login(account, password)
    setAuth(result.token, result.user)
    return result
  }

  async function register(formData) {
    return authApi.register(formData)
  }

  async function logout() {
    try {
      await authApi.logout()
    } finally {
      token.value = ''
      user.value = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    }
  }

  const isLoggedIn = () => !!token.value

  return { token, user, login, register, logout, isLoggedIn }
})
