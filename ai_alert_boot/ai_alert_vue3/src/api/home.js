import request from './request'

/**
 * 获取首页统计数据
 */
export function getHomeStats() {
  return request({
    url: '/dashboard/stats',
    method: 'get'
  })
}

/**
 * 获取个人工作台统计数据（教师/安保人员）
 */
export function getWorkbenchStats() {
  return request({
    url: '/workbench/stats',
    method: 'get'
  })
}
