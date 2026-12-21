<template>
  <div class="alert-list-container">
    <el-card class="header-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><Bell /></el-icon>
            预警事件列表
          </span>
        </div>
      </template>

      <!-- 筛选条件 -->
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="searchForm.dateRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 360px"
          />
        </el-form-item>
        <el-form-item label="严重程度">
          <el-select v-model="searchForm.severityLevel" placeholder="请选择" clearable style="width: 120px">
            <el-option label="低" :value="1" />
            <el-option label="中" :value="2" />
            <el-option label="高" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理状态">
          <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 120px">
            <el-option label="未处理" :value="0" />
            <el-option label="处理中" :value="1" />
            <el-option label="已处理" :value="2" />
            <el-option label="误报" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="位置">
          <el-input v-model="searchForm.location" placeholder="请输入位置" clearable style="width: 180px" />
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

    <!-- 事件列表表格 -->
    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="alertList"
        border
        stripe
        style="width: 100%"
        @row-click="handleRowClick"
      >
        <el-table-column prop="eventNo" label="事件编号" width="160" />
        <el-table-column prop="createTime" label="发生时间" width="180" />
        <el-table-column prop="location" label="事发位置" width="180" />
        <el-table-column prop="deviceCode" label="设备编号" width="140" />
        <el-table-column prop="eventTypeName" label="事件类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getEventTypeTag(row.eventType)">
              {{ row.eventTypeName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="severityLevelName" label="严重程度" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getSeverityTag(row.severityLevel)">
              {{ row.severityLevelName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="studentCount" label="涉事学生" width="100" align="center" />
        <el-table-column prop="statusName" label="处理状态" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getStatusTag(row.status)">
              {{ row.statusName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" fixed="right" width="220" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="handleViewDetail(row.id)">
              <el-icon><View /></el-icon>
              查看详情
            </el-button>
            <el-button link type="danger" size="small" @click.stop="handleQuickIntervention(row)">
              <el-icon><Microphone /></el-icon>
              即时干预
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

    <!-- 即时干预对话框 -->
    <el-dialog
      v-model="showInterventionDialog"
      title="🎤 即时语音干预"
      width="600px"
      @close="handleCloseIntervention"
    >
      <el-form label-width="100px">
        <el-form-item label="事件编号">
          <el-input :value="currentEvent?.eventNo" disabled />
        </el-form-item>
        <el-form-item label="设备编号">
          <el-input :value="currentEvent?.deviceCode" disabled />
        </el-form-item>
        <el-form-item label="设备状态">
          <el-tag :type="currentEvent?.deviceStatus === 1 ? 'success' : 'danger'">
            {{ currentEvent?.deviceStatusName || '离线' }}
          </el-tag>
        </el-form-item>
        <el-form-item label="事发位置">
          <el-input :value="currentEvent?.location" disabled />
        </el-form-item>
      </el-form>

      <el-divider>录音控制</el-divider>

      <div class="intervention-controls">
        <el-button 
          type="primary" 
          :disabled="isRecording"
          @click="startRecording"
        >
          🔴 开始录音
        </el-button>
        
        <el-button 
          type="danger" 
          :disabled="!isRecording"
          @click="stopRecording"
        >
          ⏹ 停止录音
        </el-button>
        
        <el-button 
          type="success" 
          :disabled="!recordedBlob || isSending"
          @click="sendIntervention"
          :loading="isSending"
        >
          📤 发送干预
        </el-button>
        
        <el-button 
          @click="playPreview"
          :disabled="!recordedBlob"
        >
          ▶ 播放预览
        </el-button>
      </div>

      <div class="recording-status">
        <p>录音时长: {{ recordingDuration }} 秒</p>
        <p v-if="isRecording" class="recording-indicator"> 正在录音...</p>
        <p v-else-if="recordedBlob" class="ready-indicator">✅ 录音完成，可以发送</p>
      </div>

      <canvas ref="waveformCanvas" class="waveform-canvas"></canvas>
    </el-dialog>

    <!-- 音频播放对话框 -->
    <el-dialog
      v-model="showPlayerDialog"
      title="音频播放"
      width="500px"
      @close="stopAudio"
    >
      <div class="audio-player">
        <audio
          ref="audioPlayer"
          :src="audioSrc"
          controls
          autoplay
          style="width: 100%"
        >
          您的浏览器不支持音频播放
        </audio>
        <div class="player-info">
          <p>时长: {{ audioDuration }} 秒</p>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Bell, Search, Refresh, View, Microphone } from '@element-plus/icons-vue'
import { getAlertList } from '@/api/alert'
import { startVoiceIntervention } from '@/api/intervention'

const router = useRouter()

// 搜索表单
const searchForm = reactive({
  dateRange: [],
  severityLevel: null,
  status: null,
  location: ''
})

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 事件列表
const alertList = ref([])
const loading = ref(false)

// 获取事件列表
const fetchAlertList = async () => {
  try {
    loading.value = true
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    }
    
    // 处理时间范围
    if (searchForm.dateRange && searchForm.dateRange.length === 2) {
      params.startTime = searchForm.dateRange[0]
      params.endTime = searchForm.dateRange[1]
    }
    
    // 其他筛选条件
    if (searchForm.severityLevel !== null && searchForm.severityLevel !== undefined) {
      params.severityLevel = searchForm.severityLevel
    }
    if (searchForm.status !== null && searchForm.status !== undefined) {
      params.status = searchForm.status
    }
    if (searchForm.location) {
      params.location = searchForm.location
    }
    
    const data = await getAlertList(params)
    alertList.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    console.error('获取预警事件列表失败:', error)
    ElMessage.error('获取预警事件列表失败')
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  pagination.pageNum = 1
  fetchAlertList()
}

// 重置搜索
const handleReset = () => {
  searchForm.dateRange = []
  searchForm.severityLevel = null
  searchForm.status = null
  searchForm.location = ''
  handleSearch()
}

// 分页大小变化
const handleSizeChange = (val) => {
  pagination.pageSize = val
  fetchAlertList()
}

// 当前页变化
const handleCurrentChange = (val) => {
  pagination.pageNum = val
  fetchAlertList()
}

// 行点击
const handleRowClick = (row) => {
  handleViewDetail(row.id)
}

// 查看详情
const handleViewDetail = (id) => {
  router.push(`/alerts/${id}`)
}

// 获取事件类型标签样式
const getEventTypeTag = (type) => {
  const tagMap = {
    1: 'danger',
    2: 'warning',
    3: 'info'
  }
  return tagMap[type] || 'info'
}

// 获取严重程度标签样式
const getSeverityTag = (level) => {
  const tagMap = {
    1: 'success',
    2: 'warning',
    3: 'danger'
  }
  return tagMap[level] || 'info'
}

// 获取处理状态标签样式
const getStatusTag = (status) => {
  const tagMap = {
    0: 'danger',
    1: 'warning',
    2: 'success',
    3: 'info'
  }
  return tagMap[status] || 'info'
}

// ==================== 即时干预相关 ====================
const showInterventionDialog = ref(false)
const currentEvent = ref(null)

// 录音相关
const isRecording = ref(false)
const recordedBlob = ref(null)
const recordingDuration = ref(0)
const mediaRecorder = ref(null)
const audioChunks = ref([])
const recordingTimer = ref(null)
const waveformCanvas = ref(null)
const isSending = ref(false)
let animationFrameId = null

// 音频播放器
const showPlayerDialog = ref(false)
const audioSrc = ref('')
const audioDuration = ref(0)
const audioPlayer = ref(null)
let currentAudioUrl = null

// 打开即时干预对话框
const handleQuickIntervention = (row) => {
  // 检查设备状态
  if (row.deviceStatus === 0) {
    ElMessage.warning(`设备 ${row.deviceCode} 已离线，无法进行即时干预，请联系管理员`)
    return
  }
  
  currentEvent.value = row
  showInterventionDialog.value = true
  // 重置录音状态
  recordedBlob.value = null
  recordingDuration.value = 0
}

// 关闭干预对话框
const handleCloseIntervention = () => {
  stopRecording()
  if (currentAudioUrl) {
    URL.revokeObjectURL(currentAudioUrl)
    currentAudioUrl = null
  }
  currentEvent.value = null
}

// 开始录音
const startRecording = async () => {
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    
    let options = { mimeType: 'audio/webm' }
    if (MediaRecorder.isTypeSupported('audio/mp4')) {
      options = { mimeType: 'audio/mp4' }
    } else if (MediaRecorder.isTypeSupported('audio/ogg')) {
      options = { mimeType: 'audio/ogg' }
    }
    
    mediaRecorder.value = new MediaRecorder(stream, options)
    audioChunks.value = []
    
    mediaRecorder.value.ondataavailable = (event) => {
      audioChunks.value.push(event.data)
    }
    
    mediaRecorder.value.onstop = () => {
      recordedBlob.value = new Blob(audioChunks.value, { type: 'audio/webm' })
      stream.getTracks().forEach(track => track.stop())
    }
    
    mediaRecorder.value.start()
    isRecording.value = true
    recordingDuration.value = 0
    
    recordingTimer.value = setInterval(() => {
      recordingDuration.value++
    }, 1000)
    
    drawWaveform()
    ElMessage.success('开始录音')
  } catch (error) {
    console.error('录音失败:', error)
    ElMessage.error('无法访问麦克风: ' + error.message)
  }
}

// 停止录音
const stopRecording = () => {
  if (mediaRecorder.value && mediaRecorder.value.state !== 'inactive') {
    mediaRecorder.value.stop()
    isRecording.value = false
    clearInterval(recordingTimer.value)
    if (animationFrameId) {
      cancelAnimationFrame(animationFrameId)
    }
    ElMessage.success('录音完成')
  }
}

// 绘制波形
const drawWaveform = () => {
  const canvas = waveformCanvas.value
  if (!canvas) return
  
  const ctx = canvas.getContext('2d')
  canvas.width = canvas.offsetWidth
  canvas.height = canvas.offsetHeight
  
  const draw = () => {
    ctx.clearRect(0, 0, canvas.width, canvas.height)
    ctx.beginPath()
    ctx.moveTo(0, canvas.height / 2)
    
    for (let i = 0; i < canvas.width; i++) {
      const amplitude = Math.random() * 30
      ctx.lineTo(i, canvas.height / 2 + Math.sin(i * 0.1) * amplitude)
    }
    
    ctx.strokeStyle = '#409EFF'
    ctx.lineWidth = 2
    ctx.stroke()
    
    if (isRecording.value) {
      animationFrameId = requestAnimationFrame(draw)
    }
  }
  
  draw()
}

// 播放预览
const playPreview = () => {
  if (!recordedBlob.value) {
    ElMessage.warning('没有可播放的录音')
    return
  }
  
  if (currentAudioUrl) {
    URL.revokeObjectURL(currentAudioUrl)
  }
  
  currentAudioUrl = URL.createObjectURL(recordedBlob.value)
  audioSrc.value = currentAudioUrl
  showPlayerDialog.value = true
  
  setTimeout(() => {
    if (audioPlayer.value) {
      audioPlayer.value.addEventListener('loadedmetadata', () => {
        audioDuration.value = Math.round(audioPlayer.value.duration)
      })
    }
  }, 100)
}

// 停止音频
const stopAudio = () => {
  if (audioPlayer.value) {
    audioPlayer.value.pause()
    audioPlayer.value.currentTime = 0
  }
  if (currentAudioUrl && currentAudioUrl.startsWith('blob:')) {
    URL.revokeObjectURL(currentAudioUrl)
    currentAudioUrl = null
  }
  audioSrc.value = ''
  audioDuration.value = 0
}

// 发送干预
const sendIntervention = async () => {
  if (!recordedBlob.value) {
    ElMessage.warning('请先录制音频')
    return
  }
  
  if (!currentEvent.value?.deviceId) {
    ElMessage.error('设备ID不存在')
    return
  }
  
  // 再次检查设备状态（双重保险）
  if (currentEvent.value.deviceStatus === 0) {
    ElMessage.error(`设备 ${currentEvent.value.deviceCode} 已离线，无法发送干预指令，请联系管理员`)
    return
  }
  
  isSending.value = true
  
  try {
    const data = {
      deviceId: currentEvent.value.deviceId,
      deviceCode: currentEvent.value.deviceCode,
      eventId: currentEvent.value.id,
      audioFile: recordedBlob.value,
      duration: recordingDuration.value
    }
    
    await startVoiceIntervention(data)
    ElMessage.success('干预指令已发送')
    
    // 关闭对话框
    showInterventionDialog.value = false
    handleCloseIntervention()
  } catch (error) {
    console.error('发送干预失败:', error)
    
    // 根据错误类型给出更详细的提示
    let errorMsg = error.message || '未知错误'
    
    if (errorMsg.includes('未连接') || errorMsg.includes('WebSocket')) {
      errorMsg = `设备 ${currentEvent.value.deviceCode} 未连接，请检查设备网络或重新连接设备`
    } else if (errorMsg.includes('已离线')) {
      errorMsg = `设备 ${currentEvent.value.deviceCode} 已离线，无法进行语音干预，请联系管理员`
    } else {
      errorMsg = `发送干预失败: ${errorMsg}`
    }
    
    ElMessage.error(errorMsg)
  } finally {
    isSending.value = false
  }
}

// 初始化
onMounted(() => {
  fetchAlertList()
})

// 组件卸载时清理
onUnmounted(() => {
  if (recordingTimer.value) {
    clearInterval(recordingTimer.value)
  }
  if (animationFrameId) {
    cancelAnimationFrame(animationFrameId)
  }
  stopAudio()
})
</script>

<style scoped>
.alert-list-container {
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

.card-header .el-icon {
  margin-right: 8px;
  vertical-align: middle;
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

.el-table__row {
  cursor: pointer;
}

.intervention-controls {
  display: flex;
  gap: 10px;
  margin-bottom: 15px;
  flex-wrap: wrap;
}

.recording-status {
  margin: 15px 0;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.recording-indicator {
  color: #f56c6c;
  font-weight: bold;
}

.ready-indicator {
  color: #67c23a;
  font-weight: bold;
}

.waveform-canvas {
  width: 100%;
  height: 100px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  background-color: #fafafa;
  margin-top: 15px;
}

.audio-player {
  padding: 20px 0;
}

.player-info {
  margin-top: 15px;
  padding: 10px;
  background-color: #f5f7fa;
  border-radius: 4px;
  text-align: center;
  color: #606266;
}

.audio-player audio {
  outline: none;
}
</style>
