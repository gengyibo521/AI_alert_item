package com.gengyibo.dao.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.springframework.web.multipart.MultipartFile;

@Data
@Schema(description = "音频上传请求")
public class AudioUploadDTO {
    
    @Schema(description = "设备编号", required = true)
    private String deviceCode;
    
    @Schema(description = "音频文件", required = true)
    private MultipartFile audioFile;
    
    @Schema(description = "录音时长(秒)")
    private Integer duration;
}