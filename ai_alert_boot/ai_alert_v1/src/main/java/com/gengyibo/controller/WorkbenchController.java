package com.gengyibo.controller;

import com.gengyibo.dao.entity.User;
import com.gengyibo.dao.vo.LoginVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.dao.vo.WorkbenchStatsVO;
import com.gengyibo.service.system.UserService;
import com.gengyibo.service.system.WorkbenchService;
import com.gengyibo.utils.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

/**
 * 个人工作台控制器
 */
@Tag(name = "个人工作台", description = "教师/安保人员个人工作台相关接口")
@RestController
@RequestMapping("/api/workbench")
@RequiredArgsConstructor
@Slf4j
public class WorkbenchController {

    private final WorkbenchService workbenchService;
    private final UserService userService;

    @Operation(summary = "获取个人工作台统计数据")
    @GetMapping("/stats")
    public Result<WorkbenchStatsVO> getWorkbenchStats() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            log.info("查询个人工作台统计，用户ID: {}", userId);
            WorkbenchStatsVO stats = workbenchService.getWorkbenchStats(userId);
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取工作台统计失败", e);
            return Result.error("获取统计数据失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/userinfo")
    public Result<LoginVO> getCurrentUserInfo() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            return Result.error("用户未登录");
        }
        
        try {
            User user = userService.getById(userId);
            if (user == null) {
                return Result.error("用户不存在");
            }
            
            LoginVO loginVO = new LoginVO();
            loginVO.setUserId(user.getId());
            loginVO.setUsername(user.getUsername());
            loginVO.setRealName(user.getRealName());
            loginVO.setRole(user.getRole());
            loginVO.setPhone(user.getPhone());
            
            return Result.success(loginVO);
        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return Result.error("获取用户信息失败: " + e.getMessage());
        }
    }
}
