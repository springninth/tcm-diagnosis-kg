import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useUserStore } from '../stores/user'
import { ElMessage } from 'element-plus'

// ==================== 静态路由（无需权限） ====================
const staticRoutes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('../views/Login.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/403',
    name: 'Forbidden',
    component: () => import('../views/Error403.vue'),
    meta: { public: true, title: '无权访问' }
  }
]

// ==================== 基础布局路由（动态挂载子路由） ====================
const layoutRoute: RouteRecordRaw = {
  path: '/',
  name: 'Layout',
  component: () => import('../layouts/MainLayout.vue'),
  redirect: '/workplace',
  children: []
}

// ==================== 模块路由模板（按角色权限挂载） ====================

// 1. 数据大盘模块 - 所有角色均可访问
const workplaceRoutes: RouteRecordRaw[] = [
  {
    path: '/workplace',
    name: 'Workplace',
    component: () => import('../views/HomeView.vue'),
    meta: { title: '工作台', icon: 'Dashboard', module: 'workplace' }
  },
  {
    path: '/workplace/knowledge-brain',
    name: 'KnowledgeBrain',
    component: () => import('../views/KnowledgeBrainView.vue'),
    meta: { title: '知识图谱展示中心', icon: 'Share', module: 'workplace' }
  },
  {
    path: '/workplace/dashboard',
    name: 'Dashboard',
    component: () => import('../views/DashboardView.vue'),
    meta: { title: '数据大盘', icon: 'TrendCharts', module: 'workplace' }
  },
  {
    path: '/workplace/admin-screen',
    name: 'AdminAnalytics',
    component: () => import('../views/AdminAnalyticsView.vue'),
    meta: { title: '运营大屏', icon: 'DataAnalysis', module: 'workplace', adminOnly: true }
  }
]

// 2. 临床诊疗模块 - ADMIN, DOCTOR
const clinicalRoutes: RouteRecordRaw[] = [
  {
    path: '/clinical',
    name: 'Clinical',
    component: () => import('../views/ClinicalLayout.vue'),
    redirect: '/clinical/diagnosis',
    meta: { title: '临床诊疗', icon: 'FirstAidKit', module: 'clinical', roles: ['ADMIN', 'DOCTOR'] },
    children: [
      {
        path: 'diagnosis',
        name: 'Diagnosis',
        component: () => import('../views/WorkstationView.vue'),
        meta: { title: '智能接诊', icon: 'Stethoscope', module: 'clinical' }
      },
      {
        path: 'monitor',
        name: 'PatientMonitor',
        component: () => import('../views/PatientListView.vue'),
        meta: { title: '患者监测', icon: 'Activity', module: 'clinical' }
      },
      {
        path: 'monitor/:patientName',
        name: 'PatientMonitorDashboard',
        component: () => import('../views/PatientDashboard.vue'),
        meta: { title: '患者监测详情', icon: 'Activity', module: 'clinical' }
      },
      {
        path: 'cases/:patientName?',
        name: 'CaseHistory',
        component: () => import('../views/CaseHistoryView.vue'),
        meta: { title: '历史医案', icon: 'FolderOpen', module: 'clinical' }
      }
    ]
  }
]

// 3. 教学实训模块 - ADMIN, TEACHER, STUDENT
const educationRoutes: RouteRecordRaw[] = [
  {
    path: '/education',
    name: 'Education',
    component: () => import('../views/EducationLayout.vue'),
    redirect: '/education/simulation',
    meta: { title: '教学实训', icon: 'GraduationCap', module: 'education', roles: ['ADMIN', 'TEACHER', 'STUDENT'] },
    children: [
      {
        path: 'simulation',
        name: 'VirtualClinic',
        component: () => import('../views/VirtualClinicView.vue'),
        meta: { title: '虚拟诊室', icon: 'Microscope', module: 'education' }
      },
      {
        path: 'exam-review',
        name: 'ExamReview',
        component: () => import('../views/ExamReviewView.vue'),
        meta: { title: '考试复盘', icon: 'ClipboardList', module: 'education' }
      },
      {
        path: 'my-learning',
        name: 'MyLearning',
        component: () => import('../views/MyLearningView.vue'),
        meta: { title: '我的学习', icon: 'BookOpen', module: 'education', studentOnly: true }
      },
      {
        path: 'analytics',
        name: 'TeachingAnalytics',
        component: () => import('../views/TeachingAnalyticsView.vue'),
        meta: { title: '教学统计', icon: 'DataAnalysis', module: 'education', roles: ['ADMIN', 'TEACHER'] }
      }
    ]
  }
]

// 4. 系统管理模块 - ADMIN, TEACHER
const systemRoutes: RouteRecordRaw[] = [
  {
    path: '/system',
    name: 'System',
    component: () => import('../views/SystemLayout.vue'),
    redirect: '/system/users',
    meta: { title: '系统管理', icon: 'Settings', module: 'system', roles: ['ADMIN', 'TEACHER'] },
    children: [
      {
        path: 'users',
        name: 'UserManagement',
        component: () => import('../views/UserManagementView.vue'),
        meta: { title: '用户管理', icon: 'Users', module: 'system', adminOnly: true }
      },
      {
        path: 'roles',
        name: 'RoleManagement',
        component: () => import('../views/RoleManagementView.vue'),
        meta: { title: '角色管理', icon: 'Shield', module: 'system', adminOnly: true }
      },
      {
        path: 'questions',
        name: 'QuestionBank',
        component: () => import('../views/QuestionBankView.vue'),
        meta: { title: '题库管理', icon: 'Library', module: 'system' }
      },
      {
        path: 'dict',
        name: 'DictManagement',
        component: () => import('../views/DictManagementView.vue'),
        meta: { title: '字典管理', icon: 'BookMarked', module: 'system' }
      }
    ]
  }
]

// ==================== 创建 Router ====================
const router = createRouter({
  history: createWebHistory(),
  routes: [...staticRoutes, layoutRoute]
})

// ==================== 动态路由挂载状态 ====================
let isRoutesAdded = false

// ==================== 路由守卫 ====================
router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore()

  // 1. 页面刷新后先恢复并校验登录态
  if (!userStore.initialized) {
    const restored = await userStore.restoreSession()
    if (!restored && !to.meta.public) {
      ElMessage.warning('登录状态已失效，请重新登录')
      return next('/login')
    }
  }

  // 2. 公开页面直接放行
  if (to.meta.public) {
    // 已登录用户访问登录页，重定向到首页
    if (to.path === '/login' && userStore.isLoggedIn) {
      return next('/workplace')
    }
    return next()
  }

  // 3. 检查登录状态
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return next('/login')
  }

  // 4. 动态挂载路由（首次登录后）
  if (!isRoutesAdded) {
    await mountDynamicRoutes(userStore)
    isRoutesAdded = true
    // 重新导航以确保新路由生效
    return next({ ...to, replace: true })
  }

  // 5. 检查页面级权限
  if (to.meta.adminOnly && !userStore.isAdmin) {
    ElMessage.error('该功能仅限超级管理员访问')
    return next('/403')
  }

  if (to.meta.studentOnly && !userStore.isStudent) {
    ElMessage.error('该功能仅限医学生访问')
    return next('/403')
  }

  if (to.meta.roles) {
    const allowedRoles = to.meta.roles as string[]
    if (!userStore.hasAnyRole(allowedRoles)) {
      ElMessage.error('无权访问该模块')
      return next('/403')
    }
  }

  // 6. 设置页面标题
  document.title = to.meta.title
    ? `${to.meta.title} - 望闻问智——知识图谱驱动的中医四诊仿真与实训工作站`
    : '望闻问智——知识图谱驱动的中医四诊仿真与实训工作站'

  next()
})

// ==================== 动态路由挂载函数 ====================
async function mountDynamicRoutes(userStore: ReturnType<typeof useUserStore>) {
  const layout = router.getRoutes().find(r => r.name === 'Layout')
  if (!layout) return

  // 清空现有子路由
  layout.children = []

  // 根据角色挂载模块
  const routesToAdd: RouteRecordRaw[] = []

  // 工作台 - 所有角色
  routesToAdd.push(...workplaceRoutes)

  // 临床模块 - ADMIN, DOCTOR
  if (userStore.canAccessClinical) {
    routesToAdd.push(...clinicalRoutes)
  }

  // 教学模块 - ADMIN, TEACHER, STUDENT
  if (userStore.canAccessEducation) {
    routesToAdd.push(...educationRoutes)
  }

  // 系统模块 - ADMIN, TEACHER
  if (userStore.canAccessSystem) {
    routesToAdd.push(...systemRoutes)
  }

  // 使用 addRoute 动态添加
  routesToAdd.forEach(route => {
    router.addRoute('Layout', route)
  })

  console.log('[Router] Dynamic routes mounted:', routesToAdd.map(r => r.path))
}

// ==================== 辅助函数 ====================

/**
 * 重置动态路由（登出时调用）
 */
export function resetDynamicRoutes() {
  isRoutesAdded = false
}

/**
 * 获取当前用户可访问的菜单结构（用于侧边栏渲染）
 */
export function generateMenuFromRoutes(userStore: ReturnType<typeof useUserStore>) {
  const menus: any[] = []

  // 工作台
  menus.push({
    title: '工作台',
    icon: 'Dashboard',
    path: '/workplace',
    children: [
      { title: '知识图谱展示中心', path: '/workplace/knowledge-brain', icon: 'Share' },
      { title: '数据大盘', path: '/workplace/dashboard', icon: 'TrendCharts' }
    ]
  })
  if (userStore.isAdmin) {
    menus[0].children.push({ title: '运营大屏', path: '/workplace/admin-screen', icon: 'DataAnalysis' })
  }

  // 临床模块
  if (userStore.canAccessClinical) {
    menus.push({
      title: '临床诊疗',
      icon: 'FirstAidKit',
      path: '/clinical',
      children: [
        { title: '智能接诊', path: '/clinical/diagnosis', icon: 'Stethoscope' },
        { title: '患者监测', path: '/clinical/monitor', icon: 'Activity' },
        { title: '历史医案', path: '/clinical/cases', icon: 'FolderOpen' }
      ]
    })
  }

  // 教学模块
  if (userStore.canAccessEducation) {
    const eduChildren: any[] = [
      { title: '虚拟诊室', path: '/education/simulation', icon: 'Microscope' },
      { title: '考试复盘', path: '/education/exam-review', icon: 'ClipboardList' }
    ]
    // 教师专属
    if (userStore.isTeacher || userStore.isAdmin) {
      eduChildren.push({ title: '教学统计', path: '/education/analytics', icon: 'DataAnalysis' })
    }
    // 学生专属
    if (userStore.isStudent) {
      eduChildren.push({ title: '我的学习', path: '/education/my-learning', icon: 'BookOpen' })
    }
    menus.push({
      title: '教学实训',
      icon: 'GraduationCap',
      path: '/education',
      children: eduChildren
    })
  }

  // 系统模块
  if (userStore.canAccessSystem) {
    const sysChildren: any[] = [
      { title: '题库管理', path: '/system/questions', icon: 'Library' },
      { title: '字典管理', path: '/system/dict', icon: 'BookMarked' }
    ]
    // 管理员专属
    if (userStore.isAdmin) {
      sysChildren.unshift(
        { title: '用户管理', path: '/system/users', icon: 'Users' },
        { title: '角色管理', path: '/system/roles', icon: 'Shield' }
      )
    }
    menus.push({
      title: '系统管理',
      icon: 'Settings',
      path: '/system',
      children: sysChildren
    })
  }

  return menus
}

export default router
