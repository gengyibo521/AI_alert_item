package com.gengyibo.service.impl;

import com.gengyibo.dao.dto.AudioUploadDTO;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.gengyibo.service.ai.AiRecognitionService;
import com.gengyibo.service.ai.AsrService;
import com.gengyibo.service.ai.LlmService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * AI识别服务实现类
 * 采用两步走架构：ASR语音转文字 + LLM语义分析
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiRecognitionServiceImpl implements AiRecognitionService {

    private final AsrService asrService;
    private final LlmService llmService;

    @Override
    public AiRecognitionVO recognizeAudio(AudioUploadDTO uploadDTO) {
        try {
            log.info("开始AI识别流程，设备: {}", uploadDTO.getDeviceCode());
            
            // 步骤1: ASR语音转文字
            String text = asrService.recognize(uploadDTO.getAudioFile());
            log.info("ASR识别结果: {}", text);
            
            // 如果识别结果为空，返回正常结果
            if (text == null || text.trim().isEmpty()) {
                log.warn("ASR识别结果为空");
                return createNormalResult("未识别到有效语音");
            }
            
            // 步骤2: LLM语义分析
            AiRecognitionVO result = llmService.analyze(text);
            result.setTranscription(text); // 设置转录文本用于后续分级
            
            log.info("AI识别完成，是否霸凌: {}, 原因: {}", 
                    result.getIsBullying(), result.getReason());
            
            return result;
            
        } catch (Exception e) {
            log.error("AI识别失败，设备: {}", uploadDTO.getDeviceCode(), e);
            // 降级处理：返回正常结果，避免影响业务流程
            return createNormalResult("AI识别服务异常: " + e.getMessage());
        }
    }

    /**
     * 创建正常结果（未检测到霸凌）
     */
    private AiRecognitionVO createNormalResult(String reason) {
        AiRecognitionVO result = new AiRecognitionVO();
        result.setIsBullying(false);
        result.setConfidence(java.math.BigDecimal.ZERO);
        result.setEventType(null);
        result.setSeverityLevel(null);
        result.setReason(reason != null ? reason : "正常环境声音，未检测到异常");
        return result;
    }
}