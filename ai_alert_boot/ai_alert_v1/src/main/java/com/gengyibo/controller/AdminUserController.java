package com.gengyibo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.system.UserService;
import com.gengyibo.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 管理员用户管理控制器
 */
@Tag(name = "管理员-用户管理", description = "用户增删改查接口（仅管理员）")
@RestController
@RequestMapping("/api/admin/user")
@RequiredArgsConstructor
@Slf4j
public class AdminUserController {

    private final UserService userService;

    /**
     * 验证当前用户是否为管理员
     */
    private void checkAdminPermission() {
        String role = UserContext.getRole();
        if (!"admin".equals(role)) {
            throw new RuntimeException("无权访问，仅管理员可操作");
        }
    }

    @Data
    static class RegisterRequest {
        private String username;
        private String password;
        private String realName;
        private String role;
        private String phone;
    }

    @Data
    static class UpdateRequest {
        private String realName;
        private String phone;
        private Integer status;
    }

    /**
     * 用户列表查询（分页+筛选）
     */
    @Operation(summary = "用户列表查询")
    @GetMapping("/list")
    public Result<Map<String, Object>> getUserList(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "10") int pageSize,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        
        try {
            log.info("查询用户列表，页码: {}, 每页: {}, 角色: {}, 状态: {}", 
                    pageNum, pageSize, role, status);
            
            // 验证管理员权限
            checkAdminPermission();
            
            Map<String, Object> result = userService.getUserList(pageNum, pageSize, role, status);
            
            return Result.success(result);
            
        } catch (Exception e) {
            log.error("查询用户列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 新增用户
     */
    @Operation(summary = "新增用户")
    @PostMapping("/register")
    public Result<String> registerUser(@RequestBody RegisterRequest request) {
        try {
            log.info("新增用户请求: username={}, role={}", request.getUsername(), request.getRole());
            
            // 验证管理员权限
            checkAdminPermission();
            
            // 参数校验
            if (request.getUsername() == null || request.getUsername().isEmpty()) {
                return Result.error("用户名不能为空");
            }
            if (request.getPassword() == null || request.getPassword().isEmpty()) {
                return Result.error("密码不能为空");
            }
            if (request.getRealName() == null || request.getRealName().isEmpty()) {
                return Result.error("真实姓名不能为空");
            }
            if (request.getRole() == null || (!"teacher".equals(request.getRole()) && !"security".equals(request.getRole()))) {
                return Result.error("角色必须是teacher或security");
            }
            
            // 检查用户名是否已存在
            LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(User::getUsername, request.getUsername());
            if (userService.count(wrapper) > 0) {
                return Result.error("用户名已存在");
            }
            
            // 创建用户
            User user = new User();
            user.setUsername(request.getUsername());
            user.setPassword(request.getPassword());
            user.setRealName(request.getRealName());
            user.setRole(request.getRole());
            user.setPhone(request.getPhone());
            user.setStatus(1); // 默认启用
            
            userService.addUser(user);
            
            return Result.success("用户创建成功");
            
        } catch (Exception e) {
            log.error("创建用户失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 编辑用户
     */
    @Operation(summary = "编辑用户")
    @PutMapping("/{id}")
    public Result<String> updateUser(@PathVariable Long id, @RequestBody UpdateRequest request) {
        try {
            log.info("编辑用户请求: id={}", id);
            
            // 验证管理员权限
            checkAdminPermission();
            
            User user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            // 不允许修改admin用户
            if ("admin".equals(user.getRole())) {
                return Result.error("不能修改管理员账号");
            }
            
            // 构建更新对象
            User updateUser = new User();
            updateUser.setRealName(request.getRealName());
            updateUser.setPhone(request.getPhone());
            updateUser.setStatus(request.getStatus());
            
            userService.updateUserByAdmin(id, updateUser);
            
            return Result.success("用户更新成功");
            
        } catch (Exception e) {
            log.error("更新用户失败", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * 禁用用户（软删除）
     */
    @Operation(summary = "禁用用户")
    @DeleteMapping("/{id}")
    public Result<String> disableUser(@PathVariable Long id) {
        try {
            log.info("禁用用户请求: id={}", id);
            
            // 验证管理员权限
            checkAdminPermission();
            
            User user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            // 不允许禁用admin用户
            if ("admin".equals(user.getRole())) {
                return Result.error("不能禁用管理员账号");
            }
            
            userService.disableUser(id);
            
            return Result.success("用户已禁用");
            
        } catch (Exception e) {
            log.error("禁用用户失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 重置密码
     */
    @Operation(summary = "重置密码")
    @PutMapping("/{id}/reset-password")
    public Result<String> resetPassword(@PathVariable Long id, @RequestBody Map<String, String> request) {
        try {
            log.info("重置密码请求: id={}", id);
            
            // 验证管理员权限
            checkAdminPermission();
            
            User user = userService.getById(id);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            // 不允许修改admin用户
            if ("admin".equals(user.getRole())) {
                return Result.error("不能修改管理员密码");
            }
            
            String newPassword = request.get("newPassword");
            if (newPassword == null || newPassword.isEmpty()) {
                return Result.error("新密码不能为空");
            }
            
            user.setPassword(newPassword);
            userService.updateById(user);
            
            log.info("密码重置成功: {}", user.getUsername());
            return Result.success("密码重置成功");
            
        } catch (Exception e) {
            log.error("重置密码失败", e);
            return Result.error("操作失败: " + e.getMessage());
        }
    }
}
