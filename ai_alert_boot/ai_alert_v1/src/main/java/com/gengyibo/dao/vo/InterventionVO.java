package com.gengyibo.dao.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "远程干预结果")
public class InterventionVO {
    
    @Schema(description = "干预记录ID")
    private Long interventionId;
    
    @Schema(description = "状态：0-失败，1-成功，2-进行中")
    private Integer status;
    
    @Schema(description = "消息提示")
    private String message;
}
