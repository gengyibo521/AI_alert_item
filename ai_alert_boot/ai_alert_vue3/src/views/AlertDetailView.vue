<template>
  <div class="alert-detail-container" v-loading="loading">
    <el-page-header @back="handleBack" title="返回">
      <template #content>
        <span class="page-title">预警事件详情</span>
      </template>
    </el-page-header>

    <el-card class="detail-card" v-if="alertDetail">
      <!-- 基本信息 -->
      <div class="section">
        <h3 class="section-title">
          <el-icon><InfoFilled /></el-icon>
          基本信息
        </h3>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="事件编号">{{ alertDetail.eventNo }}</el-descriptions-item>
          <el-descriptions-item label="发生时间">{{ alertDetail.createTime }}</el-descriptions-item>
          <el-descriptions-item label="事发位置">{{ alertDetail.location }}</el-descriptions-item>
          <el-descriptions-item label="设备编号">{{ alertDetail.deviceCode }}</el-descriptions-item>
          <el-descriptions-item label="事件类型">
            <el-tag :type="getEventTypeTag(alertDetail.eventType)">
              {{ alertDetail.eventTypeName }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="严重程度">
            <el-tag :type="getSeverityTag(alertDetail.severityLevel)">
              {{ alertDetail.severityLevelName }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="AI置信度">{{ alertDetail.aiConfidence }}</el-descriptions-item>
          <el-descriptions-item label="处理状态">
            <el-tag :type="getStatusTag(alertDetail.status)">
              {{ alertDetail.statusName }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="分级原因" :span="2">{{ alertDetail.gradingReason || '无' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- AI分析结果 -->
      <div class="section" v-if="alertDetail.aiAnalysis">
        <h3 class="section-title">
          <el-icon><Document /></el-icon>
          AI分析结果
        </h3>
        <div class="analysis-content">{{ alertDetail.aiAnalysis }}</div>
      </div>

      <!-- 涉事学生 -->
      <div class="section" v-if="alertDetail.involvedStudentList && alertDetail.involvedStudentList.length > 0">
        <div class="section-header">
          <h3 class="section-title">
            <el-icon><User /></el-icon>
            涉事学生 ({{ alertDetail.involvedStudentList.length }})
          </h3>
          <el-tag v-if="alertDetail.faceRecognitionStatus === 0" type="warning">待确认</el-tag>
          <el-tag v-else-if="alertDetail.faceRecognitionStatus === 1" type="success">已确认</el-tag>
          <el-tag v-else-if="alertDetail.faceRecognitionStatus === 2" type="danger">已否认</el-tag>
        </div>
        <el-table :data="alertDetail.involvedStudentList" border stripe>
          <el-table-column prop="studentNo" label="学号" width="150" />
          <el-table-column prop="studentName" label="姓名" width="120" />
          <el-table-column prop="className" label="班级" width="150" />
          <el-table-column prop="confidence" label="识别置信度" width="150" />
        </el-table>
        <div class="face-confirm-actions" v-if="alertDetail.faceRecognitionStatus === 0">
          <el-button type="success" @click="handleFaceConfirm(1)">确认识别结果</el-button>
          <el-button type="danger" @click="handleFaceConfirm(2)">否认识别结果</el-button>
        </div>
      </div>

      <!-- 证据文件 -->
      <div class="section" v-if="alertDetail.evidences && alertDetail.evidences.length > 0">
        <h3 class="section-title">
          <el-icon><Paperclip /></el-icon>
          证据文件 ({{ alertDetail.evidences.length }})
        </h3>
        <el-table :data="alertDetail.evidences" border stripe>
          <el-table-column prop="evidenceTypeName" label="类型" width="100" align="center">
            <template #default="{ row }">
              <el-tag :type="getEvidenceTypeTag(row.evidenceType)">
                {{ row.evidenceTypeName }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="fileName" label="文件名" min-width="200" />
          <el-table-column prop="fileSize" label="文件大小" width="120" align="center">
            <template #default="{ row }">
              {{ formatFileSize(row.fileSize) }}
            </template>
          </el-table-column>
          <el-table-column prop="duration" label="时长(秒)" width="100" align="center">
            <template #default="{ row }">
              {{ row.duration || '-' }}
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="上传时间" width="180" />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button link type="primary" size="small" @click="handlePreviewEvidence(row)">
                <el-icon><View /></el-icon>
                预览
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <!-- 处理信息 -->
      <div class="section" v-if="alertDetail.handleTime">
        <h3 class="section-title">
          <el-icon><Edit /></el-icon>
          处理信息
        </h3>
        <el-descriptions :column="2" border>
          <el-descriptions-item label="处理人">{{ alertDetail.handleUserName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="处理时间">{{ alertDetail.handleTime }}</el-descriptions-item>
          <el-descriptions-item label="处理备注" :span="2">{{ alertDetail.handleRemark || '无' }}</el-descriptions-item>
        </el-descriptions>
      </div>

      <!-- 处理操作 -->
      <div class="section action-section">
        <el-button type="primary" @click="handleHandleEvent" v-if="alertDetail.status !== 2 && alertDetail.status !== 3">
          <el-icon><Edit /></el-icon>
          处理事件
        </el-button>
        <el-button type="success" @click="handleDownloadReport" :loading="downloading">
          <el-icon><Download /></el-icon>
          生成并下载报告
        </el-button>
      </div>
    </el-card>

    <!-- 处理对话框 -->
    <el-dialog v-model="handleDialogVisible" title="处理事件" width="500px">
      <el-form :model="handleForm" label-width="100px">
        <el-form-item label="处理状态">
          <el-select v-model="handleForm.status" placeholder="请选择处理状态" style="width: 100%">
            <el-option label="处理中" :value="1" />
            <el-option label="已处理" :value="2" />
            <el-option label="误报" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="处理备注">
          <el-input
            v-model="handleForm.handleRemark"
            type="textarea"
            :rows="4"
            placeholder="请输入处理备注"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="handleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="handling" @click="submitHandle">确定</el-button>
      </template>
    </el-dialog>

    <!-- 证据预览对话框 -->
    <el-dialog 
      v-model="previewDialogVisible" 
      :title="previewTitle" 
      width="800px"
      @close="handlePreviewClose"
    >
      <div class="preview-container">
        <audio v-if="previewType === 'audio'" :src="previewUrl" controls style="width: 100%" />
        <video v-else-if="previewType === 'video'" :src="previewUrl" controls style="width: 100%; max-height: 500px" />
        <img v-else-if="previewType === 'image'" :src="previewUrl" style="width: 100%" />
        <div v-else class="no-preview">暂不支持该文件类型的预览</div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  InfoFilled,
  Document,
  User,
  Paperclip,
  Edit,
  View,
  Download
} from '@element-plus/icons-vue'
import { getAlertDetail, handleAlertEvent, downloadReport, getEvidencePreviewUrl, confirmFaceRecognition } from '@/api/alert'

const router = useRouter()
const route = useRoute()

const loading = ref(false)
const downloading = ref(false)
const alertDetail = ref(null)
const handleDialogVisible = ref(false)
const handling = ref(false)
const previewDialogVisible = ref(false)
const previewTitle = ref('')
const previewUrl = ref('')
const previewType = ref('')

const handleForm = ref({
  status: null,
  handleRemark: ''
})

// 获取事件详情
const fetchAlertDetail = async () => {
  const id = route.params.id
  if (!id) {
    ElMessage.error('事件ID不存在')
    return
  }

  try {
    loading.value = true
    alertDetail.value = await getAlertDetail(id)
  } catch (error) {
    console.error('获取事件详情失败:', error)
    ElMessage.error('获取事件详情失败')
  } finally {
    loading.value = false
  }
}

// 返回
const handleBack = () => {
  router.back()
}

// 处理事件
const handleHandleEvent = () => {
  handleForm.value = {
    status: alertDetail.value.status,
    handleRemark: alertDetail.value.handleRemark || ''
  }
  handleDialogVisible.value = true
}

// 提交处理
const submitHandle = async () => {
  if (!handleForm.value.status) {
    ElMessage.warning('请选择处理状态')
    return
  }

  try {
    handling.value = true
    await handleAlertEvent(route.params.id, handleForm.value)
    ElMessage.success('处理成功')
    handleDialogVisible.value = false
    // 重新加载详情
    await fetchAlertDetail()
  } catch (error) {
    console.error('处理失败:', error)
    ElMessage.error('处理失败')
  } finally {
    handling.value = false
  }
}

// 下载报告
const handleDownloadReport = async () => {
  try {
    downloading.value = true
    const blob = await downloadReport(route.params.id)
    if (!blob || blob.size === 0) {
      ElMessage.error('报告生成失败，文件为空')
      return
    }
    const url = window.URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${alertDetail.value.eventNo}_报告.pdf`
    document.body.appendChild(a)
    a.click()
    window.URL.revokeObjectURL(url)
    document.body.removeChild(a)
    ElMessage.success('报告生成并下载成功')
    // 重新加载详情以更新报告路径
    await fetchAlertDetail()
  } catch (error) {
    console.error('下载报告失败:', error)
    ElMessage.error('下载报告失败: ' + (error.message || '未知错误'))
  } finally {
    downloading.value = false
  }
}

// 人脸识别确认
const handleFaceConfirm = async (confirmType) => {
  const typeText = confirmType === 1 ? '确认' : '否认'
  
  try {
    await ElMessageBox.confirm(
      `确定要${typeText}该人脸识别结果吗？`,
      '确认操作',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await confirmFaceRecognition(route.params.id, { confirmType })
    ElMessage.success(`${typeText}成功`)
    await fetchAlertDetail()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('人脸识别确认失败:', error)
      ElMessage.error('操作失败')
    }
  }
}

// 关闭预览对话框
const handlePreviewClose = () => {
  // 停止媒体播放
  previewUrl.value = ''
  previewType.value = ''
  previewTitle.value = ''
  
  // 清理Blob URL
  cleanupBlobUrl()
}

// 预览证据文件
const handlePreviewEvidence = async (evidence) => {
  previewTitle.value = evidence.fileName
  
  // 根据证据类型设置预览类型
  if (evidence.evidenceType === 1) {
    previewType.value = 'audio'
  } else if (evidence.evidenceType === 2) {
    previewType.value = 'video'
  } else if (evidence.evidenceType === 3) {
    previewType.value = 'image'
  } else {
    previewType.value = 'unknown'
  }
  
  // 通过fetch获取文件，携带Token
  try {
    const token = localStorage.getItem('token')
    const response = await fetch(getEvidencePreviewUrl(evidence.id), {
      headers: {
        'Authorization': token ? `Bearer ${token}` : ''
      }
    })
    
    if (!response.ok) {
      throw new Error(`HTTP error! status: ${response.status}`)
    }
    
    const blob = await response.blob()
    previewUrl.value = URL.createObjectURL(blob)
    previewDialogVisible.value = true
  } catch (error) {
    console.error('获取文件失败:', error)
    ElMessage.error('获取文件失败: ' + error.message)
  }
}

// 格式化文件大小
const formatFileSize = (bytes) => {
  if (!bytes || bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return (bytes / Math.pow(k, i)).toFixed(2) + ' ' + sizes[i]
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

// 获取证据类型标签样式
const getEvidenceTypeTag = (type) => {
  const tagMap = {
    1: 'primary',
    2: 'success',
    3: 'warning'
  }
  return tagMap[type] || 'info'
}

// 清理Blob URL
const cleanupBlobUrl = () => {
  if (previewUrl.value && previewUrl.value.startsWith('blob:')) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

// 初始化
onMounted(() => {
  fetchAlertDetail()
})

// 组件卸载时清理资源
onUnmounted(() => {
  handlePreviewClose()
})
</script>

<style scoped>
.alert-detail-container {
  padding: 20px;
}

.page-title {
  font-size: 18px;
  font-weight: 600;
}

.detail-card {
  margin-top: 20px;
}

.section {
  margin-bottom: 30px;
}

.section:last-child {
  margin-bottom: 0;
}

.section-title {
  display: flex;
  align-items: center;
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 15px;
  color: #303133;
}

.section-title .el-icon {
  margin-right: 8px;
  font-size: 18px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 15px;
}

.section-header .section-title {
  margin: 0;
}

.face-confirm-actions {
  margin-top: 15px;
  display: flex;
  gap: 10px;
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
}

.analysis-content {
  padding: 15px;
  background-color: #f5f7fa;
  border-radius: 4px;
  line-height: 1.8;
  white-space: pre-wrap;
}

.action-section {
  display: flex;
  gap: 10px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.preview-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 200px;
}

.no-preview {
  color: #909399;
  font-size: 14px;
}
</style>
