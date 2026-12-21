package com.gengyibo.service.ai;

import com.gengyibo.dao.dto.AudioUploadDTO;
import com.gengyibo.dao.vo.AiRecognitionVO;

public interface AiRecognitionService {
    
    AiRecognitionVO recognizeAudio(AudioUploadDTO uploadDTO);
}