package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_student_face")
public class StudentFace {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String studentNo;
    
    private String studentName;
    
    private String faceId;
    
    private String entityId;
    
    private String dbName;
    
    private String photoPath;
    
    private String className;
    
    private Integer status;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
