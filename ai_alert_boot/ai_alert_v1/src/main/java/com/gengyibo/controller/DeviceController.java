package com.gengyibo.controller;

import com.gengyibo.dao.dto.AudioUploadDTO;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.ai.AiRecognitionService;
import com.gengyibo.service.alert.AlertEventService;
import com.gengyibo.service.ai.VideoRecognitionService;
import com.gengyibo.websocket.DeviceWebSocketHandler;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 设备接入控制器
 * 功能：提供给硬件设备调用，实现音频上传 + AI霸凌识别 + 预警事件生成
 */
@Tag(name = "设备接入", description = "硬件设备音频上传接口")
@RestController
@RequestMapping("/api/device")
// 构造器注入，替代@Autowired
@RequiredArgsConstructor
// 日志注解
@Slf4j
public class DeviceController {

    /**
     * AI识别服务：处理音频，返回是否霸凌
     */
    private final AiRecognitionService aiRecognitionService;

    /**
     * 预警事件服务：保存霸凌预警记录
     */
    private final AlertEventService alertEventService;

    /**
     * 视频识别服务：处理视频，返回是否霸凌
     */
    private final VideoRecognitionService videoRecognitionService;

    /**
     * 文件上传保存路径
     * 配置文件可配置 upload.path，没有配置则默认 ./uploads/audio
     */
    @Value("${upload.path:./uploads/audio}")
    private String uploadPath;

    /**
     * 设备上传音频接口
     * @param deviceCode 设备编号（必填）
     * @param audioFile 音频文件（必填）
     * @param duration 音频时长（非必填）
     * @param location 设备位置（非必填）
     * @return 统一返回结果：包含AI识别结果 + 是否触发预警
     */
    @Operation(summary = "上传音频文件并进行AI识别")
    @PostMapping("/audio/upload")
    public Result<Map<String, Object>> uploadAudio(
            @RequestParam("deviceCode") String deviceCode,
            @RequestParam("audioFile") MultipartFile audioFile,
            @RequestParam(value = "duration", required = false) Integer duration,
            @RequestParam(value = "location", required = false) String location) {

        try {
            // ====================== 1. 基础校验 ======================
            // 文件为空判断
            if (audioFile.isEmpty()) {
                return Result.error("音频文件不能为空");
            }

            // 获取原始文件名
            String originalFilename = audioFile.getOriginalFilename();
            // 校验文件格式：只允许音频格式（增加webm格式支持浏览器录制）
            if (!originalFilename.matches(".*\\.(wav|mp3|aac|m4a|webm|ogg)$")) {
                return Result.error("仅支持 wav、mp3、aac、m4a、webm、ogg 格式");
            }

            // 限制文件大小：最大10MB
            long maxSize = 10 * 1024 * 1024;
            if (audioFile.getSize() > maxSize) {
                return Result.error("音频文件大小不能超过10MB");
            }

            // ====================== 2. 创建保存目录（按日期分类） ======================
            // 生成日期文件夹 例如：2025-04-02
            String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            // 拼接完整目录
            String dirPath = uploadPath + File.separator + dateFolder;
            File dir = new File(dirPath);
            // 目录不存在则创建
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // ====================== 3. 生成唯一文件名并保存文件 ======================
            // 获取文件后缀
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            // UUID生成唯一文件名，防止重名覆盖
            String fileName = UUID.randomUUID().toString() + fileExtension;
            // 文件完整路径
            String filePath = dirPath + File.separator + fileName;

            // 写入文件到服务器
            Path path = Paths.get(filePath);
            Files.write(path, audioFile.getBytes());

            log.info("音频文件保存成功: {}", filePath);

            // ====================== 4. 封装参数，调用AI识别 ======================
            AudioUploadDTO uploadDTO = new AudioUploadDTO();
            uploadDTO.setDeviceCode(deviceCode);
            uploadDTO.setAudioFile(audioFile);
            uploadDTO.setDuration(duration);

            // 调用AI识别服务
            AiRecognitionVO aiResult = aiRecognitionService.recognizeAudio(uploadDTO);

            // ====================== 5. 封装返回结果 ======================
            Map<String, Object> response = new HashMap<>();
            response.put("aiResult", aiResult);

            // ====================== 6. 判断是否触发霸凌预警 ======================
            if (aiResult.getIsBullying()) {
                // 拼接前端可访问的文件路径（用于后续播放音频）
                String relativePath = "/uploads/audio/" + dateFolder + "/" + fileName;
                // 生成预警事件并保存到数据库
                AlertEvent event = alertEventService.createAlertEvent(
                        deviceCode, location, aiResult, relativePath, duration
                );
                
                // 自动触发视频录制（通过 WebSocket 通知设备）
                try {
                    triggerVideoRecording(deviceCode, event.getId(), event.getEventNo());
                } catch (Exception e) {
                    log.error("触发视频录制失败，但不影响预警事件创建", e);
                }

                // 预警信息
                response.put("alertTriggered", true);
                response.put("eventNo", event.getEventNo());
                response.put("message", "⚠️ 检测到疑似霸凌事件，已生成预警！");

                log.warn("触发预警 - 设备: {}, 事件号: {}, 原因: {}",
                        deviceCode, event.getEventNo(), aiResult.getReason());
            } else {
                // 未触发预警
                response.put("alertTriggered", false);
                response.put("message", "未检测到异常");

                log.info("正常音频 - 设备: {}, 分析: {}", deviceCode, aiResult.getReason());
            }

            // 接口成功返回
            return Result.success(response);

        } catch (IOException e) {
            // 文件读写异常
            log.error("音频文件保存失败", e);
            return Result.error("文件保存失败: " + e.getMessage());
        } catch (Exception e) {
            // 其他未知异常
            log.error("音频处理失败", e);
            return Result.error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 设备上传视频接口（仅保存证据，需要eventNo）
     * @param eventNo 事件编号（必填）
     * @param videoFile 视频文件（必填）
     * @param duration 视频时长（非必填）
     * @return 统一返回结果
     */
    @Operation(summary = "上传视频文件")
    @PostMapping("/video/upload")
    public Result<Map<String, Object>> uploadVideo(
            @RequestParam("eventNo") String eventNo,
            @RequestParam("videoFile") MultipartFile videoFile,
            @RequestParam(value = "duration", required = false) Integer duration) {

        try {
            // ====================== 1. 基础校验 ======================
            if (videoFile.isEmpty()) {
                return Result.error("视频文件不能为空");
            }

            String originalFilename = videoFile.getOriginalFilename();
            if (!originalFilename.matches(".*\\.(mp4|avi|mov|mkv|webm)$")) {
                return Result.error("仅支持 mp4、avi、mov、mkv、webm 格式");
            }

            long maxSize = 50 * 1024 * 1024; // 最大50MB
            if (videoFile.getSize() > maxSize) {
                return Result.error("视频文件大小不能超过50MB");
            }

            // ====================== 2. 创建保存目录（按日期分类） ======================
            String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String dirPath = uploadPath.replace("audio", "video") + File.separator + dateFolder;
            File dir = new File(dirPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // ====================== 3. 生成唯一文件名并保存文件 ======================
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String fileName = UUID.randomUUID().toString() + fileExtension;
            String filePath = dirPath + File.separator + fileName;

            Path path = Paths.get(filePath);
            Files.write(path, videoFile.getBytes());

            log.info("视频文件保存成功: {}", filePath);

            // ====================== 4. 保存视频证据到数据库 ======================
            String relativePath = "/uploads/video/" + dateFolder + "/" + fileName;
            Long evidenceId = alertEventService.saveVideoEvidence(eventNo, relativePath, originalFilename, videoFile.getSize(), duration);
            
            // 自动触发人脸识别
            try {
                // 先查询事件ID
                com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AlertEvent> wrapper = 
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
                wrapper.eq(AlertEvent::getEventNo, eventNo);
                AlertEvent event = alertEventService.getOne(wrapper);
                
                if (event != null) {
                    alertEventService.recognizeFacesForEvent(event.getId());
                    log.info("✅ 已自动触发人脸识别，事件: {}", eventNo);
                }
            } catch (Exception e) {
                log.error("人脸识别失败，但不影响视频证据保存", e);
            }

            // ====================== 5. 封装返回结果 ======================
            Map<String, Object> response = new HashMap<>();
            response.put("evidenceId", evidenceId);
            response.put("filePath", relativePath);
            response.put("message", "视频证据保存成功");

            return Result.success(response);

        } catch (IOException e) {
            log.error("视频文件保存失败", e);
            return Result.error("文件保存失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("视频处理失败", e);
            return Result.error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 设备上传视频并进行AI识别接口（无需登录）
     * @param deviceCode 设备编号（必填）
     * @param videoFile 视频文件（必填）
     * @param duration 视频时长（非必填）
     * @param location 设备位置（非必填）
     * @return 统一返回结果：包含AI识别结果 + 是否触发预警
     */
    @Operation(summary = "上传视频并进行AI识别")
    @PostMapping("/video/recognize")
    public Result<Map<String, Object>> uploadVideoWithRecognition(
            @RequestParam("deviceCode") String deviceCode,
            @RequestParam("videoFile") MultipartFile videoFile,
            @RequestParam(value = "duration", required = false) Integer duration,
            @RequestParam(value = "location", required = false) String location) {

        try {
            // ====================== 1. 基础校验 ======================
            if (videoFile.isEmpty()) {
                return Result.error("视频文件不能为空");
            }

            String originalFilename = videoFile.getOriginalFilename();
            if (!originalFilename.matches(".*\\.(mp4|avi|mov|wmv|webm)$")) {
                return Result.error("仅支持 mp4、avi、mov、wmv、webm 格式");
            }

            long maxSize = 100 * 1024 * 1024; // 最大100MB
            if (videoFile.getSize() > maxSize) {
                return Result.error("视频文件大小不能超过100MB");
            }

            // ====================== 2. 创建保存目录（按日期分类） ======================
            String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
            String dirPath = uploadPath.replace("audio", "video") + File.separator + dateFolder;
            File dir = new File(dirPath);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // ====================== 3. 生成唯一文件名并保存文件 ======================
            String fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            String fileName = UUID.randomUUID().toString() + fileExtension;
            String filePath = dirPath + File.separator + fileName;

            Path path = Paths.get(filePath);
            Files.write(path, videoFile.getBytes());

            log.info("视频文件保存成功: {}", filePath);

            // ====================== 4. 调用AI视频识别 ======================
            com.gengyibo.dao.vo.AiRecognitionVO aiResult = videoRecognitionService.recognizeVideo(videoFile);

            // ====================== 5. 封装返回结果 ======================
            Map<String, Object> response = new HashMap<>();
            response.put("aiResult", aiResult);

            // ====================== 6. 判断是否触发霸凌预警 ======================
            if (aiResult.getIsBullying()) {
                // 拼接前端可访问的文件路径（用于后续播放视频）
                String relativePath = "/uploads/video/" + dateFolder + "/" + fileName;
                // 生成预警事件并保存到数据库（注意：视频识别不传 audioFilePath）
                AlertEvent event = alertEventService.createAlertEvent(
                        deviceCode, location, aiResult, null, duration
                );
                
                // 保存视频证据（evidenceType=2）
                alertEventService.saveVideoEvidence(
                        event.getEventNo(), relativePath, originalFilename, videoFile.getSize(), duration
                );
                
                // 自动触发人脸识别
                try {
                    alertEventService.recognizeFacesForEvent(event.getId());
                } catch (Exception e) {
                    log.error("人脸识别失败，但不影响预警事件创建", e);
                }

                // 预警信息
                response.put("alertTriggered", true);
                response.put("eventNo", event.getEventNo());
                response.put("message", "⚠️ 检测到疑似霸凌事件，已生成预警！");

                log.warn("触发预警 - 设备: {}, 事件号: {}, 原因: {}",
                        deviceCode, event.getEventNo(), aiResult.getReason());
            } else {
                // 未触发预警
                response.put("alertTriggered", false);
                response.put("message", "未检测到异常");

                log.info("正常视频 - 设备: {}, 分析: {}", deviceCode, aiResult.getReason());
            }

            // 接口成功返回
            return Result.success(response);

        } catch (IOException e) {
            // 文件读写异常
            log.error("视频文件保存失败", e);
            return Result.error("文件保存失败: " + e.getMessage());
        } catch (Exception e) {
            // 其他未知异常
            log.error("视频处理失败", e);
            return Result.error("处理失败: " + e.getMessage());
        }
    }

    /**
     * 触发设备开始视频录制
     * @param deviceCode 设备编号
     * @param eventId 事件ID
     * @param eventNo 事件编号
     */
    private void triggerVideoRecording(String deviceCode, Long eventId, String eventNo) {
        try {
            log.info("准备触发设备视频录制，设备: {}, 事件: {}", deviceCode, eventNo);
            
            // 构建 WebSocket 消息
            Map<String, Object> message = new HashMap<>();
            message.put("type", "START_RECORDING");
            message.put("eventId", eventId);
            message.put("eventNo", eventNo);
            message.put("deviceCode", deviceCode);
            message.put("duration", 15); // 录制时长：15秒
            message.put("reason", "音频检测到霸凌，自动触发视频录制");
            message.put("timestamp", java.time.LocalDateTime.now().toString());
            
            String jsonMessage = new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(message);
            
            // 通过 WebSocket 发送指令到设备
            DeviceWebSocketHandler.pushToDevice(deviceCode, jsonMessage);
            
            log.info("✅ 已发送视频录制指令到设备: {}", deviceCode);
            
        } catch (Exception e) {
            log.error("触发视频录制失败，设备: {}", deviceCode, e);
            throw new RuntimeException("触发视频录制失败: " + e.getMessage());
        }
    }

    /**
     * 统一识别接口 - 支持音频或视频识别（二选一）
     * @param deviceCode 设备编号（必填）
     * @param audioFile 音频文件（与 videoFile 二选一）
     * @param videoFile 视频文件（与 audioFile 二选一）
     * @param duration 时长（非必填）
     * @param location 位置（非必填）
     * @return 统一返回结果
     */
    @Operation(summary = "统一识别接口（音频或视频二选一）")
    @PostMapping("/recognize")
    public Result<Map<String, Object>> unifiedRecognize(
            @RequestParam("deviceCode") String deviceCode,
            @RequestParam(value = "audioFile", required = false) MultipartFile audioFile,
            @RequestParam(value = "videoFile", required = false) MultipartFile videoFile,
            @RequestParam(value = "duration", required = false) Integer duration,
            @RequestParam(value = "location", required = false) String location) {
        
        try {
            // 验证：必须且只能上传一种文件
            if ((audioFile == null || audioFile.isEmpty()) && (videoFile == null || videoFile.isEmpty())) {
                return Result.error("请上传音频文件或视频文件（二选一）");
            }
            
            if (audioFile != null && !audioFile.isEmpty() && videoFile != null && !videoFile.isEmpty()) {
                return Result.error("只能上传音频文件或视频文件，不能同时上传");
            }
            
            // 根据文件类型调用不同的识别接口
            if (audioFile != null && !audioFile.isEmpty()) {
                log.info("使用音频识别模式");
                return uploadAudio(deviceCode, audioFile, duration, location);
            } else {
                log.info("使用视频识别模式");
                return uploadVideoWithRecognition(deviceCode, videoFile, duration, location);
            }
            
        } catch (Exception e) {
            log.error("统一识别接口处理失败", e);
            return Result.error("识别失败: " + e.getMessage());
        }
    }
}
