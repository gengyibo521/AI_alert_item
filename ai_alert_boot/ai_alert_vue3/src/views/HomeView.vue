<template>
  <div class="home">
    <el-card class="welcome-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><House /></el-icon>
            校园AI预警系统
          </span>
          <el-tag type="success">运行正常</el-tag>
        </div>
      </template>
      
      <el-row :gutter="20">
        <el-col :xs="24" :sm="12" :md="6">
          <el-statistic title="今日预警" :value="stats.todayTotal || 0">
            <template #prefix>
              <el-icon color="#409eff"><Bell /></el-icon>
            </template>
          </el-statistic>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-statistic :title="unreadCount > 0 ? `未读通知 (${unreadCount})` : '未读通知'" :value="unreadCount" @click="goToNotifications" style="cursor: pointer">
            <template #prefix>
              <el-badge :value="unreadCount" :hidden="unreadCount === 0" :max="99">
                <el-icon color="#e6a23c"><Message /></el-icon>
              </el-badge>
            </template>
          </el-statistic>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-statistic title="待处理" :value="stats.unhandledCount || 0">
            <template #prefix>
              <el-icon color="#e6a23c"><Warning /></el-icon>
            </template>
          </el-statistic>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-statistic title="已处理" :value="stats.handledCount || 0">
            <template #prefix>
              <el-icon color="#67c23a"><CircleCheck /></el-icon>
            </template>
          </el-statistic>
        </el-col>
        
        <el-col :xs="24" :sm="12" :md="6">
          <el-statistic title="在线设备" :value="stats.onlineDeviceCount || 0">
            <template #prefix>
              <el-icon color="#909399"><Monitor /></el-icon>
            </template>
          </el-statistic>
        </el-col>
      </el-row>
    </el-card>

    <el-card class="quick-actions-card mt-20">
      <template #header>
        <span>
          <el-icon><Operation /></el-icon>
          快捷操作
        </span>
      </template>
      
      <el-space wrap>
        <el-button type="primary" @click="goToAlerts">
          <el-icon><List /></el-icon>
          查看预警列表
        </el-button>
        
        <el-button type="success" @click="goToDashboard">
          <el-icon><DataLine /></el-icon>
          监控看板
        </el-button>
        
        <el-button type="warning" @click="goToIntervention">
          <el-icon><Microphone /></el-icon>
          远程干预
        </el-button>
        
        <el-button type="info" @click="goToHelp">
          <el-icon><QuestionFilled /></el-icon>
          帮助文档
        </el-button>
      </el-space>
    </el-card>

    <el-alert
      title="欢迎使用校园AI预警系统"
      type="info"
      description="本系统基于AI技术，实时监测校园霸凌事件，提供智能预警、证据留存和远程干预功能。"
      show-icon
      closable
      class="mt-20"
    />
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { 
  House, Bell, Warning, CircleCheck, Monitor,
  Operation, List, DataLine, Microphone, QuestionFilled, Message
} from '@element-plus/icons-vue'
import { getUnreadNotificationCount } from '@/api/notification'
import { getHomeStats } from '@/api/home'
import wsClient from '@/utils/websocket'

const router = useRouter()
const unreadCount = ref(0)
const stats = reactive({
  todayTotal: 0,
  unhandledCount: 0,
  handledCount: 0,
  onlineDeviceCount: 0
})

// 获取未读通知数量
const fetchUnreadCount = async () => {
  try {
    const res = await getUnreadNotificationCount()
    unreadCount.value = res.count || 0
  } catch (error) {
    console.error('获取未读通知数失败:', error)
  }
}

// 获取首页统计数据
const fetchHomeStats = async () => {
  try {
    const res = await getHomeStats()
    stats.todayTotal = res.todayTotal || 0
    stats.unhandledCount = res.unhandledCount || 0
    stats.handledCount = res.handledCount || 0
    stats.onlineDeviceCount = res.onlineDeviceCount || 0
  } catch (error) {
    console.error('获取首页统计数据失败:', error)
  }
}

const goToNotifications = () => {
  router.push('/notifications')
}

// WebSocket 消息处理
const handleWsMessage = (data) => {
  if (data.type === 'ALERT') {
    fetchUnreadCount()
    fetchHomeStats()
  }
}

onMounted(() => {
  fetchUnreadCount()
  fetchHomeStats()
  wsClient.on('message', handleWsMessage)
})

onUnmounted(() => {
  wsClient.off('message', handleWsMessage)
})

const goToAlerts = () => {
  router.push('/alerts')
}

const goToDashboard = () => {
  router.push('/dashboard')
}

const goToIntervention = () => {
  router.push('/intervention')
}

const goToHelp = () => {
  router.push('/help')
}
</script>

<style scoped>
.home {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.welcome-card {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.card-header .el-icon {
  margin-right: 8px;
  vertical-align: middle;
}

.quick-actions-card {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
  margin-top: 20px;
}

.el-statistic {
  text-align: center;
  padding: 20px 0;
}

.el-statistic .el-icon {
  font-size: 24px;
  margin-right: 8px;
}

.mt-20 {
  margin-top: 20px;
}
</style>
