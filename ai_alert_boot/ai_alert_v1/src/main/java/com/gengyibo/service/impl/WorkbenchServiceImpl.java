package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.gengyibo.dao.entity.AlertEvent;
import com.gengyibo.dao.entity.AlertIntervention;
import com.gengyibo.dao.vo.WorkbenchStatsVO;
import com.gengyibo.mapper.AlertEventMapper;
import com.gengyibo.mapper.AlertInterventionMapper;
import com.gengyibo.service.system.WorkbenchService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 个人工作台服务实现
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WorkbenchServiceImpl implements WorkbenchService {

    private final AlertEventMapper alertEventMapper;
    private final AlertInterventionMapper alertInterventionMapper;

    @Override
    public WorkbenchStatsVO getWorkbenchStats(Long userId) {
        WorkbenchStatsVO stats = new WorkbenchStatsVO();
        
        // 获取今天的开始和结束时间
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().plusDays(1).atStartOfDay();
        
        // 1. 今日收到的预警数（所有预警，因为全员推送）
        LambdaQueryWrapper<AlertEvent> todayReceivedWrapper = new LambdaQueryWrapper<>();
        todayReceivedWrapper.ge(AlertEvent::getCreateTime, todayStart)
                           .lt(AlertEvent::getCreateTime, todayEnd);
        Long todayReceivedCount = alertEventMapper.selectCount(todayReceivedWrapper);
        stats.setTodayReceivedCount(todayReceivedCount);
        
        // 2. 今日处理的预警数（当前用户处理的）
        LambdaQueryWrapper<AlertEvent> todayHandledWrapper = new LambdaQueryWrapper<>();
        todayHandledWrapper.eq(AlertEvent::getHandleUserId, userId)
                          .ge(AlertEvent::getHandleTime, todayStart)
                          .lt(AlertEvent::getHandleTime, todayEnd);
        Long todayHandledCount = alertEventMapper.selectCount(todayHandledWrapper);
        stats.setTodayHandledCount(todayHandledCount);
        
        // 3. 今日发起的干预次数
        LambdaQueryWrapper<AlertIntervention> todayInterventionWrapper = new LambdaQueryWrapper<>();
        todayInterventionWrapper.eq(AlertIntervention::getOperatorId, userId)
                               .ge(AlertIntervention::getCreateTime, todayStart)
                               .lt(AlertIntervention::getCreateTime, todayEnd);
        Long todayInterventionCount = alertInterventionMapper.selectCount(todayInterventionWrapper);
        stats.setTodayInterventionCount(todayInterventionCount);
        
        // 4. 待处理的高优先级预警列表（严重程度>=2，未处理，限制5条）
        LambdaQueryWrapper<AlertEvent> pendingWrapper = new LambdaQueryWrapper<>();
        pendingWrapper.eq(AlertEvent::getStatus, 0)  // 0-未处理
                     .ge(AlertEvent::getSeverityLevel, 2)  // 中、高优先级
                     .orderByDesc(AlertEvent::getSeverityLevel)
                     .orderByDesc(AlertEvent::getCreateTime)
                     .last("LIMIT 5");
        List<AlertEvent> pendingAlerts = alertEventMapper.selectList(pendingWrapper);
        stats.setPendingHighPriorityAlerts(pendingAlerts);
        
        log.info("个人工作台统计 - 用户ID: {}, 今日收到: {}, 今日处理: {}, 今日干预: {}", 
                userId, todayReceivedCount, todayHandledCount, todayInterventionCount);
        
        return stats;
    }
}
