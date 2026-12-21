import request from './request'

/**
 * 发起语音干预
 * @param {Object} data - 干预数据
 * @param {number} data.deviceId - 设备ID
 * @param {string} data.deviceCode - 设备编号
 * @param {number} data.eventId - 事件ID（可选）
 * @param {File} data.audioFile - 音频文件
 * @param {number} data.duration - 时长（秒）
 */
export function startVoiceIntervention(data) {
  const formData = new FormData()
  formData.append('deviceId', data.deviceId)
  formData.append('deviceCode', data.deviceCode)
  if (data.eventId) {
    formData.append('eventId', data.eventId)
  }
  formData.append('audioFile', data.audioFile)
  if (data.duration) {
    formData.append('duration', data.duration)
  }
  
  return request({
    url: '/intervention/voice',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 获取干预历史记录
 * @param {Object} params - 查询参数
 * @param {number} params.pageNum - 页码
 * @param {number} params.pageSize - 每页数量
 * @param {string} params.startTime - 开始时间
 * @param {string} params.endTime - 结束时间
 * @param {string} params.deviceCode - 设备编号
 * @param {number} params.status - 状态
 */
export function getInterventionHistory(params) {
  return request({
    url: '/intervention/list',
    method: 'get',
    params
  })
}
