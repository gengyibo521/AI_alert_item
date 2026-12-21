/**
 * 事件类型枚举
 */
export const EVENT_TYPE = {
  VOICE_BULLYING: 1,    // 语音霸凌
  PHYSICAL_CONFLICT: 2, // 肢体冲突
  OTHER: 3              // 其他
}

/**
 * 事件类型名称映射
 */
export const EVENT_TYPE_NAMES = {
  1: '语音霸凌',
  2: '肢体冲突',
  3: '其他'
}

/**
 * 严重程度枚举
 */
export const SEVERITY_LEVEL = {
  LOW: 1,    // 低
  MEDIUM: 2, // 中
  HIGH: 3    // 高
}

/**
 * 严重程度名称映射
 */
export const SEVERITY_LEVEL_NAMES = {
  1: '低',
  2: '中',
  3: '高'
}

/**
 * 严重程度颜色映射（用于前端显示）
 */
export const SEVERITY_LEVEL_COLORS = {
  1: '#67c23a',  // 绿色 - 低
  2: '#e6a23c',  // 橙色 - 中
  3: '#f56c6c'   // 红色 - 高
}

/**
 * 处理状态枚举
 */
export const ALERT_STATUS = {
  UNHANDLED: 0,   // 未处理
  HANDLING: 1,    // 处理中
  HANDLED: 2,     // 已处理
  FALSE_ALARM: 3  // 误报
}

/**
 * 处理状态名称映射
 */
export const ALERT_STATUS_NAMES = {
  0: '未处理',
  1: '处理中',
  2: '已处理',
  3: '误报'
}

/**
 * 处理状态颜色映射
 */
export const ALERT_STATUS_COLORS = {
  0: '#f56c6c',  // 红色 - 未处理
  1: '#e6a23c',  // 橙色 - 处理中
  2: '#67c23a',  // 绿色 - 已处理
  3: '#909399'   // 灰色 - 误报
}

/**
 * 证据类型枚举
 */
export const EVIDENCE_TYPE = {
  AUDIO: 1,   // 音频
  VIDEO: 2,   // 视频
  SCREENSHOT: 3 // 截图
}

/**
 * 证据类型名称映射
 */
export const EVIDENCE_TYPE_NAMES = {
  1: '音频',
  2: '视频',
  3: '截图'
}

/**
 * 设备类型枚举
 */
export const DEVICE_TYPE = {
  MICROPHONE: 1,  // 麦克风
  CAMERA: 2,      // 摄像头
  ALL_IN_ONE: 3   // 一体机
}

/**
 * 设备类型名称映射
 */
export const DEVICE_TYPE_NAMES = {
  1: '麦克风',
  2: '摄像头',
  3: '一体机'
}

/**
 * 设备状态枚举
 */
export const DEVICE_STATUS = {
  OFFLINE: 0,  // 离线
  ONLINE: 1    // 在线
}

/**
 * 设备状态名称映射
 */
export const DEVICE_STATUS_NAMES = {
  0: '离线',
  1: '在线'
}

/**
 * 用户角色枚举
 */
export const USER_ROLE = {
  ADMIN: 'admin',      // 管理员
  TEACHER: 'teacher',  // 教师
  SECURITY: 'security' // 安保
}

/**
 * 用户角色名称映射
 */
export const USER_ROLE_NAMES = {
  admin: '管理员',
  teacher: '教师',
  security: '安保人员'
}

/**
 * 通知类型枚举
 */
export const NOTIFY_TYPE = {
  WEBSOCKET: 1,  // WebSocket推送
  SMS: 2,        // 短信
  EMAIL: 3       // 邮件
}

/**
 * 通知类型名称映射
 */
export const NOTIFY_TYPE_NAMES = {
  1: 'WebSocket推送',
  2: '短信',
  3: '邮件'
}

/**
 * 通知状态枚举
 */
export const NOTIFY_STATUS = {
  PENDING: 0,     // 待发送
  SENT: 1,        // 已发送
  FAILED: 2,      // 发送失败
  READ: 3         // 已读
}

/**
 * 通知状态名称映射
 */
export const NOTIFY_STATUS_NAMES = {
  0: '待发送',
  1: '已发送',
  2: '发送失败',
  3: '已读'
}

/**
 * 干预类型枚举
 */
export const INTERVENTION_TYPE = {
  VOICE: 1,        // 语音喊话
  WARNING_SOUND: 2 // 预设警告音
}

/**
 * 干预类型名称映射
 */
export const INTERVENTION_TYPE_NAMES = {
  1: '语音喊话',
  2: '预设警告音'
}
