package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("alert_evidence")
public class AlertEvidence {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long eventId;
    
    private Integer evidenceType;
    
    private String filePath;
    
    private String fileName;
    
    private Long fileSize;
    
    private Integer duration;
    
    private LocalDateTime createTime;
}