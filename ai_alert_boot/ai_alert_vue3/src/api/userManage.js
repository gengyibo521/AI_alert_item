import request from './request'

/**
 * 获取用户列表（分页+筛选）
 * @param {Object} params - 查询参数
 * @param {number} params.pageNum - 页码
 * @param {number} params.pageSize - 每页数量
 * @param {string} params.role - 角色筛选（teacher/security）
 * @param {number} params.status - 状态筛选（0-禁用，1-启用）
 */
export function getUserList(params) {
  return request({
    url: '/admin/user/list',
    method: 'get',
    params
  })
}

/**
 * 新增用户
 * @param {Object} data - 用户信息
 * @param {string} data.username - 用户名
 * @param {string} data.password - 密码
 * @param {string} data.realName - 真实姓名
 * @param {string} data.role - 角色（teacher/security）
 * @param {string} data.phone - 手机号
 */
export function addUser(data) {
  return request({
    url: '/admin/user/register',
    method: 'post',
    data
  })
}

/**
 * 编辑用户
 * @param {number} id - 用户ID
 * @param {Object} data - 用户信息
 * @param {string} data.realName - 真实姓名
 * @param {string} data.phone - 手机号
 * @param {number} data.status - 状态（0-禁用，1-启用）
 */
export function updateUser(id, data) {
  return request({
    url: `/admin/user/${id}`,
    method: 'put',
    data
  })
}

/**
 * 禁用用户
 * @param {number} id - 用户ID
 */
export function disableUser(id) {
  return request({
    url: `/admin/user/${id}`,
    method: 'delete'
  })
}

/**
 * 重置密码
 * @param {number} id - 用户ID
 * @param {string} newPassword - 新密码
 */
export function resetPassword(id, newPassword) {
  return request({
    url: `/admin/user/${id}/reset-password`,
    method: 'put',
    data: { newPassword }
  })
}
