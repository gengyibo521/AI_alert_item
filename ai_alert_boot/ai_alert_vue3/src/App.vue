<template>
  <div id="app">
    <header class="app-header" v-if="showHeader">
      <div class="header-container">
        <el-menu :default-active="activeMenu" mode="horizontal" router class="nav-menu">
          <el-menu-item index="/">
            <el-icon><House /></el-icon>
            <span>首页</span>
          </el-menu-item>

          <el-menu-item index="/dashboard">
            <el-icon><DataLine /></el-icon>
            <span>监控看板</span>
          </el-menu-item>

          <el-menu-item index="/alerts">
            <el-icon><Bell /></el-icon>
            <span>预警事件</span>
          </el-menu-item>

          <el-menu-item index="/intervention" v-if="canIntervene">
            <el-icon><Microphone /></el-icon>
            <span>远程干预</span>
          </el-menu-item>

          <el-menu-item index="/devices" v-if="isAdmin">
            <el-icon><Monitor /></el-icon>
            <span>设备管理</span>
          </el-menu-item>

          <el-menu-item index="/students" v-if="isAdmin">
            <el-icon><User /></el-icon>
            <span>学生人脸库</span>
          </el-menu-item>

          <el-menu-item index="/users" v-if="isAdmin">
            <el-icon><UserFilled /></el-icon>
            <span>用户管理</span>
          </el-menu-item>

          <el-menu-item index="/notifications">
            <el-icon><Message /></el-icon>
            <span>通知中心</span>
          </el-menu-item>

          <el-menu-item index="/help">
            <el-icon><QuestionFilled /></el-icon>
            <span>帮助文档</span>
          </el-menu-item>
        </el-menu>

        <!-- 右侧用户菜单 -->
        <div class="user-menu-container">
          <el-dropdown @command="handleCommand">
            <span class="user-dropdown-link">
              <el-avatar :size="32" class="user-avatar">
                {{ userName.charAt(0) }}
              </el-avatar>
              <span class="user-name">{{ userName }}</span>
              <el-icon class="el-icon--right"><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><UserFilled /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </header>

    <main class="app-main">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
import { 
  House, DataLine, Bell, Microphone, Monitor, 
  User, Message, UserFilled, ArrowDown, SwitchButton, QuestionFilled
} from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

// 当前激活的菜单项
const activeMenu = computed(() => {
  return route.path
})

// 是否显示头部导航（登录页不显示）
const showHeader = computed(() => {
  return route.path !== '/login'
})

// 用户名
const userName = computed(() => {
  return userStore.userName || '用户'
})

// 是否是管理员
const isAdmin = computed(() => {
  return userStore.isAdmin()
})

// 是否可以远程干预（教师、安保、管理员）
const canIntervene = computed(() => {
  return userStore.isTeacher() || userStore.isSecurity() || userStore.isAdmin()
})

// 处理下拉菜单命令
const handleCommand = async (command) => {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    try {
      await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
      
      await userStore.logout()
      ElMessage.success('已退出登录')
    } catch (error) {
      // 用户取消操作
      if (error !== 'cancel') {
        console.error('退出登录失败:', error)
      }
    }
  }
}
</script>

<style>
@import '@/assets/styles/base.css';

#app {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.app-header {
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.1);
}

.header-container {
  display: flex;
  justify-content: space-between;
  align-items: center;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
}

.nav-menu {
  border-bottom: none;
  flex: 1;
}

.user-menu-container {
  padding: 0 20px;
  display: flex;
  align-items: center;
}

.user-dropdown-link {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 8px 12px;
  border-radius: 4px;
  transition: background-color 0.3s;
}

.user-dropdown-link:hover {
  background-color: rgba(0, 0, 0, 0.05);
}

.user-avatar {
  background-color: #409eff;
  color: white;
  font-weight: bold;
}

.user-name {
  font-size: 14px;
  color: #303133;
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.app-main {
  flex: 1;
  padding: 20px;
  max-width: 1400px;
  margin: 0 auto;
  width: 100%;
}

/* 页面过渡动画 */
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.3s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
