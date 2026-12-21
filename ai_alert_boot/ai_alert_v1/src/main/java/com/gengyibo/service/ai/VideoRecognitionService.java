package com.gengyibo.service.ai;

import com.gengyibo.dao.vo.AiRecognitionVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 视频识别服务
 * 使用阿里云 DashScope qwen-vl 模型进行视频内容分析
 */
public interface VideoRecognitionService {
    
    /**
     * 识别视频中的霸凌行为
     * @param videoFile 视频文件
     * @return AI识别结果
     */
    AiRecognitionVO recognizeVideo(MultipartFile videoFile);
}
