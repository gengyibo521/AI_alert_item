package com.gengyibo.service.system;

import com.baomidou.mybatisplus.extension.service.IService;
import com.gengyibo.dao.entity.Device;

import java.util.List;

public interface DeviceService extends IService<Device> {
    
    Device getByDeviceCode(String deviceCode);

    /**
     * 获取所有设备列表（带缓存）
     */
    List<Device> getAllDevicesWithCache();
}