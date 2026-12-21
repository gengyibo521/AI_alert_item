package com.gengyibo.websocket;

import jakarta.websocket.*;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 设备端 WebSocket 服务端点
 * 用于接收后端下发的语音干预指令
 */
@ServerEndpoint("/ws/device/{deviceCode}")
@Component
@Slf4j
public class DeviceWebSocketHandler {

    /**
     * 存储在线设备会话
     * Key: 设备编号, Value: WebSocket Session
     */
    private static final Map<String, Session> deviceSessionMap = new ConcurrentHashMap<>();

    /**
     * 连接建立成功调用
     */
    @OnOpen
    public void onOpen(Session session, @PathParam("deviceCode") String deviceCode) {
        try {
            // 存储会话
            deviceSessionMap.put(deviceCode, session);
            
            log.info("设备WebSocket连接建立成功，设备编号: {}, 当前在线设备数: {}", 
                    deviceCode, deviceSessionMap.size());
            
        } catch (Exception e) {
            log.error("设备WebSocket连接异常", e);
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
        deviceSessionMap.values().remove(session);
        log.info("设备WebSocket连接关闭，当前在线设备数: {}", deviceSessionMap.size());
    }

    /**
     * 收到客户端消息调用
     */
    @OnMessage
    public void onMessage(String message, Session session) {
        log.debug("收到设备消息: {}", message);
    }

    /**
     * 连接错误调用
     */
    @OnError
    public void onError(Session session, Throwable error) {
        log.error("设备WebSocket发生错误", error);
    }

    /**
     * 向指定设备推送消息
     * @param deviceCode 设备编号
     * @param message 消息内容（JSON字符串）
     */
    public static void pushToDevice(String deviceCode, String message) {
        Session session = deviceSessionMap.get(deviceCode);
        if (session != null && session.isOpen()) {
            try {
                session.getBasicRemote().sendText(message);
                log.info("WebSocket推送成功，设备: {}", deviceCode);
            } catch (Exception e) {
                log.error("WebSocket推送失败，设备: {}", deviceCode, e);
                throw new RuntimeException("推送失败: " + e.getMessage());
            }
        } else {
            log.warn("设备不在线，无法推送，设备: {}", deviceCode);
            throw new RuntimeException("设备不在线: " + deviceCode);
        }
    }

    /**
     * 获取在线设备数量
     */
    public static int getOnlineDeviceCount() {
        return deviceSessionMap.size();
    }
    
    /**
     * 检查设备是否在线（WebSocket连接状态）
     * @param deviceCode 设备编号
     * @return true-在线，false-离线
     */
    public static boolean isDeviceOnline(String deviceCode) {
        Session session = deviceSessionMap.get(deviceCode);
        return session != null && session.isOpen();
    }
}
