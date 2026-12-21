package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.mapper.DeviceMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.DeviceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceServiceImpl extends ServiceImpl<DeviceMapper, Device> implements DeviceService {

    private final RedisCacheService redisCacheService;
    
    // 缓存键前缀
    private static final String DEVICE_CACHE_KEY = "device:code:";
    private static final long DEVICE_CACHE_TTL = 10L; // 10分钟

    @Override
    public Device getByDeviceCode(String deviceCode) {
        String cacheKey = DEVICE_CACHE_KEY + deviceCode;
        
        // 尝试从缓存获取
        Device cachedDevice = (Device) redisCacheService.get(cacheKey);
        if (cachedDevice != null) {
            log.debug("从缓存获取设备信息: {}", deviceCode);
            return cachedDevice;
        }
        
        // 从数据库查询
        LambdaQueryWrapper<Device> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Device::getDeviceCode, deviceCode);
        Device device = this.getOne(wrapper);
        
        // 如果找到设备，放入缓存
        if (device != null) {
            redisCacheService.set(cacheKey, device, DEVICE_CACHE_TTL, TimeUnit.MINUTES);
            log.debug("设备信息已缓存: {}", deviceCode);
        }
        
        return device;
    }

    @Override
    public List<Device> getAllDevicesWithCache() {
        String cacheKey = "device:list:all";
        
        // 尝试从缓存获取
        List<Device> cachedList = (List<Device>) redisCacheService.get(cacheKey);
        if (cachedList != null && !cachedList.isEmpty()) {
            log.debug("从缓存获取设备列表，共 {} 条", cachedList.size());
            return cachedList;
        }
        
        // 缓存未命中，查询数据库
        List<Device> devices = this.list();
        
        // 存入缓存 (设置 15 分钟过期)
        if (devices != null) {
            redisCacheService.set(cacheKey, devices, 15, TimeUnit.MINUTES);
            log.info("设备列表已缓存，共 {} 条", devices.size());
        }
        
        return devices;
    }
    
    /**
     * 清除在线设备列表缓存（设备状态变更时调用）
     */
    public void clearOnlineDevicesCache() {
        redisCacheService.delete("device:online:list");
        log.info("已清除在线设备列表缓存");
    }
}
