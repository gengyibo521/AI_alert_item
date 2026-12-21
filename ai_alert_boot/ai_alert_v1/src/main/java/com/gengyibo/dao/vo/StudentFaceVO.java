package com.gengyibo.dao.vo;

import lombok.Data;
import java.time.LocalDateTime;

/**
 * 学生人脸信息VO
 */
@Data
public class StudentFaceVO {
    
    private Long id;
    
    private String studentNo;
    
    private String studentName;
    
    private String className;
    
    private Integer status;
    
    private String statusText;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
