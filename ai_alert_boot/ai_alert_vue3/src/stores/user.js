import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, logout as logoutApi, getUserInfo } from '@/api/user'
import { storage } from '@/utils/storage'
import router from '@/router'
import wsClient from '@/utils/websocket'

export const useUserStore = defineStore('user', () => {
  // State
  const token = ref(storage.get('token') || '')
  const userInfo = ref(storage.get('userInfo') || null)

  // Getters
  const isLoggedIn = computed(() => !!token.value)
  const userRole = computed(() => userInfo.value?.role || '')
  const userName = computed(() => userInfo.value?.realName || userInfo.value?.username || '')
  const userId = computed(() => userInfo.value?.id || null)

  // Actions
  /**
   * 用户登录
   * @param {Object} loginData - 登录信息
   * @param {string} loginData.username - 用户名
   * @param {string} loginData.password - 密码
   */
  async function login(loginData) {
    try {
      const data = await loginApi(loginData)
      
      // 保存 token 和用户信息
      token.value = data.token
      userInfo.value = data.userInfo
      
      // 持久化存储
      storage.set('token', data.token)
      storage.set('userInfo', data.userInfo)
      
      // 建立 WebSocket 连接
      const wsUrl = `ws://localhost:8080/ws/alert/${data.token}`
      wsClient.connect(wsUrl)
      
      return data
    } catch (error) {
      console.error('登录失败:', error)
      throw error
    }
  }

  /**
   * 用户登出
   */
  async function logout() {
    try {
      await logoutApi()
    } catch (error) {
      console.error('登出请求失败:', error)
    } finally {
      // 清除本地状态和存储
      token.value = ''
      userInfo.value = null
      storage.remove('token')
      storage.remove('userInfo')
      
      // 断开 WebSocket 连接
      wsClient.disconnect()
      
      // 跳转到登录页
      router.push('/login')
    }
  }

  /**
   * 获取用户信息
   */
  async function fetchUserInfo() {
    try {
      const data = await getUserInfo()
      userInfo.value = data
      storage.set('userInfo', data)
      return data
    } catch (error) {
      console.error('获取用户信息失败:', error)
      // 如果获取失败，可能是 token 过期，执行登出
      await logout()
      throw error
    }
  }

  /**
   * 更新用户信息
   * @param {Object} newData - 新的用户信息
   */
  function updateUserInfo(newData) {
    userInfo.value = { ...userInfo.value, ...newData }
    storage.set('userInfo', userInfo.value)
  }

  /**
   * 检查是否有指定角色
   * @param {string|string[]} roles - 角色或角色数组
   */
  function hasRole(roles) {
    if (!userInfo.value) return false
    
    const userRole = userInfo.value.role
    if (Array.isArray(roles)) {
      return roles.includes(userRole)
    }
    return userRole === roles
  }

  /**
   * 检查是否是管理员
   */
  function isAdmin() {
    return userInfo.value?.role === 'admin'
  }

  /**
   * 检查是否是教师
   */
  function isTeacher() {
    return userInfo.value?.role === 'teacher'
  }

  /**
   * 检查是否是安保人员
   */
  function isSecurity() {
    return userInfo.value?.role === 'security'
  }

  return {
    // State
    token,
    userInfo,
    
    // Getters
    isLoggedIn,
    userRole,
    userName,
    userId,
    
    // Actions
    login,
    logout,
    fetchUserInfo,
    updateUserInfo,
    hasRole,
    isAdmin,
    isTeacher,
    isSecurity
  }
})
