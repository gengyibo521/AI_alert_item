import request from './request'

/**
 * 获取学生人脸列表
 * @param {Object} params - 查询参数
 */
export function getStudentFaceList(params) {
  return request({
    url: '/admin/student-face/list',
    method: 'get',
    params
  })
}

/**
 * 添加学生人脸信息
 * @param {Object} data - 学生信息
 * @param {string} data.studentNo - 学号
 * @param {string} data.studentName - 姓名
 * @param {string} data.className - 班级
 * @param {File} data.photo - 照片文件
 */
export function addStudentFace(data) {
  const formData = new FormData()
  formData.append('studentNo', data.studentNo)
  formData.append('studentName', data.studentName)
  formData.append('className', data.className || '')
  formData.append('photoFile', data.photo)
  
  return request({
    url: '/face/register',
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}

/**
 * 更新学生人脸信息
 * @param {number} id - 记录ID
 * @param {Object} data - 学生信息
 */
export function updateStudentFace(id, data) {
  return request({
    url: `/admin/student-face/${id}`,
    method: 'put',
    data
  })
}

/**
 * 删除学生人脸信息
 * @param {number} id - 记录ID
 */
export function deleteStudentFace(id) {
  return request({
    url: `/admin/student-face/${id}`,
    method: 'delete'
  })
}

/**
 * 获取学生详情
 * @param {number} id - 记录ID
 */
export function getStudentDetail(id) {
  return request({
    url: `/admin/student-face/${id}`,
    method: 'get'
  })
}

/**
 * 更新学生状态（启用/禁用）
 * @param {number} id - 记录ID
 * @param {number} status - 状态（0-禁用，1-启用）
 */
export function updateStudentStatus(id, status) {
  return request({
    url: `/admin/student-face/${id}/status`,
    method: 'put',
    params: { status }
  })
}

/**
 * 更新学生人脸照片
 * @param {number} id - 记录ID
 * @param {File} photo - 照片文件
 */
export function updateStudentPhoto(id, photo) {
  const formData = new FormData()
  formData.append('photoFile', photo)
  
  return request({
    url: `/admin/student-face/${id}/photo`,
    method: 'post',
    data: formData,
    headers: {
      'Content-Type': 'multipart/form-data'
    }
  })
}
