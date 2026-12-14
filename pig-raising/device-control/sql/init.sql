-- 设备监控与联动控制子系统（device-control）建库脚本
-- 库名固定：device_control；后端端口 8103，接口前缀 /api
-- 说明：演示运行期由后端模拟引擎在内存中生成完整数据；本脚本提供持久化表结构与代表性演示数据。

CREATE DATABASE IF NOT EXISTS device_control
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE device_control;

-- ------------------------------------------------------------------ 监控单元
DROP TABLE IF EXISTS farm_unit;
CREATE TABLE farm_unit (
  id              VARCHAR(32)  NOT NULL COMMENT '监控单元ID',
  name            VARCHAR(64)  NOT NULL COMMENT '单元名称',
  category        VARCHAR(32)  NOT NULL COMMENT '大类：LIVESTOCK/AQUACULTURE/PLANTING',
  category_name   VARCHAR(32)  NOT NULL COMMENT '大类名称',
  species         VARCHAR(32)  NOT NULL COMMENT '品种编码',
  species_name    VARCHAR(32)  NOT NULL COMMENT '品种名称',
  metric_a_name   VARCHAR(32)  NOT NULL COMMENT '主指标名称',
  metric_a_unit   VARCHAR(16)  NOT NULL COMMENT '主指标单位',
  metric_b_name   VARCHAR(32)  NOT NULL COMMENT '次指标名称',
  metric_b_unit   VARCHAR(16)  NOT NULL COMMENT '次指标单位',
  temperature     DECIMAL(6,2) DEFAULT NULL COMMENT '主指标当前值',
  humidity        DECIMAL(6,2) DEFAULT NULL COMMENT '次指标当前值',
  locked          TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否人工锁定',
  locked_by       VARCHAR(32)  DEFAULT NULL COMMENT '锁定人',
  locked_at       DATETIME     DEFAULT NULL COMMENT '锁定时间',
  lock_reason     VARCHAR(128) DEFAULT NULL COMMENT '锁定原因',
  status          VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/WARNING/ALARM',
  updated_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_unit_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='监控单元环境状态';

-- ------------------------------------------------------------------ 设备台账
DROP TABLE IF EXISTS device;
CREATE TABLE device (
  id            VARCHAR(32)  NOT NULL COMMENT '统一设备ID',
  name          VARCHAR(64)  NOT NULL COMMENT '设备名称',
  type          VARCHAR(16)  NOT NULL COMMENT 'FAN/PUMP/AERATOR/VALVE/SENSOR/CAMERA',
  type_name     VARCHAR(32)  NOT NULL COMMENT '设备类型名称',
  house_id      VARCHAR(32)  NOT NULL COMMENT '所属监控单元',
  house_name    VARCHAR(64)  NOT NULL COMMENT '所属单元名称',
  category      VARCHAR(32)  DEFAULT NULL COMMENT '所属大类',
  species       VARCHAR(32)  DEFAULT NULL COMMENT '对应品种',
  sensor_code   VARCHAR(32)  DEFAULT NULL COMMENT '传感器编码（仅传感器）',
  sensor_unit   VARCHAR(16)  DEFAULT NULL COMMENT '传感器单位',
  location      VARCHAR(64)  DEFAULT NULL COMMENT '安装位置',
  protocol      VARCHAR(32)  DEFAULT NULL COMMENT '控制协议',
  rated_power   VARCHAR(16)  DEFAULT NULL COMMENT '额定功率',
  status        VARCHAR(16)  NOT NULL DEFAULT 'ONLINE' COMMENT 'ONLINE/OFFLINE/FAULT',
  running       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否运行',
  level         INT          NOT NULL DEFAULT 0 COMMENT '运行档位',
  current       DECIMAL(6,2) NOT NULL DEFAULT 0 COMMENT '回采电流(A)',
  health        INT          NOT NULL DEFAULT 100 COMMENT '健康度',
  backup_id     VARCHAR(32)  DEFAULT NULL COMMENT '备用设备ID',
  is_backup     TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否备用设备',
  remark        VARCHAR(128) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  KEY idx_device_house (house_id),
  KEY idx_device_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备台账（花名册）';

-- ------------------------------------------------------------------ 传感器读数
DROP TABLE IF EXISTS sensor_reading;
CREATE TABLE sensor_reading (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  house_id     VARCHAR(32)  NOT NULL COMMENT '监控单元ID',
  sensor_code  VARCHAR(32)  NOT NULL COMMENT '传感器编码',
  sensor_name  VARCHAR(32)  NOT NULL COMMENT '传感器名称',
  value        DECIMAL(8,2) NOT NULL COMMENT '采集值',
  unit         VARCHAR(16)  NOT NULL COMMENT '单位',
  status       VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/WARNING/ALARM',
  collected_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_sensor_house_time (house_id, collected_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='传感器实时/历史读数';

-- ------------------------------------------------------------------ 联动规则
DROP TABLE IF EXISTS control_rule;
CREATE TABLE control_rule (
  id                   VARCHAR(32)  NOT NULL COMMENT '规则ID',
  name                 VARCHAR(64)  NOT NULL COMMENT '规则名称',
  house_id             VARCHAR(32)  NOT NULL COMMENT '适用监控单元',
  category             VARCHAR(32)  DEFAULT NULL COMMENT '适用大类',
  metric               VARCHAR(32)  NOT NULL COMMENT '触发指标',
  operator             VARCHAR(8)   NOT NULL COMMENT '比较符 >= / <=',
  threshold            DECIMAL(8,2) NOT NULL COMMENT '触发阈值',
  debounce_seconds     INT          NOT NULL DEFAULT 30 COMMENT '防抖秒数',
  min_interval_seconds INT          NOT NULL DEFAULT 120 COMMENT '指令冷却秒数',
  effective_start      VARCHAR(8)   NOT NULL DEFAULT '00:00' COMMENT '生效开始',
  effective_end        VARCHAR(8)   NOT NULL DEFAULT '23:59' COMMENT '生效结束',
  action               VARCHAR(32)  NOT NULL COMMENT '执行动作',
  fan_level            INT          NOT NULL DEFAULT 1 COMMENT '执行档位',
  fan_count            INT          NOT NULL DEFAULT 1 COMMENT '执行台数',
  start_pump           TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '是否联动水泵',
  stop_threshold       DECIMAL(8,2) NOT NULL COMMENT '停止阈值',
  priority             VARCHAR(16)  NOT NULL DEFAULT 'NORMAL' COMMENT 'EMERGENCY/NORMAL',
  enabled              TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否启用',
  version              INT          NOT NULL DEFAULT 1 COMMENT '规则版本',
  hit_count            INT          NOT NULL DEFAULT 0 COMMENT '命中次数',
  last_hit_at          DATETIME     DEFAULT NULL COMMENT '最近命中时间',
  updated_at           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_rule_house (house_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='联动策略规则';

-- ------------------------------------------------------------------ 执行日志
DROP TABLE IF EXISTS execution_log;
CREATE TABLE execution_log (
  id          VARCHAR(32)  NOT NULL COMMENT '日志ID',
  log_time    DATETIME     NOT NULL COMMENT '执行时间',
  house_id    VARCHAR(32)  NOT NULL COMMENT '监控单元ID',
  house_name  VARCHAR(64)  DEFAULT NULL COMMENT '监控单元名称',
  rule_id     VARCHAR(32)  DEFAULT NULL COMMENT '规则ID',
  rule_name   VARCHAR(64)  DEFAULT NULL COMMENT '规则名称',
  source      VARCHAR(16)  NOT NULL COMMENT 'AUTO/MANUAL/SYSTEM',
  action      VARCHAR(32)  DEFAULT NULL COMMENT '执行动作',
  result      VARCHAR(16)  NOT NULL COMMENT 'SUCCESS/FAILED/FAILOVER/SKIPPED',
  reason      VARCHAR(256) DEFAULT NULL COMMENT '触发/停止原因',
  detail      VARCHAR(512) DEFAULT NULL COMMENT '执行详情',
  trace_id    VARCHAR(40)  DEFAULT NULL COMMENT '全链路追踪号',
  video_url   VARCHAR(256) DEFAULT NULL COMMENT '关联视频事件地址',
  PRIMARY KEY (id),
  KEY idx_log_house_time (house_id, log_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备执行日志（追溯）';

-- ------------------------------------------------------------------ 告警
DROP TABLE IF EXISTS alarm;
CREATE TABLE alarm (
  id          VARCHAR(32)  NOT NULL COMMENT '告警ID',
  alarm_time  DATETIME     NOT NULL COMMENT '告警时间',
  house_id    VARCHAR(32)  NOT NULL COMMENT '监控单元ID',
  house_name  VARCHAR(64)  DEFAULT NULL COMMENT '监控单元名称',
  level       VARCHAR(16)  NOT NULL COMMENT 'CRITICAL/MAJOR/MINOR',
  status      VARCHAR(16)  NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/ACK/RESOLVED',
  message     VARCHAR(256) NOT NULL COMMENT '告警内容',
  channels    VARCHAR(128) DEFAULT NULL COMMENT '通知渠道',
  PRIMARY KEY (id),
  KEY idx_alarm_house_status (house_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备与环境告警';

-- ------------------------------------------------------------------ 视频事件
DROP TABLE IF EXISTS video_event;
CREATE TABLE video_event (
  id          VARCHAR(32)  NOT NULL COMMENT '视频事件ID',
  event_time  DATETIME     NOT NULL COMMENT '事件时间',
  house_id    VARCHAR(32)  NOT NULL COMMENT '监控单元ID',
  event_type  VARCHAR(32)  NOT NULL COMMENT 'HIGH_TEMP_VENT/LOW_OXYGEN/FAULT/MANUAL 等',
  event_name  VARCHAR(64)  DEFAULT NULL COMMENT '事件名称',
  camera_id   VARCHAR(32)  DEFAULT NULL COMMENT '摄像头ID',
  log_id      VARCHAR(32)  DEFAULT NULL COMMENT '关联执行日志ID',
  clip_url    VARCHAR(256) DEFAULT NULL COMMENT '录像片段地址',
  PRIMARY KEY (id),
  KEY idx_video_house_time (house_id, event_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='视频联动事件';

-- ------------------------------------------------------------------ 演示数据
INSERT INTO farm_unit
(id, name, category, category_name, species, species_name,
 metric_a_name, metric_a_unit, metric_b_name, metric_b_unit,
 temperature, humidity, status, updated_at)
VALUES
('HOUSE-1', '1号猪舍', 'LIVESTOCK', '畜禽养殖', 'pig', '生猪',
 '空气温度', '℃', '空气湿度', '%', 28.9, 66.0, 'NORMAL', NOW()),
('HOUSE-2', '2号猪舍', 'LIVESTOCK', '畜禽养殖', 'pig', '生猪',
 '空气温度', '℃', '空气湿度', '%', 27.2, 72.0, 'NORMAL', NOW()),
('HOUSE-3', '3号猪舍', 'LIVESTOCK', '畜禽养殖', 'pig', '生猪',
 '空气温度', '℃', '空气湿度', '%', 25.6, 63.0, 'NORMAL', NOW()),
('AQUA-1', '草鱼塘', 'AQUACULTURE', '水产养殖', 'grassCarp', '草鱼',
 '水温', '℃', '溶解氧', 'mg/L', 24.5, 6.8, 'NORMAL', NOW()),
('PLANT-1', '番茄棚', 'PLANTING', '设施种植', 'tomato', '番茄',
 '土壤温度', '℃', '土壤水分', '%', 22.4, 58.0, 'NORMAL', NOW());

INSERT INTO device
(id, name, type, type_name, house_id, house_name, category, species, sensor_code, sensor_unit,
 location, protocol, rated_power, status, running, level, current, health, backup_id, is_backup, remark)
VALUES
('DEV-SEN-001', '空气温湿度传感器', 'SENSOR', '传感器', 'HOUSE-1', '1号猪舍', 'LIVESTOCK', 'pig', 'airTemp', '℃',
 '东侧墙 1.8m', 'Modbus RTU', '5W', 'ONLINE', 0, 0, 0, 97, NULL, 0, '采集舍内温湿度'),
('DEV-FAN-001', '1#风机', 'FAN', '风机', 'HOUSE-1', '1号猪舍', 'LIVESTOCK', 'pig', NULL, NULL,
 '东侧墙 1.2m', 'Modbus TCP', '1.1kW', 'ONLINE', 1, 1, 1.21, 95, 'DEV-FAN-003', 0, '主用通风机组'),
('DEV-FAN-002', '2#风机', 'FAN', '风机', 'HOUSE-1', '1号猪舍', 'LIVESTOCK', 'pig', NULL, NULL,
 '东侧墙 4.6m', 'Modbus TCP', '1.1kW', 'ONLINE', 1, 1, 1.08, 94, 'DEV-FAN-003', 0, '主用通风机组'),
('DEV-FAN-003', '3#风机', 'FAN', '风机', 'HOUSE-1', '1号猪舍', 'LIVESTOCK', 'pig', NULL, NULL,
 '西侧墙 2.0m', 'Modbus TCP', '1.1kW', 'ONLINE', 0, 0, 0, 96, NULL, 1, '备用通风机组'),
('DEV-PUMP-001', '水帘泵', 'PUMP', '水泵', 'HOUSE-1', '1号猪舍', 'LIVESTOCK', 'pig', NULL, NULL,
 '北侧水帘间', 'Modbus TCP', '0.75kW', 'ONLINE', 0, 0, 0, 93, NULL, 0, '降温水帘循环泵'),
('DEV-AER-001', '1#增氧机', 'AERATOR', '增氧机', 'AQUA-1', '草鱼塘', 'AQUACULTURE', 'grassCarp', NULL, NULL,
 '塘口东侧', 'MQTT', '3kW', 'ONLINE', 0, 0, 0, 96, NULL, 0, '溶氧不足自动增氧'),
('DEV-VALVE-001', '灌溉阀', 'VALVE', '灌溉阀', 'PLANT-1', '番茄棚', 'PLANTING', 'tomato', NULL, NULL,
 '北侧主管', 'Modbus RTU', '24W', 'ONLINE', 0, 0, 0, 95, NULL, 0, '土壤缺水自动灌溉');

INSERT INTO sensor_reading
(house_id, sensor_code, sensor_name, value, unit, status, collected_at)
VALUES
('HOUSE-1', 'airTemp', '空气温度', 28.9, '℃', 'NORMAL', NOW()),
('HOUSE-1', 'airHumidity', '空气湿度', 66.0, '%', 'NORMAL', NOW()),
('HOUSE-1', 'ammonia', '氨气', 12.5, 'ppm', 'NORMAL', NOW()),
('AQUA-1', 'waterTemp', '水温', 24.5, '℃', 'NORMAL', NOW()),
('AQUA-1', 'dissolvedOxygen', '溶解氧', 6.8, 'mg/L', 'NORMAL', NOW()),
('AQUA-1', 'ph', 'pH', 7.6, '', 'NORMAL', NOW()),
('PLANT-1', 'soilTemp', '土壤温度', 22.4, '℃', 'NORMAL', NOW()),
('PLANT-1', 'soilMoisture', '土壤水分', 58.0, '%', 'WARNING', NOW());

INSERT INTO control_rule
(id, name, house_id, category, metric, operator, threshold, debounce_seconds, min_interval_seconds,
 effective_start, effective_end, action, fan_level, fan_count, start_pump, stop_threshold,
 priority, enabled, version, hit_count, last_hit_at)
VALUES
('RULE-001', '夏季猪舍通风降温', 'HOUSE-1', 'LIVESTOCK', 'temperature', '>=', 28.0, 60, 180,
 '00:00', '23:59', 'START_FAN', 1, 2, 0, 26.0, 'NORMAL', 1, 3, 12, NOW()),
('RULE-002', '高温应急强排', 'HOUSE-1', 'LIVESTOCK', 'temperature', '>=', 31.0, 10, 120,
 '00:00', '23:59', 'START_FAN', 2, 3, 1, 26.5, 'EMERGENCY', 1, 1, 0, NULL),
('RULE-003', '2号猪舍常规通风', 'HOUSE-2', 'LIVESTOCK', 'temperature', '>=', 27.5, 30, 180,
 '00:00', '23:59', 'START_FAN', 1, 2, 0, 26.0, 'NORMAL', 1, 2, 6, NOW()),
('RULE-101', '草鱼塘溶氧不足增氧', 'AQUA-1', 'AQUACULTURE', 'dissolvedOxygen', '<=', 4.0, 30, 120,
 '00:00', '23:59', 'START_AERATOR', 1, 1, 0, 6.0, 'NORMAL', 1, 1, 0, NULL),
('RULE-201', '番茄棚土壤缺水灌溉', 'PLANT-1', 'PLANTING', 'soilMoisture', '<=', 45.0, 60, 300,
 '00:00', '23:59', 'START_IRRIGATION', 1, 1, 0, 65.0, 'NORMAL', 1, 1, 0, NULL);

INSERT INTO execution_log
(id, log_time, house_id, house_name, rule_id, rule_name, source, action, result, reason, detail, trace_id)
VALUES
('LOG-DEMO-0001', NOW() - INTERVAL 15 MINUTE, 'HOUSE-1', '1号猪舍', 'RULE-001', '夏季猪舍通风降温',
 'AUTO', 'START_FAN', 'SUCCESS', '温度 28.9℃ ≥ 阈值 28.0℃ 持续 60s',
 '启动 1#风机、2#风机（一档）', 'TRC-DEMO-0001');

INSERT INTO alarm
(id, alarm_time, house_id, house_name, level, status, message, channels)
VALUES
('ALM-DEMO-0001', NOW() - INTERVAL 20 MINUTE, 'HOUSE-3', '3号猪舍', 'MAJOR', 'OPEN',
 '3号猪舍风机通信延迟', '短信,站内信');

INSERT INTO video_event
(id, event_time, house_id, event_type, event_name, camera_id, log_id, clip_url)
VALUES
('VID-DEMO-0001', NOW() - INTERVAL 15 MINUTE, 'HOUSE-1', 'HIGH_TEMP_VENT', '高温通风',
 'CAM-001', 'LOG-DEMO-0001', '/video/clips/HOUSE-1/high-temp-vent.mp4');
