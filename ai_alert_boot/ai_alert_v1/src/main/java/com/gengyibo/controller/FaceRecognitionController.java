package com.gengyibo.controller;

import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.alert.AlertEventService;
import com.gengyibo.service.ai.FaceRecognitionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * 人脸识别控制器
 * 注意：这些接口供硬件设备调用，无需登录认证
 */
@Tag(name = "人脸识别", description = "学生人脸库管理和预警事件人脸识别（硬件设备接口，无需认证）")
@RestController
@RequestMapping("/api/face")
@RequiredArgsConstructor
@Slf4j
public class FaceRecognitionController {

    private final FaceRecognitionService faceRecognitionService;
    private final AlertEventService alertEventService;

    @Operation(summary = "注册学生人脸（阶段一）- 硬件设备接口")
    @PostMapping("/register")
    public Result<String> registerStudentFace(
            @RequestParam("studentNo") String studentNo,
            @RequestParam("studentName") String studentName,
            @RequestParam("photoFile") MultipartFile photoFile,
            @RequestParam(value = "className", required = false) String className) {
        
        try {
            log.info("收到学生人脸注册请求，学号: {}, 姓名: {}", studentNo, studentName);
            
            String faceId = faceRecognitionService.registerStudentFace(studentNo, studentName, photoFile, className);
            
            return Result.success(faceId);
        } catch (Exception e) {
            log.error("学生人脸注册失败", e);
            return Result.error(e.getMessage());
        }
    }

    @Operation(summary = "对预警事件进行人脸识别（阶段二）- 硬件设备接口")
    @PostMapping("/recognize/{eventId}")
    public Result<String> recognizeFacesForEvent(@PathVariable Long eventId) {
        try {
            log.info("收到预警事件人脸识别请求，事件ID: {}", eventId);
            
            alertEventService.recognizeFacesForEvent(eventId);
            
            return Result.success("人脸识别完成");
        } catch (Exception e) {
            log.error("预警事件人脸识别失败", e);
            return Result.error(e.getMessage());
        }
    }
}
