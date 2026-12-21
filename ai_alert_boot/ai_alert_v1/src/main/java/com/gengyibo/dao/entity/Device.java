package com.gengyibo.dao.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("sys_device")
public class Device {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private String deviceCode;
    
    private String deviceName;
    
    private Integer deviceType;
    
    private String location;
    
    private Integer status;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
