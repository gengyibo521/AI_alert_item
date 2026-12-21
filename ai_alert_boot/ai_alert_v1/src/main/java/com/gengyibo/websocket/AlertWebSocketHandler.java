package com.gengyibo.websocket;

import com.gengyibo.utils.JwtUtil;
import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * WebSocket服务端点
 * 用于实时推送预警通知
 */
@ServerEndpoint("/ws/alert/{token}")
@Component
@Slf4j
public class AlertWebSocketHandler {

    /**
     * 存储在线用户会话
     * Key: 用户ID, Value: WebSocket Session
     */
    private static final Map<Long, Session> userSessionMap = new ConcurrentHashMap<>();

    /**
     * 连接建立成功调用
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("token") String token) {
        try {
            // 验证Token
            if (!JwtUtil.validateToken(token)) {
                log.warn("WebSocket连接失败：Token无效");
                session.close();
                return;
            }

            // 从Token中获取用户ID
            Long userId = JwtUtil.getUserIdFromToken(token);
            
            // 存储会话
            userSessionMap.put(userId, session);
            
            log.info("WebSocket连接建立成功，用户ID: {}, 当前在线人数: {}", userId, userSessionMap.size());
            
        } catch (Exception e) {
            log.error("WebSocket连接异常", e);
            try {
                session.close();
            } catch (Exception ex) {
                log.error("关闭会话失败", ex);
            }
        }
    }

    /**
     * 连接关闭调用
     */
    @OnClose
    public void onClose(Session session) {
        // 移除会话
        userSessionMap.values().remove(session);
        log.info("WebSocket连接关闭，当前在线人数: {}", userSessionMap.size());
    }

    /**
     * 收到客户端消息调用
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        log.debug("收到客户端消息: {}", message);
    }

    /**
     * 连接错误调用
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("WebSocket发生错误", error);
    }

    /**
     * 向指定用户推送消息
     * @param userId 用户ID
     * @param message 消息内容（JSON字符串）
     */
    public static void pushToUser(Long userId, String message) {
        Session session = userSessionMap.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(message);
                log.info("WebSocket推送成功，用户ID: {}", userId);
            } catch (Exception e) {
                log.error("WebSocket推送失败，用户ID: {}", userId, e);
            }
        } else {
            log.warn("用户不在线，无法推送，用户ID: {}", userId);
        }
    }

    /**
     * 全员推送
     * @param message 消息内容（JSON字符串）
     */
    public static void pushToAll(String message) {
        log.info("开始全员推送，当前在线人数: {}", userSessionMap.size());
        
        for (Map.Entry<Long, Session> entry : userSessionMap.entrySet()) {
            Long userId = entry.getKey();
            Session session = entry.getValue();
            
            if (session != null && session.isOpen()) {
                try {
                    session.getBasicRemote().sendText(message);
                    log.debug("推送成功，用户ID: {}", userId);
                } catch (Exception e) {
                    log.error("推送失败，用户ID: {}", userId, e);
                }
            }
        }
        
        log.info("全员推送完成");
    }

    /**
     * 获取在线用户数量
     */
    public static int getOnlineCount() {
        return userSessionMap.size();
    }
}
