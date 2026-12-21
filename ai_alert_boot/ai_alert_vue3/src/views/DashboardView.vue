<template>
  <div class="dashboard-container">
    <!-- 顶部统计卡片 -->
    <el-row :gutter="20" class="stats-row">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card today-alerts" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="40"><Bell /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.todayTotal || 0 }}</div>
              <div class="stat-label">今日预警</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card unhandled" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="40"><Warning /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.unhandledCount || 0 }}</div>
              <div class="stat-label">未处理预警</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card high-severity" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="40"><CircleCloseFilled /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.highSeverityCount || 0 }}</div>
              <div class="stat-label">高危预警</div>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card devices" shadow="hover">
          <div class="stat-content">
            <div class="stat-icon">
              <el-icon :size="40"><Monitor /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">
                {{ stats.onlineDeviceCount || 0 }} / {{ totalDevices }}
              </div>
              <div class="stat-label">在线设备</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="chart-row">
      <!-- 近7天预警趋势 -->
      <el-col :xs="24" :lg="16">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>
                <el-icon><TrendCharts /></el-icon>
                近7天预警趋势
              </span>
            </div>
          </template>
          <div ref="trendChartRef" class="chart-container"></div>
        </el-card>
      </el-col>

      <!-- 设备状态分布 -->
      <el-col :xs="24" :lg="8">
        <el-card class="chart-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>
                <el-icon><PieChart /></el-icon>
                设备状态分布
              </span>
            </div>
          </template>
          <div ref="deviceChartRef" class="chart-container pie-chart"></div>
          <div class="device-legend">
            <div class="legend-item online">
              <span class="legend-dot"></span>
              <span>在线: {{ stats.onlineDeviceCount || 0 }}</span>
            </div>
            <div class="legend-item offline">
              <span class="legend-dot"></span>
              <span>离线: {{ stats.offlineDeviceCount || 0 }}</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 实时预警列表 -->
    <el-row :gutter="20">
      <el-col :span="24">
        <el-card class="alerts-card" shadow="hover">
          <template #header>
            <div class="card-header">
              <span>
                <el-icon><List /></el-icon>
                实时预警列表
              </span>
              <el-button type="primary" size="small" @click="loadRecentAlerts">
                <el-icon><Refresh /></el-icon>
                刷新
              </el-button>
            </div>
          </template>

          <el-table
            v-loading="alertsLoading"
            :data="recentAlerts"
            stripe
            style="width: 100%"
            @row-click="handleAlertClick"
          >
            <el-table-column prop="eventNo" label="事件编号" width="180" />
            <el-table-column prop="createTime" label="发生时间" width="180" />
            <el-table-column prop="location" label="事发位置" min-width="200" />
            <el-table-column prop="deviceCode" label="设备编号" width="140" />
            <el-table-column label="事件类型" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="getEventTypeTag(row.eventType)">
                  {{ getEventTypeName(row.eventType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="严重程度" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="getSeverityTag(row.severityLevel)">
                  {{ getSeverityName(row.severityLevel) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="处理状态" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="getStatusTag(row.status)">
                  {{ getStatusName(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click.stop="handleViewDetail(row.id)">
                  <el-icon><View /></el-icon>
                  查看详情
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <!-- 分页 -->
          <div class="pagination-container">
            <el-pagination
              v-model:current-page="alertPagination.pageNum"
              v-model:page-size="alertPagination.pageSize"
              :total="alertPagination.total"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @size-change="handleSizeChange"
              @current-change="handleCurrentChange"
            />
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import {
  Bell,
  Warning,
  CircleCloseFilled,
  Monitor,
  TrendCharts,
  PieChart,
  List,
  Refresh,
  View
} from '@element-plus/icons-vue'
import { getDashboardStats, getRecentAlerts } from '@/api/dashboard'

const router = useRouter()

// 统计数据
const stats = ref({
  todayTotal: 0,
  unhandledCount: 0,
  highSeverityCount: 0,
  onlineDeviceCount: 0,
  offlineDeviceCount: 0,
  last7DaysTrend: []
})

// 计算总设备数
const totalDevices = computed(() => {
  return (stats.value.onlineDeviceCount || 0) + (stats.value.offlineDeviceCount || 0)
})

// 图表引用
const trendChartRef = ref(null)
const deviceChartRef = ref(null)
let trendChart = null
let deviceChart = null

// 预警列表
const recentAlerts = ref([])
const alertsLoading = ref(false)
const alertPagination = ref({
  pageNum: 1,
  pageSize: 20,
  total: 0
})

// 定时器
let refreshTimer = null

// 获取统计数据
const loadStats = async () => {
  try {
    const res = await getDashboardStats()
    console.log('📊 获取统计数据成功:', res)
    // request拦截器已经返回了res.data，所以res就是DashboardStatsVO对象
    stats.value = res
    console.log('✅ 统计数据已更新:', stats.value)
    // 更新图表
    updateTrendChart()
    updateDeviceChart()
  } catch (error) {
    console.error('❌ 获取统计数据失败:', error)
    ElMessage.error('获取统计数据失败')
  }
}

// 获取实时预警列表
const loadRecentAlerts = async () => {
  alertsLoading.value = true
  try {
    const res = await getRecentAlerts({
      pageNum: alertPagination.value.pageNum,
      pageSize: alertPagination.value.pageSize
    })
    console.log('📋 获取预警列表成功:', res)
    // request拦截器已经返回了res.data，所以res就是分页数据对象
    recentAlerts.value = res.records || []
    alertPagination.value.total = res.total || 0
    console.log('✅ 预警列表已更新，总数:', alertPagination.value.total, '当前显示:', recentAlerts.value.length)
  } catch (error) {
    console.error('❌ 获取预警列表失败:', error)
    ElMessage.error('获取预警列表失败')
  } finally {
    alertsLoading.value = false
  }
}

// 更新趋势图表
const updateTrendChart = () => {
  if (!trendChartRef.value || !stats.value.last7DaysTrend) return

  if (!trendChart) {
    trendChart = echarts.init(trendChartRef.value)
  }

  const dates = stats.value.last7DaysTrend.map(item => item.date)
  const counts = stats.value.last7DaysTrend.map(item => item.count)

  const option = {
    tooltip: {
      trigger: 'axis',
      formatter: '{b}: {c} 次'
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: dates,
      boundaryGap: false
    },
    yAxis: {
      type: 'value',
      minInterval: 1
    },
    series: [
      {
        name: '预警数量',
        type: 'line',
        smooth: true,
        data: counts,
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(102, 126, 234, 0.5)' },
            { offset: 1, color: 'rgba(102, 126, 234, 0.1)' }
          ])
        },
        lineStyle: {
          color: '#667eea',
          width: 3
        },
        itemStyle: {
          color: '#667eea'
        }
      }
    ]
  }

  trendChart.setOption(option)
}

// 更新设备状态图表
const updateDeviceChart = () => {
  if (!deviceChartRef.value) return

  if (!deviceChart) {
    deviceChart = echarts.init(deviceChartRef.value)
  }

  const onlineCount = stats.value.onlineDeviceCount || 0
  const offlineCount = stats.value.offlineDeviceCount || 0

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{b}: {c} ({d}%)'
    },
    legend: {
      show: false
    },
    series: [
      {
        name: '设备状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c}'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 16,
            fontWeight: 'bold'
          }
        },
        data: [
          {
            value: onlineCount,
            name: '在线',
            itemStyle: { color: '#48bb78' }
          },
          {
            value: offlineCount,
            name: '离线',
            itemStyle: { color: '#f56565' }
          }
        ]
      }
    ]
  }

  deviceChart.setOption(option)
}

// 事件类型标签
const getEventTypeTag = (type) => {
  const tagMap = {
    1: 'danger',
    2: 'warning',
    3: 'info'
  }
  return tagMap[type] || 'info'
}

// 事件类型名称
const getEventTypeName = (type) => {
  const nameMap = {
    1: '语音霸凌',
    2: '肢体冲突',
    3: '其他'
  }
  return nameMap[type] || '未知'
}

// 严重程度标签
const getSeverityTag = (level) => {
  const tagMap = {
    1: 'info',
    2: 'warning',
    3: 'danger'
  }
  return tagMap[level] || 'info'
}

// 严重程度名称
const getSeverityName = (level) => {
  const nameMap = {
    1: '低',
    2: '中',
    3: '高'
  }
  return nameMap[level] || '未知'
}

// 处理状态标签
const getStatusTag = (status) => {
  const tagMap = {
    0: 'danger',
    1: 'warning',
    2: 'success',
    3: 'info'
  }
  return tagMap[status] || 'info'
}

// 处理状态名称
const getStatusName = (status) => {
  const nameMap = {
    0: '未处理',
    1: '处理中',
    2: '已处理',
    3: '误报'
  }
  return nameMap[status] || '未知'
}

// 点击预警行
const handleAlertClick = (row) => {
  handleViewDetail(row.id)
}

// 查看详情
const handleViewDetail = (id) => {
  router.push(`/alerts/${id}`)
}

// 分页大小改变
const handleSizeChange = (size) => {
  alertPagination.value.pageSize = size
  alertPagination.value.pageNum = 1
  loadRecentAlerts()
}

// 页码改变
const handleCurrentChange = (page) => {
  alertPagination.value.pageNum = page
  loadRecentAlerts()
}

// 窗口resize处理
const handleResize = () => {
  trendChart?.resize()
  deviceChart?.resize()
}

// 初始化
onMounted(() => {
  loadStats()
  loadRecentAlerts()

  // 每30秒自动刷新数据
  refreshTimer = setInterval(() => {
    loadStats()
    loadRecentAlerts()
  }, 30000)

  // 监听窗口resize
  window.addEventListener('resize', handleResize)
})

// 清理
onUnmounted(() => {
  if (refreshTimer) {
    clearInterval(refreshTimer)
  }
  trendChart?.dispose()
  deviceChart?.dispose()
  window.removeEventListener('resize', handleResize)
})
</script>

<style scoped>
.dashboard-container {
  padding: 20px;
  background: #f5f7fa;
  min-height: calc(100vh - 60px);
}

/* 统计卡片 */
.stats-row {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 10px;
  transition: all 0.3s;
}

.stat-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 8px 16px rgba(0, 0, 0, 0.1);
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 20px;
}

.stat-icon {
  width: 70px;
  height: 70px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
}

.today-alerts .stat-icon {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.unhandled .stat-icon {
  background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);
}

.high-severity .stat-icon {
  background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);
}

.devices .stat-icon {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #2d3748;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #718096;
}

/* 图表卡片 */
.chart-row {
  margin-bottom: 20px;
}

.chart-card {
  border-radius: 10px;
  height: 400px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-weight: bold;
  font-size: 16px;
}

.card-header span {
  display: flex;
  align-items: center;
  gap: 8px;
}

.chart-container {
  width: 100%;
  height: 320px;
}

.pie-chart {
  height: 280px;
}

.device-legend {
  display: flex;
  justify-content: center;
  gap: 30px;
  margin-top: 10px;
}

.legend-item {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.legend-dot {
  width: 12px;
  height: 12px;
  border-radius: 50%;
}

.legend-item.online .legend-dot {
  background: #48bb78;
}

.legend-item.offline .legend-dot {
  background: #f56565;
}

/* 预警列表卡片 */
.alerts-card {
  border-radius: 10px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

/* 响应式调整 */
@media (max-width: 768px) {
  .dashboard-container {
    padding: 10px;
  }

  .stat-value {
    font-size: 24px;
  }

  .stat-icon {
    width: 50px;
    height: 50px;
  }

  .chart-card {
    height: auto;
  }

  .chart-container {
    height: 250px;
  }
}
</style>
