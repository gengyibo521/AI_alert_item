package com.gengyibo.service.system;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.entity.AlertIntervention;
import com.gengyibo.dao.entity.Device;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface InterventionService extends IService<AlertIntervention> {
    
    /**
     * 发起语音干预
     */
    Long startVoiceIntervention(Long deviceId, String deviceCode, Long eventId, 
                                 MultipartFile audioFile, Integer duration, 
                                 Long operatorId, String operatorName);
    
    /**
     * 获取在线设备列表
     */
    List<Device> getOnlineDevices();
}
