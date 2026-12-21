<template>
  <div class="device-manage-container">
    <el-card class="header-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><Monitor /></el-icon>
            设备管理
          </span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增设备
          </el-button>
        </div>
      </template>

      <!-- 筛选条件 -->
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="设备类型">
          <el-select v-model="searchForm.deviceType" placeholder="请选择设备类型" clearable style="width: 150px">
            <el-option label="麦克风" :value="1" />
            <el-option label="摄像头" :value="2" />
            <el-option label="一体机" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable style="width: 120px">
            <el-option label="在线" :value="1" />
            <el-option label="离线" :value="0" />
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

    <!-- 设备列表表格 -->
    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="deviceList"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="deviceCode" label="设备编号" width="120" />
        <el-table-column prop="deviceName" label="设备名称" width="150" />
        <el-table-column prop="deviceType" label="设备类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag :type="getDeviceTypeTag(row.deviceType)">
              {{ getDeviceTypeName(row.deviceType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="location" label="安装位置" min-width="200" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" fixed="right" width="200" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button
              v-if="row.status === 1"
              link
              type="warning"
              size="small"
              @click="handleToggleStatus(row)"
            >
              <el-icon><Close /></el-icon>
              离线
            </el-button>
            <el-button
              v-else
              link
              type="success"
              size="small"
              @click="handleToggleStatus(row)"
            >
              <el-icon><Check /></el-icon>
              在线
            </el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="500px"
      @close="handleDialogClose"
    >
      <el-form
        ref="deviceFormRef"
        :model="deviceForm"
        :rules="deviceRules"
        label-width="100px"
      >
        <el-form-item label="设备编号" prop="deviceCode" v-if="!isEdit">
          <el-input v-model="deviceForm.deviceCode" placeholder="请输入设备编号" />
        </el-form-item>
        <el-form-item label="设备名称" prop="deviceName">
          <el-input v-model="deviceForm.deviceName" placeholder="请输入设备名称" />
        </el-form-item>
        <el-form-item label="设备类型" prop="deviceType">
          <el-select v-model="deviceForm.deviceType" placeholder="请选择设备类型" style="width: 100%">
            <el-option label="麦克风" :value="1" />
            <el-option label="摄像头" :value="2" />
            <el-option label="一体机" :value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="安装位置" prop="location">
          <el-input v-model="deviceForm.location" placeholder="请输入安装位置" />
        </el-form-item>
        <el-form-item label="状态" prop="status" v-if="isEdit">
          <el-radio-group v-model="deviceForm.status">
            <el-radio :value="1">在线</el-radio>
            <el-radio :value="0">离线</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Monitor, Plus, Search, Refresh, Edit, Delete, Close, Check } from '@element-plus/icons-vue'
import {
  getDeviceList,
  addDevice,
  updateDevice,
  deleteDevice,
  updateDeviceStatus
} from '@/api/device'

// 搜索表单
const searchForm = reactive({
  deviceType: null,
  status: null
})

// 设备列表
const deviceList = ref([])
const loading = ref(false)

// 对话框
const dialogVisible = ref(false)
const dialogTitle = ref('')
const isEdit = ref(false)
const submitting = ref(false)

// 设备表单
const deviceFormRef = ref(null)
const deviceForm = reactive({
  id: null,
  deviceCode: '',
  deviceName: '',
  deviceType: null,
  location: '',
  status: 1
})

// 表单验证规则
const deviceRules = {
  deviceCode: [
    { required: true, message: '请输入设备编号', trigger: 'blur' },
    { min: 3, max: 50, message: '长度在 3 到 50 个字符', trigger: 'blur' }
  ],
  deviceName: [
    { required: true, message: '请输入设备名称', trigger: 'blur' },
    { min: 2, max: 100, message: '长度在 2 到 100 个字符', trigger: 'blur' }
  ],
  deviceType: [
    { required: true, message: '请选择设备类型', trigger: 'change' }
  ],
  location: [
    { required: true, message: '请输入安装位置', trigger: 'blur' },
    { min: 2, max: 200, message: '长度在 2 到 200 个字符', trigger: 'blur' }
  ]
}

// 获取设备列表
const fetchDeviceList = async () => {
  try {
    loading.value = true
    const data = await getDeviceList()
    deviceList.value = data || []
  } catch (error) {
    console.error('获取设备列表失败:', error)
    ElMessage.error('获取设备列表失败')
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  // 前端过滤
  let filtered = deviceList.value
  
  if (searchForm.deviceType !== null && searchForm.deviceType !== '') {
    filtered = filtered.filter(device => device.deviceType === searchForm.deviceType)
  }
  
  if (searchForm.status !== null && searchForm.status !== '') {
    filtered = filtered.filter(device => device.status === searchForm.status)
  }
  
  deviceList.value = filtered
}

// 重置搜索
const handleReset = () => {
  searchForm.deviceType = null
  searchForm.status = null
  fetchDeviceList()
}

// 新增设备
const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增设备'
  dialogVisible.value = true
}

// 编辑设备
const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑设备'
  Object.assign(deviceForm, {
    id: row.id,
    deviceCode: row.deviceCode,
    deviceName: row.deviceName,
    deviceType: row.deviceType,
    location: row.location,
    status: row.status
  })
  dialogVisible.value = true
}

// 切换设备状态
const handleToggleStatus = async (row) => {
  const newStatus = row.status === 1 ? 0 : 1
  const statusText = newStatus === 1 ? '在线' : '离线'
  
  try {
    await ElMessageBox.confirm(
      `确定要将设备 "${row.deviceName}" 设置为${statusText}吗？`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await updateDeviceStatus(row.id, { status: newStatus })
    ElMessage.success(`设备已设置为${statusText}`)
    fetchDeviceList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('更新设备状态失败:', error)
      ElMessage.error('更新设备状态失败')
    }
  }
}

// 删除设备
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除设备 "${row.deviceName}" 吗？此操作不可恢复！`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteDevice(row.id)
    ElMessage.success('设备已删除')
    fetchDeviceList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除设备失败:', error)
      ElMessage.error('删除设备失败')
    }
  }
}

// 提交表单
const handleSubmit = async () => {
  try {
    await deviceFormRef.value.validate()
    
    submitting.value = true
    
    if (isEdit.value) {
      // 编辑
      await updateDevice(deviceForm.id, {
        deviceName: deviceForm.deviceName,
        location: deviceForm.location,
        status: deviceForm.status
      })
      ElMessage.success('设备更新成功')
    } else {
      // 新增
      await addDevice({
        deviceCode: deviceForm.deviceCode,
        deviceName: deviceForm.deviceName,
        deviceType: deviceForm.deviceType,
        location: deviceForm.location,
        status: deviceForm.status
      })
      ElMessage.success('设备添加成功')
    }
    
    dialogVisible.value = false
    fetchDeviceList()
  } catch (error) {
    if (error !== false) { // 排除表单验证失败
      console.error('提交失败:', error)
      ElMessage.error(isEdit.value ? '更新设备失败' : '添加设备失败')
    }
  } finally {
    submitting.value = false
  }
}

// 对话框关闭
const handleDialogClose = () => {
  deviceFormRef.value?.resetFields()
  Object.assign(deviceForm, {
    id: null,
    deviceCode: '',
    deviceName: '',
    deviceType: null,
    location: '',
    status: 1
  })
}

// 获取设备类型名称
const getDeviceTypeName = (type) => {
  switch (type) {
    case 1:
      return '麦克风'
    case 2:
      return '摄像头'
    case 3:
      return '一体机'
    default:
      return '未知'
  }
}

// 获取设备类型标签样式
const getDeviceTypeTag = (type) => {
  switch (type) {
    case 1:
      return 'info'
    case 2:
      return 'primary'
    case 3:
      return 'success'
    default:
      return ''
  }
}

// 初始化
onMounted(() => {
  fetchDeviceList()
})
</script>

<style scoped>
.device-manage-container {
  padding: 20px;
}

.header-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.search-form {
  margin-top: 20px;
}

.table-card {
  margin-bottom: 20px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}
</style>
