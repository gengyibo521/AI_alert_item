<template>
  <div class="notification-container">
    <el-card class="header-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><Bell /></el-icon>
            通知中心
          </span>
          <el-button type="primary" size="small" @click="handleBatchRead" :disabled="selectedIds.length === 0">
            批量标记已读
          </el-button>
        </div>
      </template>

      <!-- 筛选条件 -->
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="通知状态">
          <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 120px" @change="handleSearch">
            <el-option label="全部未读" :value="2" />
            <el-option label="待发送" :value="0" />
            <el-option label="已发送" :value="1" />
            <el-option label="已读" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">
            <el-icon><Search /></el-icon>
            查询
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 通知列表 -->
    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="notificationList"
        border
        stripe
        style="width: 100%"
        @selection-change="handleSelectionChange"
      >
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column prop="eventNo" label="事件编号" width="160" />
        <el-table-column prop="createTime" label="通知时间" width="180" />
        <el-table-column prop="location" label="事发位置" width="180" />
        <el-table-column prop="eventType" label="事件类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getEventTypeTag(row.eventType)">
              {{ getEventTypeName(row.eventType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="severityLevel" label="严重程度" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getSeverityTag(row.severityLevel)">
              {{ getSeverityName(row.severityLevel) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="notifyStatusName" label="通知状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.notifyStatus)">
              {{ getStatusName(row.notifyStatus) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="200" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleViewDetail(row)">
              <el-icon><View /></el-icon>
              查看详情
            </el-button>
            <el-button 
              v-if="row.notifyStatus !== 3" 
              link 
              type="success" 
              size="small" 
              @click="handleMarkAsRead(row.id)"
            >
              <el-icon><Check /></el-icon>
              标记已读
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
        <el-pagination
          v-model:current-page="pagination.pageNum"
          v-model:page-size="pagination.pageSize"
          :total="pagination.total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>

    <!-- 通知详情对话框 -->
    <el-dialog
      v-model="showDetailDialog"
      title="通知详情"
      width="700px"
    >
      <div v-if="currentNotification" class="detail-content">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="事件编号">{{ currentNotification.eventNo }}</el-descriptions-item>
          <el-descriptions-item label="通知时间">{{ currentNotification.createTime }}</el-descriptions-item>
          <el-descriptions-item label="事发位置">{{ currentNotification.location }}</el-descriptions-item>
          <el-descriptions-item label="事件类型">
            <el-tag :type="getEventTypeTag(currentNotification.eventType)">
              {{ getEventTypeName(currentNotification.eventType) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="严重程度">
            <el-tag :type="getSeverityTag(currentNotification.severityLevel)">
              {{ getSeverityName(currentNotification.severityLevel) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="AI置信度">
            <el-tag v-if="currentNotification.aiConfidence" type="info">
              {{ (currentNotification.aiConfidence * 100).toFixed(2) }}%
            </el-tag>
            <span v-else>-</span>
          </el-descriptions-item>
          <el-descriptions-item label="通知状态">
            <el-tag :type="getStatusTag(currentNotification.notifyStatus)">
              {{ currentNotification.notifyStatusName }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="AI分析原因" :span="2">
            {{ currentNotification.aiReason || '无' }}
          </el-descriptions-item>
        </el-descriptions>
        
        <div class="action-footer">
          <el-button type="primary" @click="goToAlertDetail(currentNotification.eventId)">
            查看预警详情
          </el-button>
          <el-button 
            v-if="currentNotification.notifyStatus !== 3" 
            type="success" 
            @click="handleMarkAsRead(currentNotification.id); showDetailDialog = false"
          >
            标记为已读
          </el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, Search, Refresh, View, Check } from '@element-plus/icons-vue'
import { getNotificationList, markNotificationAsRead, batchMarkNotificationsAsRead, getNotificationDetail } from '@/api/notification'
import wsClient from '@/utils/websocket'
import { EVENT_TYPE_NAMES, SEVERITY_LEVEL_NAMES, NOTIFY_STATUS_NAMES } from '@/constants'

const router = useRouter()

// 搜索表单
const searchForm = reactive({
  status: null
})

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 通知列表
const notificationList = ref([])
const loading = ref(false)
const selectedIds = ref([])

// 详情对话框
const showDetailDialog = ref(false)
const currentNotification = ref(null)

// 获取通知列表
const fetchNotificationList = async () => {
  try {
    loading.value = true
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    }
    
    if (searchForm.status !== null && searchForm.status !== undefined) {
      params.status = searchForm.status
    }
    
    const data = await getNotificationList(params)
    notificationList.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    console.error('获取通知列表失败:', error)
    ElMessage.error('获取通知列表失败')
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  pagination.pageNum = 1
  fetchNotificationList()
}

// 重置搜索
const handleReset = () => {
  searchForm.status = null
  handleSearch()
}

// 分页大小变化
const handleSizeChange = (val) => {
  pagination.pageSize = val
  fetchNotificationList()
}

// 当前页变化
const handleCurrentChange = (val) => {
  pagination.pageNum = val
  fetchNotificationList()
}

// 表格选择变化
const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(item => item.id)
}

// 查看详情
const handleViewDetail = async (row) => {
  try {
    const detail = await getNotificationDetail(row.id)
    currentNotification.value = detail
    showDetailDialog.value = true
    
    // 如果未读，自动标记为已读
    if (row.notifyStatus !== 3) {
      try {
        await markNotificationAsRead(row.id)
        // 更新当前行的状态
        row.notifyStatus = 3
        // 刷新列表
        fetchNotificationList()
      } catch (error) {
        console.error('自动标记已读失败:', error)
      }
    }
  } catch (error) {
    console.error('获取通知详情失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '获取通知详情失败'
    ElMessage.error(errorMsg)
  }
}

// 标记已读
const handleMarkAsRead = async (id) => {
  try {
    await markNotificationAsRead(id)
    ElMessage.success('标记成功')
    // 重新获取列表以刷新数据
    fetchNotificationList()
  } catch (error) {
    console.error('标记失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '标记失败'
    ElMessage.error(errorMsg)
  }
}

// 批量标记已读
const handleBatchRead = async () => {
  if (selectedIds.value.length === 0) return
  
  try {
    await batchMarkNotificationsAsRead(selectedIds.value)
    ElMessage.success('批量标记成功')
    // 清空选中项
    selectedIds.value = []
    // 重新获取列表以刷新数据
    fetchNotificationList()
  } catch (error) {
    console.error('批量标记失败:', error)
    const errorMsg = error.response?.data?.message || error.message || '批量标记失败'
    ElMessage.error(errorMsg)
  }
}

// 跳转到预警详情
const goToAlertDetail = (eventId) => {
  if (eventId) {
    router.push(`/alerts/${eventId}`)
    showDetailDialog.value = false
  }
}

// 辅助函数
const getEventTypeName = (type) => EVENT_TYPE_NAMES[type] || '未知'
const getEventTypeTag = (type) => {
  const map = { 1: 'danger', 2: 'warning', 3: 'info' }
  return map[type] || 'info'
}

const getSeverityName = (level) => SEVERITY_LEVEL_NAMES[level] || '未知'
const getSeverityTag = (level) => {
  const map = { 1: 'success', 2: 'warning', 3: 'danger' }
  return map[level] || 'info'
}

const getStatusTag = (status) => {
  const map = { 0: 'info', 1: 'primary', 2: 'danger', 3: 'success' }
  return map[status] || 'info'
}

const getStatusName = (status) => {
  const map = { 0: '待发送', 1: '已发送', 2: '发送失败', 3: '已读' }
  return map[status] || '未知'
}

// WebSocket 消息处理
const handleWsMessage = (data) => {
  if (data.type === 'ALERT') {
    ElMessage({
      message: `收到新的预警通知：${data.eventNo}`,
      type: 'warning',
      duration: 5000
    })
    // 刷新列表
    fetchNotificationList()
  }
}

onMounted(() => {
  fetchNotificationList()
  // 监听 WebSocket 消息
  wsClient.on('message', handleWsMessage)
})

onUnmounted(() => {
  // 移除监听
  wsClient.off('message', handleWsMessage)
})
</script>

<style scoped>
.notification-container {
  padding: 20px;
}

.header-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.search-form {
  margin-top: 10px;
}

.table-card {
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.detail-content {
  padding: 10px 0;
}

.action-footer {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
