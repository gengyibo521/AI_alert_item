package com.gengyibo.dao.vo;

import com.gengyibo.dao.entity.AlertEvent;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 个人工作台统计VO
 */
@Data
@Schema(description = "个人工作台统计数据")
public class WorkbenchStatsVO {
    
    @Schema(description = "今日收到的预警数")
    private Long todayReceivedCount;
    
    @Schema(description = "今日处理的预警数")
    private Long todayHandledCount;
    
    @Schema(description = "今日发起的干预次数")
    private Long todayInterventionCount;
    
    @Schema(description = "待处理的高优先级预警列表")
    private java.util.List<AlertEvent> pendingHighPriorityAlerts;
}
