package com.gengyibo.service.alert;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.vo.AiRecognitionVO;

public interface AlertEventService extends IService<AlertEvent> {
    
    AlertEvent createAlertEvent(String deviceCode, String location, AiRecognitionVO aiResult, String audioFilePath, Integer duration);
    
    Long saveVideoEvidence(String eventNo, String filePath, String fileName, Long fileSize, Integer duration);
    
    /**
     * 对预警事件进行人脸识别
     * @param eventId 事件ID
     */
    void recognizeFacesForEvent(Long eventId);
}
