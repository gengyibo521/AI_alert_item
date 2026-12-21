package com.gengyibo.controller;

import com.gengyibo.dao.entity.AlertIntervention;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.dao.vo.InterventionVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.DeviceService;
import com.gengyibo.service.system.InterventionService;
import com.gengyibo.utils.UserContext;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Tag(name = "远程干预", description = "远程语音干预相关接口")
@RestController
@RequestMapping("/api/intervention")
@RequiredArgsConstructor
@Slf4j
public class InterventionController {

    private final InterventionService interventionService;
    private final DeviceService deviceService;
    private final RedisCacheService redisCacheService;
    
    // 缓存键前缀和TTL
    private static final String INTERVENTION_LIST_CACHE_KEY = "intervention:list:";
    private static final long INTERVENTION_LIST_CACHE_TTL = 3L; // 3分钟

    @Operation(summary = "发起语音干预")
    @PostMapping("/voice")
    public Result<InterventionVO> startVoiceIntervention(
            @RequestParam("deviceId") Long deviceId,
            @RequestParam("deviceCode") String deviceCode,
            @RequestParam(value = "eventId", required = false) Long eventId,
            @RequestParam("audioFile") MultipartFile audioFile,
            @RequestParam(value = "duration", required = false) Integer duration) {
        
        try {
            // 获取当前用户信息
            Long operatorId = UserContext.getUserId();
            String operatorName = UserContext.getUsername();
            
            if (operatorId == null) {
                return Result.error("用户未登录");
            }
            
            log.info("收到语音干预请求，设备: {}, 操作人: {}", deviceCode, operatorName);
            
            // 验证设备状态（Controller层拦截）
            Device device = deviceService.getById(deviceId);
            if (device == null) {
                return Result.error("设备不存在: " + deviceId);
            }
            if (device.getStatus() == null || device.getStatus() == 0) {
                log.warn("语音干预被拒绝，设备 {} 已离线", deviceCode);
                return Result.error("设备 " + deviceCode + " 已离线，无法进行语音干预，请联系管理员");
            }
            
            Long interventionId = interventionService.startVoiceIntervention(
                    deviceId, deviceCode, eventId, audioFile, duration, 
                    operatorId, operatorName
            );
            
            // 清除该用户的干预历史缓存
            clearUserInterventionCache(operatorId);
            
            InterventionVO vo = new InterventionVO();
            vo.setInterventionId(interventionId);
            vo.setStatus(1);
            vo.setMessage("语音已发送到设备");
            
            return Result.success(vo);
            
        } catch (Exception e) {
            log.error("语音干预失败", e);
            return Result.error(e.getMessage());
        }
    }

    @Operation(summary = "获取在线设备列表")
    @GetMapping("/devices")
    public Result<List<Device>> getOnlineDevices() {
        try {
            List<Device> devices = interventionService.getOnlineDevices();
            return Result.success(devices);
        } catch (Exception e) {
            log.error("获取设备列表失败", e);
            return Result.error(e.getMessage());
        }
    }

    @Operation(summary = "查询干预历史")
    @GetMapping("/list")
    public Result<Map<String, Object>> getInterventionHistory(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime startTime,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime endTime,
            @RequestParam(required = false) String deviceCode,
            @RequestParam(required = false) Integer status) {
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        // 构建缓存键
        String cacheKey = buildInterventionListCacheKey(userId, pageNum, pageSize, startTime, endTime, deviceCode, status);
        
        // 尝试从缓存获取
        Map<String, Object> cachedResult = (Map<String, Object>) redisCacheService.get(cacheKey);
        if (cachedResult != null) {
            log.debug("从缓存获取干预历史，userId={}, key={}", userId, cacheKey);
            return Result.success(cachedResult);
        }
        
        // 缓存未命中，查询数据库
        Page<AlertIntervention> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<AlertIntervention> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertIntervention::getOperatorId, userId);
        
        // 时间范围筛选
        if (startTime != null) {
            wrapper.ge(AlertIntervention::getCreateTime, startTime);
        }
        if (endTime != null) {
            wrapper.le(AlertIntervention::getCreateTime, endTime);
        }
        
        // 设备筛选
        if (deviceCode != null && !deviceCode.isEmpty()) {
            wrapper.eq(AlertIntervention::getDeviceCode, deviceCode);
        }
        
        // 状态筛选
        if (status != null) {
            wrapper.eq(AlertIntervention::getStatus, status);
        }
        
        wrapper.orderByDesc(AlertIntervention::getCreateTime);
        
        var resultPage = interventionService.page(page, wrapper);
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", resultPage.getTotal());
        response.put("pageNum", resultPage.getCurrent());
        response.put("pageSize", resultPage.getSize());
        response.put("records", resultPage.getRecords());
        
        // 存入缓存
        redisCacheService.set(cacheKey, response, INTERVENTION_LIST_CACHE_TTL, TimeUnit.MINUTES);
        log.debug("干预历史已缓存，userId={}, key={}", userId, cacheKey);
        
        return Result.success(response);
    }
    
    /**
     * 构建干预历史缓存键
     */
    private String buildInterventionListCacheKey(Long userId, int pageNum, int pageSize,
                                                  LocalDateTime startTime, LocalDateTime endTime,
                                                  String deviceCode, Integer status) {
        StringBuilder keyBuilder = new StringBuilder(INTERVENTION_LIST_CACHE_KEY)
                .append("user_").append(userId)
                .append("_page_").append(pageNum)
                .append("_size_").append(pageSize);
        
        if (startTime != null) {
            keyBuilder.append("_start_").append(startTime.toString().replace(":", "-"));
        }
        if (endTime != null) {
            keyBuilder.append("_end_").append(endTime.toString().replace(":", "-"));
        }
        if (deviceCode != null && !deviceCode.isEmpty()) {
            keyBuilder.append("_device_").append(deviceCode);
        }
        if (status != null) {
            keyBuilder.append("_status_").append(status);
        }
        
        return keyBuilder.toString();
    }
    
    /**
     * 清除用户的干预历史缓存
     */
    private void clearUserInterventionCache(Long userId) {
        String pattern = INTERVENTION_LIST_CACHE_KEY + "user_" + userId + "_*";
        redisCacheService.deleteByPattern(pattern);
        log.info("已清除用户干预历史缓存，userId={}", userId);
    }
}
