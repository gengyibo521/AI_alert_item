import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/login',
      name: 'login',
      component: () => import('@/views/LoginView.vue'),
      meta: { 
        title: '登录',
        requiresAuth: false 
      }
    },
    {
      path: '/',
      name: 'home',
      component: () => import('@/views/HomeView.vue'),
      meta: { 
        title: '首页',
        requiresAuth: true 
      }
    },
    {
      path: '/dashboard',
      name: 'dashboard',
      component: () => import('@/views/DashboardView.vue'),
      meta: { 
        title: '监控看板',
        requiresAuth: true 
      }
    },
    {
      path: '/alerts',
      name: 'alert-list',
      component: () => import('@/views/AlertListView.vue'),
      meta: { 
        title: '预警事件列表',
        requiresAuth: true 
      }
    },
    {
      path: '/alerts/:id',
      name: 'alert-detail',
      component: () => import('@/views/AlertDetailView.vue'),
      meta: { 
        title: '预警事件详情',
        requiresAuth: true 
      }
    },
    {
      path: '/devices',
      name: 'device-manage',
      component: () => import('@/views/DeviceManageView.vue'),
      meta: { 
        title: '设备管理',
        requiresAuth: true,
        roles: ['admin'] // 仅管理员可访问
      }
    },
    {
      path: '/intervention',
      name: 'intervention',
      component: () => import('@/views/InterventionView.vue'),
      meta: { 
        title: '远程干预',
        requiresAuth: true,
        roles: ['teacher', 'security', 'admin'] // 教师和安保可访问
      }
    },
    {
      path: '/students',
      name: 'student-face',
      component: () => import('@/views/StudentFaceView.vue'),
      meta: { 
        title: '学生人脸库',
        requiresAuth: true,
        roles: ['admin'] // 仅管理员可访问
      }
    },
    {
      path: '/users',
      name: 'user-manage',
      component: () => import('@/views/UserManageView.vue'),
      meta: { 
        title: '用户管理',
        requiresAuth: true,
        roles: ['admin'] // 仅管理员可访问
      }
    },
    {
      path: '/notifications',
      name: 'notifications',
      component: () => import('@/views/NotificationView.vue'),
      meta: { 
        title: '通知中心',
        requiresAuth: true 
      }
    },
    {
      path: '/profile',
      name: 'profile',
      component: () => import('@/views/ProfileView.vue'),
      meta: { 
        title: '个人中心',
        requiresAuth: true 
      }
    },
    {
      path: '/help',
      name: 'help',
      component: () => import('@/views/HelpView.vue'),
      meta: { 
        title: '帮助文档',
        requiresAuth: true 
      }
    },
    // 404 页面
    {
      path: '/:pathMatch(.*)*',
      name: 'not-found',
      component: () => import('@/views/NotFoundView.vue'),
      meta: { 
        title: '页面不存在' 
      }
    }
  ],
})

// 路由守卫
router.beforeEach(async (to, from) => {
  const userStore = useUserStore()
  
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 校园AI预警系统` : '校园AI预警系统'
  
  // 检查是否需要认证
  if (to.meta.requiresAuth !== false) {
    // 需要认证的页面
    if (!userStore.isLoggedIn) {
      // 未登录，跳转到登录页
      return {
        path: '/login',
        query: { redirect: to.fullPath }
      }
    }
    
    // 已登录，检查角色权限
    if (to.meta.roles && to.meta.roles.length > 0) {
      if (!userStore.hasRole(to.meta.roles)) {
        // 没有权限，跳转到首页
        return { path: '/' }
      }
    }
    
    // 如果有用户信息，直接通过
    if (userStore.userInfo) {
      return true
    } else {
      // 否则尝试获取用户信息
      try {
        await userStore.fetchUserInfo()
        return true
      } catch (error) {
        console.error('获取用户信息失败:', error)
        return { path: '/login' }
      }
    }
  } else {
    // 不需要认证的页面（如登录页）
    if (to.path === '/login' && userStore.isLoggedIn) {
      // 已登录用户访问登录页，重定向到首页
      return { path: '/' }
    }
    return true
  }
})

export default router
