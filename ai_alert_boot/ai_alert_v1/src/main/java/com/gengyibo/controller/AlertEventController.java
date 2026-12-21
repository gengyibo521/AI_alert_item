package com.gengyibo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertEvidence;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.*;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.mapper.AlertEvidenceMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.DeviceService;
import com.gengyibo.service.system.UserService;
import com.gengyibo.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 预警事件管理控制器
 */
@Tag(name = "预警事件管理", description = "事件列表、详情、处理等接口")
@RestController
@RequestMapping("/api/alert/event")
@RequiredArgsConstructor
@Slf4j
public class AlertEventController {

    private final AlertEventMapper alertEventMapper;
    private final AlertEvidenceMapper alertEvidenceMapper;
    private final UserService userService;
    private final DeviceService deviceService;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 缓存键前缀
    private static final String ALERT_LIST_CACHE_KEY = "alert:event:list:";
    private static final long ALERT_LIST_CACHE_TTL = 5L; // 5分钟

    @Operation(summary = "获取事件列表（分页+筛选）")
    @GetMapping("/list")
    public Result<Map<String, Object>> getEventList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(required = false) Integer severityLevel,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String location) {
        
        try {
            log.info("查询事件列表，页码: {}, 每页: {}", pageNum, pageSize);
            
            // 构建缓存键
            String cacheKey = buildAlertListCacheKey(pageNum, pageSize, startTime, endTime, severityLevel, status, location);
            
            // 尝试从缓存获取
            Map<String, Object> cachedResult = (Map<String, Object>) redisCacheService.get(cacheKey);
            if (cachedResult != null) {
                log.debug("从缓存获取事件列表: {}", cacheKey);
                return Result.success(cachedResult);
            }
            
            // 缓存未命中，查询数据库
            Page<AlertEvent> page = new Page<>(pageNum, pageSize);
            LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
            
            // 时间范围筛选
            if (startTime != null) {
                wrapper.ge(AlertEvent::getCreateTime, startTime);
            }
            if (endTime != null) {
                wrapper.le(AlertEvent::getCreateTime, endTime);
            }
            
            // 严重程度筛选
            if (severityLevel != null) {
                wrapper.eq(AlertEvent::getSeverityLevel, severityLevel);
            }
            
            // 处理状态筛选
            if (status != null) {
                wrapper.eq(AlertEvent::getStatus, status);
            }
            
            // 位置筛选（模糊匹配）
            if (location != null && !location.isEmpty()) {
                wrapper.like(AlertEvent::getLocation, location);
            }
            
            // 按创建时间倒序
            wrapper.orderByDesc(AlertEvent::getCreateTime);
            
            Page<AlertEvent> resultPage = alertEventMapper.selectPage(page, wrapper);
            
            // 转换为VO列表
            List<Map<String, Object>> records = resultPage.getRecords().stream()
                    .map(this::convertToListItem)
                    .collect(Collectors.toList());
            
            Map<String, Object> response = new HashMap<>();
            response.put("total", resultPage.getTotal());
            response.put("pageNum", resultPage.getCurrent());
            response.put("pageSize", resultPage.getSize());
            response.put("records", records);
            
            // 存入缓存
            redisCacheService.set(cacheKey, response, ALERT_LIST_CACHE_TTL, TimeUnit.MINUTES);
            log.debug("事件列表已缓存: {}", cacheKey);
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("查询事件列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取事件详情")
    @GetMapping("/{id}")
    public Result<AlertEventDetailVO> getEventDetail(@PathVariable Long id) {
        try {
            log.info("查询事件详情，ID: {}", id);
            
            AlertEvent event = alertEventMapper.selectById(id);
            if (event == null) {
                return Result.error("事件不存在");
            }
            
            // 转换为详情VO
            AlertEventDetailVO vo = convertToDetailVO(event);
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("查询事件详情失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    @Operation(summary = "更新事件处理状态")
    @PutMapping("/{id}/handle")
    public Result<String> handleEvent(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            AlertEvent event = alertEventMapper.selectById(id);
            if (event == null) {
                return Result.error("事件不存在");
            }
            
            // 更新处理状态
            Integer status = (Integer) request.get("status");
            String remark = (String) request.get("handleRemark");
            
            if (status != null) {
                event.setStatus(status);
            }
            if (remark != null) {
                event.setHandleRemark(remark);
            }
            
            event.setHandleUserId(userId);
            event.setHandleTime(LocalDateTime.now());
            
            alertEventMapper.updateById(event);
            
            // 清除事件列表缓存
            clearAlertListCache();
            
            log.info("事件处理状态更新成功，事件ID: {}, 操作人: {}", id, userId);
            return Result.success("处理成功");
            
        } catch (Exception e) {
            log.error("更新事件处理状态失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    @Operation(summary = "确认人脸识别结果")
    @PutMapping("/{id}/face/confirm")
    public Result<String> confirmFaceRecognition(
            @PathVariable Long id,
            @RequestBody Map<String, Object> request) {
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            AlertEvent event = alertEventMapper.selectById(id);
            if (event == null) {
                return Result.error("事件不存在");
            }
            
            // 获取确认类型：1-确认，2-否认
            Integer confirmType = (Integer) request.get("confirmType");
            if (confirmType == null || (confirmType != 1 && confirmType != 2)) {
                return Result.error("确认类型错误，1-确认，2-否认");
            }
            
            // 更新人脸识别状态
            event.setFaceRecognitionStatus(confirmType);
            event.setFaceConfirmUserId(userId);
            event.setFaceConfirmTime(LocalDateTime.now());
            
            alertEventMapper.updateById(event);
            
            // 清除事件列表缓存
            clearAlertListCache();
            
            String message = confirmType == 1 ? "已确认人脸识别结果" : "已否认人脸识别结果";
            log.info("人脸识别确认成功，事件ID: {}, 确认类型: {}, 操作人: {}", id, confirmType, userId);
            return Result.success(message);
            
        } catch (Exception e) {
            log.error("人脸识别确认失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 构建预警事件列表缓存键
     */
    private String buildAlertListCacheKey(int pageNum, int pageSize, LocalDateTime startTime, 
                                          LocalDateTime endTime, Integer severityLevel, 
                                          Integer status, String location) {
        StringBuilder keyBuilder = new StringBuilder(ALERT_LIST_CACHE_KEY);
        keyBuilder.append("page_").append(pageNum)
                  .append("_size_").append(pageSize);
        
        if (startTime != null) {
            keyBuilder.append("_start_").append(startTime.toString().replace(":", "-"));
        }
        if (endTime != null) {
            keyBuilder.append("_end_").append(endTime.toString().replace(":", "-"));
        }
        if (severityLevel != null) {
            keyBuilder.append("_severity_").append(severityLevel);
        }
        if (status != null) {
            keyBuilder.append("_status_").append(status);
        }
        if (location != null && !location.isEmpty()) {
            keyBuilder.append("_loc_").append(location.hashCode());
        }
        
        return keyBuilder.toString();
    }
    
    /**
     * 清除预警事件列表缓存
     */
    private void clearAlertListCache() {
        String pattern = ALERT_LIST_CACHE_KEY + "*";
        redisCacheService.deleteByPattern(pattern);
        log.info("已清除所有预警事件列表缓存，pattern: {}", pattern);
    }
    
    /**
     * 转换为列表项
     */
    private Map<String, Object> convertToListItem(AlertEvent event) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", event.getId());
        item.put("deviceId", event.getDeviceId());
        item.put("eventNo", event.getEventNo());
        item.put("deviceCode", event.getDeviceCode());
        item.put("location", event.getLocation());
        item.put("eventType", event.getEventType());
        item.put("eventTypeName", getEventTypeName(event.getEventType()));
        item.put("severityLevel", event.getSeverityLevel());
        item.put("severityLevelName", getSeverityLevelName(event.getSeverityLevel()));
        item.put("aiConfidence", event.getAiConfidence());
        item.put("status", event.getStatus());
        item.put("statusName", getStatusName(event.getStatus()));
        item.put("createTime", event.getCreateTime());
        
        // 获取设备状态
        try {
            if (event.getDeviceId() != null) {
                Device device = deviceService.getById(event.getDeviceId());
                if (device != null) {
                    item.put("deviceStatus", device.getStatus());
                    item.put("deviceStatusName", device.getStatus() == 1 ? "在线" : "离线");
                } else {
                    item.put("deviceStatus", 0);
                    item.put("deviceStatusName", "离线");
                }
            } else {
                item.put("deviceStatus", 0);
                item.put("deviceStatusName", "离线");
            }
        } catch (Exception e) {
            log.warn("获取设备状态失败，事件ID: {}", event.getId(), e);
            item.put("deviceStatus", 0);
            item.put("deviceStatusName", "离线");
        }
        
        // 解析涉事学生
        if (event.getInvolvedStudents() != null) {
            try {
                List<Map<String, Object>> students = objectMapper.readValue(
                    event.getInvolvedStudents(), List.class);
                item.put("involvedStudents", students);
                item.put("studentCount", students.size());
            } catch (Exception e) {
                item.put("involvedStudents", new ArrayList<>());
                item.put("studentCount", 0);
            }
        } else {
            item.put("involvedStudents", new ArrayList<>());
            item.put("studentCount", 0);
        }
        
        return item;
    }

    /**
     * 转换为详情VO
     */
    private AlertEventDetailVO convertToDetailVO(AlertEvent event) throws Exception {
        AlertEventDetailVO vo = new AlertEventDetailVO();
        vo.setId(event.getId());
        vo.setEventNo(event.getEventNo());
        vo.setDeviceId(event.getDeviceId());
        vo.setDeviceCode(event.getDeviceCode());
        vo.setLocation(event.getLocation());
        vo.setEventType(event.getEventType());
        vo.setEventTypeName(getEventTypeName(event.getEventType()));
        vo.setSeverityLevel(event.getSeverityLevel());
        vo.setSeverityLevelName(getSeverityLevelName(event.getSeverityLevel()));
        vo.setAiConfidence(event.getAiConfidence());
        vo.setAiAnalysis(event.getAiAnalysis());
        vo.setStatus(event.getStatus());
        vo.setStatusName(getStatusName(event.getStatus()));
        vo.setHandleUserId(event.getHandleUserId());
        vo.setHandleTime(event.getHandleTime());
        vo.setHandleRemark(event.getHandleRemark());
        vo.setCreateTime(event.getCreateTime());
        vo.setUpdateTime(event.getUpdateTime());
        vo.setGradingReason(event.getGradingReason());
        vo.setReportPath(event.getReportPath());
        vo.setFaceRecognitionStatus(event.getFaceRecognitionStatus());
        
        // 获取处理人姓名
        if (event.getHandleUserId() != null) {
            User handler = userService.getById(event.getHandleUserId());
            if (handler != null) {
                vo.setHandleUserName(handler.getRealName());
            }
        }
        
        // 获取证据文件列表
        LambdaQueryWrapper<AlertEvidence> evidenceWrapper = new LambdaQueryWrapper<>();
        evidenceWrapper.eq(AlertEvidence::getEventId, event.getId());
        List<AlertEvidence> evidences = alertEvidenceMapper.selectList(evidenceWrapper);
        
        List<AlertEvidenceVO> evidenceVOs = evidences.stream().map(e -> {
            AlertEvidenceVO evidenceVO = new AlertEvidenceVO();
            evidenceVO.setId(e.getId());
            evidenceVO.setEventId(e.getEventId());
            evidenceVO.setEvidenceType(e.getEvidenceType());
            evidenceVO.setEvidenceTypeName(getEvidenceTypeName(e.getEvidenceType()));
            evidenceVO.setFilePath(e.getFilePath());
            evidenceVO.setFileName(e.getFileName());
            evidenceVO.setFileSize(e.getFileSize());
            evidenceVO.setDuration(e.getDuration());
            evidenceVO.setCreateTime(e.getCreateTime());
            return evidenceVO;
        }).collect(Collectors.toList());
        
        vo.setEvidences(evidenceVOs);
        
        // 解析涉事学生列表
        if (event.getInvolvedStudents() != null) {
            List<Map<String, Object>> students = objectMapper.readValue(
                event.getInvolvedStudents(), List.class);
            vo.setInvolvedStudentList(students);
        } else {
            vo.setInvolvedStudentList(new ArrayList<>());
        }
        
        return vo;
    }

    /**
     * 获取事件类型名称
     */
    private String getEventTypeName(Integer eventType) {
        if (eventType == null) return "未知";
        switch (eventType) {
            case 1: return "语音霸凌";
            case 2: return "肢体冲突";
            case 3: return "其他";
            default: return "未知";
        }
    }

    /**
     * 获取严重程度名称
     */
    private String getSeverityLevelName(Integer severityLevel) {
        if (severityLevel == null) return "未知";
        switch (severityLevel) {
            case 1: return "低";
            case 2: return "中";
            case 3: return "高";
            default: return "未知";
        }
    }

    /**
     * 获取处理状态名称
     */
    private String getStatusName(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "未处理";
            case 1: return "处理中";
            case 2: return "已处理";
            case 3: return "误报";
            default: return "未知";
        }
    }

    /**
     * 获取证据类型名称
     */
    private String getEvidenceTypeName(Integer evidenceType) {
        if (evidenceType == null) return "未知";
        switch (evidenceType) {
            case 1: return "音频";
            case 2: return "视频";
            case 3: return "截图";
            default: return "未知";
        }
    }
}
