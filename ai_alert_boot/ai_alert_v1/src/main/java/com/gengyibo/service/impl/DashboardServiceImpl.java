package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.Device;
import com.gengyibo.dao.vo.DashboardStatsVO;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.mapper.DeviceMapper;
import com.gengyibo.service.RedisCacheService;
import com.gengyibo.service.system.DashboardService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 监控看板服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private final AlertEventMapper alertEventMapper;
    private final DeviceMapper deviceMapper;
    private final RedisCacheService redisCacheService;
    
    // 缓存键前缀
    private static final String DASHBOARD_CACHE_KEY = "dashboard:stats";

    @Override
    public DashboardStatsVO getDashboardStats() {
        String cacheKey = DASHBOARD_CACHE_KEY;
        
        // 尝试从缓存获取数据
        DashboardStatsVO cachedStats = (DashboardStatsVO) redisCacheService.get(cacheKey);
        if (cachedStats != null) {
            log.debug("从缓存获取监控看板统计数据");
            return cachedStats;
        }
        
        DashboardStatsVO stats = new DashboardStatsVO();
        
        // 获取今天的开始和结束时间
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();
        
        // 1. 今日预警总数
        LambdaQueryWrapper<AlertEvent> todayWrapper = new LambdaQueryWrapper<>();
        todayWrapper.ge(AlertEvent::getCreateTime, todayStart)
                    .lt(AlertEvent::getCreateTime, todayEnd);
        Long todayTotal = alertEventMapper.selectCount(todayWrapper);
        stats.setTodayTotal(todayTotal);
        
        // 2. 未处理预警数（状态为0-未处理）
        LambdaQueryWrapper<AlertEvent> unhandledWrapper = new LambdaQueryWrapper<>();
        unhandledWrapper.eq(AlertEvent::getStatus, 0);
        Long unhandledCount = alertEventMapper.selectCount(unhandledWrapper);
        stats.setUnhandledCount(unhandledCount);
        
        // 3. 已处理预警数（状态为2-已处理）
        LambdaQueryWrapper<AlertEvent> handledWrapper = new LambdaQueryWrapper<>();
        handledWrapper.eq(AlertEvent::getStatus, 2);
        Long handledCount = alertEventMapper.selectCount(handledWrapper);
        stats.setHandledCount(handledCount);
        
        // 4. 高严重程度预警数（严重程度为3-高，且未处理）
        LambdaQueryWrapper<AlertEvent> highSeverityWrapper = new LambdaQueryWrapper<>();
        highSeverityWrapper.eq(AlertEvent::getSeverityLevel, 3)
                          .eq(AlertEvent::getStatus, 0);
        Long highSeverityCount = alertEventMapper.selectCount(highSeverityWrapper);
        stats.setHighSeverityCount(highSeverityCount);
        
        // 4. 设备在线/离线统计
        LambdaQueryWrapper<Device> onlineWrapper = new LambdaQueryWrapper<>();
        onlineWrapper.eq(Device::getStatus, 1);
        Long onlineDeviceCount = deviceMapper.selectCount(onlineWrapper);
        stats.setOnlineDeviceCount(onlineDeviceCount);
        
        LambdaQueryWrapper<Device> offlineWrapper = new LambdaQueryWrapper<>();
        offlineWrapper.eq(Device::getStatus, 0);
        Long offlineDeviceCount = deviceMapper.selectCount(offlineWrapper);
        stats.setOfflineDeviceCount(offlineDeviceCount);
        
        // 5. 近7天预警趋势
        List<Map<String, Object>> last7DaysTrend = getLast7DaysTrend();
        stats.setLast7DaysTrend(last7DaysTrend);
        
        log.info("监控看板统计数据: 今日预警={}, 未处理={}, 高危={}, 在线设备={}, 离线设备={}", 
                todayTotal, unhandledCount, highSeverityCount, onlineDeviceCount, offlineDeviceCount);
        
        // 将数据放入缓存，缓存时间为5分钟
        redisCacheService.set(cacheKey, stats, 5, TimeUnit.MINUTES);
        
        return stats;
    }
    
    /**
     * 获取近7天预警趋势
     */
    private List<Map<String, Object>> getLast7DaysTrend() {
        List<Map<String, Object>> trendList = new ArrayList<>();
        LocalDate today = LocalDate.now();
        
        // 查询近7天的数据
        LocalDateTime startDate = today.minusDays(6).atStartOfDay();
        LocalDateTime endDate = today.plusDays(1).atStartOfDay();
        
        LambdaQueryWrapper<AlertEvent> wrapper = new LambdaQueryWrapper<>();
        wrapper.ge(AlertEvent::getCreateTime, startDate)
               .lt(AlertEvent::getCreateTime, endDate);
        
        List<AlertEvent> events = alertEventMapper.selectList(wrapper);
        
        // 按日期分组统计
        Map<String, Long> eventCountMap = events.stream()
                .collect(Collectors.groupingBy(
                        event -> event.getCreateTime().toLocalDate().toString(),
                        Collectors.counting()
                ));
        
        // 构建完整的7天数据（包括没有数据的日期）
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            String dateStr = date.toString();
            Long count = eventCountMap.getOrDefault(dateStr, 0L);
            
            Map<String, Object> dayData = new HashMap<>();
            dayData.put("date", dateStr);
            dayData.put("count", count);
            trendList.add(dayData);
        }
        
        return trendList;
    }
}
