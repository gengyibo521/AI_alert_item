package com.gengyibo.service.system;

import com.gengyibo.dao.vo.DashboardStatsVO;

/**
 * 监控看板服务
 */
public interface DashboardService {
    
    /**
     * 获取监控看板统计数据
     */
    DashboardStatsVO getDashboardStats();
}
