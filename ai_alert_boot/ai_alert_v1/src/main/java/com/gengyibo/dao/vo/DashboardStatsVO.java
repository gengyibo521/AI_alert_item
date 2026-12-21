package com.gengyibo.dao.vo;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 监控看板统计VO
 */
@Data
public class DashboardStatsVO {
    
    // 今日预警总数
    private Long todayTotal;
    
    // 未处理预警数
    private Long unhandledCount;
    
    // 已处理预警数
    private Long handledCount;
    
    // 高严重程度预警数
    private Long highSeverityCount;
    
    // 在线设备数量
    private Long onlineDeviceCount;
    
    // 离线设备数量
    private Long offlineDeviceCount;
    
    // 近7天预警趋势（日期 -> 数量）
    private List<Map<String, Object>> last7DaysTrend;
}
