package com.gengyibo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.vo.DashboardStatsVO;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.service.system.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 全局监控看板控制器
 */
@Tag(name = "全局监控看板", description = "实时监控统计和预警列表")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;
    private final AlertEventMapper alertEventMapper;

    /**
     * 获取监控看板统计数据
     */
    @Operation(summary = "获取监控看板统计数据")
    @GetMapping("/stats")
    public Result<DashboardStatsVO> getDashboardStats() {
        try {
            log.info("查询监控看板统计数据");
            DashboardStatsVO stats = dashboardService.getDashboardStats();
            return Result.success(stats);
        } catch (Exception e) {
            log.error("获取监控统计数据失败", e);
            return Result.error("获取统计数据失败: " + e.getMessage());
        }
    }

    /**
     * 获取实时预警列表（最新20条）
     */
    @Operation(summary = "获取实时预警列表")
    @GetMapping("/alerts")
    public Result<Map<String, Object>> getRecentAlerts(
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        
        try {
            log.info("查询实时预警列表，页码: {}, 每页: {}", pageNum, pageSize);
            
            Page<AlertEvent> page = new Page<>(pageNum, pageSize);
            LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
            
            // 按创建时间倒序，获取最新的预警
            wrapper.orderByDesc(AlertEvent::getCreateTime);
            
            Page<AlertEvent> resultPage = alertEventMapper.selectPage(page, wrapper);
            
            Map<String, Object> response = new HashMap<>();
            response.put("total", resultPage.getTotal());
            response.put("pageNum", resultPage.getCurrent());
            response.put("pageSize", resultPage.getSize());
            response.put("records", resultPage.getRecords());
            
            return Result.success(response);
            
        } catch (Exception e) {
            log.error("查询预警列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 获取未处理预警列表
     */
    @Operation(summary = "获取未处理预警列表")
    @GetMapping("/alerts/unhandled")
    public Result<List<AlertEvent>> getUnhandledAlerts() {
        try {
            log.info("查询未处理预警列表");
            
            LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AlertEvent::getStatus, 0)  // 0-未处理
                   .orderByDesc(AlertEvent::getCreateTime);
            
            List<AlertEvent> alerts = alertEventMapper.selectList(wrapper);
            
            return Result.success(alerts);
            
        } catch (Exception e) {
            log.error("查询未处理预警列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }
}
