package com.gengyibo.controller;

import com.gengyibo.dao.dto.LoginDTO;
import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.LoginVO;
import com.gengyibo.dao.vo.PortalMenuVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.system.UserService;
import com.gengyibo.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户端控制器（教师/安保人员）
 */
@Tag(name = "用户端-登录管理", description = "教师和安保人员登录相关接口")
@RestController
@RequestMapping("/api/portal/user")
@RequiredArgsConstructor
@Slf4j
public class PortalUserController {

    private final UserService userService;

    /**
     * 用户端登录（教师/安保人员）
     */
    @Operation(summary = "用户端登录（教师/安保）")
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginDTO loginDTO) {
        try {
            log.info("用户端登录请求: username={}", loginDTO.getUsername());
            
            LoginVO loginVO = userService.login(loginDTO);
            
            // 验证角色是否为 teacher 或 security
            String role = loginVO.getRole();
            if (!"teacher".equals(role) && !"security".equals(role)) {
                return Result.error("仅允许教师或安保人员登录");
            }
            
            log.info("用户端登录成功: username={}, role={}", loginVO.getUsername(), role);
            return Result.success(loginVO);
            
        } catch (Exception e) {
            log.error("用户端登录失败", e);
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前用户信息
     */
    @Operation(summary = "获取当前用户信息")
    @GetMapping("/info")
    public Result<LoginVO> getCurrentUserInfo() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        // 验证角色
        if (!"teacher".equals(user.getRole()) && !"security".equals(user.getRole())) {
            return Result.error("非授权用户");
        }
        
        LoginVO loginVO = new LoginVO();
        loginVO.setUserId(user.getId());
        loginVO.setUsername(user.getUsername());
        loginVO.setRealName(user.getRealName());
        loginVO.setRole(user.getRole());
        
        return Result.success(loginVO);
    }

    /**
     * 退出登录
     */
    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result<String> logout() {
        Long userId = UserContext.getUserId();
        log.info("用户退出登录: userId={}", userId);
        
        // JWT是无状态的，客户端删除token即可
        // 这里可以添加登出日志或其他业务逻辑
        
        return Result.success("退出成功");
    }

    /**
     * 获取用户菜单和权限（根据角色动态返回）
     */
    @Operation(summary = "获取用户菜单")
    @GetMapping("/menu")
    public Result<PortalMenuVO> getUserMenu() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        User user = userService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        
        // 验证角色
        String role = user.getRole();
        if (!"teacher".equals(role) && !"security".equals(role)) {
            return Result.error("非授权用户");
        }
        
        // 构建菜单VO
        PortalMenuVO menuVO = new PortalMenuVO();
        menuVO.setUserId(user.getId());
        menuVO.setUsername(user.getUsername());
        menuVO.setRealName(user.getRealName());
        menuVO.setRole(role);
        
        // 根据角色动态返回菜单
        List<String> menus = getMenuByRole(role);
        List<String> permissions = getPermissionsByRole(role);
        
        menuVO.setMenus(menus);
        menuVO.setPermissions(permissions);
        
        log.info("获取用户菜单成功: userId={}, role={}", userId, role);
        return Result.success(menuVO);
    }

    /**
     * 根据角色获取菜单列表
     */
    private List<String> getMenuByRole(String role) {
        List<String> menus = new ArrayList<>();
        
        // 公共菜单
        menus.add("dashboard");          // 监控看板
        menus.add("alert-list");         // 预警列表
        menus.add("alert-detail");       // 事件详情
        menus.add("intervention");       // 远程干预
        menus.add("notification");       // 通知中心
        menus.add("profile");            // 个人中心
        
        // 教师特有菜单
        if ("teacher".equals(role)) {
            menus.add("student-manage"); // 学生管理
            menus.add("class-report");   // 班级报告
        }
        
        // 安保特有菜单
        if ("security".equals(role)) {
            menus.add("patrol-record");  // 巡逻记录
            menus.add("device-status");  // 设备状态
        }
        
        return menus;
    }

    /**
     * 根据角色获取权限列表
     */
    private List<String> getPermissionsByRole(String role) {
        List<String> permissions = new ArrayList<>();
        
        // 公共权限
        permissions.add("alert:view");           // 查看预警
        permissions.add("alert:handle");         // 处理预警
        permissions.add("intervention:start");   // 发起干预
        permissions.add("notification:view");    // 查看通知
        
        // 教师特有权限
        if ("teacher".equals(role)) {
            permissions.add("student:view");     // 查看学生
            permissions.add("report:generate");  // 生成报告
        }
        
        // 安保特有权限
        if ("security".equals(role)) {
            permissions.add("device:view");      // 查看设备
            permissions.add("patrol:record");    // 记录巡逻
        }
        
        return permissions;
    }
}
