import request from './request'

/**
 * 获取监控看板统计数据
 */
export function getDashboardStats() {
  return request({
    url: '/dashboard/stats',
    method: 'get'
  })
}

/**
 * 获取事件趋势数据
 * @param {Object} params - 查询参数
 * @param {string} params.startTime - 开始时间
 * @param {string} params.endTime - 结束时间
 */
export function getEventTrend(params) {
  return request({
    url: '/dashboard/event-trend',
    method: 'get',
    params
  })
}

/**
 * 获取设备状态统计
 */
export function getDeviceStatusStats() {
  return request({
    url: '/dashboard/device-status',
    method: 'get'
  })
}

/**
 * 获取事件类型分布
 */
export function getEventTypeDistribution() {
  return request({
    url: '/dashboard/event-type-distribution',
    method: 'get'
  })
}

/**
 * 获取严重程度分布
 */
export function getSeverityDistribution() {
  return request({
    url: '/dashboard/severity-distribution',
    method: 'get'
  })
}

/**
 * 获取实时预警列表
 * @param {Object} params - 分页参数
 * @param {number} params.pageNum - 页码
 * @param {number} params.pageSize - 每页数量
 */
export function getRecentAlerts(params) {
  return request({
    url: '/dashboard/alerts',
    method: 'get',
    params
  })
}

/**
 * 获取未处理预警列表
 */
export function getUnhandledAlerts() {
  return request({
    url: '/dashboard/alerts/unhandled',
    method: 'get'
  })
}
