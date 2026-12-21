import request from './request'

/**
 * 获取通知列表
 * @param {Object} params - 查询参数
 */
export function getNotificationList(params) {
  return request({
    url: '/notification/list',
    method: 'get',
    params
  })
}

/**
 * 标记通知为已读
 * @param {number} id - 通知ID
 */
export function markNotificationAsRead(id) {
  return request({
    url: `/notification/${id}/read`,
    method: 'post'
  })
}

/**
 * 批量标记通知为已读
 * @param {Array} ids - 通知ID数组
 */
export function batchMarkNotificationsAsRead(ids) {
  return request({
    url: '/notification/batch-read',
    method: 'post',
    data: ids
  })
}

/**
 * 获取未读通知数量
 */
export function getUnreadNotificationCount() {
  return request({
    url: '/notification/unread/count',
    method: 'get'
  })
}

/**
 * 获取通知详情
 * @param {number} id - 通知ID
 */
export function getNotificationDetail(id) {
  return request({
    url: `/notification/${id}/detail`,
    method: 'get'
  })
}
