package com.gengyibo.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.AlertNotification;
import com.gengyibo.dao.vo.NotificationDetailVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.NotificationService;
import com.gengyibo.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 通知管理控制器
 */
@Tag(name = "通知管理", description = "预警通知相关接口")
@RestController
@RequestMapping("/api/notification")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    private static final String NOTIFICATION_LIST_CACHE_KEY = "notification:list:";
    private static final long NOTIFICATION_LIST_CACHE_TTL = 3L; // 3分钟

    @Operation(summary = "查询当前用户的未读通知")
    @GetMapping("/unread")
    public Result<List<AlertNotification>> getUnreadNotifications() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        List<AlertNotification> notifications = notificationService.getUnreadNotifications(userId);
        return Result.success(notifications);
    }

    @Operation(summary = "标记通知为已读")
    @PostMapping("/{id}/read")
    public Result<String> markAsRead(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            notificationService.markAsRead(id, userId);
            // 清除该用户的通知列表缓存
            redisCacheService.deleteByPattern(NOTIFICATION_LIST_CACHE_KEY + "user_" + userId + "*");
            return Result.success("标记成功");
        } catch (Exception e) {
            return Result.error(e.getMessage());
        }
    }

    @Operation(summary = "查询通知列表（分页+筛选）")
    @GetMapping("/list")
    public Result<Map<String, Object>> getNotificationList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) Integer status) {
        
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        // 缓存键
        String cacheKey = NOTIFICATION_LIST_CACHE_KEY + "user_" + userId + "_page_" + pageNum + "_size_" + pageSize + (status != null ? "_status_" + status : "");
        
        // 查缓存
        Map<String, Object> cached = (Map<String, Object>) redisCacheService.get(cacheKey);
        if (cached != null) {
            return Result.success(cached);
        }
        
        // 查数据库
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<AlertNotification> page = 
            new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(pageNum, pageSize);
        
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AlertNotification> wrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        wrapper.eq(AlertNotification::getRecipientId, userId);
        
        if (status != null) {
            if (status == 2) {
                wrapper.in(AlertNotification::getNotifyStatus, 0, 1);
            } else {
                wrapper.eq(AlertNotification::getNotifyStatus, status);
            }
        }
        
        wrapper.orderByDesc(AlertNotification::getCreateTime);
        
        com.baomidou.mybatisplus.extension.plugins.pagination.Page<AlertNotification> resultPage = 
            notificationService.page(page, wrapper);
        
        List<Map<String, Object>> records = new ArrayList<>();
        for (AlertNotification notification : resultPage.getRecords()) {
            Map<String, Object> record = new HashMap<>();
            record.put("id", notification.getId());
            record.put("eventId", notification.getEventId());
            record.put("eventNo", notification.getEventNo());
            record.put("notifyType", notification.getNotifyType());
            record.put("recipientId", notification.getRecipientId());
            record.put("recipientName", notification.getRecipientName());
            record.put("recipientRole", notification.getRecipientRole());
            record.put("notifyStatus", notification.getNotifyStatus());
            record.put("notifyStatusName", getStatusName(notification.getNotifyStatus()));
            record.put("sendTime", notification.getSendTime());
            record.put("readTime", notification.getReadTime());
            record.put("createTime", notification.getCreateTime());
            
            if (notification.getNotifyContent() != null) {
                try {
                    Map<String, Object> contentMap = objectMapper.readValue(
                        notification.getNotifyContent(), Map.class);
                    record.put("location", contentMap.get("location"));
                    record.put("eventType", contentMap.get("eventType"));
                    record.put("severityLevel", contentMap.get("severityLevel"));
                    record.put("aiConfidence", contentMap.get("aiConfidence"));
                    record.put("aiReason", contentMap.get("aiReason"));
                } catch (Exception e) {
                    log.warn("解析通知内容失败", e);
                }
            }
            
            records.add(record);
        }
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", resultPage.getTotal());
        response.put("pageNum", resultPage.getCurrent());
        response.put("pageSize", resultPage.getSize());
        response.put("records", records);
        
        // 存缓存
        redisCacheService.set(cacheKey, response, NOTIFICATION_LIST_CACHE_TTL, TimeUnit.MINUTES);
        
        return Result.success(response);
    }

    @Operation(summary = "获取未读通知数量")
    @GetMapping("/unread/count")
    public Result<Map<String, Object>> getUnreadCount() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        List<AlertNotification> unreadNotifications = notificationService.getUnreadNotifications(userId);
        
        Map<String, Object> response = new HashMap<>();
        response.put("count", unreadNotifications.size());
        
        return Result.success(response);
    }

    @Operation(summary = "获取通知详情（含解析后的事件信息）")
    @GetMapping("/{id}/detail")
    public Result<NotificationDetailVO> getNotificationDetail(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            AlertNotification notification = notificationService.getById(id);
            if (notification == null) {
                return Result.error("通知不存在");
            }
            
            // 验证权限
            if (!notification.getRecipientId().equals(userId)) {
                return Result.error("无权查看此通知");
            }
            
            // 转换为VO
            NotificationDetailVO vo = convertToVO(notification);
            
            return Result.success(vo);
        } catch (Exception e) {
            log.error("获取通知详情失败", e);
            return Result.error("获取失败: " + e.getMessage());
        }
    }

    @Operation(summary = "批量标记已读")
    @PostMapping("/batch-read")
    public Result<String> batchMarkAsRead(@RequestBody List<Long> notificationIds) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            for (Long id : notificationIds) {
                notificationService.markAsRead(id, userId);
            }
            // 清除该用户的通知列表缓存
            redisCacheService.deleteByPattern(NOTIFICATION_LIST_CACHE_KEY + "user_" + userId + "*");
            return Result.success("批量标记成功");
        } catch (Exception e) {
            log.error("批量标记已读失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 转换为VO并解析notifyContent
     */
    private NotificationDetailVO convertToVO(AlertNotification notification) {
        NotificationDetailVO vo = new NotificationDetailVO();
        vo.setId(notification.getId());
        vo.setEventId(notification.getEventId());
        vo.setEventNo(notification.getEventNo());
        vo.setNotifyType(notification.getNotifyType());
        vo.setRecipientId(notification.getRecipientId());
        vo.setRecipientName(notification.getRecipientName());
        vo.setRecipientRole(notification.getRecipientRole());
        vo.setNotifyStatus(notification.getNotifyStatus());
        vo.setNotifyStatusName(getStatusName(notification.getNotifyStatus()));
        vo.setNotifyContent(notification.getNotifyContent());
        vo.setSendTime(notification.getSendTime());
        vo.setReadTime(notification.getReadTime());
        vo.setCreateTime(notification.getCreateTime());
        
        // 解析notifyContent JSON
        if (notification.getNotifyContent() != null) {
            try {
                Map<String, Object> contentMap = objectMapper.readValue(
                    notification.getNotifyContent(), Map.class);
                vo.setLocation((String) contentMap.get("location"));
                vo.setEventType(contentMap.get("eventType") != null ? 
                    ((Number) contentMap.get("eventType")).intValue() : null);
                vo.setSeverityLevel(contentMap.get("severityLevel") != null ? 
                    ((Number) contentMap.get("severityLevel")).intValue() : null);
                // 解析AI置信度
                if (contentMap.get("aiConfidence") != null) {
                    vo.setAiConfidence(new java.math.BigDecimal(
                        contentMap.get("aiConfidence").toString()));
                }
                vo.setAiReason((String) contentMap.get("aiReason"));
            } catch (Exception e) {
                log.warn("解析通知内容失败", e);
            }
        }
        
        return vo;
    }

    /**
     * 获取状态名称
     */
    private String getStatusName(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "待发送";
            case 1: return "已发送";
            case 2: return "发送失败";
            case 3: return "已读";
            default: return "未知";
        }
    }
}
