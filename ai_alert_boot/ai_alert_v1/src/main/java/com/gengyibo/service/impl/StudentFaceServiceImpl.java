package com.gengyibo.service.impl;

import com.aliyun.facebody20191230.Client;
import com.aliyun.facebody20191230.models.DeleteFaceEntityRequest;
import com.aliyun.teaopenapi.models.Config;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gengyibo.dao.entity.StudentFace;
import com.gengyibo.dao.vo.StudentFaceVO;
import com.gengyibo.mapper.StudentFaceMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.StudentFaceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 学生人脸管理服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StudentFaceServiceImpl extends ServiceImpl<StudentFaceMapper, StudentFace> implements StudentFaceService {

    private final RedisCacheService redisCacheService;

    @Value("${aliyun.face.access-key-id:}")
    private String accessKeyId;
    
    @Value("${aliyun.face.access-key-secret:}")
    private String accessKeySecret;
    
    private static final String ENDPOINT = "facebody.cn-shanghai.aliyuncs.com";
    
    // 缓存键前缀
    private static final String STUDENT_LIST_CACHE_KEY = "student:face:list:";
    private static final long STUDENT_CACHE_TTL = 15L; // 15分钟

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
    public Map<String, Object> getStudentList(int pageNum, int pageSize, String studentNo, 
                                              String studentName, String className, Integer status) {
        log.info("查询学生列表，页码: {}, 每页: {}, 学号: {}, 姓名: {}, 班级: {}, 状态: {}", 
                pageNum, pageSize, studentNo, studentName, className, status);
        
        // 构建缓存键（基于查询参数）
        String cacheKey = buildCacheKey(pageNum, pageSize, studentNo, studentName, className, status);
        
        // 尝试从缓存获取
        Map<String, Object> cachedResult = (Map<String, Object>) redisCacheService.get(cacheKey);
        if (cachedResult != null) {
            log.debug("从缓存获取学生列表，共 {} 条记录", ((List<?>) cachedResult.get("records")).size());
            return cachedResult;
        }
        
        Page<StudentFace> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<StudentFace> wrapper = new LambdaQueryWrapper<>();
        
        // 学号搜索（模糊）
        if (studentNo != null && !studentNo.isEmpty()) {
            wrapper.like(StudentFace::getStudentNo, studentNo);
        }
        
        // 姓名搜索（模糊）
        if (studentName != null && !studentName.isEmpty()) {
            wrapper.like(StudentFace::getStudentName, studentName);
        }
        
        // 班级筛选
        if (className != null && !className.isEmpty()) {
            wrapper.eq(StudentFace::getClassName, className);
        }
        
        // 状态筛选
        if (status != null) {
            wrapper.eq(StudentFace::getStatus, status);
        }
        
        // 按创建时间倒序
        wrapper.orderByDesc(StudentFace::getCreateTime);
        
        Page<StudentFace> resultPage = this.page(page, wrapper);
        
        // 转换为VO
        List<StudentFaceVO> voList = resultPage.getRecords().stream().map(student -> {
            StudentFaceVO vo = new StudentFaceVO();
            vo.setId(student.getId());
            vo.setStudentNo(student.getStudentNo());
            vo.setStudentName(student.getStudentName());
            vo.setClassName(student.getClassName());
            vo.setStatus(student.getStatus());
            vo.setStatusText(student.getStatus() == 1 ? "已注册" : "已禁用");
            vo.setCreateTime(student.getCreateTime());
            vo.setUpdateTime(student.getUpdateTime());
            return vo;
        }).collect(Collectors.toList());
        
        Map<String, Object> response = new HashMap<>();
        response.put("total", resultPage.getTotal());
        response.put("pageNum", resultPage.getCurrent());
        response.put("pageSize", resultPage.getSize());
        response.put("records", voList);
        
        log.info("查询成功，共 {} 条记录", resultPage.getTotal());
        
        // 将结果放入缓存
        redisCacheService.set(cacheKey, response, STUDENT_CACHE_TTL, TimeUnit.MINUTES);
        log.debug("学生列表已缓存: {}", cacheKey);
        
        return response;
    }

    @Override
    @Transactional
    public void deleteStudent(Long id) {
        log.info("删除学生，ID: {}", id);
        
        StudentFace student = this.getById(id);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }
        
        try {
            // 1. 从阿里云人脸库删除
            deleteFaceFromAliyun(student.getDbName(), student.getEntityId());
            
            // 2. 从数据库删除
            this.removeById(id);
            
            // 3. 清除相关缓存
            clearStudentListCache();
            
            log.info("学生删除成功: {}", student.getStudentNo());
            
        } catch (Exception e) {
            log.error("删除学生失败", e);
            throw new RuntimeException("删除失败: " + e.getMessage());
        }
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
            // 不抛出异常，继续删除数据库记录
        }
    }
    
    /**
     * 构建缓存键
     */
    private String buildCacheKey(int pageNum, int pageSize, String studentNo, 
                                 String studentName, String className, Integer status) {
        StringBuilder keyBuilder = new StringBuilder(STUDENT_LIST_CACHE_KEY);
        keyBuilder.append("page_").append(pageNum)
                  .append("_size_").append(pageSize);
        
        if (studentNo != null && !studentNo.isEmpty()) {
            keyBuilder.append("_no_").append(studentNo);
        }
        if (studentName != null && !studentName.isEmpty()) {
            keyBuilder.append("_name_").append(studentName);
        }
        if (className != null && !className.isEmpty()) {
            keyBuilder.append("_class_").append(className);
        }
        if (status != null) {
            keyBuilder.append("_status_").append(status);
        }
        
        return keyBuilder.toString();
    }
    
    /**
     * 清除学生列表缓存
     */
    private void clearStudentListCache() {
        // 使用模式匹配清除所有学生列表相关的缓存
        String pattern = STUDENT_LIST_CACHE_KEY + "*";
        redisCacheService.deleteByPattern(pattern);
        log.info("已清除所有学生列表缓存，pattern: {}", pattern);
    }
    
    @Override
    public void updateStudentInfo(Long id, StudentFace student) {
        log.info("更新学生信息，ID: {}", id);
        
        StudentFace existingStudent = this.getById(id);
        if (existingStudent == null) {
            throw new RuntimeException("学生不存在");
        }
        
        // 只允许更新姓名和班级
        existingStudent.setStudentName(student.getStudentName());
        existingStudent.setClassName(student.getClassName());
        
        this.updateById(existingStudent);
        
        // 清除缓存
        clearStudentListCache();
        
        log.info("学生信息更新成功: {}", existingStudent.getStudentNo());
    }
    
    @Override
    public void updateStudentStatus(Long id, Integer status) {
        log.info("更新学生状态，ID: {}, 状态: {}", id, status);
        
        StudentFace student = this.getById(id);
        if (student == null) {
            throw new RuntimeException("学生不存在");
        }
        
        if (status != 0 && status != 1) {
            throw new RuntimeException("状态值无效，必须为0或1");
        }
        
        student.setStatus(status);
        this.updateById(student);
        
        // 清除缓存
        clearStudentListCache();
        
        String statusText = status == 1 ? "启用" : "禁用";
        log.info("学生{}成功: {}", statusText, student.getStudentNo());
    }
}
