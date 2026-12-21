package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("alert_intervention")
public class AlertIntervention {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long eventId;
    
    private Long deviceId;
    
    private String deviceCode;
    
    private Long operatorId;
    
    private String operatorName;
    
    private Integer interventionType;
    
    private String audioFilePath;
    
    private Integer duration;
    
    private Integer status;
    
    private LocalDateTime createTime;
}
