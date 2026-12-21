package com.gengyibo.service.ai;

import org.springframework.web.multipart.MultipartFile;
import java.util.List;
import java.util.Map;

/**
 * 人脸识别服务
 */
public interface FaceRecognitionService {
    
    /**
     * 阶段一：注册学生人脸到阿里云人脸库
     * @param studentNo 学号
     * @param studentName 学生姓名
     * @param photoFile 证件照文件
     * @param className 班级（可选）
     * @return faceId
     */
    String registerStudentFace(String studentNo, String studentName, MultipartFile photoFile, String className);
    
    /**
     * 阶段二：在预警视频中识别人脸
     * @param videoFilePath 视频文件路径
     * @return 匹配的学生列表 [{"studentNo":"S001","studentName":"张三","confidence":0.95}]
     */
    List<Map<String, Object>> recognizeFacesInVideo(String videoFilePath);
    
    /**
     * 更新学生人脸照片
     * @param studentId 学生记录ID
     * @param photoFile 新的证件照文件
     * @return 新的faceId
     */
    String updateStudentFace(Long studentId, MultipartFile photoFile);
}
