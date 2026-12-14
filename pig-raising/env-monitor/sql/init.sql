-- ============================================================
-- 智慧养殖环境监控与预警系统
-- 子系统：环境感知与数据采集（env-monitor）
-- 数据库：env_monitor（端口 8101 后端专用库，规范见 docs/数据库总体设计.md）
-- 内容：建库 + 建表（7 张）+ 演示数据 + 最近 24 小时采集数据
-- 使用：mysql -u root -p < sql/init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS env_monitor
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_general_ci;

USE env_monitor;

-- ------------------------------------------------------------
-- 1. em_gateway 通信网关表（传感器通信对接模块）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_gateway;
CREATE TABLE em_gateway (
  id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  gateway_code  VARCHAR(32) NOT NULL COMMENT '网关编号，如 GW-01',
  protocol      VARCHAR(64) NOT NULL COMMENT '通信协议：MQTT / Modbus-TCP / LoRa',
  ip_address    VARCHAR(64) DEFAULT NULL COMMENT '网关 IP 地址',
  device_count  INT         DEFAULT 0 COMMENT '接入设备数',
  latency_ms    INT         DEFAULT 0 COMMENT '平均通信时延（毫秒）',
  online_status TINYINT     DEFAULT 1 COMMENT '在线状态：1 在线 0 离线',
  uptime_days   INT         DEFAULT 0 COMMENT '连续在线天数',
  create_time   DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time   DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_gateway_code (gateway_code)
) ENGINE = InnoDB COMMENT = '通信网关表';

-- ------------------------------------------------------------
-- 2. em_sensor 传感器设备表（传感器通信对接 / 环境数据采集模块）
--    online_status：1 正常 0 离线 2 信号弱
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_sensor;
CREATE TABLE em_sensor (
  id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  sensor_code    VARCHAR(32) NOT NULL COMMENT '传感器编号，如 S-A1-01',
  barn_code      VARCHAR(16) NOT NULL COMMENT '所属栏舍编号，如 A1',
  sensor_type    VARCHAR(32) NOT NULL COMMENT '传感器类型',
  protocol       VARCHAR(32) NOT NULL COMMENT '通信协议：Modbus-RTU / Modbus-TCP / MQTT / LoRa',
  gateway_code   VARCHAR(32) DEFAULT NULL COMMENT '所属网关编号',
  signal_level   TINYINT     DEFAULT 4 COMMENT '信号强度：1~4 格',
  last_heartbeat DATETIME    DEFAULT NULL COMMENT '最后心跳时间',
  latency_ms     INT         DEFAULT 0 COMMENT '通信时延（毫秒）',
  online_status  TINYINT     DEFAULT 1 COMMENT '状态：1 正常 0 离线 2 信号弱',
  create_time    DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_sensor_code (sensor_code),
  KEY idx_sensor_barn (barn_code),
  KEY idx_sensor_gateway (gateway_code)
) ENGINE = InnoDB COMMENT = '传感器设备表';

-- ------------------------------------------------------------
-- 3. em_collect_task 采集任务表（环境数据采集模块）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_collect_task;
CREATE TABLE em_collect_task (
  id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  task_name    VARCHAR(64)  NOT NULL COMMENT '任务名称',
  barn_code    VARCHAR(16)  NOT NULL COMMENT '栏舍编号',
  params       VARCHAR(128) NOT NULL COMMENT '采集参数，如 温湿度/氨气/CO2',
  freq_seconds INT          NOT NULL DEFAULT 10 COMMENT '采集频率（秒/次）',
  today_count  INT          DEFAULT 0 COMMENT '今日采集条数',
  last_collect DATETIME     DEFAULT NULL COMMENT '最后采集时间',
  enabled      TINYINT      DEFAULT 1 COMMENT '是否启用：1 启用 0 停用',
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id),
  KEY idx_task_barn (barn_code)
) ENGINE = InnoDB COMMENT = '环境数据采集任务表';

-- ------------------------------------------------------------
-- 4. em_clean_rule 数据清洗规则表（数据清洗过滤模块）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_clean_rule;
CREATE TABLE em_clean_rule (
  id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  rule_name  VARCHAR(64)  NOT NULL COMMENT '规则名称',
  rule_type  VARCHAR(32)  NOT NULL COMMENT '规则类型：规则过滤 / 插值修复 / 降噪处理 / 去重过滤',
  rule_desc  VARCHAR(255) DEFAULT NULL COMMENT '处理逻辑描述',
  hit_count  INT          DEFAULT 0 COMMENT '今日命中次数',
  enabled    TINYINT      DEFAULT 1 COMMENT '是否启用：1 启用 0 停用',
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT = '数据清洗规则表';

-- ------------------------------------------------------------
-- 5. em_env_data 环境数据表（实时数据展示 / 历史数据存储模块）
--    采集数据时间序列存储方式：
--    · raw_value 保留原始值，param_value 为清洗后值（cleaned=1），双写便于追溯
--    · 查询走 (barn_code, param_key, collect_time) 组合索引
--    · 保留策略：明细 90 天，超期由定时任务降采样为分钟聚合表（预留）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_env_data;
CREATE TABLE em_env_data (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  barn_code    VARCHAR(16)   NOT NULL COMMENT '栏舍编号',
  sensor_code  VARCHAR(32)   DEFAULT NULL COMMENT '传感器编号',
  param_key    VARCHAR(16)   NOT NULL COMMENT '参数标识：temp/hum/nh3/co2/lux/pm',
  param_name   VARCHAR(16)   NOT NULL COMMENT '参数名称：温度/湿度/氨气/CO2/光照/PM2.5',
  param_value  DECIMAL(10,2) NOT NULL COMMENT '参数值（清洗后）',
  unit         VARCHAR(16)   DEFAULT NULL COMMENT '单位',
  raw_value    DECIMAL(10,2) DEFAULT NULL COMMENT '原始值（清洗前，可空）',
  cleaned      TINYINT       DEFAULT 0 COMMENT '是否经过清洗：0 原始 1 已清洗',
  is_abnormal  TINYINT       DEFAULT 0 COMMENT '是否超阈值：0 正常 1 超标',
  collect_time DATETIME      NOT NULL COMMENT '采集时间',
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP COMMENT '入库时间',
  PRIMARY KEY (id),
  KEY idx_env_query (barn_code, param_key, collect_time),
  KEY idx_env_time (collect_time)
) ENGINE = InnoDB COMMENT = '环境数据表';

-- ------------------------------------------------------------
-- 6. em_threshold_config 栏舍阈值配置表（阈值参数配置模块）
--    双侧参数（温度/湿度）：alarm_lower < warn_lower < alarm_upper < warn_upper
--    单侧参数（氨气/CO2/PM2.5）：上下限为空表示不启用该侧
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_threshold_config;
CREATE TABLE em_threshold_config (
  id           BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  barn_code    VARCHAR(16)   NOT NULL COMMENT '栏舍编号',
  param_key    VARCHAR(16)   NOT NULL COMMENT '参数标识',
  warn_lower   DECIMAL(10,2) DEFAULT NULL COMMENT '预警下限',
  alarm_lower  DECIMAL(10,2) DEFAULT NULL COMMENT '告警下限',
  alarm_upper  DECIMAL(10,2) DEFAULT NULL COMMENT '告警上限',
  warn_upper   DECIMAL(10,2) DEFAULT NULL COMMENT '预警上限',
  duration_min INT           DEFAULT 5 COMMENT '持续时长判定（分钟）',
  template_code VARCHAR(32)  DEFAULT NULL COMMENT '来源模板编号',
  update_by    VARCHAR(32)   DEFAULT NULL COMMENT '最后修改人',
  update_time  DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_barn_param (barn_code, param_key)
) ENGINE = InnoDB COMMENT = '栏舍阈值配置表';

-- ------------------------------------------------------------
-- 7. em_threshold_template 阈值模板表（阈值模板管理模块）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS em_threshold_template;
CREATE TABLE em_threshold_template (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  template_code VARCHAR(32)  NOT NULL COMMENT '模板编号，如 TPL-01',
  template_name VARCHAR(64)  NOT NULL COMMENT '模板名称',
  description   VARCHAR(255) DEFAULT NULL COMMENT '模板描述',
  rules_json    TEXT         COMMENT '阈值规则 JSON：{"temp":[下限,上限],...}',
  applied_barns VARCHAR(128) DEFAULT NULL COMMENT '已应用栏舍，逗号分隔',
  update_time   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_template_code (template_code)
) ENGINE = InnoDB COMMENT = '阈值模板表';

-- ============================================================
-- 演示数据
-- ============================================================

INSERT INTO em_gateway (gateway_code, protocol, ip_address, device_count, latency_ms, online_status, uptime_days) VALUES
('GW-01', 'MQTT（4G）',          '10.8.1.11', 42, 86,  1, 32),
('GW-02', 'Modbus-TCP（以太网）', '10.8.1.12', 28, 45,  1, 15),
('GW-03', 'LoRa 无线（470MHz）',  '10.8.1.13', 18, 210, 1, 7);

INSERT INTO em_sensor (sensor_code, barn_code, sensor_type, protocol, gateway_code, signal_level, last_heartbeat, latency_ms, online_status) VALUES
('S-A1-01', 'A1', '温湿度一体',   'Modbus-RTU', 'GW-01', 4, DATE_SUB(NOW(), INTERVAL 2 SECOND),  45,  1),
('S-A1-02', 'A1', '氨气变送器',   'Modbus-RTU', 'GW-01', 3, DATE_SUB(NOW(), INTERVAL 5 SECOND),  62,  1),
('S-A1-03', 'A1', 'CO2传感器',    'Modbus-RTU', 'GW-01', 3, DATE_SUB(NOW(), INTERVAL 8 SECOND),  51,  1),
('S-A1-04', 'A1', '光照粉尘一体', 'Modbus-RTU', 'GW-01', 3, DATE_SUB(NOW(), INTERVAL 4 SECOND),  55,  1),
('S-A2-01', 'A2', '温湿度一体',   'LoRa',       'GW-03', 2, DATE_SUB(NOW(), INTERVAL 60 SECOND), 236, 2),
('S-A2-02', 'A2', '光照度计',     'LoRa',       'GW-03', 3, DATE_SUB(NOW(), INTERVAL 6 SECOND),  198, 1),
('S-B1-01', 'B1', '温湿度一体',   'MQTT',       'GW-01', 4, DATE_SUB(NOW(), INTERVAL 2 SECOND),  72,  1),
('S-B1-02', 'B1', '氨气变送器',   'MQTT',       'GW-01', 3, DATE_SUB(NOW(), INTERVAL 7 SECOND),  88,  1),
('S-C1-01', 'C1', '温湿度一体',   'Modbus-TCP', 'GW-02', 4, DATE_SUB(NOW(), INTERVAL 1 SECOND),  31,  1),
('S-C1-02', 'C1', 'CO2传感器',    'Modbus-TCP', 'GW-02', 4, DATE_SUB(NOW(), INTERVAL 2 SECOND),  38,  1),
('S-D1-01', 'D1', '温湿度一体',   'LoRa',       'GW-03', 1, DATE_SUB(NOW(), INTERVAL 2 HOUR),    0,   0),
('S-D1-02', 'D1', '氨气变送器',   'LoRa',       'GW-03', 3, DATE_SUB(NOW(), INTERVAL 9 SECOND),  187, 1);

INSERT INTO em_collect_task (task_name, barn_code, params, freq_seconds, today_count, last_collect, enabled) VALUES
('A1 舍环境采集',      'A1', '温湿度/氨气/CO2/光照/PM2.5', 10, 12400, DATE_SUB(NOW(), INTERVAL 2 SECOND),  1),
('A2 舍环境采集',      'A2', '温湿度/光照/PM2.5',          10, 11800, DATE_SUB(NOW(), INTERVAL 4 SECOND),  1),
('B1/B2 保育环境采集', 'B1', '温湿度/氨气',                15, 9200,  DATE_SUB(NOW(), INTERVAL 6 SECOND),  1),
('C1 产房精细采集',    'C1', '全参数',                     5,  20600, DATE_SUB(NOW(), INTERVAL 1 SECOND),  1),
('D1 隔离舍采集',      'D1', '温湿度/氨气',                30, 1200,  DATE_SUB(NOW(), INTERVAL 2 HOUR),    0);

INSERT INTO em_clean_rule (rule_name, rule_type, rule_desc, hit_count, enabled) VALUES
('异常值剔除', '规则过滤', '超出物理量程或偏离均值 ±3σ 判为异常并剔除', 842,  1),
('缺失补全',   '插值修复', '短时缺失按前后 5 分钟线性插值补全',          316,  1),
('滑动平滑',   '降噪处理', '3 点滑动窗口均值滤波，抑制毛刺',             2210, 1),
('重复去重',   '去重过滤', '相同时间戳重复上报保留最后一条',             96,   1),
('时间校准',   '对齐归一', '统一对齐至整秒时间轴',                       1265, 1);

INSERT INTO em_threshold_config (barn_code, param_key, warn_lower, alarm_lower, alarm_upper, warn_upper, duration_min, template_code, update_by) VALUES
('A1', 'temp', 18.0,   16.0,   32.0,   34.0,   5,  'TPL-01', '刘杞'),
('A1', 'hum',  55.0,   45.0,   75.0,   80.0,   15, 'TPL-01', '刘杞'),
('A1', 'nh3',  NULL,   NULL,   15.0,   18.0,   3,  'TPL-01', '刘杞'),
('A1', 'co2',  NULL,   NULL,   3000.0, 3500.0, 10, 'TPL-01', '刘杞'),
('A1', 'lux',  50.0,   30.0,   400.0,  500.0,  10, 'TPL-01', '刘杞'),
('A1', 'pm',   NULL,   NULL,   80.0,   100.0,  10, 'TPL-01', '刘杞'),
('B1', 'temp', 24.0,   22.0,   30.0,   32.0,   5,  'TPL-02', '刘杞'),
('B1', 'hum',  55.0,   45.0,   70.0,   78.0,   15, 'TPL-02', '刘杞'),
('B1', 'nh3',  NULL,   NULL,   12.0,   15.0,   3,  'TPL-02', '刘杞');

INSERT INTO em_threshold_template (template_code, template_name, description, rules_json, applied_barns) VALUES
('TPL-01', '育肥舍标准', '适用育肥阶段猪群，兼顾通风与保温',           '{"temp":[18,32],"hum":[55,75],"nh3":[0,15],"co2":[0,3000]}', 'A1,A2,A3'),
('TPL-02', '保育舍标准', '保育猪对温度更敏感，波动控制更严格',         '{"temp":[24,30],"hum":[55,70],"nh3":[0,12],"co2":[0,2500]}', 'B1,B2'),
('TPL-03', '产房专用',   '母猪产房低温高洁净度要求',                   '{"temp":[22,26],"hum":[50,65],"nh3":[0,10],"co2":[0,2000]}', 'C1');

-- ------------------------------------------------------------
-- 生成最近 24 小时采集数据：A1 舍 × 6 参数 × 10 分钟粒度 = 864 行
-- ------------------------------------------------------------
DROP PROCEDURE IF EXISTS seed_env_data;
DELIMITER //
CREATE PROCEDURE seed_env_data()
BEGIN
  DECLARE i INT DEFAULT 0;
  DECLARE ts DATETIME;
  WHILE i < 144 DO
    SET ts = TIMESTAMP(CURDATE(), SEC_TO_TIME(i * 600));
    INSERT INTO em_env_data (barn_code, sensor_code, param_key, param_name, param_value, unit, raw_value, cleaned, is_abnormal, collect_time) VALUES
      ('A1', 'S-A1-01', 'temp', '温度',   ROUND(26.4 + SIN(i / 12) * 1.2, 2),  '°C',    NULL, 1, 0, ts),
      ('A1', 'S-A1-01', 'hum',  '湿度',   ROUND(63.0 + SIN(i / 9) * 4.0, 2),   '%',     NULL, 1, 0, ts),
      ('A1', 'S-A1-02', 'nh3',  '氨气',   ROUND(8.2 + SIN(i / 7) * 1.5, 2),    'ppm',   NULL, 1, 0, ts),
      ('A1', 'S-A1-03', 'co2',  'CO2',    ROUND(1850 + COS(i / 10) * 180, 2),  'ppm',   NULL, 1, 0, ts),
      ('A1', 'S-A1-04', 'lux',  '光照',   ROUND(220 + COS(i / 8) * 60, 2),     'lx',    NULL, 1, 0, ts),
      ('A1', 'S-A1-04', 'pm',   'PM2.5',  ROUND(42 + SIN(i / 6) * 8, 2),       'μg/m³', NULL, 1, 0, ts);
    SET i = i + 1;
  END WHILE;
END //
DELIMITER ;
CALL seed_env_data();
DROP PROCEDURE IF EXISTS seed_env_data;
