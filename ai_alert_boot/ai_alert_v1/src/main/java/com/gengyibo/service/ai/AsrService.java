package com.gengyibo.service.ai;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 语音识别服务（ASR）
 * 使用阿里云 DashScope qwen3-asr-flash 模型
 * 通过HTTP API直接调用
 */
@Service
@Slf4j
public class AsrService {

    @Value("${dashscope.api-key}")
    private String apiKey;

    @Value("${dashscope.asr-model:qwen3-asr-flash}")
    private String asrModel;

    private final RestTemplate restTemplate = new RestTemplate();
    
    // DashScope ASR API endpoint (OpenAI兼容模式)
    private static final String ASR_API_URL = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";

    /**
     * 将音频文件转换为文本
     * @param audioFile 音频文件
     * @return 识别出的文本
     */
    public String recognize(MultipartFile audioFile) {
        File tempFile = null;
        try {
            // 保存临时文件
            tempFile = saveTempFile(audioFile);
            log.info("临时文件创建成功: {}, 大小: {} bytes", tempFile.getAbsolutePath(), tempFile.length());
            
            // 调用 DashScope ASR API
            String text = callDashScopeAsr(tempFile);
            
            log.info("ASR识别成功，文本长度: {}", text != null ? text.length() : 0);
            return text;
            
        } catch (Exception e) {
            log.error("ASR识别失败", e);
            throw new RuntimeException("语音识别失败: " + e.getMessage());
        } finally {
            // 确保删除临时文件
            if (tempFile != null && tempFile.exists()) {
                boolean deleted = tempFile.delete();
                log.debug("临时文件删除: {}", deleted);
            }
        }
    }

    /**
     * 保存临时文件
     */
    private File saveTempFile(MultipartFile audioFile) throws IOException {
        String originalFilename = audioFile.getOriginalFilename();
        String extension = originalFilename != null && originalFilename.contains(".") 
                ? originalFilename.substring(originalFilename.lastIndexOf(".")) 
                : ".m4a";
        
        String tempFileName = UUID.randomUUID().toString() + extension;
        Path tempPath = Paths.get(System.getProperty("java.io.tmpdir"), tempFileName);
        
        Files.write(tempPath, audioFile.getBytes());
        log.debug("临时文件路径: {}", tempPath.toAbsolutePath());
        return tempPath.toFile();
    }

    /**
     * 调用 DashScope ASR API (OpenAI兼容模式)
     */
    private String callDashScopeAsr(File audioFile) {
        try {
            log.info("开始调用DashScope ASR API，模型: {}, 文件: {}", asrModel, audioFile.getAbsolutePath());
            
            // 读取音频文件并转为Base64
            byte[] audioBytes = Files.readAllBytes(audioFile.toPath());
            String base64Audio = Base64.getEncoder().encodeToString(audioBytes);
            log.debug("音频文件大小: {} bytes, Base64长度: {}", audioBytes.length, base64Audio.length());
            
            // 构建 OpenAI 兼容的请求体
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", asrModel);
            
            // 构建 messages
            List<Map<String, Object>> messages = new ArrayList<>();
            
            // user message
            Map<String, Object> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            
            // content array
            List<Map<String, Object>> contentList = new ArrayList<>();
            Map<String, Object> audioContent = new HashMap<>();
            audioContent.put("type", "input_audio");
            
            Map<String, Object> inputAudio = new HashMap<>();
            inputAudio.put("data", "data:audio/m4a;base64," + base64Audio);
            audioContent.put("input_audio", inputAudio);
            
            contentList.add(audioContent);
            userMessage.put("content", contentList);
            
            messages.add(userMessage);
            requestBody.put("messages", messages);
            
            // 设置 stream 为 false（非流式输出）
            requestBody.put("stream", false);
            
            // 设置请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + apiKey);
            
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            log.info("发送ASR请求到: {}", ASR_API_URL);
            
            // 发送请求
            ResponseEntity<Map> response = restTemplate.postForEntity(ASR_API_URL, entity, Map.class);
            
            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                log.debug("DashScope ASR API响应: {}", response.getBody());
                
                // 解析响应
                return parseOpenAIResponse(response.getBody());
            } else {
                throw new RuntimeException("ASR API调用失败: " + response.getStatusCode());
            }
            
        } catch (Exception e) {
            log.error("DashScope ASR API调用失败", e);
            throw new RuntimeException("ASR API调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析 OpenAI 格式的响应
     */
    @SuppressWarnings("unchecked")
    private String parseOpenAIResponse(Map<String, Object> responseBody) {
        try {
            // OpenAI 格式: {"choices": [{"message": {"content": "识别文本"}}]}
            List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
            
            if (choices != null && !choices.isEmpty()) {
                Map<String, Object> firstChoice = choices.get(0);
                Map<String, Object> message = (Map<String, Object>) firstChoice.get("message");
                
                if (message != null) {
                    String content = (String) message.get("content");
                    log.info("ASR识别成功，文本: {}", content);
                    return content != null ? content : "";
                }
            }
            
            log.warn("无法从响应中提取文本: {}", responseBody);
            return "";
            
        } catch (Exception e) {
            log.error("解析ASR响应失败", e);
            throw new RuntimeException("解析ASR响应失败: " + e.getMessage(), e);
        }
    }
}

