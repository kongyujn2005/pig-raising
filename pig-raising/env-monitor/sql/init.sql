-- =====================================================================
-- 环境感知与数据采集子系统（env-monitor）建库脚本
-- 库名：env_monitor    后端端口：8101    前端端口：3101    Redis db：1
--
-- 可重复执行说明：本脚本采用「DROP TABLE IF EXISTS 后再 CREATE」的方式，
-- 每次执行都会清空表结构与数据后重建，便于课程演示反复初始化；
-- 注意：重跑会丢失已有数据，请勿在有真实数据的实例上执行。
-- 执行方式：mysql -uroot -p < init.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS env_monitor DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE env_monitor;

-- ---------------------------------------------------------------------
-- 1. 传感器台账
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `sensor`;
CREATE TABLE `sensor` (
  `id`        bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`      varchar(32)  NOT NULL COMMENT '传感器编号，如 TH-001',
  `name`      varchar(64)  NOT NULL COMMENT '传感器名称，如 1号栏舍温湿度传感器',
  `type`      varchar(32)  NOT NULL COMMENT '监测类型：温湿度/氨气/二氧化碳/光照',
  `protocol`  varchar(32)  NOT NULL COMMENT '通信协议：Modbus-TCP/MQTT/HTTP',
  `address`   varchar(64)  NOT NULL COMMENT '通信地址 ip:port',
  `online`    tinyint      NOT NULL DEFAULT 1 COMMENT '是否在线：1在线 0离线',
  `last_time` datetime     DEFAULT NULL COMMENT '最近上报时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_sensor_code` (`code`),
  KEY `idx_sensor_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='传感器台账';

INSERT INTO `sensor` (`code`, `name`, `type`, `protocol`, `address`, `online`, `last_time`) VALUES
('TH-001',  '1号栏舍温湿度传感器',   '温湿度',   'Modbus-TCP', '192.168.1.11:502',  1, '2026-12-14 09:32:10'),
('NH3-001', '1号栏舍氨气传感器',     '氨气',     'Modbus-TCP', '192.168.1.12:502',  1, '2026-12-14 09:32:08'),
('CO2-001', '2号栏舍二氧化碳传感器', '二氧化碳', 'MQTT',       '192.168.1.21:1883', 0, '2026-12-14 08:10:41'),
('TH-002',  '2号栏舍温湿度传感器',   '温湿度',   'Modbus-TCP', '192.168.1.22:502',  1, '2026-12-14 09:32:05'),
('LI-001',  '光照传感器',           '光照',     'HTTP',       '192.168.1.31:8080', 1, '2026-12-14 09:31:58');

-- ---------------------------------------------------------------------
-- 2. 采集任务
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `collect_task`;
CREATE TABLE `collect_task` (
  `id`         bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`       varchar(64) NOT NULL COMMENT '任务名称',
  `sensor_code` varchar(32) NOT NULL COMMENT '关联传感器编号',
  `cron`       varchar(64) NOT NULL COMMENT 'Quartz cron 采集周期',
  `status`     varchar(16) NOT NULL DEFAULT '运行中' COMMENT '状态：运行中/已暂停',
  `last_run`   datetime    DEFAULT NULL COMMENT '最近执行时间',
  `rows_count` int         NOT NULL DEFAULT 0 COMMENT '累计采集条数',
  PRIMARY KEY (`id`),
  KEY `idx_task_sensor_code` (`sensor_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='采集任务';

INSERT INTO `collect_task` (`name`, `sensor_code`, `cron`, `status`, `last_run`, `rows_count`) VALUES
('温湿度整点采集', 'TH-001',  '0 0 * * * ?',    '运行中', '2026-12-14 09:00:00', 1024),
('氨气高频采集',   'NH3-001', '0/30 * * * * ?', '运行中', '2026-12-14 09:31:30', 8452),
('二氧化碳采集',   'CO2-001', '0/60 * * * * ?', '已暂停', '2026-12-14 08:10:00', 512),
('光照强度采集',   'LI-001',  '0/10 * * * * ?', '运行中', '2026-12-14 09:31:50', 3310);

-- ---------------------------------------------------------------------
-- 3. 数据清洗规则
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `clean_rule`;
CREATE TABLE `clean_rule` (
  `id`      bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`    varchar(64)  NOT NULL COMMENT '规则名称',
  `type`    varchar(32)  NOT NULL COMMENT '规则类型：空值过滤/范围校验/去重',
  `field`   varchar(128) NOT NULL COMMENT '作用字段，多个用逗号分隔',
  `action`  varchar(128) NOT NULL COMMENT '处理动作说明',
  `enabled` tinyint      NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `hit`     int          NOT NULL DEFAULT 0 COMMENT '累计命中条数',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='数据清洗规则';

INSERT INTO `clean_rule` (`name`, `type`, `field`, `action`, `enabled`, `hit`) VALUES
('剔除空值',     '空值过滤', 'temperature,humidity',            '丢弃该行',           1, 37),
('温度越界剔除', '范围校验', 'temperature',                     '剔除 -20 ~ 60 之外', 1, 6),
('湿度越界剔除', '范围校验', 'humidity',                        '剔除 0 ~ 100 之外',  1, 2),
('重复数据去重', '去重',     'sensor_code,collect_time',        '保留最新一条',       0, 0);

-- ---------------------------------------------------------------------
-- 4. 环境采集数据
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `env_data`;
CREATE TABLE `env_data` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `collect_time` datetime     NOT NULL COMMENT '采集时间',
  `sensor_code`  varchar(32)  NOT NULL COMMENT '来源传感器编号',
  `temperature`  decimal(5,2) DEFAULT NULL COMMENT '舍内温度（℃）',
  `humidity`     decimal(5,2) DEFAULT NULL COMMENT '舍内湿度（%）',
  `ammonia`      decimal(5,2) DEFAULT NULL COMMENT '氨气浓度（ppm）',
  `co2`          int          DEFAULT NULL COMMENT '二氧化碳浓度（ppm）',
  `light`        int          DEFAULT NULL COMMENT '光照强度（lx）',
  `cleaned`      tinyint      NOT NULL DEFAULT 0 COMMENT '是否已清洗：1已清洗 0未清洗',
  PRIMARY KEY (`id`),
  KEY `idx_data_sensor_time` (`sensor_code`, `collect_time`),
  KEY `idx_data_collect_time` (`collect_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='环境采集数据';

INSERT INTO `env_data` (`collect_time`, `sensor_code`, `temperature`, `humidity`, `ammonia`, `co2`, `light`, `cleaned`) VALUES
('2026-12-14 09:32:10', 'TH-001',  24.60, 68.20, NULL,  NULL, NULL, 1),
('2026-12-14 09:32:08', 'NH3-001', NULL,  NULL,  12.40, NULL, NULL, 1),
('2026-12-14 09:32:05', 'TH-002',  23.90, 70.10, NULL,  NULL, NULL, 1),
('2026-12-14 09:31:58', 'LI-001',  NULL,  NULL,  NULL,  NULL, 320,  1),
('2026-12-14 09:31:50', 'CO2-001', NULL,  NULL,  NULL,  875,  NULL, 1);

-- ---------------------------------------------------------------------
-- 5. 阈值配置（按栏舍 + 指标）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `threshold`;
CREATE TABLE `threshold` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `barn`       varchar(32)  NOT NULL COMMENT '栏舍，如 1号栏舍',
  `metric`     varchar(32)  NOT NULL COMMENT '指标：温度/湿度/氨气/二氧化碳/光照',
  `min_value`  decimal(6,2) NOT NULL COMMENT '下限',
  `max_value`  decimal(6,2) NOT NULL COMMENT '上限',
  `unit`       varchar(16)  NOT NULL COMMENT '单位',
  `level`      varchar(16)  NOT NULL DEFAULT '一般' COMMENT '告警等级：一般/严重',
  `updated_by` varchar(32)  NOT NULL DEFAULT 'system' COMMENT '最近修改人',
  `updated_at` datetime     DEFAULT NULL COMMENT '最近修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_threshold_barn_metric` (`barn`, `metric`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='阈值配置';

INSERT INTO `threshold` (`barn`, `metric`, `min_value`, `max_value`, `unit`, `level`, `updated_by`, `updated_at`) VALUES
('1号栏舍', '温度',       18.00, 28.00,  '℃',   '一般', 'system', '2026-12-10 10:00:00'),
('1号栏舍', '湿度',       40.00, 80.00,  '%',   '一般', 'system', '2026-12-10 10:00:00'),
('1号栏舍', '氨气',        0.00, 20.00,  'ppm', '严重', 'system', '2026-12-10 10:00:00'),
('2号栏舍', '温度',       18.00, 27.00,  '℃',   '一般', 'system', '2026-12-11 09:20:00'),
('2号栏舍', '二氧化碳',  300.00, 1500.00, 'ppm', '严重', 'system', '2026-12-11 09:20:00');

-- ---------------------------------------------------------------------
-- 6. 阈值模板
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `threshold_template`;
CREATE TABLE `threshold_template` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`       varchar(64)  NOT NULL COMMENT '模板名称',
  `scope`      varchar(32)  NOT NULL COMMENT '适用栏舍：育肥舍/保育舍/母猪舍',
  `metrics`    int          NOT NULL DEFAULT 0 COMMENT '包含指标项数',
  `used_by`    int          NOT NULL DEFAULT 0 COMMENT '已套用栏舍数量',
  `remark`     varchar(255) DEFAULT NULL COMMENT '说明',
  `updated_at` datetime     DEFAULT NULL COMMENT '最近更新时间',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='阈值模板';

INSERT INTO `threshold_template` (`name`, `scope`, `metrics`, `used_by`, `remark`, `updated_at`) VALUES
('育肥猪夏季模板',   '育肥舍', 4, 2, '高温高湿环境，氨气阈值收紧',   '2026-12-08 14:30:00'),
('育肥猪冬季模板',   '育肥舍', 4, 3, '保温为主，注意氨气积聚',       '2026-12-09 09:10:00'),
('保育舍通用模板',   '保育舍', 5, 1, '温湿度要求更严格',             '2026-12-05 16:45:00'),
('母猪舍基础模板',   '母猪舍', 3, 0, '预留，待细化',                 '2026-12-01 11:00:00');
