<template>
  <el-container class="main-layout" :class="{ immersive: isAdminScreen }">
    <!-- 侧边栏 -->
    <el-aside
      :width="sidebarWidth"
      class="sidebar"
      :class="{ collapsed: isCollapse, immersive: isAdminScreen }"
    >
      <div class="logo-area">
        <div class="logo-main">
          <el-icon :size="32" color="#fff"><FirstAidKit /></el-icon>
          <div v-if="!isCollapse" class="logo-copy">
            <span class="logo-text">望闻问智</span>
            <small class="logo-subtitle">{{ isAdminScreen ? '运营大屏导航' : '知识图谱驱动的中医四诊仿真与实训工作站' }}</small>
          </div>
        </div>
        <el-tooltip :content="isCollapse ? '展开侧边栏' : '收起侧边栏'" placement="right">
          <el-button
            class="collapse-trigger"
            circle
            size="small"
            :icon="isCollapse ? Expand : Fold"
            @click="toggleSidebar"
          />
        </el-tooltip>
      </div>

      <!-- 动态菜单：根据角色权限渲染 -->
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        router
        class="sidebar-menu"
        popper-class="sidebar-menu-popper"
        background-color="transparent"
        text-color="#e0d5c5"
        active-text-color="#f0e6d2"
      >
        <!-- 工作台 - 所有角色 -->
        <el-sub-menu index="/workplace">
          <template #title>
            <el-icon><Odometer /></el-icon>
            <span>工作台</span>
          </template>
          <el-menu-item index="/workplace">
            <el-icon><HomeFilled /></el-icon>
            <span>首页</span>
          </el-menu-item>
          <el-menu-item index="/workplace/knowledge-brain">
            <el-icon><Share /></el-icon>
            <span>知识图谱展示中心</span>
          </el-menu-item>
          <el-menu-item index="/workplace/dashboard">
            <el-icon><TrendCharts /></el-icon>
            <span>数据大盘</span>
          </el-menu-item>
          <el-menu-item v-if="userStore.isAdmin" index="/workplace/admin-screen">
            <el-icon><DataAnalysis /></el-icon>
            <span>运营大屏</span>
          </el-menu-item>
        </el-sub-menu>

        <!-- 临床诊疗 - ADMIN, DOCTOR -->
        <el-sub-menu v-if="userStore.canAccessClinical" index="/clinical">
          <template #title>
            <el-icon><FirstAidKit /></el-icon>
            <span>临床诊疗</span>
          </template>
          <el-menu-item index="/clinical/diagnosis">
            <el-icon><DataLine /></el-icon>
            <span>智能接诊</span>
          </el-menu-item>
          <el-menu-item index="/clinical/monitor">
            <el-icon><Timer /></el-icon>
            <span>患者监测</span>
          </el-menu-item>
          <el-menu-item index="/clinical/cases">
            <el-icon><FolderOpened /></el-icon>
            <span>历史医案</span>
          </el-menu-item>
        </el-sub-menu>

        <!-- 教学实训 - ADMIN, TEACHER, STUDENT -->
        <el-sub-menu v-if="userStore.canAccessEducation" index="/education">
          <template #title>
            <el-icon><Reading /></el-icon>
            <span>教学实训</span>
          </template>
          <el-menu-item index="/education/simulation">
            <el-icon><Monitor /></el-icon>
            <span>虚拟诊室</span>
          </el-menu-item>
          <el-menu-item index="/education/exam-review">
            <el-icon><Checked /></el-icon>
            <span>考试复盘</span>
          </el-menu-item>
          <el-menu-item v-if="userStore.isStudent" index="/education/my-learning">
            <el-icon><Notebook /></el-icon>
            <span>我的学习</span>
          </el-menu-item>
          <el-menu-item v-if="userStore.isTeacher || userStore.isAdmin" index="/education/analytics">
            <el-icon><DataAnalysis /></el-icon>
            <span>教学统计</span>
          </el-menu-item>
        </el-sub-menu>

        <!-- 系统管理 - ADMIN, TEACHER -->
        <el-sub-menu v-if="userStore.canAccessSystem" index="/system">
          <template #title>
            <el-icon><Setting /></el-icon>
            <span>系统管理</span>
          </template>
          <el-menu-item v-if="userStore.isAdmin" index="/system/users">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>
          <el-menu-item v-if="userStore.isAdmin" index="/system/roles">
            <el-icon><Lock /></el-icon>
            <span>角色管理</span>
          </el-menu-item>
          <el-menu-item index="/system/questions">
            <el-icon><Collection /></el-icon>
            <span>题库管理</span>
          </el-menu-item>
          <el-menu-item index="/system/dict">
            <el-icon><CollectionTag /></el-icon>
            <span>字典管理</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>

      <div v-if="!isAdminScreen" class="sidebar-footer">
        <div v-if="!isCollapse" class="user-info">
          <el-avatar :size="32" :icon="UserFilled" />
          <div class="user-meta">
            <span class="user-name">{{ userStore.realName || userStore.username }}</span>
            <el-tag size="small" :type="roleTagType" effect="dark">{{ currentRoleText }}</el-tag>
          </div>
        </div>
        <el-button
          v-if="!isCollapse"
          type="danger"
          link
          size="small"
          :icon="SwitchButton"
          @click="handleLogout"
        >
          退出
        </el-button>
      </div>
    </el-aside>

    <!-- 主内容区 -->
    <el-container class="main-container" :class="{ immersive: isAdminScreen }">
      <!-- 顶部导航 -->
      <el-header v-if="!isAdminScreen" class="header">
        <div class="header-left">
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item
              v-for="(item, index) in breadcrumbs"
              :key="index"
              :to="item.path"
            >
              {{ item.title }}
            </el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <span class="current-time">{{ currentTime }}</span>
        </div>
      </el-header>

      <!-- 内容区 -->
      <el-main class="main-content" :class="{ immersive: isAdminScreen }">
        <router-view v-slot="{ Component }">
          <transition name="fade" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  FirstAidKit,
  Odometer,
  HomeFilled,
  Share,
  TrendCharts,
  DataAnalysis,
  DataLine,
  Timer,
  FolderOpened,
  Reading,
  Monitor,
  Checked,
  Notebook,
  Setting,
  User,
  UserFilled,
  SwitchButton,
  Lock,
  Collection,
  CollectionTag,
  Fold,
  Expand
} from '@element-plus/icons-vue'
import { useUserStore } from '../stores/user'
import { authApi } from '../api'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const SIDEBAR_STATE_KEY = 'tcm_sidebar_collapsed'
const ADMIN_SCREEN_PATH = '/workplace/admin-screen'

const isCollapse = ref(false)
const currentTime = ref('')
const sidebarStateBeforeImmersive = ref<boolean | null>(null)
let timeInterval: number | null = null

const isAdminScreen = computed(() => route.path === ADMIN_SCREEN_PATH)
const sidebarWidth = computed(() => {
  if (isCollapse.value) return '72px'
  return isAdminScreen.value ? '220px' : '240px'
})

// 当前激活的菜单
const activeMenu = computed(() => route.path)

// 面包屑
const breadcrumbs = computed(() => {
  const matched = route.matched.filter(item => item.meta?.title)
  return matched.map(item => ({
    title: item.meta.title as string,
    path: item.path
  }))
})

// 更新时间
const updateTime = () => {
  const now = new Date()
  currentTime.value = now.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit'
  })
}

const toggleSidebar = () => {
  isCollapse.value = !isCollapse.value
  localStorage.setItem(SIDEBAR_STATE_KEY, String(isCollapse.value))
}

// 当前角色文本
const currentRoleText = computed(() => {
  if (userStore.isAdmin) return '超级管理员'
  if (userStore.isDoctor) return '临床医师'
  if (userStore.isTeacher) return '带教教师'
  if (userStore.isStudent) return '医学生'
  return '用户'
})

// 角色标签类型
const roleTagType = computed(() => {
  if (userStore.isAdmin) return 'danger'
  if (userStore.isDoctor) return 'success'
  if (userStore.isTeacher) return 'warning'
  if (userStore.isStudent) return 'info'
  return 'info'
})

// 退出登录
const handleLogout = async () => {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    await authApi.logout()
    // 清除 Pinia 状态
    userStore.clearUser()
    // 重置动态路由状态
    import('../router').then(({ resetDynamicRoutes }) => resetDynamicRoutes())
    ElMessage.success('已退出登录')
    router.push('/login')
  } catch {
    // 用户取消
  }
}

onMounted(() => {
  isCollapse.value = localStorage.getItem(SIDEBAR_STATE_KEY) === 'true'
  updateTime()
  timeInterval = window.setInterval(updateTime, 1000)
})

watch(isAdminScreen, (current, previous) => {
  if (current && !previous) {
    sidebarStateBeforeImmersive.value = isCollapse.value
    isCollapse.value = true
  }

  if (!current && previous && sidebarStateBeforeImmersive.value !== null) {
    isCollapse.value = sidebarStateBeforeImmersive.value
    sidebarStateBeforeImmersive.value = null
  }
}, { immediate: true })

onUnmounted(() => {
  if (timeInterval) {
    clearInterval(timeInterval)
  }
})
</script>

<style scoped>
.main-layout {
  height: 100vh;
  overflow: hidden;
}

.main-layout.immersive {
  background: #091a33;
}

:global(.sidebar-menu-popper.el-popper) {
  border: 1px solid rgba(90, 61, 43, 0.3);
  border-radius: 4px;
  background: rgba(26, 15, 8, 0.96);
  box-shadow: 0 18px 40px rgba(10, 6, 3, 0.35);
  backdrop-filter: blur(10px);
}

:global(.sidebar-menu-popper .el-menu) {
  min-width: 196px;
  padding: 8px;
  border-right: none;
  background: transparent;
}

:global(.sidebar-menu-popper .el-menu-item) {
  height: 44px;
  line-height: 44px;
  margin: 4px 0;
  border-radius: 2px;
  color: #e0d5c5;
  font-weight: 500;
}

:global(.sidebar-menu-popper .el-menu-item .el-icon) {
  color: #b8a080;
}

:global(.sidebar-menu-popper .el-menu-item:hover) {
  background: rgba(201, 165, 92, 0.12);
  color: #f0e6d2;
}

:global(.sidebar-menu-popper .el-menu-item:hover .el-icon) {
  color: #f0e6d2;
}

:global(.sidebar-menu-popper .el-menu-item.is-active) {
  background: linear-gradient(135deg, #5A3D2B 0%, #6d4c35 100%);
  color: #f0e6d2;
}

:global(.sidebar-menu-popper .el-menu-item.is-active .el-icon) {
  color: #ffffff;
}

.sidebar {
  background: linear-gradient(180deg, #2b1a10 0%, #1a0f08 100%);
  display: flex;
  flex-direction: column;
  border-right: 2px solid rgba(90, 61, 43, 0.35);
  transition: width 0.2s ease;
  overflow-x: hidden;
  position: relative;
}

.sidebar::after {
  content: '';
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  height: 60px;
  background:
    repeating-linear-gradient(
      90deg,
      transparent 0px,
      transparent 14px,
      rgba(184, 160, 112, 0.08) 14px,
      rgba(184, 160, 112, 0.08) 16px
    ),
    linear-gradient(0deg, rgba(26, 15, 8, 0.8) 0%, transparent 100%);
  pointer-events: none;
  mask-image: linear-gradient(0deg, black 30%, transparent 100%);
  -webkit-mask-image: linear-gradient(0deg, black 30%, transparent 100%);
}

.sidebar.immersive {
  position: relative;
  z-index: 3;
  border-right: 1px solid rgba(53, 208, 255, 0.14);
}

.logo-area {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 0 14px 0 18px;
  border-bottom: 1px solid rgba(184, 160, 112, 0.25);
  position: relative;
}

.logo-area::after {
  content: '';
  position: absolute;
  bottom: -1px;
  left: 18px;
  width: 42px;
  height: 2px;
  background: var(--theme-gold, #c9a55c);
  border-radius: 1px;
}

.sidebar.immersive .logo-area {
  justify-content: space-between;
  padding: 0 10px 0 16px;
  border-bottom-color: rgba(53, 208, 255, 0.14);
}

.logo-main {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
  flex: 1;
}

.logo-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.logo-text {
  font-size: 17px;
  font-weight: 700;
  color: #ffffff;
  letter-spacing: 4px;
  line-height: 1.1;
  font-family: 'STKaiti', 'KaiTi', 'FZKai-Z03', '华文楷体', serif;
}

.logo-subtitle {
  margin-top: 3px;
  color: rgba(255, 255, 255, 0.62);
  font-size: 11px;
  line-height: 1.1;
}

.collapse-trigger {
  flex: 0 0 auto;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.08);
  color: #c8e6d5;
}

.collapse-trigger:hover {
  background: rgba(26, 110, 74, 0.3);
  color: #fff;
}

.sidebar-menu {
  flex: 1;
  border-right: none;
  padding: 16px 0;
}

.sidebar.immersive .sidebar-menu {
  padding-top: 12px;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title) {
  height: 48px;
  line-height: 48px;
  margin: 2px 10px;
  border-radius: 2px;
}

.sidebar-menu :deep(.el-menu-item:hover),
.sidebar-menu :deep(.el-sub-menu__title:hover) {
  background: rgba(201, 165, 92, 0.1) !important;
  color: #f0e6d2 !important;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(135deg, #5A3D2B 0%, #6d4c35 100%) !important;
  color: #f0e6d2 !important;
  font-weight: 600;
  box-shadow: 0 2px 12px rgba(90, 61, 43, 0.3);
}

.sidebar.immersive .sidebar-menu :deep(.el-menu-item),
.sidebar.immersive .sidebar-menu :deep(.el-sub-menu__title) {
  margin: 6px 10px;
}

.sidebar.immersive.collapsed .sidebar-menu :deep(.el-sub-menu__title span),
.sidebar.immersive.collapsed .sidebar-menu :deep(.el-menu-item span) {
  display: none;
}

.sidebar.immersive.collapsed .sidebar-menu :deep(.el-menu-item .el-icon),
.sidebar.immersive.collapsed .sidebar-menu :deep(.el-sub-menu__title .el-icon) {
  margin-right: 0;
  font-size: 18px;
}

.sidebar.immersive .sidebar-menu :deep(.el-sub-menu.is-opened > .el-sub-menu__title) {
  background: rgba(64, 158, 255, 0.18);
}

.sidebar.immersive:not(.collapsed) .sidebar-menu :deep(.el-sub-menu__title),
.sidebar.immersive:not(.collapsed) .sidebar-menu :deep(.el-menu-item) {
  margin: 6px 12px;
}

.sidebar-footer {
  padding: 16px;
  border-top: 1px solid rgba(184, 160, 112, 0.2);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  position: relative;
}

.sidebar.collapsed .sidebar-footer {
  justify-content: center;
  padding: 12px 0;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-meta {
  display: flex;
  flex-direction: column;
}

.user-name {
  font-size: 14px;
  color: #fff;
  font-weight: 500;
}

.user-role {
  font-size: 12px;
  color: #909399;
}

.main-container {
  background: var(--theme-bg, #f4faf6);
  display: flex;
  flex-direction: column;
}

.main-container.immersive {
  background: #091a33;
}

.header {
  height: 64px;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.current-time {
  font-size: 14px;
  color: #606266;
  font-family: monospace;
}

.main-content {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  background: var(--theme-bg, #f4faf6);
}

.main-content.immersive {
  padding: 0;
  background: #091a33;
  overflow: hidden;
}

/* 页面切换动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
