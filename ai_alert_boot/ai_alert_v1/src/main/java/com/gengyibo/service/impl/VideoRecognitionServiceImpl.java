package com.gengyibo.service.impl;

import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversation;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationParam;
import com.alibaba.dashscope.aigc.multimodalconversation.MultiModalConversationResult;
import com.alibaba.dashscope.common.MultiModalMessage;
import com.alibaba.dashscope.common.Role;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.gengyibo.service.ai.FaceRecognitionService;
import com.gengyibo.service.ai.VideoRecognitionService;
import com.gengyibo.utils.FFmpegUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 视频识别服务实现类
 * 流程：视频 -> FFmpeg提取关键帧 -> 上传OSS -> 调用人脸识别API -> 返回结果
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VideoRecognitionServiceImpl implements VideoRecognitionService {

    private final FFmpegUtils ffmpegUtils;
    private final FaceRecognitionService faceRecognitionService;

    @Value("${dashscope.api-key}")
    private String apiKey;

    @Value("${dashscope.vl-model:qwen-vl-max}")
    private String vlModel;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public AiRecognitionVO recognizeVideo(MultipartFile videoFile) {
        File tempVideo = null;
        List<String> extractedFrames = null;
        try {
            log.info("开始视频识别流程，文件名: {}, 大小: {} bytes", 
                    videoFile.getOriginalFilename(), videoFile.getSize());
            
            // 1. 保存临时视频文件
            tempVideo = saveTempFile(videoFile);
            log.info("临时视频文件创建成功: {}", tempVideo.getAbsolutePath());
            
            // 2. 使用 FFmpeg 提取关键帧
            String frameDir = System.getProperty("java.io.tmpdir") + "/frames_" + UUID.randomUUID();
            extractedFrames = ffmpegUtils.extractKeyFrames(tempVideo.getAbsolutePath(), frameDir, 5);
            
            // 3. 对关键帧进行人脸识别和分析
            if (extractedFrames == null || extractedFrames.isEmpty()) {
                log.error("未能提取到关键帧，无法进行视频分析");
                return createErrorResult("视频格式不支持或无法提取关键帧");
            }
            
            log.info("成功提取 {} 张关键帧，开始 AI 分析", extractedFrames.size());
            
            // 4. 分析所有关键帧，综合判断
            AiRecognitionVO result = analyzeKeyFrames(extractedFrames);
            
            log.info("视频识别完成，是否霸凌: {}, 置信度: {}", 
                    result.getIsBullying(), result.getConfidence());
            
            return result;
            
        } catch (Exception e) {
            log.error("视频识别失败", e);
            return createErrorResult(e.getMessage());
        } finally {
            // 清理临时文件
            if (tempVideo != null && tempVideo.exists()) {
                tempVideo.delete();
            }
            if (extractedFrames != null) {
                ffmpegUtils.cleanupFrames(extractedFrames);
                // 删除临时目录
                try {
                    Files.deleteIfExists(Paths.get(extractedFrames.get(0)).getParent());
                } catch (Exception e) {
                    log.warn("删除临时目录失败", e);
                }
            }
        }
    }

    /**
     * 保存临时文件
     */
    private File saveTempFile(MultipartFile videoFile) throws Exception {
        String originalFilename = videoFile.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".") 
                ? originalFilename.substring(originalFilename.lastIndexOf(".")) 
                : ".mp4";
        
        String tempFileName = UUID.randomUUID().toString() + extension;
        Path tempPath = Paths.get(System.getProperty("java.io.tmpdir"), tempFileName);
        
        Files.write(tempPath, videoFile.getBytes());
        return tempPath.toFile();
    }

    /**
     * 分析多张关键帧，综合判断是否存在霸凌行为
     */
    private AiRecognitionVO analyzeKeyFrames(List<String> framePaths) {
        try {
            List<AiRecognitionVO> results = new ArrayList<>();
            
            // 分析每张关键帧
            for (int i = 0; i < framePaths.size(); i++) {
                String framePath = framePaths.get(i);
                log.info("分析第 {}/{} 张关键帧: {}", i + 1, framePaths.size(), framePath);
                
                File frameFile = new File(framePath);
                if (!frameFile.exists()) {
                    log.warn("关键帧文件不存在，跳过: {}", framePath);
                    continue;
                }
                
                try {
                    AiRecognitionVO frameResult = callDashScopeVLWithImage(frameFile);
                    results.add(frameResult);
                } catch (Exception e) {
                    log.error("分析关键帧失败: {}", framePath, e);
                }
            }
            
            if (results.isEmpty()) {
                return createErrorResult("所有关键帧分析失败");
            }
            
            // 综合多帧结果，取最严重的情况
            return aggregateResults(results);
            
        } catch (Exception e) {
            log.error("分析关键帧失败", e);
            return createErrorResult("关键帧分析失败: " + e.getMessage());
        }
    }

    /**
     * 综合多帧分析结果，取最严重的情况
     */
    private AiRecognitionVO aggregateResults(List<AiRecognitionVO> results) {
        // 如果有任何一帧检测到霸凌，则判定为霸凌
        AiRecognitionVO mostSevere = results.stream()
                .filter(r -> r.getIsBullying() != null && r.getIsBullying())
                .max(Comparator.comparing(r -> r.getSeverityLevel() != null ? r.getSeverityLevel() : 0))
                .orElse(null);
        
        if (mostSevere != null) {
            log.info("检测到霸凌行为，采用最严重帧的结果");
            return mostSevere;
        }
        
        // 如果没有检测到霸凌，返回置信度最高的正常结果
        AiRecognitionVO highestConfidence = results.stream()
                .max(Comparator.comparing(r -> r.getConfidence() != null ? r.getConfidence().doubleValue() : 0.0))
                .orElse(createDefaultResult());
        
        log.info("未检测到霸凌行为，采用最高置信度结果");
        return highestConfidence;
    }

    /**
     * 调用 DashScope VL API 进行图片分析
     */
    private AiRecognitionVO callDashScopeVLWithImage(File imageFile) {
        try {
            log.info("开始调用DashScope VL API分析图片，模型: {}, 文件: {}", vlModel, imageFile.getAbsolutePath());
            
            // 构建 Prompt
            String prompt = buildBullyingDetectionPrompt();
            
            // 构建消息内容 - 使用可变的 HashMap
            List<Map<String, Object>> contentList = new ArrayList<>();
            
            // 添加图片（注意：使用 "image" 而不是 "video"）
            Map<String, Object> imageMap = new HashMap<>();
            imageMap.put("image", imageFile.getAbsolutePath());
            contentList.add(imageMap);
            
            // 添加文本
            Map<String, Object> textMap = new HashMap<>();
            textMap.put("text", prompt);
            contentList.add(textMap);
            
            // 构建消息
            MultiModalMessage userMessage = MultiModalMessage.builder()
                    .role(Role.USER.getValue())
                    .content(contentList)
                    .build();
            
            // 构建请求参数
            MultiModalConversationParam param = MultiModalConversationParam.builder()
                    .apiKey(apiKey)
                    .model(vlModel)
                    .messages(Collections.singletonList(userMessage))
                    .build();
            
            // 调用API
            MultiModalConversation conversation = new MultiModalConversation();
            MultiModalConversationResult result = conversation.call(param);
            
            // 解析返回结果
            String responseContent = result.getOutput().getChoices().get(0).getMessage().getContent().get(0).get("text").toString();
            log.info("DashScope VL原始响应: {}", responseContent);
            
            // 解析JSON响应
            AiRecognitionVO aiResult = parseVLResponse(responseContent);
            
            log.info("DashScope VL调用成功");
            return aiResult;
            
        } catch (Exception e) {
            log.error("DashScope VL API调用失败", e);
            throw new RuntimeException("VL API调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建霸凌检测Prompt
     */
    private String buildBullyingDetectionPrompt() {
        return "你是一个校园霸凌检测专家。请分析这个视频中是否包含校园霸凌行为（如肢体冲突、推搡、殴打、围堵、欺凌等）。\n\n" +
               "请以严格的JSON格式返回分析结果，不要包含任何其他文字或markdown标记。JSON格式如下：\n" +
               "{\n" +
               "  \"isBullying\": true或false,\n" +
               "  \"confidence\": 0.0到1.0之间的数字（表示置信度）,\n" +
               "  \"severityLevel\": 1-3之间的整数（1-低，2-中，3-高），如果不是霸凌则为null,\n" +
               "  \"reason\": \"简要说明判断原因\"\n" +
               "}\n\n" +
               "示例1（霸凌情况）：\n" +
               "{\"isBullying\": true, \"confidence\": 0.95, \"severityLevel\": 3, \"reason\": \"检测到多人围殴一名学生，存在明显肢体暴力\"}\n\n" +
               "示例2（正常情况）：\n" +
               "{\"isBullying\": false, \"confidence\": 0.90, \"severityLevel\": null, \"reason\": \"学生在正常活动，未检测到异常行为\"}";
    }

    /**
     * 解析VL返回的JSON响应
     */
    private AiRecognitionVO parseVLResponse(String jsonResponse) {
        try {
            // 清理响应，提取JSON部分
            String cleanJson = jsonResponse.trim();
            
            // 如果响应包含markdown代码块标记，提取其中的JSON
            if (cleanJson.contains("```json")) {
                int start = cleanJson.indexOf("```json") + 7;
                int end = cleanJson.indexOf("```", start);
                if (end > start) {
                    cleanJson = cleanJson.substring(start, end).trim();
                }
            } else if (cleanJson.contains("```")) {
                int start = cleanJson.indexOf("```") + 3;
                int end = cleanJson.lastIndexOf("```");
                if (end > start) {
                    cleanJson = cleanJson.substring(start, end).trim();
                }
            }
            
            log.debug("清理后的JSON: {}", cleanJson);
            
            // 解析JSON
            JsonNode jsonNode = objectMapper.readTree(cleanJson);
            
            AiRecognitionVO result = new AiRecognitionVO();
            
            // 解析 isBullying
            if (jsonNode.has("isBullying")) {
                result.setIsBullying(jsonNode.get("isBullying").asBoolean());
            }
            
            // 解析 confidence
            if (jsonNode.has("confidence")) {
                result.setConfidence(new java.math.BigDecimal(jsonNode.get("confidence").asDouble()));
            }
            
            // 解析 severityLevel
            if (jsonNode.has("severityLevel") && !jsonNode.get("severityLevel").isNull()) {
                result.setSeverityLevel(jsonNode.get("severityLevel").asInt());
            }
            
            // 解析 reason
            if (jsonNode.has("reason")) {
                result.setReason(jsonNode.get("reason").asText());
            }
            
            // 如果是霸凌事件，设置事件类型
            if (result.getIsBullying()) {
                result.setEventType(2); // 2-肢体冲突
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("解析VL响应失败，原始响应: {}", jsonResponse, e);
            return createDefaultResult();
        }
    }

    /**
     * 创建错误结果
     */
    private AiRecognitionVO createErrorResult(String errorMessage) {
        AiRecognitionVO result = new AiRecognitionVO();
        result.setIsBullying(false);
        result.setConfidence(java.math.BigDecimal.ZERO);
        result.setEventType(null);
        result.setSeverityLevel(null);
        result.setReason("视频识别失败: " + errorMessage);
        return result;
    }

    /**
     * 创建默认结果（当解析失败时）
     */
    private AiRecognitionVO createDefaultResult() {
        AiRecognitionVO result = new AiRecognitionVO();
        result.setIsBullying(false);
        result.setConfidence(new java.math.BigDecimal("0.5"));
        result.setEventType(null);
        result.setSeverityLevel(null);
        result.setReason("AI分析结果解析失败，需要人工审核");
        log.warn("使用默认结果");
        return result;
    }
}
