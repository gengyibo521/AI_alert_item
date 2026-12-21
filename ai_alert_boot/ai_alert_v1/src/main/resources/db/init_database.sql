-- ========================================
-- 校园AI预警系统 - 数据库初始化脚本
-- 版本: v1.0
-- 日期: 2026-05-01
-- 说明: 包含所有表结构定义和初始测试数据
-- ========================================

-- 设置字符集
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ========================================
-- 1. 硬件设备表
-- ========================================
DROP TABLE IF EXISTS `sys_device`;
CREATE TABLE `sys_device` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '设备ID',
    `device_code` VARCHAR(50) NOT NULL UNIQUE COMMENT '设备编号',
    `device_name` VARCHAR(100) COMMENT '设备名称',
    `device_type` TINYINT NOT NULL COMMENT '设备类型：1-麦克风，2-摄像头，3-一体机',
    `location` VARCHAR(200) COMMENT '安装位置',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-离线，1-在线',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_device_code` (`device_code`),
    INDEX `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='硬件设备表';

-- 插入测试设备数据
INSERT INTO `sys_device` (`device_code`, `device_name`, `device_type`, `location`, `status`) VALUES
('DEV001', '教学楼A区麦克风1号', 1, '教学楼A区3楼走廊', 1),
('DEV002', '教学楼B区麦克风2号', 1, '教学楼B区2楼卫生间附近', 1),
('DEV003', '操场监控一体机', 3, '操场东侧', 1);

-- ========================================
-- 2. 预警事件表
-- ========================================
DROP TABLE IF EXISTS `alert_event`;
CREATE TABLE `alert_event` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '事件ID',
    `event_no` VARCHAR(50) NOT NULL UNIQUE COMMENT '事件编号',
    `device_id` BIGINT NOT NULL COMMENT '触发设备ID',
    `device_code` VARCHAR(50) NOT NULL COMMENT '设备编号',
    `location` VARCHAR(200) COMMENT '事发位置',
    `event_type` TINYINT NOT NULL COMMENT '事件类型：1-语音霸凌，2-肢体冲突，3-其他',
    `severity_level` TINYINT NOT NULL COMMENT '严重程度：1-低，2-中，3-高',
    `ai_confidence` DECIMAL(5,2) COMMENT 'AI置信度(0-1)',
    `ai_analysis` TEXT COMMENT 'AI分析结果',
    `status` TINYINT DEFAULT 0 COMMENT '处理状态：0-未处理，1-处理中，2-已处理，3-误报',
    `handle_user_id` BIGINT COMMENT '处理人ID',
    `handle_time` DATETIME COMMENT '处理时间',
    `handle_remark` VARCHAR(500) COMMENT '处理备注',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `involved_students` TEXT COMMENT '涉事学生信息JSON数组',
    `report_path` VARCHAR(500) COMMENT '报告文件路径',
    `grading_reason` TEXT COMMENT '自动分级原因',
    `face_recognition_status` TINYINT DEFAULT 0 COMMENT '人脸识别状态：0-待确认，1-已确认，2-已否认',
    `face_confirm_user_id` BIGINT COMMENT '确认人ID',
    `face_confirm_time` DATETIME COMMENT '确认时间',
    PRIMARY KEY (`id`),
    INDEX `idx_device_id` (`device_id`),
    INDEX `idx_status` (`status`),
    INDEX `idx_create_time` (`create_time`),
    INDEX `idx_event_no` (`event_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警事件表';

-- ========================================
-- 3. 证据文件表
-- ========================================
DROP TABLE IF EXISTS `alert_evidence`;
CREATE TABLE `alert_evidence` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '证据ID',
    `event_id` BIGINT NOT NULL COMMENT '关联事件ID',
    `evidence_type` TINYINT NOT NULL COMMENT '证据类型：1-音频，2-视频，3-截图',
    `file_path` VARCHAR(500) NOT NULL COMMENT '文件存储路径',
    `file_name` VARCHAR(200) COMMENT '文件名',
    `file_size` BIGINT COMMENT '文件大小(字节)',
    `duration` INT COMMENT '时长(秒)',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
    PRIMARY KEY (`id`),
    INDEX `idx_event_id` (`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警证据文件表';

-- ========================================
-- 4. 预警通知记录表
-- ========================================
DROP TABLE IF EXISTS `alert_notification`;
CREATE TABLE `alert_notification` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '通知ID',
    `event_id` BIGINT NOT NULL COMMENT '关联预警事件ID',
    `event_no` VARCHAR(50) NOT NULL COMMENT '事件编号',
    `notify_type` TINYINT NOT NULL DEFAULT 1 COMMENT '通知类型：1-WebSocket推送，2-短信，3-邮件',
    `recipient_id` BIGINT NOT NULL COMMENT '接收人ID（关联sys_user）',
    `recipient_name` VARCHAR(50) COMMENT '接收人姓名',
    `recipient_role` VARCHAR(20) COMMENT '接收人角色',
    `notify_status` TINYINT DEFAULT 0 COMMENT '通知状态：0-待发送，1-已发送，2-发送失败，3-已读',
    `notify_content` TEXT COMMENT '通知内容',
    `send_time` DATETIME COMMENT '发送时间',
    `read_time` DATETIME COMMENT '阅读时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_event_id` (`event_id`),
    INDEX `idx_recipient_id` (`recipient_id`),
    INDEX `idx_notify_status` (`notify_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警通知记录表';

-- ========================================
-- 5. 系统用户表
-- ========================================
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '密码',
    `real_name` VARCHAR(50) COMMENT '真实姓名',
    `role` VARCHAR(20) COMMENT '角色（teacher-教师, security-安保, admin-管理员）',
    `phone` VARCHAR(20) COMMENT '手机号',
    `status` TINYINT DEFAULT 1 COMMENT '状态（0-禁用, 1-启用）',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 插入测试用户数据（密码均为: 123456）
INSERT INTO `sys_user` (`username`, `password`, `real_name`, `role`, `phone`, `status`) VALUES 
('admin', '123456', '系统管理员', 'admin', '13800138000', 1),
('teacher1', '123456', '张老师', 'teacher', '13800138001', 1),
('security1', '123456', '李保安', 'security', '13800138002', 1);

-- ========================================
-- 6. 远程干预记录表
-- ========================================
DROP TABLE IF EXISTS `alert_intervention`;
CREATE TABLE `alert_intervention` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '干预ID',
    `event_id` BIGINT COMMENT '关联预警事件ID（可选）',
    `device_id` BIGINT NOT NULL COMMENT '目标设备ID',
    `device_code` VARCHAR(50) NOT NULL COMMENT '设备编号',
    `operator_id` BIGINT NOT NULL COMMENT '操作人ID（教师/安保）',
    `operator_name` VARCHAR(50) COMMENT '操作人姓名',
    `intervention_type` TINYINT NOT NULL DEFAULT 1 COMMENT '干预类型：1-语音喊话，2-预设警告音',
    `audio_file_path` VARCHAR(500) COMMENT '录音文件路径（存档用）',
    `duration` INT COMMENT '喊话时长（秒）',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-失败，1-成功，2-进行中',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    INDEX `idx_event_id` (`event_id`),
    INDEX `idx_device_id` (`device_id`),
    INDEX `idx_operator_id` (`operator_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='远程干预记录表';

-- ========================================
-- 7. 学生人脸库表
-- ========================================
DROP TABLE IF EXISTS `sys_student_face`;
CREATE TABLE `sys_student_face` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `student_no` VARCHAR(50) NOT NULL UNIQUE COMMENT '学号',
    `student_name` VARCHAR(50) NOT NULL COMMENT '学生姓名',
    `face_id` VARCHAR(100) NOT NULL COMMENT '阿里云人脸ID',
    `entity_id` VARCHAR(100) NOT NULL COMMENT '阿里云实体ID',
    `db_name` VARCHAR(50) DEFAULT 'school_alert_db' COMMENT '人脸数据库名称',
    `photo_path` VARCHAR(500) COMMENT '证件照路径',
    `class_name` VARCHAR(100) COMMENT '班级',
    `status` TINYINT DEFAULT 1 COMMENT '状态：0-禁用，1-启用',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    INDEX `idx_face_id` (`face_id`),
    INDEX `idx_student_no` (`student_no`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生人脸库表';

-- 插入测试学生数据（可选）
INSERT INTO `sys_student_face` (`student_no`, `student_name`, `face_id`, `entity_id`, `db_name`, `class_name`, `status`) VALUES
('S001', '张三', 'test_face_001', 'test_entity_001', 'school_alert_db', '三年级一班', 1),
('S002', '李四', 'test_face_002', 'test_entity_002', 'school_alert_db', '三年级二班', 1);

SET FOREIGN_KEY_CHECKS = 1;

-- ========================================
-- 初始化完成
-- ========================================
