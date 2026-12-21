package com.gengyibo;

import com.gengyibo.dao.dto.AudioUploadDTO;
import com.gengyibo.dao.vo.AiRecognitionVO;
import com.gengyibo.service.ai.AiRecognitionService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;

/**
 * AI识别服务测试类
 */
@SpringBootTest
@Slf4j
public class AiRecognitionServiceTest {

    @Autowired
    private AiRecognitionService aiRecognitionService;

    /**
     * 测试音频文件路径（需要准备一个测试音频文件）
     */
    private static final String TEST_AUDIO_PATH = "D:/MyItem_important/AI_alert_item/ai_alert_boot/uploads/audio/2026-04-28/1963c811-e892-4d55-bc17-f2b11dd08aed.m4a";

    @Test
    public void testRecognizeAudio() throws Exception {
        log.info("========== 开始测试AI识别服务 ==========");
        
        // 准备测试音频文件
        File audioFile = new File(TEST_AUDIO_PATH);
        if (!audioFile.exists()) {
            log.warn("测试音频文件不存在: {}", TEST_AUDIO_PATH);
            log.info("使用模拟数据进行测试");
            
            // 使用模拟数据测试
            testWithMockData();
            return;
        }
        
        // 创建 MockMultipartFile
        byte[] fileContent = Files.readAllBytes(audioFile.toPath());
        MultipartFile multipartFile = new MockMultipartFile(
                "audioFile",
                audioFile.getName(),
                "audio/m4a",
                fileContent
        );
        
        // 创建上传DTO
        AudioUploadDTO uploadDTO = new AudioUploadDTO();
        uploadDTO.setDeviceCode("TEST_DEVICE_001");
        uploadDTO.setAudioFile(multipartFile);
        uploadDTO.setDuration(5);
        
        // 调用AI识别服务
        log.info("调用AI识别服务...");
        AiRecognitionVO result = aiRecognitionService.recognizeAudio(uploadDTO);
        
        // 输出结果
        log.info("========== AI识别结果 ==========");
        log.info("是否霸凌: {}", result.getIsBullying());
        log.info("置信度: {}", result.getConfidence());
        log.info("事件类型: {}", result.getEventType());
        log.info("严重程度: {}", result.getSeverityLevel());
        log.info("分析原因: {}", result.getReason());
        log.info("========== 测试完成 ==========");
    }

    /**
     * 使用模拟数据测试
     */
    private void testWithMockData() throws Exception {
        log.info("使用模拟数据进行测试");
        
        // 创建一个空的音频文件用于测试
        byte[] emptyAudio = new byte[100];
        MultipartFile multipartFile = new MockMultipartFile(
                "audioFile",
                "test.m4a",
                "audio/m4a",
                emptyAudio
        );
        
        AudioUploadDTO uploadDTO = new AudioUploadDTO();
        uploadDTO.setDeviceCode("TEST_DEVICE_001");
        uploadDTO.setAudioFile(multipartFile);
        uploadDTO.setDuration(3);
        
        log.info("调用AI识别服务...");
        AiRecognitionVO result = aiRecognitionService.recognizeAudio(uploadDTO);
        
        log.info("========== AI识别结果 ==========");
        log.info("是否霸凌: {}", result.getIsBullying());
        log.info("置信度: {}", result.getConfidence());
        log.info("分析原因: {}", result.getReason());
        log.info("========== 测试完成 ==========");
    }
}
