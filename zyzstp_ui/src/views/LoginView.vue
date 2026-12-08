<template>
  <div class="login-container">
    <div class="login-card">
      <div class="login-header">
        <div class="logo">
          <el-icon :size="48" color="#409eff"><FirstAidKit /></el-icon>
        </div>
        <h1 class="title">基于知识图谱的中医诊疗与辨证监测平台V1.0</h1>
        <p class="subtitle">TCM Cloud Platform</p>
      </div>

      <el-form
        ref="formRef"
        :model="loginForm"
        :rules="loginRules"
        class="login-form"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="用户名"
            :prefix-icon="User"
            size="large"
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="密码"
            :prefix-icon="Lock"
            size="large"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button
            type="primary"
            size="large"
            class="login-button"
            :loading="loading"
            @click="handleLogin"
          >
            登录
          </el-button>
        </el-form-item>
      </el-form>

      <div class="login-tips">
        <p>内置账号：admin / admin123</p>
        <p>医生账号：doctor1 / doctor123</p>
      </div>
    </div>

    <div class="login-footer">
      <p>基于知识图谱的中医诊疗与辨证监测平台V1.0</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, FirstAidKit } from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import { authApi } from '../api'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: ''
})

const loginRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不能少于6位', trigger: 'blur' }
  ]
}

const handleLogin = async () => {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
    loading.value = true

    const user = await authApi.login({
      username: loginForm.username,
      password: loginForm.password
    })

    // 保存用户信息
    userStore.setLoginInfo(user)

    ElMessage.success(`欢迎回来，${user.realName}`)

    // 根据角色跳转
    if (user.roles?.includes('ADMIN')) {
      router.push('/workplace/dashboard')
    } else {
      router.push('/workplace')
    }
  } catch (error: any) {
    ElMessage.error(error.message || '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #0a0e27 0%, #1a1f4b 50%, #0d1235 100%);
  padding: 20px;
}

.login-card {
  width: 100%;
  max-width: 420px;
  background: rgba(255, 255, 255, 0.95);
  border-radius: 16px;
  padding: 40px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
}

.login-header {
  text-align: center;
  margin-bottom: 32px;
}

.logo {
  width: 80px;
  height: 80px;
  background: linear-gradient(135deg, #409eff 0%, #2c8cf0 100%);
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto 16px;
  box-shadow: 0 4px 15px rgba(64, 158, 255, 0.4);
}

.title {
  margin: 0 0 8px 0;
  font-size: 24px;
  font-weight: 600;
  color: #1a1f4b;
}

.subtitle {
  margin: 0;
  font-size: 14px;
  color: #909399;
  letter-spacing: 2px;
}

.login-form {
  margin-bottom: 24px;
}

.login-button {
  width: 100%;
  font-size: 16px;
  font-weight: 500;
}

.login-tips {
  text-align: center;
  padding-top: 16px;
  border-top: 1px solid #e4e7ed;
}

.login-tips p {
  margin: 4px 0;
  font-size: 12px;
  color: #909399;
}

.login-footer {
  position: fixed;
  bottom: 20px;
  left: 0;
  right: 0;
  text-align: center;
}

.login-footer p {
  margin: 0;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
}
</style>
