/**
 * 本地存储工具
 */
export const storage = {
  /**
   * 设置存储项
   * @param {string} key - 键名
   * @param {*} value - 值
   */
  set(key, value) {
    try {
      // 对于字符串类型（如token），直接存储，避免JSON.stringify添加引号
      if (typeof value === 'string') {
        localStorage.setItem(key, value)
      } else {
        const str = JSON.stringify(value)
        localStorage.setItem(key, str)
      }
    } catch (e) {
      console.error('存储失败:', e)
    }
  },

  /**
   * 获取存储项
   * @param {string} key - 键名
   * @returns {*} 值
   */
  get(key) {
    try {
      const str = localStorage.getItem(key)
      if (!str) return null
      
      // 尝试解析JSON，如果失败则直接返回字符串（适用于token等简单字符串）
      try {
        return JSON.parse(str)
      } catch {
        return str
      }
    } catch (e) {
      console.error('读取失败:', e)
      return null
    }
  },

  /**
   * 删除存储项
   * @param {string} key - 键名
   */
  remove(key) {
    localStorage.removeItem(key)
  },

  /**
   * 清空所有存储
   */
  clear() {
    localStorage.clear()
  }
}
