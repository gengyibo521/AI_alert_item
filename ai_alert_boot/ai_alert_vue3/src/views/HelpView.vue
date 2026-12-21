<template>
  <div class="help-container">
    <el-page-header @back="handleBack" title="返回">
      <template #content>
        <span class="page-title">帮助文档</span>
      </template>
    </el-page-header>

    <el-card class="help-card">
      <template #header>
        <div class="card-header">
          <span>
            <el-icon><QuestionFilled /></el-icon>
            {{ systemInfo.systemName || '校园AI预警系统' }}使用指南
          </span>
        </div>
      </template>

      <el-collapse v-model="activeNames">
        <el-collapse-item title="系统介绍" name="1">
          <p>{{ systemInfo.description || '校园AI预警系统是基于人工智能技术的实时监测平台，主要用于检测和预防校园霸凌事件。' }}</p>
          <ul>
            <li>实时音频/视频分析</li>
            <li>智能预警生成</li>
            <li>远程语音干预</li>
            <li>证据自动留存</li>
            <li>多维度数据统计</li>
          </ul>
        </el-collapse-item>

        <el-collapse-item title="主要功能模块" name="2">
          <h4>1. 预警事件管理</h4>
          <p>查看和管理所有预警事件，包括事件详情、处理状态等。</p>
          
          <h4>2. 监控看板</h4>
          <p>实时展示系统运行状态、预警统计和设备在线情况。</p>
          
          <h4>3. 远程干预</h4>
          <p>教师或安保人员可通过系统进行远程语音喊话，及时制止不当行为。</p>
          
          <h4>4. 设备管理</h4>
          <p>管理系统中的硬件设备（麦克风、摄像头、一体机）。</p>
          
          <h4>5. 学生人脸库</h4>
          <p>维护学生人脸信息，用于AI识别和身份确认。</p>
          
          <h4>6. 通知中心</h4>
          <p>接收和查看系统推送的预警通知。</p>
        </el-collapse-item>

        <el-collapse-item title="如何使用" name="3">
          <h4>登录系统</h4>
          <p>使用分配的用户名和密码登录系统。不同角色具有不同的权限：</p>
          <ul>
            <li><strong>管理员</strong>：拥有全部权限，可管理设备、用户等</li>
            <li><strong>教师</strong>：可查看预警、进行远程干预</li>
            <li><strong>安保人员</strong>：可查看预警、进行远程干预</li>
          </ul>

          <h4>查看预警</h4>
          <p>在"预警事件"页面可以查看所有预警事件列表，点击查看详情。</p>

          <h4>远程干预</h4>
          <ol>
            <li>进入"远程干预"页面</li>
            <li>选择目标设备</li>
            <li>点击"开始录音"进行语音喊话</li>
            <li>点击"发送"将音频发送到设备端播放</li>
          </ol>
        </el-collapse-item>

        <el-collapse-item title="常见问题" name="4">
          <h4>Q: 为什么收不到预警通知？</h4>
          <p>A: 请检查WebSocket连接是否正常，以及通知设置是否正确。</p>

          <h4>Q: 远程干预时没有声音？</h4>
          <p>A: 请检查设备是否在线，浏览器是否允许麦克风权限。</p>

          <h4>Q: 如何导出预警报告？</h4>
          <p>A: 在预警详情页面点击"生成并下载报告"按钮即可。</p>

          <h4>Q: 设备显示离线怎么办？</h4>
          <p>A: 请联系技术人员检查设备网络连接和电源状态。</p>
        </el-collapse-item>

        <el-collapse-item title="技术支持" name="5">
          <p>如有其他问题，请联系技术支持团队：</p>
          <ul>
            <li>邮箱：{{ systemInfo.support?.email || 'support@school-alert.com' }}</li>
            <li>电话：{{ systemInfo.support?.phone || '400-XXX-XXXX' }}</li>
            <li>工作时间：{{ systemInfo.support?.workTime || '周一至周五 9:00-18:00' }}</li>
          </ul>
        </el-collapse-item>
      </el-collapse>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { QuestionFilled } from '@element-plus/icons-vue'
import request from '@/api/request'

const router = useRouter()
const activeNames = ref(['1'])
const systemInfo = ref({})

// 获取系统帮助信息
const fetchSystemInfo = async () => {
  try {
    const res = await request({
      url: '/help/info',
      method: 'get'
    })
    systemInfo.value = res || {}
  } catch (error) {
    console.error('获取系统帮助信息失败:', error)
  }
}

onMounted(() => {
  fetchSystemInfo()
})

const handleBack = () => {
  router.back()
}
</script>

<style scoped>
.help-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.help-card {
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
}

.page-title {
  font-size: 18px;
  font-weight: 600;
}

.el-collapse-item__content {
  padding: 15px;
  line-height: 1.8;
}

.el-collapse-item__content h4 {
  margin-top: 15px;
  margin-bottom: 10px;
  color: #409eff;
}

.el-collapse-item__content ul,
.el-collapse-item__content ol {
  margin-left: 20px;
  margin-top: 10px;
}

.el-collapse-item__content li {
  margin: 5px 0;
}
</style>
