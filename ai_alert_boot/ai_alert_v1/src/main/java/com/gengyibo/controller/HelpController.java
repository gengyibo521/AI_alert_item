package com.gengyibo.controller;

import com.gengyibo.dao.vo.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

/**
 * 帮助文档控制器
 */
@Tag(name = "帮助文档", description = "系统帮助文档相关接口")
@RestController
@RequestMapping("/api/help")
@Slf4j
public class HelpController {

    @Operation(summary = "获取系统帮助信息")
    @GetMapping("/info")
    public Result<Map<String, Object>> getHelpInfo() {
        try {
            Map<String, Object> helpInfo = new HashMap<>();
            
            // 系统基本信息
            helpInfo.put("systemName", "校园AI预警系统");
            helpInfo.put("version", "v1.0");
            helpInfo.put("description", "基于人工智能技术的实时监测平台，主要用于检测和预防校园霸凌事件");
            
            // 功能模块
            String[] modules = {
                "预警事件管理 - 查看和管理所有预警事件",
                "监控看板 - 实时展示系统运行状态和预警统计",
                "远程干预 - 教师或安保人员可进行远程语音喊话",
                "设备管理 - 管理系统中的硬件设备",
                "学生人脸库 - 维护学生人脸信息用于AI识别",
                "通知中心 - 接收和查看系统推送的预警通知"
            };
            helpInfo.put("modules", modules);
            
            // 技术支持信息
            Map<String, String> support = new HashMap<>();
            support.put("email", "support@school-alert.com");
            support.put("phone", "400-XXX-XXXX");
            support.put("workTime", "周一至周五 9:00-18:00");
            helpInfo.put("support", support);
            
            log.info("获取系统帮助信息成功");
            return Result.success(helpInfo);
        } catch (Exception e) {
            log.error("获取帮助信息失败", e);
            return Result.error("获取帮助信息失败: " + e.getMessage());
        }
    }
}
