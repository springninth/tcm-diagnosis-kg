<template>
  <div class="login-container">
    <div class="login-card">

      <!-- 古典角标装饰 -->
      <div class="corner-top-left"></div>
      <div class="corner-bottom-right"></div>

      <div class="header">
        <h2 class="main-title">望闻问智</h2>
        <p class="sub-title">知识图谱驱动的中医四诊仿真与实训工作站</p>
      </div>

      <el-form
        ref="formRef"
        :model="loginForm"
        :rules="loginRules"
        size="large"
        @keyup.enter="handleLogin"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="请输入名号"
            clearable
          />
        </el-form-item>

        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入密钥"
            show-password
          />
        </el-form-item>

        <!-- 快速角色切换 -->
        <el-form-item style="margin-bottom: 25px;">
          <el-radio-group v-model="loginForm.quickRole" @change="fillDemoAccount" class="role-radios">
            <el-radio label="admin">管理</el-radio>
            <el-radio label="doctor">医生</el-radio>
            <el-radio label="teacher">教师</el-radio>
            <el-radio label="student">学生</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item style="margin-bottom: 0;">
          <el-button
            type="primary"
            size="large"
            class="login-button"
            :loading="loading"
            @click="handleLogin"
          >
            登 录
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { useUserStore, type LoginResponse } from '../stores/user'
import { authApi } from '../api'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const loginForm = reactive({
  username: '',
  password: '',
  quickRole: ''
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

const fillDemoAccount = (role: string) => {
  loginForm.username = role
  loginForm.password = role + '123'
}

const handleLogin = async () => {
  if (!formRef.value) return

  try {
    await formRef.value.validate()
    loading.value = true

    const response = await authApi.login({
      username: loginForm.username,
      password: loginForm.password
    })

    const loginData: LoginResponse = {
      token: response.token,
      tokenType: response.tokenType,
      expiresIn: response.expiresIn,
      userId: response.userId,
      username: response.username,
      realName: response.realName,
      avatar: response.avatar,
      roles: response.roles,
      menus: response.menus
    }
    userStore.setLoginInfo(loginData)

    ElMessage.success('四诊合参，辨识成功。正在载入实训工作站...')

    router.push('/workplace')
  } catch (error: any) {
    ElMessage.error(error.message || '名号或密钥有误')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 40px;
  background-image: url('/bg.png');
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  font-family: 'STKaiti', 'KaiTi', 'SimSun', serif;
}

.login-card {
  width: 380px;
  background: rgba(253, 251, 245, 0.95);
  border: 2px solid #5A3D2B;
  border-radius: 6px;
  padding: 40px 45px;
  box-shadow: 0 15px 35px rgba(60, 40, 20, 0.25);
  position: relative;
}

/* 古典角标装饰 */
.corner-top-left,
.corner-bottom-right {
  position: absolute;
  width: 22px;
  height: 22px;
  border-color: #5A3D2B;
  border-style: solid;
  pointer-events: none;
}

.corner-top-left {
  top: 10px;
  left: 10px;
  border-width: 2px 0 0 2px;
}

.corner-bottom-right {
  bottom: 10px;
  right: 10px;
  border-width: 0 2px 2px 0;
}

.header {
  text-align: center;
  margin-bottom: 30px;
}

.main-title {
  font-family: 'STXingkai', 'STKaiti', 'KaiTi', '楷体', cursive;
  font-size: 32px;
  color: #1A2B20;
  margin: 0 0 10px 0;
  letter-spacing: 6px;
  font-weight: 700;
}

.sub-title {
  font-size: 13px;
  color: #4a3b32;
  margin: 0;
  font-weight: 500;
  letter-spacing: 1px;
}

/* ===== 输入框古风化 ===== */
.login-card :deep(.el-input__wrapper) {
  background-color: #F7F4EB !important;
  box-shadow: 0 0 0 1px #B8A892 inset !important;
  border-radius: 4px;
}

.login-card :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 2px #3A5F43 inset !important;
}

.login-card :deep(.el-input__inner) {
  color: #1A2B20 !important;
  font-family: inherit;
}

/* ===== 角色单选框古风化 ===== */
.role-radios {
  width: 100%;
  display: flex;
  justify-content: space-between;
}

.login-card :deep(.el-radio__label) {
  color: #5A3D2B;
  font-family: inherit;
  font-size: 16px;
}

.login-card :deep(.el-radio__input.is-checked + .el-radio__label) {
  color: #8A2B2B !important;
  font-weight: bold;
}

.login-card :deep(.el-radio__input.is-checked .el-radio__inner) {
  border-color: #8A2B2B !important;
  background: #8A2B2B !important;
}

/* ===== 登录按钮朱砂红 ===== */
.login-button {
  width: 100% !important;
  height: 46px !important;
  font-size: 20px !important;
  font-family: 'STKaiti', 'KaiTi', 'SimSun', serif !important;
  letter-spacing: 12px !important;
  border-radius: 4px !important;
  margin-top: 10px !important;
  text-indent: 12px;
  background-color: #8A2B2B !important;
  border-color: #721C1C !important;
  transition: all 0.3s ease !important;
}

.login-button:hover {
  background-color: #A64B4B !important;
  box-shadow: 0 4px 12px rgba(138, 43, 43, 0.4) !important;
}
</style>
