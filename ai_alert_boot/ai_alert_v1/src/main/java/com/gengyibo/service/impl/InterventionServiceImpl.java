package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.AlertIntervention;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.mapper.AlertInterventionMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.DeviceService;
import com.gengyibo.service.system.InterventionService;
import com.gengyibo.websocket.DeviceWebSocketHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class InterventionServiceImpl extends ServiceImpl<AlertInterventionMapper, AlertIntervention> implements InterventionService {

    private final DeviceService deviceService;
    private final RedisCacheService redisCacheService;
    
    @Value("${upload.path:./uploads/audio}")
    private String uploadPath;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 缓存键常量
    private static final String ONLINE_DEVICES_CACHE_KEY = "device:online:list";
    private static final long ONLINE_DEVICES_CACHE_TTL = 2L; // 2分钟

    @Override
    @Transactional
    public Long startVoiceIntervention(Long deviceId, String deviceCode, Long eventId, 
                                        MultipartFile audioFile, Integer duration,
                                        Long operatorId, String operatorName) {
        try {
            log.info("开始语音干预，设备: {}, 操作人: {}", deviceCode, operatorName);
            
            // 1. 验证设备是否存在
            Device device = deviceService.getById(deviceId);
            if (device == null) {
                throw new RuntimeException("设备不存在: " + deviceId);
            }
            
            // 2. 验证设备是否在线（关键安全检查）
            if (device.getStatus() == null || device.getStatus() == 0) {
                throw new RuntimeException("设备 " + deviceCode + " 已离线，无法进行语音干预，请联系管理员");
            }
            
            // 2.1 验证设备WebSocket连接状态
            if (!com.gengyibo.websocket.DeviceWebSocketHandler.isDeviceOnline(deviceCode)) {
                log.warn("设备WebSocket未连接，设备: {}", deviceCode);
                throw new RuntimeException("设备 " + deviceCode + " 未连接，无法进行语音干预，请检查设备网络或重新连接");
            }
            
            log.info("设备状态验证通过，设备: {} 状态: 在线 WebSocket: 已连接", deviceCode);
            
            // 3. 保存音频文件
            String audioFilePath = saveAudioFile(audioFile);
            log.info("音频文件保存成功: {}", audioFilePath);
            
            // 4. 创建干预记录
            AlertIntervention intervention = new AlertIntervention();
            intervention.setEventId(eventId);
            intervention.setDeviceId(deviceId);
            intervention.setDeviceCode(deviceCode);
            intervention.setOperatorId(operatorId);
            intervention.setOperatorName(operatorName);
            intervention.setInterventionType(1); // 1-语音喊话
            intervention.setAudioFilePath(audioFilePath);
            intervention.setDuration(duration);
            intervention.setStatus(2); // 2-进行中
            intervention.setCreateTime(LocalDateTime.now());
            
            this.save(intervention);
            log.info("干预记录创建成功，ID: {}", intervention.getId());
            
            // 5. 通过 WebSocket 转发音频到设备
            try {
                sendAudioToDevice(deviceCode, audioFilePath, intervention.getId(), operatorName, duration);
            } catch (Exception e) {
                log.error("WebSocket发送音频失败，设备: {}", deviceCode, e);
                // 更新干预记录状态为失败
                intervention.setStatus(0); // 0-失败
                this.updateById(intervention);
                throw new RuntimeException("发送音频失败: " + e.getMessage());
            }
            
            // 6. 更新状态为成功
            intervention.setStatus(1); // 1-成功
            this.updateById(intervention);
            
            log.info("语音干预完成，干预ID: {}", intervention.getId());
            return intervention.getId();
            
        } catch (Exception e) {
            log.error("语音干预失败", e);
            throw new RuntimeException("语音干预失败: " + e.getMessage());
        }
    }

    @Override
    public List<Device> getOnlineDevices() {
        // 尝试从缓存获取
        List<Device> cachedDevices = (List<Device>) redisCacheService.get(ONLINE_DEVICES_CACHE_KEY);
        if (cachedDevices != null && !cachedDevices.isEmpty()) {
            log.debug("从缓存获取在线设备列表，共 {} 台", cachedDevices.size());
            return cachedDevices;
        }
        
        // 缓存未命中，查询数据库
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Device::getStatus, 1); // 1-在线
        List<Device> devices = deviceService.list(wrapper);
        
        // 存入缓存
        if (devices != null && !devices.isEmpty()) {
            redisCacheService.set(ONLINE_DEVICES_CACHE_KEY, devices, ONLINE_DEVICES_CACHE_TTL, TimeUnit.MINUTES);
            log.info("在线设备列表已缓存，共 {} 台", devices.size());
        }
        
        return devices;
    }

    /**
     * 保存音频文件
     */
    private String saveAudioFile(MultipartFile audioFile) throws IOException {
        String dateFolder = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String dirPath = uploadPath + File.separator + "intervention" + File.separator + dateFolder;
        File dir = new File(dirPath);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String originalFilename = audioFile.getOriginalFilename();
        String fileExtension = originalFilename != null && originalFilename.contains(".") 
                ? originalFilename.substring(originalFilename.lastIndexOf(".")) 
                : ".m4a";
        String fileName = UUID.randomUUID().toString() + fileExtension;
        String filePath = dirPath + File.separator + fileName;
        
        Path path = Paths.get(filePath);
        Files.write(path, audioFile.getBytes());
        
        // 返回相对路径
        return "/uploads/audio/intervention/" + dateFolder + "/" + fileName;
    }

    /**
     * 通过 WebSocket 发送音频到设备
     */
    private void sendAudioToDevice(String deviceCode, String audioFilePath, 
                                    Long interventionId, String operatorName, Integer duration) {
        try {
            // 构建消息
            Map<String, Object> message = new HashMap<>();
            message.put("type", "INTERVENTION");
            message.put("interventionId", interventionId);
            message.put("deviceCode", deviceCode);
            message.put("operatorName", operatorName);
            message.put("audioFilePath", audioFilePath);
            message.put("duration", duration);
            message.put("timestamp", LocalDateTime.now().toString());
            
            String jsonMessage = objectMapper.writeValueAsString(message);
            
            // 推送到设备
            DeviceWebSocketHandler.pushToDevice(deviceCode, jsonMessage);
            
            log.info("音频消息已发送到设备: {}", deviceCode);
            
        } catch (Exception e) {
            log.error("发送音频到设备失败", e);
            throw new RuntimeException("发送音频失败: " + e.getMessage());
        }
    }
}
