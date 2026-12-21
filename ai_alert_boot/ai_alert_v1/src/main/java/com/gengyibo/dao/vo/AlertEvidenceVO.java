package com.gengyibo.dao.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 预警证据VO
 */
@Data
public class AlertEvidenceVO {
    
    private Long id;
    private Long eventId;
    private Integer evidenceType;
    private String evidenceTypeName;
    private String filePath;
    private String fileName;
    private Long fileSize;
    private Integer duration;
    private LocalDateTime createTime;
}
