-- ============================================================
-- 智慧养殖环境监控与预警系统 - 预警告警与工单处置子系统
-- 数据库：alert_workorder  MySQL 8+
-- ============================================================
DROP DATABASE IF EXISTS alert_workorder;
CREATE DATABASE IF NOT EXISTS alert_workorder DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE alert_workorder;

-- 1. 圈舍
CREATE TABLE IF NOT EXISTS barn (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
  barn_code VARCHAR(32) NOT NULL COMMENT '圈舍编号',
  barn_name VARCHAR(64) NOT NULL COMMENT '圈舍名称',
  livestock_type VARCHAR(32) NOT NULL COMMENT '养殖类型',
  location VARCHAR(128) COMMENT '位置',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '养殖圈舍';

-- 2. 传感器设备
CREATE TABLE IF NOT EXISTS sensor_device (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_code VARCHAR(32) NOT NULL UNIQUE COMMENT '设备编号',
  device_name VARCHAR(64) NOT NULL COMMENT '设备名称',
  barn_id BIGINT NOT NULL COMMENT '所属圈舍',
  metric VARCHAR(32) NOT NULL COMMENT '监测指标编码',
  metric_name VARCHAR(32) NOT NULL COMMENT '监测指标名称',
  unit VARCHAR(16) COMMENT '单位',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1在线 0离线',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_barn (barn_id)
) COMMENT '环境传感器设备';

-- 3. 传感器上报数据（HTTP 接口接入的模拟设备数据）
CREATE TABLE IF NOT EXISTS sensor_data (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  device_code VARCHAR(32) NOT NULL,
  barn_id BIGINT NOT NULL,
  metric VARCHAR(32) NOT NULL,
  metric_name VARCHAR(32) NOT NULL,
  value DECIMAL(10,2) NOT NULL COMMENT '采集值',
  unit VARCHAR(16),
  collect_time DATETIME NOT NULL COMMENT '采集时间',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_barn_time (barn_id, collect_time),
  KEY idx_metric (metric)
) COMMENT '传感器采集数据';

-- 4. 预警规则（含告警等级划分阈值）
CREATE TABLE IF NOT EXISTS warn_rule (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  rule_name VARCHAR(64) NOT NULL COMMENT '规则名称',
  barn_id BIGINT COMMENT '适用圈舍，NULL 表示全部',
  livestock_type VARCHAR(32) COMMENT '适用养殖分类，NULL 表示全部分类',
  metric VARCHAR(32) NOT NULL COMMENT '监测指标',
  metric_name VARCHAR(32) NOT NULL,
  unit VARCHAR(16),
  warn_min DECIMAL(10,2) NOT NULL COMMENT '正常下限',
  warn_max DECIMAL(10,2) NOT NULL COMMENT '正常上限',
  grade_minor_ratio DECIMAL(5,2) NOT NULL DEFAULT 10.00 COMMENT '超限百分比 <= 该值 -> 一般',
  grade_major_ratio DECIMAL(5,2) NOT NULL DEFAULT 25.00 COMMENT '超限百分比 <= 该值 -> 较重',
  grade_critical_ratio DECIMAL(5,2) NOT NULL DEFAULT 50.00 COMMENT '超限百分比 <= 该值 -> 严重，超过 -> 紧急',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  remark VARCHAR(255),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_metric (metric)
) COMMENT '环境预警规则';

-- 5. 告警记录
CREATE TABLE IF NOT EXISTS alarm_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alarm_no VARCHAR(32) NOT NULL UNIQUE COMMENT '告警编号',
  rule_id BIGINT NOT NULL,
  barn_id BIGINT NOT NULL,
  barn_name VARCHAR(64),
  device_code VARCHAR(32),
  metric VARCHAR(32) NOT NULL,
  metric_name VARCHAR(32) NOT NULL,
  actual_value DECIMAL(10,2) NOT NULL COMMENT '实际值',
  warn_min DECIMAL(10,2) NOT NULL,
  warn_max DECIMAL(10,2) NOT NULL,
  deviation_ratio DECIMAL(8,2) NOT NULL COMMENT '超限百分比',
  alarm_level TINYINT NOT NULL COMMENT '1一般 2较重 3严重 4紧急',
  alarm_content VARCHAR(255) COMMENT '告警描述',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0待处理 1已转工单 2已关闭 3已忽略',
  ignore_reason VARCHAR(255) COMMENT '忽略原因',
  ignore_operator VARCHAR(32) COMMENT '忽略操作人',
  alarm_time DATETIME NOT NULL COMMENT '告警时间',
  close_time DATETIME,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_level (alarm_level),
  KEY idx_status (status),
  KEY idx_time (alarm_time)
) COMMENT '预警告警记录';

-- 6. 多渠道告警推送日志
CREATE TABLE IF NOT EXISTS alarm_push_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  alarm_id BIGINT NOT NULL,
  alarm_no VARCHAR(32) NOT NULL,
  channel VARCHAR(16) NOT NULL COMMENT 'SITE/SMS/EMAIL/WEBHOOK',
  channel_name VARCHAR(32) NOT NULL,
  receiver VARCHAR(64) NOT NULL COMMENT '接收人/接收地址',
  content VARCHAR(500) NOT NULL COMMENT '推送内容',
  push_status TINYINT NOT NULL DEFAULT 1 COMMENT '1成功 0失败',
  push_time DATETIME NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_alarm (alarm_id)
) COMMENT '告警推送日志';

-- 7. 预警工单
CREATE TABLE IF NOT EXISTS work_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(32) NOT NULL UNIQUE COMMENT '工单编号',
  alarm_id BIGINT,
  alarm_no VARCHAR(32),
  title VARCHAR(128) NOT NULL,
  content VARCHAR(500),
  level TINYINT NOT NULL DEFAULT 1 COMMENT '工单等级，同告警等级',
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0待分派 1处理中 2待验收 3已关闭',
  creator_name VARCHAR(32) NOT NULL,
  handler_id BIGINT,
  handler_name VARCHAR(32),
  deadline DATETIME COMMENT '处置时限',
  assign_time DATETIME,
  finish_time DATETIME,
  close_time DATETIME,
  handle_result VARCHAR(500) COMMENT '处置结果',
  accept_remark VARCHAR(255) COMMENT '验收意见',
  evaluate_score TINYINT COMMENT '满意度评分 1-5',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_status (status),
  KEY idx_alarm (alarm_id)
) COMMENT '预警处置工单';

-- 8. 工单流转记录
CREATE TABLE IF NOT EXISTS work_order_flow (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  action VARCHAR(32) NOT NULL COMMENT '动作',
  from_status TINYINT,
  to_status TINYINT,
  operator VARCHAR(32) NOT NULL,
  remark VARCHAR(255),
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_order (order_id)
) COMMENT '工单流转记录';

-- 9. 运维人员
CREATE TABLE IF NOT EXISTS sys_staff (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  staff_name VARCHAR(32) NOT NULL,
  phone VARCHAR(20),
  email VARCHAR(64),
  role VARCHAR(32) COMMENT '岗位',
  dept VARCHAR(32) COMMENT '部门',
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1在岗 0离岗',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '运维人员';

-- 10. 告警推送通道配置
CREATE TABLE IF NOT EXISTS push_channel (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  channel_code VARCHAR(16) NOT NULL UNIQUE COMMENT 'SITE/SMS/EMAIL/WEBHOOK',
  channel_name VARCHAR(32) NOT NULL,
  receiver VARCHAR(64) COMMENT '默认接收人/地址',
  enabled TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  min_level TINYINT NOT NULL DEFAULT 1 COMMENT '最低触发等级：1一般 2较重 3严重 4紧急',
  remark VARCHAR(255),
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) COMMENT '告警推送通道配置';

-- ==================== 初始化数据 ====================
INSERT INTO barn (barn_code, barn_name, livestock_type, location) VALUES
('B01', '1号育肥舍', '生猪育肥', '养殖一区东侧'),
('B02', '2号产房舍', '母猪产房', '养殖一区西侧'),
('B03', '3号鸡舍', '蛋鸡养殖', '养殖二区北侧');

INSERT INTO sensor_device (device_code, device_name, barn_id, metric, metric_name, unit, status) VALUES
('DEV-B01-T01', '1号舍温度传感器', 1, 'temperature', '空气温度', '℃', 1),
('DEV-B01-H01', '1号舍湿度传感器', 1, 'humidity', '空气湿度', '%RH', 1),
('DEV-B01-N01', '1号舍氨气传感器', 1, 'nh3', '氨气浓度', 'ppm', 1),
('DEV-B01-W01', '1号舍饮水PH传感器', 1, 'ph', '饮水PH', '', 1),
('DEV-B02-T01', '2号舍温度传感器', 2, 'temperature', '空气温度', '℃', 1),
('DEV-B02-C01', '2号舍二氧化碳传感器', 2, 'co2', '二氧化碳浓度', 'ppm', 1),
('DEV-B02-W01', '2号舍饮水温度传感器', 2, 'water_temp', '饮水温度', '℃', 1),
('DEV-B03-N01', '3号鸡舍氨气传感器', 3, 'nh3', '氨气浓度', 'ppm', 1),
('DEV-B03-L01', '3号鸡舍光照传感器', 3, 'light', '光照强度', 'lux', 1);

INSERT INTO warn_rule (rule_name, barn_id, livestock_type, metric, metric_name, unit, warn_min, warn_max, grade_minor_ratio, grade_major_ratio, grade_critical_ratio, enabled, remark) VALUES
('1号育肥舍空气温度预警', 1, '生猪育肥', 'temperature', '空气温度', '℃', 16.00, 28.00, 10.00, 25.00, 50.00, 1, '育肥猪适宜温度 16~28℃'),
('2号产房舍空气温度预警', 2, '母猪产房', 'temperature', '空气温度', '℃', 18.00, 30.00, 10.00, 20.00, 40.00, 1, '产房温度要求更高'),
('圈舍空气湿度预警', NULL, NULL, 'humidity', '空气湿度', '%RH', 40.00, 80.00, 10.00, 25.00, 50.00, 1, '湿度过高易滋生病菌'),
('圈舍氨气浓度预警', NULL, NULL, 'nh3', '氨气浓度', 'ppm', 0.00, 20.00, 20.00, 50.00, 100.00, 1, '氨气超标影响畜禽呼吸道'),
('圈舍二氧化碳浓度预警', NULL, NULL, 'co2', '二氧化碳浓度', 'ppm', 0.00, 1500.00, 10.00, 25.00, 50.00, 1, NULL),
('圈舍饮水PH预警', NULL, NULL, 'ph', '饮水PH', '', 6.50, 8.50, 5.00, 10.00, 20.00, 1, '饮水PH适宜区间 6.5~8.5'),
('圈舍饮水温度预警', NULL, NULL, 'water_temp', '饮水温度', '℃', 10.00, 22.00, 10.00, 25.00, 50.00, 1, NULL),
('鸡舍光照强度预警', 3, '蛋鸡养殖', 'light', '光照强度', 'lux', 10.00, 40.00, 25.00, 60.00, 120.00, 0, '蛋鸡光照管理，默认停用'),
('1号育肥舍氨气浓度预警', 1, '生猪育肥', 'nh3', '氨气浓度', 'ppm', 0.00, 15.00, 20.00, 50.00, 100.00, 1, '育肥猪舍氨气上限 15ppm'),
('2号产房舍二氧化碳浓度预警', 2, '母猪产房', 'co2', '二氧化碳浓度', 'ppm', 0.00, 1200.00, 10.00, 25.00, 50.00, 1, '产房通风要求更高'),
('3号蛋鸡舍空气湿度预警', 3, '蛋鸡养殖', 'humidity', '空气湿度', '%RH', 45.00, 75.00, 10.00, 25.00, 50.00, 1, '蛋鸡舍适宜湿度 45~75%');

INSERT INTO sys_staff (staff_name, phone, email, role, dept, status) VALUES
('尹俊皓', '15776330571', '18388246992@163.com', '系统管理员', '智慧养殖信息中心', 1),
('李慧娜', '13800138001', 'lihuina@farm.com', '环境巡检员', '养殖运维部', 1),
('张伟', '13800138002', 'zhangwei@farm.com', '设备维修工程师', '养殖运维部', 1),
('王芳', '13800138003', 'wangfang@farm.com', '兽医', '养殖技术部', 1);

-- 设备最新采集数据（模拟设备已上报，便于实时监测页面展示）
INSERT INTO sensor_data (device_code, barn_id, metric, metric_name, value, unit, collect_time) VALUES
('DEV-B01-T01', 1, 'temperature', '空气温度', 24.60, '℃', DATE_SUB(NOW(), INTERVAL 6 MINUTE)),
('DEV-B01-H01', 1, 'humidity', '空气湿度', 66.20, '%RH', DATE_SUB(NOW(), INTERVAL 6 MINUTE)),
('DEV-B01-N01', 1, 'nh3', '氨气浓度', 9.40, 'ppm', DATE_SUB(NOW(), INTERVAL 5 MINUTE)),
('DEV-B01-W01', 1, 'ph', '饮水PH', 7.25, '', DATE_SUB(NOW(), INTERVAL 5 MINUTE)),
('DEV-B02-T01', 2, 'temperature', '空气温度', 26.10, '℃', DATE_SUB(NOW(), INTERVAL 4 MINUTE)),
('DEV-B02-C01', 2, 'co2', '二氧化碳浓度', 860.00, 'ppm', DATE_SUB(NOW(), INTERVAL 4 MINUTE)),
('DEV-B02-W01', 2, 'water_temp', '饮水温度', 16.80, '℃', DATE_SUB(NOW(), INTERVAL 3 MINUTE)),
('DEV-B03-N01', 3, 'nh3', '氨气浓度', 11.30, 'ppm', DATE_SUB(NOW(), INTERVAL 3 MINUTE)),
('DEV-B03-L01', 3, 'light', '光照强度', 24.00, 'lux', DATE_SUB(NOW(), INTERVAL 2 MINUTE));

INSERT INTO push_channel (channel_code, channel_name, receiver, enabled, min_level, remark) VALUES
('SITE', '站内消息', '系统管理员', 1, 1, '全等级推送，默认开启'),
('SMS', '短信通知', '15776330571', 1, 2, '较重及以上等级推送至值班管理员手机'),
('EMAIL', '邮件通知', '18388246992@163.com', 1, 3, '严重及以上等级发送至运维邮箱'),
('WEBHOOK', '企业微信机器人', 'https://qyapi.weixin.qq.com/robot/send', 0, 3, '严重及以上等级推送至企业微信告警群，默认关闭');

-- 历史演示数据：近 6 天告警
INSERT INTO alarm_record (alarm_no, rule_id, barn_id, barn_name, device_code, metric, metric_name, actual_value, warn_min, warn_max, deviation_ratio, alarm_level, alarm_content, status, alarm_time, close_time, create_time) VALUES
('AL202612030001', 1, 1, '1号育肥舍', 'DEV-B01-T01', 'temperature', '空气温度', 29.50, 16.00, 28.00, 5.36, 1, '空气温度 29.5℃ 超出正常上限 28.0℃', 2, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 6 DAY)),
('AL202612040001', 3, 1, '1号育肥舍', 'DEV-B01-H01', 'humidity', '空气湿度', 88.00, 40.00, 80.00, 10.00, 2, '空气湿度 88.0%RH 超出正常上限 80.0%RH', 2, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
('AL202612050001', 4, 1, '1号育肥舍', 'DEV-B01-N01', 'nh3', '氨气浓度', 32.00, 0.00, 20.00, 60.00, 4, '氨气浓度 32.0ppm 超出正常上限 20.0ppm', 2, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY)),
('AL202612060001', 2, 2, '2号产房舍', 'DEV-B02-T01', 'temperature', '空气温度', 31.20, 18.00, 30.00, 4.00, 1, '空气温度 31.2℃ 超出正常上限 30.0℃', 2, DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY)),
('AL202612070001', 6, 1, '1号育肥舍', 'DEV-B01-W01', 'ph', '饮水PH', 9.10, 6.50, 8.50, 7.06, 2, '饮水PH 9.1 超出正常上限 8.5', 1, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
('AL202612080001', 5, 2, '2号产房舍', 'DEV-B02-C01', 'co2', '二氧化碳浓度', 2350.00, 0.00, 1500.00, 56.67, 4, '二氧化碳浓度 2350.0ppm 超出正常上限 1500.0ppm', 1, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
('AL202612090001', 3, 3, '3号鸡舍', 'DEV-B01-H01', 'humidity', '空气湿度', 38.50, 40.00, 80.00, 3.75, 1, '空气湿度 38.5%RH 低于正常下限 40.0%RH', 0, DATE_SUB(NOW(), INTERVAL 2 HOUR), NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- 历史工单
INSERT INTO work_order (order_no, alarm_id, alarm_no, title, content, level, status, creator_name, handler_id, handler_name, deadline, assign_time, finish_time, close_time, handle_result, accept_remark, evaluate_score, create_time) VALUES
('WO202612050001', 3, 'AL202612050001', '1号育肥舍氨气浓度超标处置', '氨气浓度达 32ppm，需立即通风并清理粪污。', 4, 3, '系统自动', 2, '李慧娜', DATE_SUB(NOW(), INTERVAL 4 DAY) + INTERVAL 2 HOUR, DATE_SUB(NOW(), INTERVAL 4 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY) + INTERVAL 1 HOUR, DATE_SUB(NOW(), INTERVAL 4 DAY) + INTERVAL 3 HOUR, '已开启全部通风设备，清理粪污并喷洒除臭剂，复测氨气降至 12ppm。', '处置及时，复测正常，予以关闭。', 5, DATE_SUB(NOW(), INTERVAL 4 DAY)),
('WO202612070001', 5, 'AL202612070001', '1号育肥舍饮水PH异常处置', '饮水PH 9.1 偏碱，需检查供水管路并调整水质。', 2, 1, '系统自动', 3, '张伟', DATE_SUB(NOW(), INTERVAL 2 DAY) + INTERVAL 24 HOUR, DATE_SUB(NOW(), INTERVAL 2 DAY), NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY)),
('WO202612080001', 6, 'AL202612080001', '2号产房舍二氧化碳浓度超标处置', '二氧化碳 2350ppm，需加强通风并排查通风设备。', 4, 2, '系统自动', 2, '李慧娜', DATE_SUB(NOW(), INTERVAL 1 DAY) + INTERVAL 2 HOUR, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 20 HOUR), NULL, '已检修通风风机并延长通风时长，复测二氧化碳 1180ppm。', NULL, NULL, DATE_SUB(NOW(), INTERVAL 1 DAY)),
('WO202612090001', 7, 'AL202612090001', '3号鸡舍空气湿度偏低处置', '空气湿度 38.5%，低于适宜下限 40%。', 1, 0, '系统自动', NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR) + INTERVAL 48 HOUR, NULL, NULL, NULL, NULL, NULL, NULL, DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- 工单流转记录
INSERT INTO work_order_flow (order_id, action, from_status, to_status, operator, remark, create_time) VALUES
(1, '创建工单', NULL, 0, '系统自动', '紧急告警自动生成工单', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(1, '分派工单', 0, 1, '尹俊皓', '分派给李慧娜处理', DATE_SUB(NOW(), INTERVAL 4 DAY)),
(1, '处置完成', 1, 2, '李慧娜', '已开启全部通风设备，清理粪污并喷洒除臭剂', DATE_SUB(NOW(), INTERVAL 4 DAY) + INTERVAL 1 HOUR),
(1, '验收通过', 2, 3, '尹俊皓', '处置及时，复测正常，予以关闭。', DATE_SUB(NOW(), INTERVAL 4 DAY) + INTERVAL 3 HOUR),
(2, '创建工单', NULL, 0, '系统自动', '告警自动生成工单', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, '分派工单', 0, 1, '尹俊皓', '分派给张伟处理', DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, '创建工单', NULL, 0, '系统自动', '紧急告警自动生成工单', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, '分派工单', 0, 1, '尹俊皓', '分派给李慧娜处理', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(3, '处置完成', 1, 2, '李慧娜', '已检修通风风机并延长通风时长', DATE_SUB(NOW(), INTERVAL 20 HOUR)),
(4, '创建工单', NULL, 0, '系统自动', '告警自动生成工单', DATE_SUB(NOW(), INTERVAL 2 HOUR));

-- 历史告警推送日志
INSERT INTO alarm_push_log (alarm_id, alarm_no, channel, channel_name, receiver, content, push_status, push_time) VALUES
(5, 'AL202612070001', 'SITE', '站内消息', '系统管理员',
 '【智慧养殖环境预警】1号育肥舍 饮水PH实测 9.1，超出正常范围 6.5~8.5，超限 7.06%，告警等级：较重，请及时处置。', 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 'AL202612070001', 'SMS', '短信通知', '15776330571',
 '【智慧养殖环境预警】1号育肥舍 饮水PH实测 9.1，超出正常范围 6.5~8.5，超限 7.06%，告警等级：较重，请及时处置。', 1, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(6, 'AL202612080001', 'SITE', '站内消息', '系统管理员',
 '【智慧养殖环境预警】2号产房舍 二氧化碳浓度实测 2350ppm，超出正常范围 0~1500ppm，超限 56.67%，告警等级：紧急，请及时处置。', 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(6, 'AL202612080001', 'EMAIL', '邮件通知', '18388246992@163.com',
 '【智慧养殖环境预警】2号产房舍 二氧化碳浓度实测 2350ppm，超出正常范围 0~1500ppm，超限 56.67%，告警等级：紧急，请及时处置。', 1, DATE_SUB(NOW(), INTERVAL 1 DAY)),
(7, 'AL202612090001', 'SITE', '站内消息', '系统管理员',
 '【智慧养殖环境预警】3号鸡舍 空气湿度实测 38.5%RH，低于正常下限 40%RH，超限 3.75%，告警等级：一般，请及时处置。', 1, DATE_SUB(NOW(), INTERVAL 2 HOUR));
