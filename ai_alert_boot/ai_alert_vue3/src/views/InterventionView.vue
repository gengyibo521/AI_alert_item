<template>
  <div class="intervention-container">
    <h2>🎤 远程语音干预</h2>
    
    <!-- 设备选择区域 -->
    <el-card class="device-selection">
      <template #header>
        <div class="card-header">
          <span>📱 选择目标设备</span>
        </div>
      </template>
      
      <el-form :model="interventionForm" label-width="100px">
        <el-form-item label="选择设备">
          <el-select 
            v-model="interventionForm.deviceId" 
            placeholder="请选择在线设备"
            @change="onDeviceChange"
            style="width: 100%"
          >
            <el-option
              v-for="device in onlineDevices"
              :key="device.id"
              :label="`${device.deviceName} (${device.deviceCode}) - ${device.location}`"
              :value="device.id"
            />
          </el-select>
        </el-form-item>
        
        <el-form-item label="关联事件">
          <el-input 
            v-model="interventionForm.eventId" 
            placeholder="可选：输入预警事件ID"
            clearable
          />
        </el-form-item>
      </el-form>
    </el-card>
    
    <!-- 录音控制区域 -->
    <el-card class="recording-section">
      <template #header>
        <div class="card-header">
          <span>🔴 录音控制</span>
        </div>
      </template>
      
      <div class="recording-controls">
        <el-button 
          type="primary" 
          :disabled="isRecording || !interventionForm.deviceId"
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
        <p v-if="isRecording" class="recording-indicator">🔴 正在录音...</p>
        <p v-else-if="recordedBlob" class="ready-indicator">✅ 录音完成，可以发送</p>
      </div>
      
      <!-- 音频波形显示 -->
      <canvas ref="waveformCanvas" class="waveform-canvas"></canvas>
    </el-card>
    
    <!-- 干预历史记录 -->
    <el-card class="history-section">
      <template #header>
        <div class="card-header">
          <span>📋 干预历史记录</span>
          <el-button size="small" @click="loadHistory">🔄 刷新</el-button>
        </div>
      </template>
      
      <el-table 
        :data="historyList" 
        style="width: 100%"
        v-loading="loadingHistory"
      >
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="deviceCode" label="设备编号" width="120" />
        <el-table-column prop="operatorName" label="操作人" width="100" />
        <el-table-column prop="duration" label="时长(秒)" width="100" />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180">
          <template #default="scope">
            {{ formatTime(scope.row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120">
          <template #default="scope">
            <el-button 
              size="small" 
              @click="playHistoryAudio(scope.row)"
              :disabled="!scope.row.audioFilePath"
            >
              ▶ 播放
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <!-- 分页 -->
      <el-pagination
        v-model:current-page="pagination.pageNum"
        v-model:page-size="pagination.pageSize"
        :total="pagination.total"
        :page-sizes="[5, 10, 20, 50]"
        layout="total, sizes, prev, pager, next, jumper"
        @size-change="handleSizeChange"
        @current-change="handleCurrentChange"
        style="margin-top: 20px; justify-content: center"
      />
    </el-card>
    
    <!-- 音频播放对话框 -->
    <el-dialog
      v-model="showPlayerDialog"
      :title="playerTitle"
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
import { ElMessage } from 'element-plus'
import { startVoiceIntervention, getInterventionHistory } from '@/api/intervention'
import { getOnlineDevices } from '@/api/device'

// 表单数据
const interventionForm = reactive({
  deviceId: null,
  deviceCode: '',
  eventId: null
})

// 设备列表
const onlineDevices = ref([])

// 录音相关
const isRecording = ref(false)
const recordedBlob = ref(null)
const recordingDuration = ref(0)
const mediaRecorder = ref(null)
const audioChunks = ref([])
const recordingTimer = ref(null)
const waveformCanvas = ref(null)
let animationFrameId = null

// 发送状态
const isSending = ref(false)

// 历史记录
const historyList = ref([])
const loadingHistory = ref(false)
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 音频播放器
const showPlayerDialog = ref(false)
const playerTitle = ref('音频播放')
const audioSrc = ref('')
const audioDuration = ref(0)
const audioPlayer = ref(null)
let currentAudioUrl = null

// 获取在线设备列表
const fetchOnlineDevices = async () => {
  try {
    const devices = await getOnlineDevices()
    // request拦截器已经返回了res.data，所以这里直接就是设备列表
    onlineDevices.value = devices || []
  } catch (error) {
    console.error('获取设备列表失败:', error)
    ElMessage.error('获取设备列表失败')
  }
}

// 设备选择变化
const onDeviceChange = (deviceId) => {
  const selectedDevice = onlineDevices.value.find(device => device.id === deviceId)
  if (selectedDevice) {
    interventionForm.deviceCode = selectedDevice.deviceCode
  }
}

// 开始录音
const startRecording = async () => {
  if (!interventionForm.deviceId) {
    ElMessage.warning('请先选择目标设备')
    return
  }
  
  try {
    const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
    
    // 设置录音选项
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
    
    // 启动计时器
    recordingTimer.value = setInterval(() => {
      recordingDuration.value++
    }, 1000)
    
    // 绘制波形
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
    
    // 取消动画帧
    if (animationFrameId) {
      cancelAnimationFrame(animationFrameId)
    }
    
    ElMessage.success('录音完成')
  }
}

// 绘制音频波形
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
  
  // 释放之前的 URL
  if (currentAudioUrl) {
    URL.revokeObjectURL(currentAudioUrl)
  }
  
  currentAudioUrl = URL.createObjectURL(recordedBlob.value)
  audioSrc.value = currentAudioUrl
  playerTitle.value = '播放预览'
  showPlayerDialog.value = true
  
  // 等待音频加载后获取时长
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
  if (currentAudioUrl) {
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
  
  if (!interventionForm.deviceId) {
    ElMessage.warning('请选择目标设备')
    return
  }
  
  isSending.value = true
  
  try {
    // 传递对象，intervention.js 内部会构建 FormData
    const data = {
      deviceId: interventionForm.deviceId,
      deviceCode: interventionForm.deviceCode,
      eventId: interventionForm.eventId || undefined,
      audioFile: recordedBlob.value,
      duration: recordingDuration.value
    }
    
    const result = await startVoiceIntervention(data)
    
    // request拦截器已经返回了res.data
    ElMessage.success(result.message || '干预指令已发送')
    // 重置录音状态
    recordedBlob.value = null
    recordingDuration.value = 0
    // 刷新历史记录
    loadHistory()
  } catch (error) {
    console.error('发送干预失败:', error)
    ElMessage.error('发送干预失败: ' + (error.message || '未知错误'))
  } finally {
    isSending.value = false
  }
}

// 加载历史记录
const loadHistory = async () => {
  loadingHistory.value = true
  try {
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    }
    
    const result = await getInterventionHistory(params)
    
    // request拦截器已经返回了res.data，所以result就是后端返回的Map对象
    historyList.value = result.records || []
    pagination.total = result.total || 0
  } catch (error) {
    console.error('获取历史记录失败:', error)
    ElMessage.error('获取历史记录失败')
  } finally {
    loadingHistory.value = false
  }
}

// 获取状态类型
const getStatusType = (status) => {
  switch (status) {
    case 0: return 'danger'
    case 1: return 'success'
    case 2: return 'warning'
    default: return 'info'
  }
}

// 获取状态文本
const getStatusText = (status) => {
  switch (status) {
    case 0: return '失败'
    case 1: return '成功'
    case 2: return '进行中'
    default: return '未知'
  }
}

// 格式化时间
const formatTime = (timeStr) => {
  if (!timeStr) return ''
  return new Date(timeStr).toLocaleString('zh-CN')
}

// 播放历史录音
const playHistoryAudio = (record) => {
  if (!record.audioFilePath) {
    ElMessage.warning('该记录没有音频文件')
    return
  }
  
  // 释放之前的 URL
  if (currentAudioUrl) {
    URL.revokeObjectURL(currentAudioUrl)
  }
  
  // 后端音频文件路径
  const audioUrl = `http://localhost:8080${record.audioFilePath}`
  audioSrc.value = audioUrl
  currentAudioUrl = audioUrl // 不需要 revoke，因为是远程URL
  playerTitle.value = `播放干预录音 - ${record.deviceCode}`
  showPlayerDialog.value = true
  
  // 设置时长为记录的时长
  if (record.duration) {
    audioDuration.value = record.duration
  }
}

// 分页处理
const handleSizeChange = (size) => {
  pagination.pageSize = size
  loadHistory()
}

const handleCurrentChange = (page) => {
  pagination.pageNum = page
  loadHistory()
}

// 组件挂载时初始化
onMounted(() => {
  fetchOnlineDevices()
  loadHistory()
})

// 组件卸载时清理
onUnmounted(() => {
  if (recordingTimer.value) {
    clearInterval(recordingTimer.value)
  }
  if (animationFrameId) {
    cancelAnimationFrame(animationFrameId)
  }
  // 清理音频资源
  stopAudio()
})
</script>

<style scoped>
.intervention-container {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.device-selection {
  margin-bottom: 20px;
}

.recording-section {
  margin-bottom: 20px;
}

.recording-controls {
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

.history-section {
  margin-top: 20px;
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
