package com.gengyibo.service.system;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertNotification;

import java.util.List;

public interface NotificationService extends IService<AlertNotification> {
    
    /**
     * 发送预警通知（全员推送）
     * @param event 预警事件
     */
    void sendNotification(AlertEvent event);
    
    /**
     * 查询用户的未读通知
     * @param userId 用户ID
     * @return 未读通知列表
     */
    List<AlertNotification> getUnreadNotifications(Long userId);
    
    /**
     * 标记通知为已读
     * @param notificationId 通知ID
     * @param userId 用户ID（验证权限）
     */
    void markAsRead(Long notificationId, Long userId);
}
