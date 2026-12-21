package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertNotification;
import com.gengyibo.dao.entity.User;
import com.gengyibo.mapper.AlertNotificationMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.NotificationService;
import com.gengyibo.service.system.UserService;
import com.gengyibo.websocket.AlertWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl extends ServiceImpl<AlertNotificationMapper, AlertNotification> implements NotificationService {

    private final UserService userService;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 缓存键前缀
    private static final String UNREAD_COUNT_CACHE_KEY = "notification:unread:count:";
    private static final long NOTIFICATION_CACHE_TTL = 5L; // 5分钟

    @Override
    public void sendNotification(AlertEvent event) {
        try {
            log.info("开始发送预警通知，事件编号: {}, 事件ID: {}", event.getEventNo(), event.getId());
            log.debug("事件详情 - 位置: {}, 类型: {}, 严重程度: {}, AI分析: {}", 
                    event.getLocation(), event.getEventType(), event.getSeverityLevel(), event.getAiAnalysis());
            
            // 1. 查询所有用户（全员推送）
            List<User> allUsers = userService.list();
            
            if (allUsers == null || allUsers.isEmpty()) {
                log.warn("没有用户可接收通知");
                return;
            }
            
            log.info("共找到 {} 个用户需要接收通知", allUsers.size());
            
            // 2. 构建通知消息
            String message = buildNotificationMessage(event);
            log.info("构建的通知消息: {}", message);
            
            // 3. 为每个用户创建通知记录并推送
            int successCount = 0;
            for (User user : allUsers) {
                // 创建通知记录
                AlertNotification notification = new AlertNotification();
                notification.setEventId(event.getId());
                notification.setEventNo(event.getEventNo());
                notification.setNotifyType(1); // WebSocket推送
                notification.setRecipientId(user.getId());
                notification.setRecipientName(user.getRealName());
                notification.setRecipientRole(user.getRole());
                notification.setNotifyStatus(0); // 待发送
                notification.setNotifyContent(message);
                notification.setCreateTime(LocalDateTime.now());
                
                this.save(notification);
                
                // WebSocket推送
                AlertWebSocketHandler.pushToUser(user.getId(), message);
                
                // 更新通知状态为已发送
                notification.setNotifyStatus(1);
                notification.setSendTime(LocalDateTime.now());
                this.updateById(notification);
                
                successCount++;
            }
            
            log.info("预警通知发送完成，共发送给 {} 个用户", successCount);
            
            // 清除所有用户的未读通知数缓存
            for (User user : allUsers) {
                redisCacheService.delete(UNREAD_COUNT_CACHE_KEY + user.getId());
            }
            
        } catch (Exception e) {
            log.error("发送预警通知失败，事件编号: {}", event.getEventNo(), e);
        }
    }

    @Override
    public List<AlertNotification> getUnreadNotifications(Long userId) {
        LambdaQueryWrapper<AlertNotification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertNotification::getRecipientId, userId)
               .in(AlertNotification::getNotifyStatus, 0, 1) // 待发送或已发送但未读
               .orderByDesc(AlertNotification::getCreateTime);
        
        List<AlertNotification> notifications = this.list(wrapper);
        
        // 更新未读通知数缓存
        redisCacheService.set(UNREAD_COUNT_CACHE_KEY + userId, (long) notifications.size(), 
                             NOTIFICATION_CACHE_TTL, TimeUnit.MINUTES);
        
        return notifications;
    }

    @Override
    public void markAsRead(Long notificationId, Long userId) {
        AlertNotification notification = this.getById(notificationId);
        
        if (notification == null) {
            throw new RuntimeException("通知不存在");
        }
        
        if (!notification.getRecipientId().equals(userId)) {
            throw new RuntimeException("无权操作此通知");
        }
        
        notification.setNotifyStatus(3); // 已读
        notification.setReadTime(LocalDateTime.now());
        this.updateById(notification);
        
        // 标记已读后清除未读通知数缓存
        redisCacheService.delete(UNREAD_COUNT_CACHE_KEY + userId);
        
        log.info("通知已标记为已读，通知ID: {}, 用户ID: {}", notificationId, userId);
    }
    
    /**
     * 获取用户未读通知数（带缓存）
     */
    public Long getUnreadCountWithCache(Long userId) {
        String cacheKey = UNREAD_COUNT_CACHE_KEY + userId;
        
        // 尝试从缓存获取
        Object cachedCount = redisCacheService.get(cacheKey);
        if (cachedCount != null) {
            log.debug("从缓存获取未读通知数: userId={}, count={}", userId, cachedCount);
            return ((Number) cachedCount).longValue();
        }
        
        // 从数据库查询
        LambdaQueryWrapper<AlertNotification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(AlertNotification::getRecipientId, userId)
               .in(AlertNotification::getNotifyStatus, 0, 1); // 待发送或已发送但未读
        Long count = this.count(wrapper);
        
        // 放入缓存
        redisCacheService.set(cacheKey, count, NOTIFICATION_CACHE_TTL, TimeUnit.MINUTES);
        log.debug("未读通知数已缓存: userId={}, count={}", userId, count);
        
        return count;
    }

    /**
     * 构建通知消息（JSON格式）
     */
    private String buildNotificationMessage(AlertEvent event) {
        try {
            Map<String, Object> message = new HashMap<>();
            message.put("type", "ALERT");
            message.put("eventId", event.getId());
            message.put("eventNo", event.getEventNo());
            message.put("deviceCode", event.getDeviceCode());
            message.put("location", event.getLocation() != null ? event.getLocation() : "未知位置");
            message.put("eventType", event.getEventType());
            message.put("severityLevel", event.getSeverityLevel());
            message.put("aiConfidence", event.getAiConfidence());
            message.put("aiReason", event.getAiAnalysis() != null ? event.getAiAnalysis() : "AI分析结果为空");
            
            // 将 LocalDateTime 转换为字符串，避免序列化问题
            if (event.getCreateTime() != null) {
                message.put("createTime", event.getCreateTime().toString());
            }
            
            String json = objectMapper.writeValueAsString(message);
            log.debug("构建通知消息成功: {}", json);
            return json;
            
        } catch (Exception e) {
            log.error("构建通知消息失败，事件ID: {}", event.getId(), e);
            // 返回简化的消息，确保不为空
            Map<String, Object> simpleMessage = new HashMap<>();
            simpleMessage.put("type", "ALERT");
            simpleMessage.put("eventNo", event.getEventNo());
            simpleMessage.put("error", "消息构建失败");
            try {
                return objectMapper.writeValueAsString(simpleMessage);
            } catch (Exception ex) {
                return "{\"type\":\"ALERT\",\"eventNo\":\"" + event.getEventNo() + "\"}";
            }
        }
    }
}
