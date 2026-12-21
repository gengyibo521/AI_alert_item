package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("alert_notification")
public class AlertNotification {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long eventId;
    
    private String eventNo;
    
    private Integer notifyType;
    
    private Long recipientId;
    
    private String recipientName;
    
    private String recipientRole;
    
    private Integer notifyStatus;
    
    private String notifyContent;
    
    private LocalDateTime sendTime;
    
    private LocalDateTime readTime;
    
    private LocalDateTime createTime;
}
