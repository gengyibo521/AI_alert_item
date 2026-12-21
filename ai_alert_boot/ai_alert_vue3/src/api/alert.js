import request from './request'
import axios from 'axios'

const apiBaseUrl = import.meta.env.VITE_API_BASE_URL || '/api'

/**
 * 获取预警事件列表（分页+筛选）
 * @param {Object} params - 查询参数
 * @param {number} params.pageNum - 页码
 * @param {number} params.pageSize - 每页数量
 * @param {string} params.startTime - 开始时间
 * @param {string} params.endTime - 结束时间
 * @param {number} params.severityLevel - 严重程度
 * @param {number} params.status - 处理状态
 * @param {string} params.location - 位置
 */
export function getAlertList(params) {
  return request({
    url: '/alert/event/list',
    method: 'get',
    params
  })
}

/**
 * 获取预警事件详情
 * @param {number} id - 事件ID
 */
export function getAlertDetail(id) {
  return request({
    url: `/alert/event/${id}`,
    method: 'get'
  })
}

/**
 * 更新事件处理状态
 * @param {number} id - 事件ID
 * @param {Object} data - 处理数据
 * @param {number} data.status - 处理状态
 * @param {string} data.handleRemark - 处理备注
 */
export function handleAlertEvent(id, data) {
  return request({
    url: `/alert/event/${id}/handle`,
    method: 'put',
    data
  })
}

/**
 * 确认人脸识别结果
 * @param {number} id - 事件ID
 * @param {Object} data - 确认数据
 * @param {number} data.confirmType - 确认类型：1-确认，2-否认
 */
export function confirmFaceRecognition(id, data) {
  return request({
    url: `/alert/event/${id}/face/confirm`,
    method: 'put',
    data
  })
}

/**
 * 下载PDF报告
 * @param {number} id - 事件ID
 */
export async function downloadReport(id) {
  // 直接使用axios实例，避免响应拦截器的JSON解析
  const token = localStorage.getItem('token')
  const response = await axios({
    url: `${apiBaseUrl}/alert/report/${id}`,
    method: 'get',
    responseType: 'blob',
    headers: {
      'Authorization': token ? `Bearer ${token}` : ''
    }
  })
  return response.data
}

/**
 * 获取证据文件预览URL
 * @param {number} evidenceId - 证据ID
 */
export function getEvidencePreviewUrl(evidenceId) {
  return `${import.meta.env.VITE_API_BASE_URL || '/api'}/file/preview/${evidenceId}`
}
