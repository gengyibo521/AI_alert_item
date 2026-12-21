<template>
  <div class="profile-container">
    <el-card class="profile-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><User /></el-icon>
            个人信息
          </span>
        </div>
      </template>

      <!-- 个人信息表单 -->
      <el-form
        ref="profileFormRef"
        :model="profileForm"
        :rules="profileRules"
        label-width="100px"
        class="profile-form"
      >
        <el-form-item label="用户名">
          <el-input v-model="profileForm.username" disabled />
        </el-form-item>

        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="profileForm.realName" placeholder="请输入真实姓名" />
        </el-form-item>

        <el-form-item label="角色">
          <el-tag :type="getRoleType(profileForm.role)">
            {{ getRoleName(profileForm.role) }}
          </el-tag>
        </el-form-item>

        <el-form-item label="手机号" prop="phone">
          <el-input v-model="profileForm.phone" placeholder="请输入手机号" />
        </el-form-item>

        <el-form-item label="账号状态">
          <el-tag :type="profileForm.status === 1 ? 'success' : 'danger'">
            {{ profileForm.status === 1 ? '正常' : '已禁用' }}
          </el-tag>
        </el-form-item>

        <el-form-item label="创建时间">
          <el-text>{{ formatDate(profileForm.createTime) }}</el-text>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleUpdateProfile" :loading="updating">
            <el-icon><Check /></el-icon>
            保存修改
          </el-button>
          <el-button @click="handleReset">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 修改密码卡片 -->
    <el-card class="password-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><Lock /></el-icon>
            修改密码
          </span>
        </div>
      </template>

      <el-form
        ref="passwordFormRef"
        :model="passwordForm"
        :rules="passwordRules"
        label-width="100px"
        class="password-form"
      >
        <el-form-item label="当前密码" prop="oldPassword">
          <el-input
            v-model="passwordForm.oldPassword"
            type="password"
            placeholder="请输入当前密码"
            show-password
          />
        </el-form-item>

        <el-form-item label="新密码" prop="newPassword">
          <el-input
            v-model="passwordForm.newPassword"
            type="password"
            placeholder="请输入新密码（至少6位）"
            show-password
          />
        </el-form-item>

        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input
            v-model="passwordForm.confirmPassword"
            type="password"
            placeholder="请再次输入新密码"
            show-password
          />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleChangePassword" :loading="changingPassword">
            <el-icon><Lock /></el-icon>
            修改密码
          </el-button>
          <el-button @click="handleResetPassword">
            <el-icon><Refresh /></el-icon>
            重置
          </el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Lock, Check, Refresh } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { updateUserInfo as updateUserInfoApi, changePassword as changePasswordApi } from '@/api/user'

const userStore = useUserStore()

// 个人信息表单
const profileFormRef = ref(null)
const updating = ref(false)

const profileForm = reactive({
  id: null,
  username: '',
  realName: '',
  role: '',
  phone: '',
  status: 1,
  createTime: ''
})

const profileRules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { min: 2, max: 20, message: '长度在 2 到 20 个字符', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '请输入正确的手机号', trigger: 'blur' }
  ]
}

// 密码修改表单
const passwordFormRef = ref(null)
const changingPassword = ref(false)

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 自定义验证规则：确认密码
const validateConfirmPassword = (rule, value, callback) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [
    { required: true, message: '请输入当前密码', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '长度在 6 到 20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

// 获取角色名称
const getRoleName = (role) => {
  const roleMap = {
    admin: '管理员',
    teacher: '教师',
    security: '安保人员'
  }
  return roleMap[role] || role
}

// 获取角色标签类型
const getRoleType = (role) => {
  const typeMap = {
    admin: 'danger',
    teacher: 'primary',
    security: 'warning'
  }
  return typeMap[role] || 'info'
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 初始化表单数据
const initFormData = () => {
  const userInfo = userStore.userInfo
  if (userInfo) {
    profileForm.id = userInfo.id || userInfo.userId
    profileForm.username = userInfo.username || ''
    profileForm.realName = userInfo.realName || ''
    profileForm.role = userInfo.role || ''
    profileForm.phone = userInfo.phone || ''
    profileForm.status = userInfo.status ?? 1
    profileForm.createTime = userInfo.createTime || ''
  }
}

// 更新个人信息
const handleUpdateProfile = async () => {
  if (!profileFormRef.value) return
  
  try {
    await profileFormRef.value.validate()
    
    updating.value = true
    
    // 调用后端API更新用户信息
    await updateUserInfoApi({
      id: profileForm.id,
      realName: profileForm.realName,
      phone: profileForm.phone
    })
    
    // 更新本地存储的用户信息
    userStore.updateUserInfo({
      realName: profileForm.realName,
      phone: profileForm.phone
    })
    
    ElMessage.success('个人信息更新成功')
  } catch (error) {
    if (error !== false) {
      console.error('更新个人信息失败:', error)
      ElMessage.error(error.message || '更新失败')
    }
  } finally {
    updating.value = false
  }
}

// 重置个人信息表单
const handleReset = () => {
  initFormData()
}

// 修改密码
const handleChangePassword = async () => {
  if (!passwordFormRef.value) return
  
  try {
    await passwordFormRef.value.validate()
    
    await ElMessageBox.confirm(
      '修改密码后需要重新登录，是否继续？',
      '确认修改',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
    
    changingPassword.value = true
    
    // 调用后端API修改密码
    await changePasswordApi({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    
    ElMessage.success('密码修改成功，请重新登录')
    
    // 清空密码表单
    handleResetPassword()
    
    // 执行登出
    setTimeout(() => {
      userStore.logout()
    }, 1500)
  } catch (error) {
    if (error !== false) {
      console.error('修改密码失败:', error)
      ElMessage.error(error.message || '修改失败')
    }
  } finally {
    changingPassword.value = false
  }
}

// 重置密码表单
const handleResetPassword = () => {
  passwordForm.oldPassword = ''
  passwordForm.newPassword = ''
  passwordForm.confirmPassword = ''
  if (passwordFormRef.value) {
    passwordFormRef.value.clearValidate()
  }
}

// 组件挂载时初始化数据
onMounted(() => {
  initFormData()
})
</script>

<style scoped>
.profile-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 20px;
}

.profile-card,
.password-card {
  margin-bottom: 24px;
  box-shadow: 0 2px 12px 0 rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  align-items: center;
  font-size: 18px;
  font-weight: 600;
}

.card-header .el-icon {
  margin-right: 8px;
  font-size: 20px;
}

.profile-form,
.password-form {
  max-width: 600px;
}

.el-form-item {
  margin-bottom: 22px;
}

.el-tag {
  font-size: 14px;
}
</style>
