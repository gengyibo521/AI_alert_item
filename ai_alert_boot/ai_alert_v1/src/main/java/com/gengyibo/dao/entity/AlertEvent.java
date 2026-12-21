package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("alert_event")
public class AlertEvent {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String eventNo;
    
    private Long deviceId;
    
    private String deviceCode;
    
    private String location;
    
    private Integer eventType;
    
    private Integer severityLevel;
    
    private BigDecimal aiConfidence;
    
    private String aiAnalysis;
    
    private Integer status;
    
    private Long handleUserId;
    
    private LocalDateTime handleTime;
    
    private String handleRemark;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
    
    private String involvedStudents;
    
    private String reportPath;
    
    private String gradingReason;
    
    private Integer faceRecognitionStatus;
    
    private Long faceConfirmUserId;
    
    private LocalDateTime faceConfirmTime;
}