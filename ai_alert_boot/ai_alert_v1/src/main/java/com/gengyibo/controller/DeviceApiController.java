package com.gengyibo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.dao.vo.Result;
import com.gengyibo.service.system.DeviceService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 设备管理控制器（供前端调用）
 */
@Tag(name = "设备管理", description = "设备的增删改查接口")
@RestController
@RequestMapping("/api/device")
@RequiredArgsConstructor
@Slf4j
public class DeviceApiController {

    private final DeviceService deviceService;
    private final com.gengyibo.service.RedisCacheService redisCacheService;

    @Data
    static class AddDeviceRequest {
        private String deviceCode;
        private String deviceName;
        private Integer deviceType;
        private String location;
        private Integer status;
    }

    @Data
    static class UpdateDeviceRequest {
        private String deviceName;
        private String location;
        private Integer status;
    }

    /**
     * 获取设备列表
     */
    @Operation(summary = "获取设备列表")
    @GetMapping("/list")
    public Result<List<Device>> getDeviceList() {
        try {
            log.info("查询所有设备列表（带缓存）");
            
            List<Device> devices = deviceService.getAllDevicesWithCache();
            
            return Result.success(devices);
            
        } catch (Exception e) {
            log.error("查询设备列表失败", e);
            return Result.error("查询失败: " + e.getMessage());
        }
    }

    /**
     * 添加设备
     */
    @Operation(summary = "添加设备")
    @PostMapping("/add")
    public Result<String> addDevice(@RequestBody AddDeviceRequest request) {
        try {
            log.info("新增设备请求: deviceCode={}, deviceName={}", 
                    request.getDeviceCode(), request.getDeviceName());
            
            // 参数校验
            if (request.getDeviceCode() == null || request.getDeviceCode().isEmpty()) {
                return Result.error("设备编号不能为空");
            }
            if (request.getDeviceName() == null || request.getDeviceName().isEmpty()) {
                return Result.error("设备名称不能为空");
            }
            if (request.getDeviceType() == null) {
                return Result.error("设备类型不能为空");
            }
            
            // 检查设备编号是否已存在
            LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(Device::getDeviceCode, request.getDeviceCode());
            if (deviceService.count(wrapper) > 0) {
                return Result.error("设备编号已存在");
            }
            
            // 创建设备
            Device device = new Device();
            device.setDeviceCode(request.getDeviceCode());
            device.setDeviceName(request.getDeviceName());
            device.setDeviceType(request.getDeviceType());
            device.setLocation(request.getLocation());
            device.setStatus(request.getStatus() != null ? request.getStatus() : 1); // 默认在线
            
            deviceService.save(device);
            
            // 清除列表缓存
            redisCacheService.delete("device:list:all");
            log.info("设备创建成功并清除缓存: {}", request.getDeviceCode());
            return Result.success("设备创建成功");
            
        } catch (Exception e) {
            log.error("创建设备失败", e);
            return Result.error("创建失败: " + e.getMessage());
        }
    }

    /**
     * 更新设备信息
     */
    @Operation(summary = "更新设备信息")
    @PutMapping("/update/{id}")
    public Result<String> updateDevice(@PathVariable Long id, @RequestBody UpdateDeviceRequest request) {
        try {
            log.info("编辑设备请求: id={}", id);
            
            Device device = deviceService.getById(id);
            if (device == null) {
                return Result.error("设备不存在");
            }
            
            // 更新字段
            if (request.getDeviceName() != null) {
                device.setDeviceName(request.getDeviceName());
            }
            if (request.getLocation() != null) {
                device.setLocation(request.getLocation());
            }
            if (request.getStatus() != null) {
                device.setStatus(request.getStatus());
            }
            
            deviceService.updateById(device);
            
            // 清除列表缓存和单个设备缓存
            redisCacheService.delete("device:list:all");
            redisCacheService.delete("device:code:" + device.getDeviceCode());
            ((com.gengyibo.service.impl.DeviceServiceImpl) deviceService).clearOnlineDevicesCache();
            log.info("设备更新成功并清除缓存: {}", device.getDeviceCode());
            return Result.success("设备更新成功");
            
        } catch (Exception e) {
            log.error("更新设备失败", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }

    /**
     * 删除设备
     */
    @Operation(summary = "删除设备")
    @DeleteMapping("/delete/{id}")
    public Result<String> deleteDevice(@PathVariable Long id) {
        try {
            log.info("删除设备请求: id={}", id);
            
            Device device = deviceService.getById(id);
            if (device == null) {
                return Result.error("设备不存在");
            }
            
            deviceService.removeById(id);
            
            // 清除列表缓存
            redisCacheService.delete("device:list:all");
            log.info("设备删除成功并清除缓存: {}", device.getDeviceCode());
            return Result.success("设备删除成功");
            
        } catch (Exception e) {
            log.error("删除设备失败", e);
            return Result.error("删除失败: " + e.getMessage());
        }
    }

    /**
     * 更新设备状态
     */
    @Operation(summary = "更新设备状态")
    @PutMapping("/status/{id}")
    public Result<String> updateDeviceStatus(@PathVariable Long id, @RequestBody Map<String, Object> data) {
        try {
            log.info("更新设备状态请求: id={}, data={}", id, data);
            
            Device device = deviceService.getById(id);
            if (device == null) {
                return Result.error("设备不存在");
            }
            
            // 更新状态
            if (data.containsKey("status")) {
                Integer status = (Integer) data.get("status");
                device.setStatus(status);
                deviceService.updateById(device);
                
                // 清除列表缓存、单个设备缓存和在线设备缓存
                redisCacheService.delete("device:list:all");
                redisCacheService.delete("device:code:" + device.getDeviceCode());
                ((com.gengyibo.service.impl.DeviceServiceImpl) deviceService).clearOnlineDevicesCache();
                log.info("设备状态更新成功并清除缓存: {} -> {}", device.getDeviceCode(), status);
                return Result.success("设备状态更新成功");
            } else {
                return Result.error("状态参数不能为空");
            }
            
        } catch (Exception e) {
            log.error("更新设备状态失败", e);
            return Result.error("更新失败: " + e.getMessage());
        }
    }
}
