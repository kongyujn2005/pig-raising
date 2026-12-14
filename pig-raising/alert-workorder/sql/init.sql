-- =====================================================================
-- 预警告警与工单处置子系统（alert-workorder）建库脚本
-- 库名：alert_workorder    后端端口：8102    前端端口：3102    Redis db：2
--
-- 可重复执行说明：本脚本采用「DROP TABLE IF EXISTS 后再 CREATE」的方式，
-- 每次执行都会清空表结构与数据后重建，便于课程演示反复初始化；
-- 注意：重跑会丢失已有数据，请勿在有真实数据的实例上执行。
-- 执行方式：mysql -uroot -p < init.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS alert_workorder DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE alert_workorder;

-- ---------------------------------------------------------------------
-- 1. 告警规则
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `alarm_rule`;
CREATE TABLE `alarm_rule` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`           varchar(64)  NOT NULL COMMENT '规则名称，如 温度过高预警',
  `metric`         varchar(32)  NOT NULL COMMENT '判定指标：温度/湿度/氨气/二氧化碳/光照',
  `condition_desc` varchar(128) NOT NULL COMMENT '判定条件描述，如 温度 > 28.0',
  `duration`       int          NOT NULL DEFAULT 0 COMMENT '持续时长（分钟），连续满足才判定命中',
  `enabled`        tinyint      NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `hit_count`      int          NOT NULL DEFAULT 0 COMMENT '累计命中次数',
  PRIMARY KEY (`id`),
  KEY `idx_rule_metric` (`metric`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='告警规则';

INSERT INTO `alarm_rule` (`name`, `metric`, `condition_desc`, `duration`, `enabled`, `hit_count`) VALUES
('温度过高预警',       '温度',     '温度 > 28.0',        5,  1, 12),
('氨气超限预警',       '氨气',     '氨气 > 20.0',        3,  1, 8),
('湿度过低预警',       '湿度',     '湿度 < 40.0',        10, 1, 3),
('二氧化碳超限预警',   '二氧化碳', '二氧化碳 > 1500',    5,  1, 5),
('光照不足预警',       '光照',     '光照 < 100',         15, 0, 0);

-- ---------------------------------------------------------------------
-- 2. 告警等级
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `alarm_level`;
CREATE TABLE `alarm_level` (
  `id`                 bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`               varchar(32)  NOT NULL COMMENT '等级名称：提示/一般/严重/紧急',
  `color`              varchar(16)  NOT NULL COMMENT '前端展示颜色，如 #E6A23C',
  `response_minutes`   int          NOT NULL DEFAULT 0 COMMENT '要求响应时限（分钟）',
  `escalate_condition` varchar(255) DEFAULT NULL COMMENT '升级条件说明',
  `sort_no`            int          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_level_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='告警等级';

INSERT INTO `alarm_level` (`name`, `color`, `response_minutes`, `escalate_condition`, `sort_no`) VALUES
('提示', '#909399', 120, '2小时内未确认，升级为一般',   1),
('一般', '#E6A23C',  60, '1小时内未响应，升级为严重',   2),
('严重', '#F56C6C',  15, '15分钟内未响应，升级为紧急',  3),
('紧急', '#C45656',   5, '5分钟内未响应，电话通知场长', 4);

-- ---------------------------------------------------------------------
-- 3. 推送渠道
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `push_channel`;
CREATE TABLE `push_channel` (
  `id`             bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`           varchar(64)  NOT NULL COMMENT '渠道名称，如 短信通知',
  `channel_type`   varchar(32)  NOT NULL COMMENT '渠道类型：站内/短信/语音/企业微信',
  `enabled`        tinyint      NOT NULL DEFAULT 1 COMMENT '是否启用：1启用 0停用',
  `target`         varchar(128) NOT NULL COMMENT '推送目标：手机号/群名/接收人',
  `last_push_time` datetime     DEFAULT NULL COMMENT '最近一次推送时间',
  PRIMARY KEY (`id`),
  KEY `idx_channel_type` (`channel_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='推送渠道';

INSERT INTO `push_channel` (`name`, `channel_type`, `enabled`, `target`, `last_push_time`) VALUES
('站内消息',   '站内',    1, '值班看板',          '2026-12-14 09:20:00'),
('短信通知',   '短信',    1, '138****6621',       '2026-12-14 09:21:10'),
('语音电话',   '语音',    1, '场长 139****8802',  '2026-12-14 09:21:35'),
('企业微信群', '企业微信', 0, '养殖一场告警群',     '2026-12-13 18:02:44');

-- ---------------------------------------------------------------------
-- 4. 告警日志
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `alarm_log`;
CREATE TABLE `alarm_log` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `alarm_time`      datetime     NOT NULL COMMENT '告警发生时间',
  `barn`            varchar(32)  NOT NULL COMMENT '告警栏舍，如 1号栏舍',
  `metric`          varchar(32)  NOT NULL COMMENT '告警指标：温度/湿度/氨气/二氧化碳/光照',
  `actual_value`    decimal(8,2) NOT NULL COMMENT '实测值',
  `threshold_value` decimal(8,2) NOT NULL COMMENT '触发阈值',
  `level`           varchar(16)  NOT NULL COMMENT '告警等级：提示/一般/严重/紧急',
  `status`          varchar(16)  NOT NULL DEFAULT '未处理' COMMENT '处置状态：未处理/已转工单/已忽略',
  PRIMARY KEY (`id`),
  KEY `idx_log_alarm_time` (`alarm_time`),
  KEY `idx_log_level` (`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='告警日志';

INSERT INTO `alarm_log` (`alarm_time`, `barn`, `metric`, `actual_value`, `threshold_value`, `level`, `status`) VALUES
('2026-12-14 09:20:12', '1号栏舍', '温度',       30.60,   28.00, '一般', '已转工单'),
('2026-12-14 09:18:40', '1号栏舍', '氨气',       26.40,   20.00, '严重', '已转工单'),
('2026-12-14 08:55:03', '2号栏舍', '二氧化碳', 1680.00, 1500.00, '一般', '未处理'),
('2026-12-13 21:32:18', '2号栏舍', '湿度',       38.50,   40.00, '提示', '已忽略'),
('2026-12-13 17:40:56', '1号栏舍', '温度',       31.20,   28.00, '严重', '已转工单');

-- ---------------------------------------------------------------------
-- 5. 预警工单
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `work_order`;
CREATE TABLE `work_order` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`     varchar(32)  NOT NULL COMMENT '工单号，如 WO20261214001',
  `source_alarm` varchar(128) NOT NULL COMMENT '来源告警，如 氨气超限预警',
  `barn`         varchar(32)  NOT NULL COMMENT '栏舍，如 1号栏舍',
  `description`  varchar(255) NOT NULL COMMENT '问题描述',
  `priority`     varchar(16)  NOT NULL DEFAULT '中' COMMENT '优先级：低/中/高',
  `assignee`     varchar(32)  DEFAULT NULL COMMENT '处置人',
  `deadline`     datetime     DEFAULT NULL COMMENT '要求完成时间',
  `status`       varchar(16)  NOT NULL DEFAULT '待分派' COMMENT '状态：待分派/处理中/已闭环',
  `created_at`   datetime     NOT NULL COMMENT '创建时间',
  `closed_at`    datetime     DEFAULT NULL COMMENT '闭环时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_order_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='预警工单';

INSERT INTO `work_order` (`order_no`, `source_alarm`, `barn`, `description`, `priority`, `assignee`, `deadline`, `status`, `created_at`, `closed_at`) VALUES
('WO20261214001', '氨气超限预警',     '1号栏舍', '氨气浓度连续 3 分钟高于 20ppm，需开窗通风并复测', '高', '张伟',   '2026-12-14 12:00:00', '处理中', '2026-12-14 09:18:45', NULL),
('WO20261214002', '温度过高预警',     '1号栏舍', '舍内温度高于 28℃，需检查风机与水帘运行状态',       '中', '李娜',   '2026-12-14 14:00:00', '处理中', '2026-12-14 09:20:20', NULL),
('WO20261214003', '二氧化碳超限预警', '2号栏舍', '二氧化碳浓度高于 1500ppm，需加强通风',             '中', NULL,     NULL,                  '待分派', '2026-12-14 08:55:10', NULL),
('WO20261213004', '温度过高预警',     '1号栏舍', '夜间温度异常升高，已排查风机控制回路',             '高', '王强',   '2026-12-13 23:00:00', '已闭环', '2026-12-13 17:41:02', '2026-12-13 19:12:36');

-- ---------------------------------------------------------------------
-- 6. 工单流转记录
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `work_order_flow`;
CREATE TABLE `work_order_flow` (
  `id`         bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_id`   bigint       NOT NULL COMMENT '所属工单 id',
  `node`       varchar(32)  NOT NULL COMMENT '流转节点：创建/分派/处理中/闭环',
  `operator`   varchar(32)  NOT NULL COMMENT '操作人',
  `remark`     varchar(255) DEFAULT NULL COMMENT '节点说明',
  `created_at` datetime     NOT NULL COMMENT '节点发生时间',
  PRIMARY KEY (`id`),
  KEY `idx_flow_order_id` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='工单流转记录';

INSERT INTO `work_order_flow` (`order_id`, `node`, `operator`, `remark`, `created_at`) VALUES
(1, '创建', '系统',   '由告警「氨气超限预警」生成工单',                    '2026-12-14 09:18:45'),
(1, '分派', '调度员', '分派给 张伟，要求 2026-12-14 12:00:00 前完成',      '2026-12-14 09:19:30'),
(2, '创建', '系统',   '由告警「温度过高预警」生成工单',                    '2026-12-14 09:20:20'),
(3, '创建', '系统',   '由告警「二氧化碳超限预警」生成工单',                '2026-12-14 08:55:10'),
(4, '创建', '系统',   '由告警「温度过高预警」生成工单',                    '2026-12-13 17:41:02'),
(4, '分派', '调度员', '分派给 王强，要求 2026-12-13 23:00:00 前完成',      '2026-12-13 17:45:11'),
(4, '闭环', '处置人', '已更换风机接触器并复测；处置结果：已恢复正常',      '2026-12-13 19:12:36');
