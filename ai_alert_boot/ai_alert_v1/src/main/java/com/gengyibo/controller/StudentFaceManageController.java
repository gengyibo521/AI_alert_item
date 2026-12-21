package com.gengyibo.controller;

import com.gengyibo.dao.entity.StudentFace;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.ai.FaceRecognitionService;
import com.gengyibo.service.system.StudentFaceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

/**
 * 学生人脸库管理控制器（管理员专用）
 */
@Tag(name = "学生人脸库管理", description = "学生人脸的增删改查接口（需管理员权限）")
@RestController
@RequestMapping("/api/admin/student-face")
@RequiredArgsConstructor
@Slf4j
public class StudentFaceManageController {

    private final StudentFaceService studentFaceService;
    private final FaceRecognitionService faceRecognitionService;

    /**
     * 学生列表查询（分页+筛选）
     */
    @Operation(summary = "学生列表查询")
    @GetMapping("/list")
    public Result<Map<String, Object>> getStudentList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String className,
            @RequestParam(required = false) Integer status) {
        
        try {
            log.info("查询学生列表请求");
            
            Map<String, Object> result = studentFaceService.getStudentList(
                    pageNum, pageSize, studentNo, studentName, className, status);
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("查询学生列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 删除学生
     */
    @Operation(summary = "删除学生")
    @DeleteMapping("/{id}")
    public Result<String> deleteStudent(@PathVariable Long id) {
        try {
            log.info("删除学生请求，ID: {}", id);
            
            studentFaceService.deleteStudent(id);
            
            return Result.success("删除成功");
            
        } catch (Exception e) {
            log.error("删除学生失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取学生详情
     */
    @Operation(summary = "获取学生详情")
    @GetMapping("/{id}")
    public Result<StudentFace> getStudentDetail(@PathVariable Long id) {
        try {
            log.info("查询学生详情，ID: {}", id);
            
            StudentFace student = studentFaceService.getById(id);
            if (student == null) {
                return Result.error("学生不存在");
            }
            
            return Result.success(student);
            
        } catch (Exception e) {
            log.error("查询学生详情失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 更新学生信息
     */
    @Operation(summary = "更新学生信息")
    @PutMapping("/{id}")
    public Result<String> updateStudent(@PathVariable Long id, @RequestBody StudentFace student) {
        try {
            log.info("更新学生信息，ID: {}", id);
            
            studentFaceService.updateStudentInfo(id, student);
            
            return Result.success("更新成功");
            
        } catch (Exception e) {
            log.error("更新学生信息失败", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * 禁用/启用学生
     */
    @Operation(summary = "禁用/启用学生")
    @PutMapping("/{id}/status")
    public Result<String> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        try {
            log.info("更新学生状态，ID: {}, 状态: {}", id, status);
            
            studentFaceService.updateStudentStatus(id, status);
            
            return Result.success("操作成功");
            
        } catch (Exception e) {
            log.error("更新学生状态失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 更新学生人脸照片
     */
    @Operation(summary = "更新学生人脸照片")
    @PostMapping("/{id}/photo")
    public Result<String> updateStudentPhoto(
            @PathVariable Long id,
            @RequestParam("photoFile") MultipartFile photoFile) {
        try {
            log.info("更新学生人脸照片请求，学生ID: {}", id);
            
            if (photoFile == null || photoFile.isEmpty()) {
                return Result.error("请上传照片文件");
            }
            
            // 检查文件类型
            String contentType = photoFile.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return Result.error("只能上传图片文件");
            }
            
            // 检查文件大小（5MB）
            if (photoFile.getSize() > 5 * 1024 * 1024) {
                return Result.error("图片大小不能超过5MB");
            }
            
            String faceId = faceRecognitionService.updateStudentFace(id, photoFile);
            
            log.info("学生人脸照片更新成功，学生ID: {}, faceId: {}", id, faceId);
            
            return Result.success("照片更新成功");
            
        } catch (Exception e) {
            log.error("更新学生人脸照片失败", e);
            return Result.error(e.getMessage());
        }
    }
}
