package com.gengyibo.service.system;

import com.gengyibo.dao.vo.WorkbenchStatsVO;

/**
 * 个人工作台服务
 */
public interface WorkbenchService {
    
    /**
     * 获取个人工作台统计数据
     * @param userId 用户ID
     */
    WorkbenchStatsVO getWorkbenchStats(Long userId);
}
