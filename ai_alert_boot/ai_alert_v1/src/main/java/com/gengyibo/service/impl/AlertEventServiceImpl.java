package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertEvidence;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.alert.AlertEventService;
import com.gengyibo.service.alert.AlertEvidenceService;
import com.gengyibo.service.system.DeviceService;
import com.gengyibo.service.ai.FaceRecognitionService;
import com.gengyibo.service.ai.LlmService;
import com.gengyibo.service.system.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertEventServiceImpl extends ServiceImpl<AlertEventMapper, AlertEvent> implements AlertEventService {

    private final DeviceService deviceService;
    private final AlertEvidenceService alertEvidenceService;
    private final NotificationService notificationService;
    private final FaceRecognitionService faceRecognitionService;
    private final LlmService llmService;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    @Transactional
    public AlertEvent createAlertEvent(String deviceCode, String location, AiRecognitionVO aiResult, String audioFilePath, Integer duration) {
        // 获取设备信息
        Device device = deviceService.getByDeviceCode(deviceCode);
        if (device == null) {
            throw new RuntimeException("设备不存在: " + deviceCode);
        }
        // 创建事件
        AlertEvent event = new AlertEvent();
        String eventNo = "ALT" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) 
                        + String.format("%04d", (int)(Math.random() * 10000));
        event.setEventNo(eventNo);
        event.setDeviceId(device.getId());
        event.setDeviceCode(deviceCode);
        event.setLocation(location != null ? location : device.getLocation());
        event.setEventType(aiResult.getEventType());
        event.setSeverityLevel(aiResult.getSeverityLevel());
        event.setAiConfidence(aiResult.getConfidence());
        event.setAiAnalysis(aiResult.getReason());
        event.setStatus(0);
        
        // 执行自动分级逻辑
        performAutoGrading(event, aiResult.getTranscription());
        
        event.setCreateTime(LocalDateTime.now());
        // 保存事件
        this.save(event);

        // 保存音频证据
        if (audioFilePath != null && !audioFilePath.isEmpty()) {
            AlertEvidence evidence = new AlertEvidence();
            evidence.setEventId(event.getId());
            evidence.setEvidenceType(1);
            evidence.setFilePath(audioFilePath);
            evidence.setFileName(audioFilePath.substring(audioFilePath.lastIndexOf("/") + 1));
            evidence.setDuration(duration);
            evidence.setCreateTime(LocalDateTime.now());
            alertEvidenceService.save(evidence);
        }

        // 发送预警通知（异步推送，不影响主流程）
        try {
            notificationService.sendNotification(event);
        } catch (Exception e) {
            log.error("发送预警通知失败，但不影响事件创建", e);
        }
        
        // 清除事件列表缓存
        clearAlertListCache();

        return event;
    }

    @Override
    public Long saveVideoEvidence(String eventNo, String filePath, String fileName, Long fileSize, Integer duration) {
        // 根据事件编号查询事件
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertEvent::getEventNo, eventNo);
        AlertEvent event = this.getOne(wrapper);
        
        if (event == null) {
            throw new RuntimeException("事件不存在: " + eventNo);
        }
        
        // 保存视频证据
        AlertEvidence evidence = new AlertEvidence();
        evidence.setEventId(event.getId());
        evidence.setEvidenceType(2); // 2-视频
        evidence.setFilePath(filePath);
        evidence.setFileName(fileName);
        evidence.setFileSize(fileSize);
        evidence.setDuration(duration);
        evidence.setCreateTime(LocalDateTime.now());
        
        alertEvidenceService.save(evidence);
        
        log.info("视频证据保存成功，事件: {}, 证据ID: {}", eventNo, evidence.getId());
        
        // 清除事件列表缓存（因为更新了事件信息）
        clearAlertListCache();
        
        return evidence.getId();
    }

    @Override
    public void recognizeFacesForEvent(Long eventId) {
        try {
            log.info("开始对预警事件进行人脸识别，事件ID: {}", eventId);
            
            // 1. 获取事件信息
            AlertEvent event = this.getById(eventId);
            if (event == null) {
                log.warn("事件不存在: {}", eventId);
                return;
            }
            
            // 2. 查找该事件的视频证据
            LambdaQueryWrapper<AlertEvidence> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AlertEvidence::getEventId, eventId);
            wrapper.eq(AlertEvidence::getEvidenceType, 2); // 2-视频
            
            List<AlertEvidence> videoEvidences = alertEvidenceService.list(wrapper);
            
            if (videoEvidences.isEmpty()) {
                log.info("事件没有视频证据，跳过人脸识别: {}", eventId);
                return;
            }
            
            // 3. 对每个视频进行人脸识别
            List<Map<String, Object>> allMatchedStudents = new ArrayList<>();
            
            for (AlertEvidence video : videoEvidences) {
                String videoPath = video.getFilePath();
                log.info("处理视频证据，原始路径: {}", videoPath);
                
                // 转换为绝对路径
                String absolutePath;
                if (videoPath.startsWith("/")) {
                    absolutePath = System.getProperty("user.dir") + videoPath;
                } else if (videoPath.startsWith(".")) {
                    absolutePath = new File(videoPath).getAbsolutePath();
                } else {
                    absolutePath = videoPath;
                }
                
                log.info("视频绝对路径: {}", absolutePath);
                
                // 检查文件是否存在
                File videoFile = new File(absolutePath);
                if (!videoFile.exists()) {
                    log.warn("视频文件不存在，跳过: {}", absolutePath);
                    continue;
                }
                
                List<Map<String, Object>> matchedStudents = faceRecognitionService.recognizeFacesInVideo(absolutePath);
                allMatchedStudents.addAll(matchedStudents);
            }
            
            // 4. 最终去重：同一学生保留置信度最高的记录
            List<Map<String, Object>> deduplicatedStudents = allMatchedStudents.stream()
                    .collect(java.util.stream.Collectors.toMap(
                            m -> (String) m.get("studentNo"),
                            m -> m,
                            (existing, replacement) -> {
                                double existingConf = ((Number) existing.get("confidence")).doubleValue();
                                double replacementConf = ((Number) replacement.get("confidence")).doubleValue();
                                return replacementConf > existingConf ? replacement : existing;
                            }
                    ))
                    .values()
                    .stream()
                    .collect(java.util.stream.Collectors.toList());
            
            // 5. 更新事件的涉事学生信息
            if (!deduplicatedStudents.isEmpty()) {
                String involvedStudentsJson = objectMapper.writeValueAsString(deduplicatedStudents);
                event.setInvolvedStudents(involvedStudentsJson);
                this.updateById(event);
                
                // 清除事件列表缓存
                clearAlertListCache();
                
                log.info("人脸识别完成，事件: {}, 匹配到 {} 个学生（最终去重后）", eventId, deduplicatedStudents.size());
            } else {
                log.info("未匹配到任何学生，事件: {}", eventId);
            }
            
        } catch (Exception e) {
            log.error("人脸识别失败，事件ID: {}", eventId, e);
        }
    }

    /**
     * 自动分级逻辑：结合 AI 置信度和 LLM 语义分析确定最终等级
     */
    private void performAutoGrading(AlertEvent event, String transcription) {
        try {
            int initialLevel = event.getSeverityLevel() != null ? event.getSeverityLevel() : 2;
            StringBuilder reason = new StringBuilder();

            // 1. 基于置信度的基准定级
            double confidence = event.getAiConfidence() != null ? event.getAiConfidence().doubleValue() : 0.5;
            if (confidence >= 0.9) {
                initialLevel = 3;
                reason.append("[高置信度] ");
            } else if (confidence < 0.7) {
                initialLevel = 1;
                reason.append("[低置信度] ");
            }

            // 2. LLM 语义修正（如果有转录文本）
            if (transcription != null && !transcription.isEmpty()) {
                AiRecognitionVO llmResult = llmService.analyze(transcription);
                if (Boolean.TRUE.equals(llmResult.getIsBullying())) {
                    if (llmResult.getSeverityLevel() != null && llmResult.getSeverityLevel() > initialLevel) {
                        initialLevel = llmResult.getSeverityLevel();
                        reason.append("[LLM高危语义修正] ");
                    }
                }
            }

            event.setSeverityLevel(initialLevel);
            event.setGradingReason(reason.toString());
            log.info("事件 {} 自动分级完成: 等级={}, 原因={}", event.getEventNo(), initialLevel, reason);
        } catch (Exception e) {
            log.error("自动分级失败，使用默认等级", e);
            if (event.getSeverityLevel() == null) event.setSeverityLevel(2);
        }
    }
    
    /**
     * 清除预警事件列表缓存
     */
    private void clearAlertListCache() {
        String pattern = "alert:event:list:*";
        redisCacheService.deleteByPattern(pattern);
        log.debug("已清除预警事件列表缓存");
    }
}
