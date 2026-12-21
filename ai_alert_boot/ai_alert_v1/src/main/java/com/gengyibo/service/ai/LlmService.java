package com.gengyibo.service.ai;

import com.alibaba.dashscope.aigc.generation.Generation;
import com.alibaba.dashscope.aigc.generation.GenerationParam;
import com.alibaba.dashscope.aigc.generation.GenerationResult;
import com.alibaba.dashscope.common.Message;
import com.alibaba.dashscope.common.Role;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Arrays;

/**
 * 大语言模型服务（LLM）
 * 使用阿里云 DashScope qwen-plus 模型进行霸凌语义分析
 */
@Service
@Slf4j
public class LlmService {

    @Value("${dashscope.api-key}")
    private String apiKey;

    @Value("${dashscope.llm-model:qwen-plus}")
    private String llmModel;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 分析文本是否包含霸凌内容
     * @param text 待分析的文本
     * @return AI识别结果
     */
    public AiRecognitionVO analyze(String text) {
        try {
            log.info("开始LLM语义分析，文本长度: {}", text != null ? text.length() : 0);
            
            // 调用 DashScope LLM API
            AiRecognitionVO result = callDashScopeLlm(text);
            
            log.info("LLM分析完成，是否霸凌: {}, 置信度: {}", 
                    result.getIsBullying(), result.getConfidence());
            
            return result;
            
        } catch (Exception e) {
            log.error("LLM分析失败", e);
            throw new RuntimeException("语义分析失败: " + e.getMessage());
        }
    }

    /**
     * 调用 DashScope LLM API
     * 使用 qwen-plus 模型进行霸凌语义分析
     */
    private AiRecognitionVO callDashScopeLlm(String text) {
        try {
            log.info("开始调用DashScope LLM API，模型: {}", llmModel);
            
            // 构建Prompt
            String prompt = buildBullyingDetectionPrompt(text);
            
            // 构建消息
            Message userMessage = Message.builder()
                    .role(Role.USER.getValue())
                    .content(prompt)
                    .build();
            
            // 构建请求参数
            GenerationParam param = GenerationParam.builder()
                    .model(llmModel)
                    .apiKey(apiKey)
                    .messages(Arrays.asList(userMessage))
                    .resultFormat(GenerationParam.ResultFormat.MESSAGE)
                    .build();
            
            // 创建生成实例
            Generation generation = new Generation();
            
            // 调用API
            GenerationResult result = generation.call(param);
            
            // 解析返回结果
            String responseContent = result.getOutput().getChoices().get(0).getMessage().getContent();
            log.info("DashScope LLM原始响应: {}", responseContent);
            
            // 解析JSON响应
            AiRecognitionVO aiResult = parseLlmResponse(responseContent);
            
            log.info("DashScope LLM调用成功");
            return aiResult;
            
        } catch (Exception e) {
            log.error("DashScope LLM API调用失败", e);
            throw new RuntimeException("LLM API调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 构建霸凌检测Prompt
     */
    private String buildBullyingDetectionPrompt(String text) {
        return "你是一个校园霸凌检测专家。请分析以下文本是否包含校园霸凌内容（如辱骂、威胁、恐吓、呼救、嘲笑等）。\n\n" +
               "待分析文本：" + text + "\n\n" +
               "请以严格的JSON格式返回分析结果，不要包含任何其他文字或markdown标记。JSON格式如下：\n" +
               "{\n" +
               "  \"isBullying\": true或false,\n" +
               "  \"confidence\": 0.0到1.0之间的数字（表示置信度）,\n" +
               "  \"severityLevel\": 1-3之间的整数（1-低，2-中，3-高），如果不是霸凌则为null,\n" +
               "  \"reason\": \"简要说明判断原因\"\n" +
               "}\n\n" +
               "示例1（霸凌情况）：\n" +
               "{\"isBullying\": true, \"confidence\": 0.92, \"severityLevel\": 2, \"reason\": \"检测到威胁性语言和辱骂词汇\"}\n\n" +
               "示例2（正常情况）：\n" +
               "{\"isBullying\": false, \"confidence\": 0.88, \"severityLevel\": null, \"reason\": \"正常对话，未检测到异常\"}";
    }

    /**
     * 解析LLM返回的JSON响应
     */
    private AiRecognitionVO parseLlmResponse(String jsonResponse) {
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
                result.setConfidence(new BigDecimal(jsonNode.get("confidence").asDouble()));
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
                result.setEventType(1); // 1-语音霸凌
            }
            
            return result;
            
        } catch (Exception e) {
            log.error("解析LLM响应失败，原始响应: {}", jsonResponse, e);
            // 降级处理：返回默认结果
            return createDefaultResult(jsonResponse);
        }
    }

    /**
     * 创建默认结果（当解析失败时）
     */
    private AiRecognitionVO createDefaultResult(String originalResponse) {
        AiRecognitionVO result = new AiRecognitionVO();
        result.setIsBullying(false);
        result.setConfidence(new BigDecimal("0.5"));
        result.setEventType(null);
        result.setSeverityLevel(null);
        result.setReason("AI分析结果解析失败，需要人工审核");
        log.warn("使用默认结果，原始响应: {}", originalResponse);
        return result;
    }
}
