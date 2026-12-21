import request from './request'

/**
 * 获取设备列表
 */
export function getDeviceList() {
  return request({
    url: '/device/list',
    method: 'get'
  })
}

/**
 * 获取在线设备列表（用于远程干预）
 */
export function getOnlineDevices() {
  return request({
    url: '/intervention/devices',
    method: 'get'
  })
}

/**
 * 添加设备
 * @param {Object} data - 设备信息
 */
export function addDevice(data) {
  return request({
    url: '/device/add',
    method: 'post',
    data
  })
}

/**
 * 更新设备信息
 * @param {number} id - 设备ID
 * @param {Object} data - 设备信息
 */
export function updateDevice(id, data) {
  return request({
    url: `/device/update/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除设备
 * @param {number} id - 设备ID
 */
export function deleteDevice(id) {
  return request({
    url: `/device/delete/${id}`,
    method: 'delete'
  })
}

/**
 * 更新设备状态
 * @param {number} id - 设备ID
 * @param {Object} data - 状态信息
 */
export function updateDeviceStatus(id, data) {
  return request({
    url: `/device/status/${id}`,
    method: 'put',
    data
  })
}
