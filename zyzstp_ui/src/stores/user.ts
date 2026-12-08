import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi } from '../api'

// 菜单类型定义
export interface SysMenuVO {
  id: number
  parentId: number
  menuName: string
  menuType: number
  icon?: string
  path?: string
  component?: string
  permission?: string
  sortOrder: number
  isVisible: number
  isCache: number
  children?: SysMenuVO[]
}

// 登录响应类型
export interface LoginResponse {
  token: string
  tokenType: string
  expiresIn: number
  userId: number
  username: string
  realName?: string
  avatar?: string
  roles: string[]
  menus: SysMenuVO[]
}

export const useUserStore = defineStore('user', () => {
  // ==================== State ====================
  const token = ref<string>(localStorage.getItem('token') || '')
  const userId = ref<number | null>(null)
  const username = ref<string>('')
  const realName = ref<string>('')
  const avatar = ref<string>('')
  const roles = ref<string[]>([])
  const menus = ref<SysMenuVO[]>([])
  const initialized = ref(false)

  // ==================== Getters ====================
  const isLoggedIn = computed(() => !!token.value)

  // 角色判断
  const isAdmin = computed(() => roles.value.includes('ADMIN'))
  const isDoctor = computed(() => roles.value.includes('DOCTOR'))
  const isTeacher = computed(() => roles.value.includes('TEACHER'))
  const isStudent = computed(() => roles.value.includes('STUDENT'))

  // 模块权限判断（基于角色）
  const canAccessClinical = computed(() =>
    roles.value.some(r => ['ADMIN', 'DOCTOR'].includes(r))
  )
  const canAccessEducation = computed(() =>
    roles.value.some(r => ['ADMIN', 'TEACHER', 'STUDENT'].includes(r))
  )
  const canAccessSystem = computed(() =>
    roles.value.some(r => ['ADMIN', 'TEACHER'].includes(r))
  )

  // 获取扁平化的路由路径列表（用于动态路由）
  const accessibleRoutes = computed(() => {
    const routes: string[] = []
    const extractPaths = (menuList: SysMenuVO[]) => {
      menuList.forEach(menu => {
        if (menu.path && menu.component) {
          routes.push(menu.path)
        }
        if (menu.children) {
          extractPaths(menu.children)
        }
      })
    }
    extractPaths(menus.value)
    return routes
  })

  // ==================== Actions ====================

  /**
   * 登录成功，保存用户信息
   */
  const setLoginInfo = (loginData: LoginResponse) => {
    token.value = loginData.token
    userId.value = loginData.userId
    username.value = loginData.username
    realName.value = loginData.realName || loginData.username
    avatar.value = loginData.avatar || ''
    roles.value = loginData.roles || []
    menus.value = loginData.menus || []

    // 持久化
    localStorage.setItem('token', loginData.token)
    localStorage.setItem('userInfo', JSON.stringify({
      userId: loginData.userId,
      username: loginData.username,
      realName: loginData.realName,
      avatar: loginData.avatar,
      roles: loginData.roles
    }))
  }

  /**
   * 从 localStorage 初始化用户状态
   */
  const initUser = () => {
    const savedToken = localStorage.getItem('token')
    const savedUserInfo = localStorage.getItem('userInfo')

    if (savedToken && savedUserInfo) {
      try {
        token.value = savedToken
        const userInfo = JSON.parse(savedUserInfo)
        userId.value = userInfo.userId
        username.value = userInfo.username
        realName.value = userInfo.realName
        avatar.value = userInfo.avatar
        roles.value = userInfo.roles || []
        menus.value = userInfo.menus || []
      } catch {
        clearUser()
      }
    }
    initialized.value = true
  }

  const restoreSession = async () => {
    const savedToken = localStorage.getItem('token')
    if (!savedToken) {
      clearUser()
      initialized.value = true
      return false
    }

    token.value = savedToken

    try {
      const currentUser = await authApi.getCurrentUser()
      userId.value = currentUser.userId
      username.value = currentUser.username
      realName.value = currentUser.realName || currentUser.username
      avatar.value = currentUser.avatar || ''
      roles.value = currentUser.roles || []
      menus.value = currentUser.menus || []

      localStorage.setItem('userInfo', JSON.stringify({
        userId: currentUser.userId,
        username: currentUser.username,
        realName: currentUser.realName,
        avatar: currentUser.avatar,
        roles: currentUser.roles,
        menus: currentUser.menus || []
      }))
      initialized.value = true
      return true
    } catch {
      clearUser()
      initialized.value = true
      return false
    }
  }

  /**
   * 清空用户状态（登出）
   */
  const clearUser = () => {
    token.value = ''
    userId.value = null
    username.value = ''
    realName.value = ''
    avatar.value = ''
    roles.value = []
    menus.value = []
    initialized.value = true

    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  /**
   * 判断是否有指定角色
   */
  const hasRole = (role: string) => roles.value.includes(role)

  /**
   * 判断是否有任意指定角色
   */
  const hasAnyRole = (roleList: string[]) =>
    roles.value.some(r => roleList.includes(r))

  /**
   * 获取 Authorization Header
   */
  const getAuthHeader = () => {
    return token.value ? `Bearer ${token.value}` : ''
  }

  return {
    // State
    token,
    userId,
    username,
    realName,
    avatar,
    roles,
    menus,
    initialized,
    // Getters
    isLoggedIn,
    isAdmin,
    isDoctor,
    isTeacher,
    isStudent,
    canAccessClinical,
    canAccessEducation,
    canAccessSystem,
    accessibleRoutes,
    // Actions
    setLoginInfo,
    initUser,
    restoreSession,
    clearUser,
    hasRole,
    hasAnyRole,
    getAuthHeader
  }
})
