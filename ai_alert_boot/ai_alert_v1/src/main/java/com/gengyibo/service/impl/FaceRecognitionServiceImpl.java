package com.gengyibo.service.impl;

import com.aliyun.facebody20191230.Client;
import com.aliyun.facebody20191230.models.*;
import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import com.aliyun.teaopenapi.models.Config;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gengyibo.dao.entity.StudentFace;
import com.gengyibo.mapper.StudentFaceMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.ai.FaceRecognitionService;
import com.gengyibo.utils.FFmpegUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 人脸识别服务实现
 * 使用阿里云视觉智能开放平台 - 人脸人体（facebody）API
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FaceRecognitionServiceImpl implements FaceRecognitionService {

    private final StudentFaceMapper studentFaceMapper;
    private final RedisCacheService redisCacheService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final FFmpegUtils ffmpegUtils;
    
    @Value("${aliyun.face.access-key-id:}")
    private String accessKeyId;
    
    @Value("${aliyun.face.access-key-secret:}")
    private String accessKeySecret;
    
    @Value("${aliyun.face.db-name:school_alert_db}")
    private String dbName;
    
    @Value("${aliyun.oss.endpoint:oss-cn-shanghai.aliyuncs.com}")
    private String ossEndpoint;
    
    @Value("${aliyun.oss.bucket-name:my-law-system1}")
    private String ossBucketName;
    
    @Value("${aliyun.oss.access-key-id:}")
    private String ossAccessKeyId;
    
    @Value("${aliyun.oss.access-key-secret:}")
    private String ossAccessKeySecret;
    
    private static final String ENDPOINT = "facebody.cn-shanghai.aliyuncs.com";
    
    // 人脸识别置信度阈值（阿里云返回的是0-100，需要>=95才认为匹配成功）
    private static final double FACE_CONFIDENCE_THRESHOLD = 95.0;

    /**
     * 创建阿里云人脸识别客户端
     */
    private Client createClient() throws Exception {
        Config config = new Config()
                .setAccessKeyId(accessKeyId)
                .setAccessKeySecret(accessKeySecret);
        config.endpoint = ENDPOINT;
        return new Client(config);
    }

    @Override
    @Transactional
    public String registerStudentFace(String studentNo, String studentName, 
                                      MultipartFile photoFile, String className) {
        try {
            log.info("开始注册学生人脸，学号: {}, 姓名: {}", studentNo, studentName);
            
            // 1. 保存照片文件
            String photoPath = savePhotoFile(photoFile);
            log.info("照片保存成功: {}", photoPath);
            
            // 2. 检查是否已存在
            LambdaQueryWrapper<StudentFace> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(StudentFace::getStudentNo, studentNo);
            StudentFace existing = studentFaceMapper.selectOne(wrapper);
            
            if (existing != null) {
                log.warn("学号已存在，无法重复注册: {}", studentNo);
                throw new RuntimeException("学号已存在，无法重复注册");
            }
            
            // 3. 调用阿里云API添加人脸实体
            Client client = createClient();
            String entityId = "student_" + studentNo;
            
            // 检查实体是否已存在，如果存在则先删除
            try {
                GetFaceEntityRequest getEntityRequest = new GetFaceEntityRequest();
                getEntityRequest.setDbName(dbName);
                getEntityRequest.setEntityId(entityId);
                client.getFaceEntity(getEntityRequest);
                
                // 如果执行到这里说明实体已存在，需要删除
                log.warn("实体已存在，正在删除旧实体: {}", entityId);
                DeleteFaceEntityRequest deleteRequest = new DeleteFaceEntityRequest();
                deleteRequest.setDbName(dbName);
                deleteRequest.setEntityId(entityId);
                client.deleteFaceEntity(deleteRequest);
                log.info("旧实体删除成功: {}", entityId);
                
            } catch (Exception e) {
                // 如果报错说明实体不存在，这是正常情况
                if (!e.getMessage().contains("entity not exist")) {
                    log.warn("检查实体状态异常: {}", e.getMessage());
                }
            }
            
            // 创建新实体
            AddFaceEntityRequest addEntityRequest = new AddFaceEntityRequest();
            addEntityRequest.setDbName(dbName);
            addEntityRequest.setEntityId(entityId);
            
            AddFaceEntityResponse addEntityResponse = client.addFaceEntity(addEntityRequest);
            log.info("阿里云实体创建成功: {}", entityId);
            
            // 4. 添加人脸图片（上传到OSS并使用OSS URL）
            AddFaceRequest addFaceRequest = new AddFaceRequest();
            addFaceRequest.setDbName(dbName);
            addFaceRequest.setEntityId(entityId);
            
            // 将学生信息作为额外数据存储
            String extraData = String.format("%s|%s|%s", studentNo, studentName, className != null ? className : "");
            addFaceRequest.setExtraData(extraData);
            
            // 上传到OSS并获取公网URL
            String ossUrl = uploadToOSS(photoPath, studentNo);
            addFaceRequest.setImageUrl(ossUrl);
            
            log.info("正在上传人脸图片，OSS URL: {}", ossUrl);
            
            AddFaceResponse addFaceResponse = client.addFace(addFaceRequest);
            String faceId = addFaceResponse.getBody().getData().getFaceId();
            
            log.info("阿里云人脸注册成功，faceId: {}", faceId);
            
            // 5. 保存到数据库
            StudentFace studentFace = new StudentFace();
            studentFace.setStudentNo(studentNo);
            studentFace.setStudentName(studentName);
            studentFace.setFaceId(faceId);
            studentFace.setEntityId(entityId);
            studentFace.setDbName(dbName);
            studentFace.setPhotoPath(photoPath);
            studentFace.setClassName(className);
            studentFace.setStatus(1);
            
            studentFaceMapper.insert(studentFace);
            log.info("学生人脸信息保存成功，ID: {}", studentFace.getId());
            
            // 6. 清除学生列表缓存
            clearStudentListCache();
            
            return faceId;
            
        } catch (Exception e) {
            log.error("注册学生人脸失败", e);
            throw new RuntimeException("注册人脸失败: " + e.getMessage());
        }
    }

    @Override
    public List<Map<String, Object>> recognizeFacesInVideo(String videoFilePath) {
        List<String> extractedFrames = null;
        
        try {
            log.info("开始视频人脸识别，视频路径: {}", videoFilePath);
            
            List<Map<String, Object>> matchedStudents = new ArrayList<>();
            
            // 1. 提取视频关键帧（使用 FFmpeg）
            extractedFrames = extractKeyFrames(videoFilePath);
            log.info("提取到 {} 个关键帧", extractedFrames.size());
            
            if (extractedFrames.isEmpty()) {
                log.warn("未能提取到关键帧，跳过人脸识别");
                return matchedStudents;
            }
            
            // 2. 对每个关键帧进行人脸搜索
            Client client = createClient();
            Set<String> matchedStudentNos = new HashSet<>(); // 避免重复
            
            for (String framePath : extractedFrames) {
                try {
                    log.info("处理关键帧路径: {}", framePath);
                    
                    SearchFaceRequest searchRequest = new SearchFaceRequest();
                    searchRequest.setDbName(dbName);
                    
                    // 如果是本地路径，需要上传到OSS
                    String imageUrl;
                    if (framePath.startsWith("http://") || framePath.startsWith("https://")) {
                        // 已经是URL，直接使用
                        imageUrl = framePath;
                        log.info("使用现有URL: {}", imageUrl);
                    } else {
                        // 本地文件，上传到OSS（使用临时key）
                        // 将相对路径转换为绝对路径
                        String absolutePath = framePath;
                        if (framePath.startsWith("/")) {
                            absolutePath = System.getProperty("user.dir") + framePath;
                        } else if (framePath.startsWith(".")) {
                            absolutePath = new File(framePath).getAbsolutePath();
                        }
                        
                        // 检查文件是否存在
                        File file = new File(absolutePath);
                        if (!file.exists()) {
                            log.error("关键帧文件不存在: {}, 绝对路径: {}", framePath, absolutePath);
                            continue;
                        }
                        
                        log.info("开始上传本地文件到OSS: {}", absolutePath);
                        imageUrl = uploadToOSS(absolutePath, "temp_" + System.currentTimeMillis());
                    }
                    
                    searchRequest.setImageUrl(imageUrl);
                    searchRequest.setLimit(5); // 最多返回5个匹配
                    
                    SearchFaceResponse searchResponse = client.searchFace(searchRequest);
                    
                    // 检查响应是否为空
                    if (searchResponse.getBody() == null || searchResponse.getBody().getData() == null) {
                        log.warn("人脸搜索返回空结果");
                        continue;
                    }
                    
                    // 获取MatchList
                    var matchList = searchResponse.getBody().getData().getMatchList();
                    if (matchList == null || matchList.isEmpty()) {
                        log.debug("当前帧未匹配到人脸");
                        continue;
                    }
                    
                    // 遍历匹配列表
                    for (var match : matchList) {
                        var faceItems = match.getFaceItems();
                        if (faceItems == null || faceItems.isEmpty()) {
                            continue;
                        }
                        
                        // 取置信度最高的第一个人脸
                        var topFace = faceItems.get(0);
                        String entityId = topFace.getEntityId();
                        Float confidence = topFace.getConfidence();
                        
                        // 置信度阈值：提高到95以上才认为匹配成功
                        if (confidence >= FACE_CONFIDENCE_THRESHOLD && entityId != null && entityId.startsWith("student_")) {
                            String studentNo = entityId.replace("student_", "");
                            
                            // 避免重复添加
                            if (!matchedStudentNos.contains(studentNo)) {
                                Map<String, Object> studentInfo = getStudentInfo(studentNo, confidence / 100.0f);
                                if (studentInfo != null) {
                                    matchedStudents.add(studentInfo);
                                    matchedStudentNos.add(studentNo);
                                    log.info("匹配到学生: {}, 置信度: {}%", studentNo, confidence);
                                }
                            }
                        }
                    }
                    
                } catch (Exception e) {
                    log.warn("关键帧人脸识别失败: {}", framePath, e);
                }
            }
            
            log.info("视频人脸识别完成，匹配到 {} 个学生（去重前）", matchedStudents.size());
            
            // 去重：同一学生保留置信度最高的记录
            List<Map<String, Object>> deduplicatedStudents = matchedStudents.stream()
                    .collect(java.util.stream.Collectors.toMap(
                            m -> (String) m.get("studentNo"),
                            m -> m,
                            (existing, replacement) -> {
                                double existingConf = ((Number) existing.get("confidence")).doubleValue();
                                double replacementConf = ((Number) replacement.get("confidence")).doubleValue();
                                return replacementConf > existingConf ? replacement : existing;
                            }
                    ))
                    .values()
                    .stream()
                    .collect(java.util.stream.Collectors.toList());
            
            log.info("视频人脸识别完成，匹配到 {} 个学生（去重后）", deduplicatedStudents.size());
            return deduplicatedStudents;
            
        } catch (Exception e) {
            log.error("视频人脸识别失败", e);
            return Collections.emptyList();
        }
    }

    /**
     * 保存照片文件并上传到OSS
     */
    private String savePhotoFile(MultipartFile photoFile) throws Exception {
        String uploadDir = "./uploads/face_photos";
        File dir = new File(uploadDir);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        
        String fileName = UUID.randomUUID().toString() + ".jpg";
        String filePath = uploadDir + File.separator + fileName;
        
        Path path = Paths.get(filePath);
        Files.write(path, photoFile.getBytes());
        
        return filePath;
    }

    /**
     * 上传文件到OSS
     * @param localFilePath 本地文件路径
     * @param identifier 标识符（用于object key命名）
     * @return OSS公网访问URL
     */
    private String uploadToOSS(String localFilePath, String identifier) throws Exception {
        // 创建OSS客户端
        OSS ossClient = new OSSClientBuilder().build(ossEndpoint, ossAccessKeyId, ossAccessKeySecret);
        
        try {
            // 读取本地文件
            File file = new File(localFilePath);
            
            if (!file.exists()) {
                throw new RuntimeException("文件不存在: " + localFilePath);
            }
            
            // 检查文件大小（OSS限制单文件最大5GB，但人脸API要求≤5MB）
            long fileSize = file.length();
            if (fileSize > 5 * 1024 * 1024) {
                log.warn("文件较大({} MB)，可能导致人脸识别失败", fileSize / 1024 / 1024);
            }
            
            // 构造object key：face_photos/temp_xxx.jpg 或 face_photos/video_xxx.mp4
            String extension = localFilePath.contains(".") 
                    ? localFilePath.substring(localFilePath.lastIndexOf(".")) 
                    : ".jpg";
            String objectKey = "face_photos/" + identifier + extension;
            
            log.info("上传文件到OSS - 本地: {}, 大小: {} bytes, OSS key: {}", 
                    localFilePath, fileSize, objectKey);
            
            // 上传到OSS
            ossClient.putObject(ossBucketName, objectKey, file);
            
            // 构造公网访问URL
            String ossUrl = "https://" + ossBucketName + "." + ossEndpoint + "/" + objectKey;
            
            log.info("文件上传到OSS成功: {}", ossUrl);
            return ossUrl;
            
        } finally {
            // 关闭OSS客户端
            ossClient.shutdown();
        }
    }

    /**
     * 提取视频关键帧（使用 FFmpeg）
     * 
     * @param videoFilePath 视频文件路径
     * @return 提取的关键帧文件路径列表
     */
    private List<String> extractKeyFrames(String videoFilePath) throws Exception {
        log.info("开始提取视频关键帧，视频: {}", videoFilePath);
        
        // 创建临时目录存放关键帧
        String tempDir = "./uploads/temp_frames/";
        
        // 使用 FFmpeg 提取关键帧（最多10帧）
        List<String> frames = ffmpegUtils.extractKeyFrames(videoFilePath, tempDir, 10);
        
        log.info("成功提取 {} 个关键帧", frames.size());
        
        if (frames.isEmpty()) {
            log.warn("未能提取到关键帧，请检查视频文件是否有效");
        }
        
        return frames;
    }

    /**
     * 获取学生信息
     */
    private Map<String, Object> getStudentInfo(String studentNo, Float confidence) {
        LambdaQueryWrapper<StudentFace> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(StudentFace::getStudentNo, studentNo);
        wrapper.eq(StudentFace::getStatus, 1);
        
        StudentFace student = studentFaceMapper.selectOne(wrapper);
        if (student == null) {
            log.warn("未找到学生信息: {}", studentNo);
            return null;
        }
        
        Map<String, Object> info = new HashMap<>();
        info.put("studentNo", student.getStudentNo());
        info.put("studentName", student.getStudentName());
        info.put("className", student.getClassName());
        info.put("confidence", Math.round(confidence * 100) / 100.0); // 保留两位小数
        
        return info;
    }

    /**
     * 从阿里云删除人脸实体
     */
    private void deleteFaceFromAliyun(String dbName, String entityId) {
        try {
            Client client = createClient();
            DeleteFaceEntityRequest request = new DeleteFaceEntityRequest();
            request.setDbName(dbName);
            request.setEntityId(entityId);
            client.deleteFaceEntity(request);
            log.info("删除阿里云人脸实体成功: {}", entityId);
        } catch (Exception e) {
            log.warn("删除阿里云人脸实体失败: {}", entityId, e);
        }
    }

    /**
     * 清除学生列表缓存
     */
    private void clearStudentListCache() {
        String pattern = "student:face:list:*";
        redisCacheService.deleteByPattern(pattern);
        log.info("已清除所有学生列表缓存，pattern: {}", pattern);
    }

    @Override
    @Transactional
    public String updateStudentFace(Long studentId, MultipartFile photoFile) {
        try {
            log.info("开始更新学生人脸照片，学生ID: {}", studentId);
            
            // 1. 查询学生信息
            StudentFace student = studentFaceMapper.selectById(studentId);
            if (student == null) {
                throw new RuntimeException("学生不存在");
            }
            
            log.info("找到学生: {}, 学号: {}", student.getStudentName(), student.getStudentNo());
            
            // 2. 保存新照片文件
            String photoPath = savePhotoFile(photoFile);
            log.info("新照片保存成功: {}", photoPath);
            
            // 3. 上传到OSS
            String ossUrl = uploadToOSS(photoPath, student.getStudentNo() + "_update_" + System.currentTimeMillis());
            log.info("新照片上传到OSS成功: {}", ossUrl);
            
            // 4. 调用阿里云API：先删除旧人脸，再添加新人脸
            Client client = createClient();
            
            // 4.1 删除旧的人脸数据
            try {
                DeleteFaceRequest deleteFaceRequest = new DeleteFaceRequest();
                deleteFaceRequest.setDbName(student.getDbName());
                deleteFaceRequest.setFaceId(student.getFaceId());
                client.deleteFace(deleteFaceRequest);
                log.info("删除旧人脸数据成功: {}", student.getFaceId());
            } catch (Exception e) {
                log.warn("删除旧人脸数据失败（可能不存在）: {}", e.getMessage());
            }
            
            // 4.2 添加新的人脸数据
            AddFaceRequest addFaceRequest = new AddFaceRequest();
            addFaceRequest.setDbName(student.getDbName());
            addFaceRequest.setEntityId(student.getEntityId());
            
            // 保持原有的额外数据格式
            String extraData = String.format("%s|%s|%s", 
                student.getStudentNo(), 
                student.getStudentName(), 
                student.getClassName() != null ? student.getClassName() : "");
            addFaceRequest.setExtraData(extraData);
            addFaceRequest.setImageUrl(ossUrl);
            
            log.info("正在添加新人脸图片，OSS URL: {}", ossUrl);
            
            AddFaceResponse addFaceResponse = client.addFace(addFaceRequest);
            String newFaceId = addFaceResponse.getBody().getData().getFaceId();
            
            log.info("阿里云新人脸添加成功，newFaceId: {}", newFaceId);
            
            // 5. 更新数据库中的照片路径和faceId
            student.setPhotoPath(photoPath);
            student.setFaceId(newFaceId);
            studentFaceMapper.updateById(student);
            
            log.info("学生人脸照片更新成功，学生ID: {}, 学号: {}", studentId, student.getStudentNo());
            
            return newFaceId;
            
        } catch (Exception e) {
            log.error("更新学生人脸照片失败，学生ID: {}", studentId, e);
            throw new RuntimeException("更新人脸照片失败: " + e.getMessage());
        }
    }
}
