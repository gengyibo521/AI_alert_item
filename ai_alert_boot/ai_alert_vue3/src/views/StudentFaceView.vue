<template>
  <div class="student-face-container">
    <el-card class="header-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><User /></el-icon>
            学生人脸库管理
          </span>
          <el-button type="primary" @click="handleAdd">
            <el-icon><Plus /></el-icon>
            新增学生
          </el-button>
        </div>
      </template>

      <!-- 筛选条件 -->
      <el-form :inline="true" :model="searchForm" class="search-form">
        <el-form-item label="学号">
          <el-input v-model="searchForm.studentNo" placeholder="请输入学号" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="searchForm.studentName" placeholder="请输入姓名" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="班级">
          <el-input v-model="searchForm.className" placeholder="请输入班级" clearable style="width: 150px" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="searchForm.status" placeholder="请选择状态" clearable style="width: 120px">
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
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

    <!-- 学生列表表格 -->
    <el-card class="table-card">
      <el-table
        v-loading="loading"
        :data="studentList"
        border
        stripe
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="80" align="center" />
        <el-table-column prop="studentNo" label="学号" width="120" />
        <el-table-column prop="studentName" label="姓名" width="120" />
        <el-table-column prop="className" label="班级" width="150" />
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 1 ? '已注册' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column prop="updateTime" label="更新时间" width="180" />
        <el-table-column label="操作" fixed="right" width="340" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">
              <el-icon><Edit /></el-icon>
              编辑
            </el-button>
            <el-button link type="info" size="small" @click="handleUpdatePhoto(row)">
              <el-icon><Picture /></el-icon>
              更换照片
            </el-button>
            <el-button
              v-if="row.status === 1"
              link
              type="warning"
              size="small"
              @click="handleDisable(row)"
            >
              <el-icon><Close /></el-icon>
              禁用
            </el-button>
            <el-button
              v-else
              link
              type="success"
              size="small"
              @click="handleEnable(row)"
            >
              <el-icon><Check /></el-icon>
              启用
            </el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
              删除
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

    <!-- 新增/编辑对话框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="600px"
      @close="handleDialogClose"
    >
      <el-form
        ref="studentFormRef"
        :model="studentForm"
        :rules="studentRules"
        label-width="100px"
      >
        <el-form-item label="学号" prop="studentNo" v-if="!isEdit">
          <el-input v-model="studentForm.studentNo" placeholder="请输入学号" />
        </el-form-item>
        <el-form-item label="姓名" prop="studentName">
          <el-input v-model="studentForm.studentName" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="班级" prop="className">
          <el-input v-model="studentForm.className" placeholder="请输入班级" />
        </el-form-item>
        <el-form-item label="证件照" prop="photo" v-if="!isEdit">
          <el-upload
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handlePhotoChange"
            accept="image/*"
          >
            <img v-if="photoPreview" :src="photoPreview" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">支持 jpg、png 格式，大小不超过 5MB</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">
          确定
        </el-button>
      </template>
    </el-dialog>

    <!-- 更换照片对话框 -->
    <el-dialog
      v-model="photoDialogVisible"
      title="更换学生照片"
      width="500px"
      @close="handlePhotoDialogClose"
    >
      <el-alert
        :title="`正在为学生 ${currentStudent.studentName}（${currentStudent.studentNo}）更换照片`"
        type="info"
        :closable="false"
        style="margin-bottom: 20px"
      />
      
      <el-form label-width="100px">
        <el-form-item label="新证件照">
          <el-upload
            class="avatar-uploader"
            action="#"
            :auto-upload="false"
            :show-file-list="false"
            :on-change="handleNewPhotoChange"
            accept="image/*"
          >
            <img v-if="newPhotoPreview" :src="newPhotoPreview" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
          <div class="upload-tip">支持 jpg、png 格式，大小不超过 5MB</div>
        </el-form-item>
      </el-form>
      
      <template #footer>
        <el-button @click="photoDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploadingPhoto" @click="handleSubmitPhoto">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Plus, Search, Refresh, Edit, Close, Check, Delete, Picture } from '@element-plus/icons-vue'
import {
  getStudentFaceList,
  addStudentFace,
  updateStudentFace,
  deleteStudentFace,
  updateStudentStatus,
  updateStudentPhoto
} from '@/api/student'

// 搜索表单
const searchForm = reactive({
  studentNo: '',
  studentName: '',
  className: '',
  status: null
})

// 分页
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 学生列表
const studentList = ref([])
const loading = ref(false)

// 对话框
const dialogVisible = ref(false)
const dialogTitle = ref('')
const isEdit = ref(false)
const submitting = ref(false)

// 学生表单
const studentFormRef = ref(null)
const studentForm = reactive({
  id: null,
  studentNo: '',
  studentName: '',
  className: '',
  photo: null
})

// 照片预览
const photoPreview = ref('')

// 更换照片对话框
const photoDialogVisible = ref(false)
const uploadingPhoto = ref(false)
const currentStudent = reactive({
  id: null,
  studentNo: '',
  studentName: ''
})
const newPhotoFile = ref(null)
const newPhotoPreview = ref('')

// 表单验证规则
const studentRules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  studentName: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  className: [
    { required: true, message: '请输入班级', trigger: 'blur' }
  ],
  photo: [
    { required: true, message: '请上传证件照', trigger: 'change' }
  ]
}

// 获取学生列表
const fetchStudentList = async () => {
  try {
    loading.value = true
    const params = {
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      ...searchForm
    }
    
    const data = await getStudentFaceList(params)
    studentList.value = data.records || []
    pagination.total = data.total || 0
  } catch (error) {
    console.error('获取学生列表失败:', error)
    ElMessage.error('获取学生列表失败')
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  pagination.pageNum = 1
  fetchStudentList()
}

// 重置搜索
const handleReset = () => {
  searchForm.studentNo = ''
  searchForm.studentName = ''
  searchForm.className = ''
  searchForm.status = null
  handleSearch()
}

// 分页大小变化
const handleSizeChange = (val) => {
  pagination.pageSize = val
  fetchStudentList()
}

// 当前页变化
const handleCurrentChange = (val) => {
  pagination.pageNum = val
  fetchStudentList()
}

// 新增学生
const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增学生'
  dialogVisible.value = true
}

// 编辑学生
const handleEdit = (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑学生'
  Object.assign(studentForm, {
    id: row.id,
    studentNo: row.studentNo,
    studentName: row.studentName,
    className: row.className
  })
  dialogVisible.value = true
}

// 禁用学生
const handleDisable = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要禁用学生 "${row.studentName}" 吗？`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await updateStudentStatus(row.id, 0)
    ElMessage.success('学生已禁用')
    fetchStudentList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('禁用学生失败:', error)
      ElMessage.error('禁用学生失败')
    }
  }
}

// 启用学生
const handleEnable = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要启用学生 "${row.studentName}" 吗？`,
      '提示',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'info'
      }
    )
    
    await updateStudentStatus(row.id, 1)
    ElMessage.success('学生已启用')
    fetchStudentList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('启用学生失败:', error)
      ElMessage.error('启用学生失败')
    }
  }
}

// 删除学生
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除学生 "${row.studentName}" 吗？此操作不可恢复！`,
      '警告',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    await deleteStudentFace(row.id)
    ElMessage.success('学生已删除')
    fetchStudentList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除学生失败:', error)
      ElMessage.error('删除学生失败')
    }
  }
}

// 处理照片选择
const handlePhotoChange = (file) => {
  const isImage = file.raw.type.startsWith('image/')
  const isLt5M = file.raw.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB！')
    return false
  }

  studentForm.photo = file.raw
  photoPreview.value = URL.createObjectURL(file.raw)
  return true
}

// 提交表单
const handleSubmit = async () => {
  if (!studentFormRef.value) return
  
  try {
    await studentFormRef.value.validate()
    
    submitting.value = true
    
    if (isEdit.value) {
      // 编辑
      await updateStudentFace(studentForm.id, {
        studentName: studentForm.studentName,
        className: studentForm.className
      })
      ElMessage.success('学生信息更新成功')
    } else {
      // 新增
      if (!studentForm.photo) {
        ElMessage.error('请上传证件照')
        return
      }
      
      await addStudentFace({
        studentNo: studentForm.studentNo,
        studentName: studentForm.studentName,
        className: studentForm.className,
        photo: studentForm.photo
      })
      ElMessage.success('学生添加成功')
    }
    
    dialogVisible.value = false
    fetchStudentList()
  } catch (error) {
    if (error !== false) {
      console.error('提交失败:', error)
      ElMessage.error(isEdit.value ? '更新失败' : '添加失败')
    }
  } finally {
    submitting.value = false
  }
}

// 关闭对话框
const handleDialogClose = () => {
  if (studentFormRef.value) {
    studentFormRef.value.resetFields()
  }
  Object.assign(studentForm, {
    id: null,
    studentNo: '',
    studentName: '',
    className: '',
    photo: null
  })
  photoPreview.value = ''
}

// 打开更换照片对话框
const handleUpdatePhoto = (row) => {
  currentStudent.id = row.id
  currentStudent.studentNo = row.studentNo
  currentStudent.studentName = row.studentName
  newPhotoFile.value = null
  newPhotoPreview.value = ''
  photoDialogVisible.value = true
}

// 处理新照片选择
const handleNewPhotoChange = (file) => {
  const isImage = file.raw.type.startsWith('image/')
  const isLt5M = file.raw.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件！')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过 5MB！')
    return false
  }

  newPhotoFile.value = file.raw
  newPhotoPreview.value = URL.createObjectURL(file.raw)
  return true
}

// 提交照片更新
const handleSubmitPhoto = async () => {
  if (!newPhotoFile.value) {
    ElMessage.error('请选择照片')
    return
  }
  
  try {
    uploadingPhoto.value = true
    
    await updateStudentPhoto(currentStudent.id, newPhotoFile.value)
    
    ElMessage.success('照片更新成功')
    photoDialogVisible.value = false
    fetchStudentList()
  } catch (error) {
    console.error('更新照片失败:', error)
    ElMessage.error('更新照片失败')
  } finally {
    uploadingPhoto.value = false
  }
}

// 关闭更换照片对话框
const handlePhotoDialogClose = () => {
  currentStudent.id = null
  currentStudent.studentNo = ''
  currentStudent.studentName = ''
  newPhotoFile.value = null
  newPhotoPreview.value = ''
}

// 初始化
onMounted(() => {
  fetchStudentList()
})
</script>

<style scoped>
.student-face-container {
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

.avatar-uploader {
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
  cursor: pointer;
  position: relative;
  overflow: hidden;
  transition: var(--el-transition-duration-fast);
}

.avatar-uploader:hover {
  border-color: var(--el-color-primary);
}

.avatar-uploader-icon {
  font-size: 28px;
  color: #8c939d;
  width: 178px;
  height: 178px;
  text-align: center;
  line-height: 178px;
}

.avatar {
  width: 178px;
  height: 178px;
  display: block;
  object-fit: cover;
}

.upload-tip {
  font-size: 12px;
  color: #999;
  margin-top: 8px;
}
</style>
