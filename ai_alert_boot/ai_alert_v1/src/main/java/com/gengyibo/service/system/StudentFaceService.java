package com.gengyibo.service.system;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.entity.StudentFace;
import com.gengyibo.dao.vo.StudentFaceVO;

import java.util.List;
import java.util.Map;

/**
 * 学生人脸管理服务接口
 */
public interface StudentFaceService extends IService<StudentFace> {
    
    /**
     * 分页查询学生列表
     */
    Map<String, Object> getStudentList(int pageNum, int pageSize, String studentNo, 
                                       String studentName, String className, Integer status);
    
    /**
     * 删除学生（同步删除阿里云人脸库）
     */
    void deleteStudent(Long id);
    
    /**
     * 更新学生信息
     */
    void updateStudentInfo(Long id, StudentFace student);
    
    /**
     * 更新学生状态
     */
    void updateStudentStatus(Long id, Integer status);
}
