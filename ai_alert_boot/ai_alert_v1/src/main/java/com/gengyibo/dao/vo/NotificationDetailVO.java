package com.gengyibo.dao.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 通知详情VO
 */
@Data
public class NotificationDetailVO {
    
    private Long id;
    
    private Long eventId;
    
    private String eventNo;
    
    private Integer notifyType;
    
    private Long recipientId;
    
    private String recipientName;
    
    private String recipientRole;
    
    private Integer notifyStatus;
    
    private String notifyStatusName; // 状态名称
    
    private String notifyContent;
    
    private LocalDateTime sendTime;
    
    private LocalDateTime readTime;
    
    private LocalDateTime createTime;
    
    // 从notifyContent解析的字段（方便前端使用）
    private String location;        // 事发位置
    private Integer eventType;      // 事件类型
    private Integer severityLevel;  // 严重程度
    private BigDecimal aiConfidence; // AI置信度(0-1)
    private String aiReason;        // AI分析摘要
}
