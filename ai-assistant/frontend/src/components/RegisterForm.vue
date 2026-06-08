<script setup>
import { reactive, ref } from 'vue'
import { User, Message, Lock, CircleCheck, Key } from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const emit = defineEmits(['success'])
const authStore = useAuthStore()

const formRef = ref(null)
const loading = ref(false)

const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: '',
  nickname: '',
})

const validateUsername = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入用户名'))
  } else if (value.length < 3 || value.length > 50) {
    callback(new Error('用户名长度为 3-50 个字符'))
  } else if (!/^[a-zA-Z0-9_一-龥]+$/.test(value)) {
    callback(new Error('用户名只能包含字母、数字、下划线或中文'))
  } else {
    callback()
  }
}

const validatePassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请输入密码'))
  } else if (value.length < 8 || value.length > 128) {
    callback(new Error('密码长度为 8-128 个字符'))
  } else if (!/[a-zA-Z]/.test(value) || !/\d/.test(value)) {
    callback(new Error('密码必须同时包含字母和数字'))
  } else {
    callback()
  }
}

const validateConfirmPassword = (_rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入密码'))
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  username: [
    { required: true, validator: validateUsername, trigger: 'blur' },
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' },
  ],
  password: [
    { required: true, validator: validatePassword, trigger: 'blur' },
  ],
  confirmPassword: [
    { required: true, validator: validateConfirmPassword, trigger: 'blur' },
  ],
  nickname: [
    { max: 50, message: '昵称长度不能超过 50 个字符', trigger: 'blur' },
  ],
}

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    await authStore.register({
      username: form.username,
      email: form.email,
      password: form.password,
      nickname: form.nickname || undefined,
    })
    emit('success')
  } catch {
    // 错误已由拦截器处理
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <el-form
    ref="formRef"
    :model="form"
    :rules="rules"
    label-position="top"
    hide-required-asterisk
    @submit.prevent="handleSubmit"
  >
    <el-form-item prop="username">
      <el-input
        v-model="form.username"
        placeholder="用户名（3-50 个字符）"
        size="large"
        clearable
        :prefix-icon="User"
      />
    </el-form-item>

    <el-form-item prop="email">
      <el-input
        v-model="form.email"
        placeholder="邮箱"
        size="large"
        clearable
        :prefix-icon="Message"
      />
    </el-form-item>

    <el-form-item prop="password">
      <el-input
        v-model="form.password"
        type="password"
        placeholder="密码（8-128 位，包含字母和数字）"
        size="large"
        show-password
        :prefix-icon="Lock"
      />
    </el-form-item>

    <el-form-item prop="confirmPassword">
      <el-input
        v-model="form.confirmPassword"
        type="password"
        placeholder="确认密码"
        size="large"
        show-password
        :prefix-icon="CircleCheck"
      />
    </el-form-item>

    <el-form-item prop="nickname">
      <el-input
        v-model="form.nickname"
        placeholder="昵称（可选）"
        size="large"
        clearable
        :prefix-icon="Key"
      />
    </el-form-item>

    <el-form-item>
      <el-button
        type="primary"
        size="large"
        :loading="loading"
        native-type="submit"
        style="width: 100%"
      >
        注册
      </el-button>
    </el-form-item>
  </el-form>
</template>
