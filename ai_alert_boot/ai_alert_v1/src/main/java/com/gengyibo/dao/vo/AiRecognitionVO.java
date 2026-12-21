package com.gengyibo.dao.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import java.math.BigDecimal;

@Data
@Schema(description = "AI识别结果")
public class AiRecognitionVO {
    
    @Schema(description = "是否为霸凌事件")
    private Boolean isBullying;
    
    @Schema(description = "置信度(0-1)")
    private BigDecimal confidence;
    
    @Schema(description = "事件类型：1-语音霸凌，2-肢体冲突，3-其他")
    private Integer eventType;
    
    @Schema(description = "严重程度：1-低，2-中，3-高")
    private Integer severityLevel;
    
    @Schema(description = "分析原因")
    private String reason;
    
    @Schema(description = "语音转录文本")
    private String transcription;
}