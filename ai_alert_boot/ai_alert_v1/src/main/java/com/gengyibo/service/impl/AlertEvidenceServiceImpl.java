package com.gengyibo.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.gengyibo.dao.entity.AlertEvidence;
import com.gengyibo.mapper.AlertEvidenceMapper;
import com.gengyibo.service.alert.AlertEvidenceService;
import org.springframework.stereotype.Service;

@Service
public class AlertEvidenceServiceImpl extends ServiceImpl<AlertEvidenceMapper, AlertEvidence> implements AlertEvidenceService {
}