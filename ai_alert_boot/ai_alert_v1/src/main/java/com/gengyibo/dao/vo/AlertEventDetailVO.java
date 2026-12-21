package com.gengyibo.dao.vo;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 预警事件详情VO
 */
@Data
public class AlertEventDetailVO {
    
    // 基本信息
    private Long id;
    private String eventNo;
    private Long deviceId;
    private String deviceCode;
    private String location;
    private Integer eventType;
    private String eventTypeName;
    private Integer severityLevel;
    private String severityLevelName;
    private BigDecimal aiConfidence;
    private String aiAnalysis;
    private Integer status;
    private String statusName;
    private Long handleUserId;
    private String handleUserName;
    private LocalDateTime handleTime;
    private String handleRemark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private String gradingReason;
    private Integer faceRecognitionStatus; // 人脸识别状态：0-待确认，1-已确认，2-已否认
    
    // 证据文件列表
    private List<AlertEvidenceVO> evidences;
    
    // 涉事学生列表（解析后的）
    private List<Map<String, Object>> involvedStudentList;
    
    // 报告路径
    private String reportPath;
}
