package com.gengyibo.service.system;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.dto.ChangePasswordDTO;
import com.gengyibo.dao.dto.LoginDTO;
import com.gengyibo.dao.dto.UpdateUserDTO;
import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.LoginVO;

import java.util.Map;

public interface UserService extends IService<User> {
    
    LoginVO login(LoginDTO loginDTO);
    
    /**
     * 更新用户信息
     */
    void updateUser(UpdateUserDTO updateUserDTO);
    
    /**
     * 修改密码
     */
    void changePassword(ChangePasswordDTO changePasswordDTO);
    
    /**
     * 分页查询用户列表（管理员用）
     */
    Map<String, Object> getUserList(int pageNum, int pageSize, String role, Integer status);
    
    /**
     * 新增用户（管理员用）
     */
    void addUser(User user);
    
    /**
     * 更新用户信息（管理员用）
     */
    void updateUserByAdmin(Long id, User user);
    
    /**
     * 禁用用户（管理员用）
     */
    void disableUser(Long id);
}