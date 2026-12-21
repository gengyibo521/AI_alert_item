-- ========================================
-- 数据库变更说明
-- ========================================

## 当前状态
✅ 所有必需的数据库表已经存在且结构完整
✅ 测试数据已初始化

## 表清单（7张表）

1. ✅ sys_device - 硬件设备表
2. ✅ alert_event - 预警事件表
3. ✅ alert_evidence - 证据文件表
4. ✅ alert_notification - 通知记录表
5. ✅ sys_user - 系统用户表
6. ✅ alert_intervention - 干预记录表
7. ✅ sys_student_face - 学生人脸库表

## 无需执行任何SQL变更

所有功能所需的数据库结构已经完成，包括：
- 表结构定义
- 索引优化
- 初始测试数据

## 如需重新初始化

执行以下命令：
```bash
mysql -u root -p ai_alert_db < src/main/resources/db/init_database.sql
```

## 注意事项

⚠️ 执行初始化脚本会删除现有数据并重建表
⚠️ 生产环境请勿随意执行DROP TABLE操作
⚠️ 建议先备份重要数据
