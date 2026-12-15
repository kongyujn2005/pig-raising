-- ============================================================
-- 智慧养殖环境监控与预警系统 —— 统一初始化脚本
-- 作用：一次执行完成 6 个库的建库、建表与演示数据导入
-- 环境：MySQL 8.0+（六个库共用同一实例，库名固定不可改）
--
-- 执行（任意工作目录均可）：
--   mysql -uroot -p123456 --default-character-set=utf8mb4 < init-all.sql
-- Windows 也可直接运行同目录下的 init-all.cmd
--
-- 可重复执行：六个子系统脚本均为 DROP / IF NOT EXISTS 后重建并重写演示数据，
-- 重复执行只重置表结构与演示数据，不会报错；执行后可见文末校验输出。
--
-- 数据来源：本文件由下列六个子系统的 sql/init.sql 按序拼接生成，
-- 各子系统目录下的 init.sql 才是唯一维护入口，请勿只改本文件。
--   1) system-base/sql/init.sql      -> system_base
--   2) env-monitor/sql/init.sql      -> env_monitor
--   3) alert-workorder/sql/init.sql  -> alert_workorder
--   4) device-control/sql/init.sql   -> device_control
--   5) farm-business/sql/init.sql    -> farm_business
--   6) stat-report/sql/init.sql      -> stat_report
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ############################################################
-- 【1/6】系统基础支撑（system-base） -> 数据库 system_base
-- 源文件：pig-raising/system-base/sql/init.sql
-- ############################################################

-- =====================================================================
-- 系统基础支撑子系统（system-base）建库脚本
-- 库名：system_base    后端端口：8106    前端端口：3106    Redis db：5
--
-- 可重复执行说明：本脚本采用「DROP TABLE IF EXISTS 后再 CREATE」的方式，
-- 每次执行都会清空表结构与数据后重建，便于课程演示反复初始化；
-- 注意：重跑会丢失已有数据，请勿在有真实数据的实例上执行。
-- 执行方式：mysql -uroot -p < init.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS system_base DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE system_base;

-- ---------------------------------------------------------------------
-- 1. 角色表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_role`;
CREATE TABLE `sys_role` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `role_code`   varchar(32)  NOT NULL COMMENT '角色编码，如 ADMIN / FARM_MGR',
  `role_name`   varchar(32)  NOT NULL COMMENT '角色名称，如 超级管理员',
  `description` varchar(255) DEFAULT NULL COMMENT '角色说明',
  `menu_keys`   varchar(512) NOT NULL DEFAULT '' COMMENT '菜单权限标识，逗号分隔，如 user:list,user:add',
  `status`      tinyint      NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `created_at`  datetime     DEFAULT NULL COMMENT '创建时间',
  `updated_at`  datetime     DEFAULT NULL COMMENT '最近修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='角色定义';

INSERT INTO `sys_role` (`role_code`, `role_name`, `description`, `menu_keys`, `status`, `created_at`, `updated_at`) VALUES
('ADMIN', '超级管理员', '拥有全部菜单与数据权限，仅限场长与信息化负责人使用',
 'user:list,user:add,user:edit,user:status,user:password,role:list,role:add,role:edit,role:status,log:list,log:detail,log:export,config:view,config:edit,backup:list,backup:create,backup:restore,backup:delete',
 1, '2026-11-01 09:00:00', '2026-12-10 10:00:00'),
('FARM_MGR', '养殖场长', '管理本场人员、角色与系统配置，可执行备份与恢复',
 'user:list,user:add,user:edit,user:status,user:password,role:list,log:list,log:detail,log:export,config:view,config:edit,backup:list,backup:create,backup:restore,backup:delete',
 1, '2026-11-01 09:10:00', '2026-12-11 09:15:00'),
('OPERATOR', '值班操作员', '仅可查看人员与日志，允许查看配置并执行日常手动备份',
 'user:list,role:list,log:list,log:detail,log:export,config:view,backup:list,backup:create,backup:restore',
 1, '2026-11-02 14:25:00', '2026-12-14 08:47:02'),
('AUDITOR', '审计专员', '只读查看人员、角色与操作日志，支持日志导出留档',
 'user:list,role:list,log:list,log:detail,log:export,config:view',
 1, '2026-11-05 10:40:00', '2026-12-05 11:20:00'),
('VIEWER', '只读访客', '演示账号专用，仅浏览列表，不可做任何写操作',
 'user:list,role:list,log:list,config:view',
 0, '2026-11-12 16:05:00', '2026-12-03 17:45:00');

-- ---------------------------------------------------------------------
-- 2. 用户表（role_id 关联 sys_role.id）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_user`;
CREATE TABLE `sys_user` (
  `id`              bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`        varchar(32) NOT NULL COMMENT '登录账号',
  `password`        varchar(64) NOT NULL DEFAULT 'Pig@2026' COMMENT '登录密码，演示库存明文，实际项目应加密',
  `real_name`       varchar(32) NOT NULL COMMENT '真实姓名',
  `phone`           varchar(20) NOT NULL COMMENT '手机号',
  `role_id`         bigint      NOT NULL COMMENT '所属角色，关联 sys_role.id',
  `status`          tinyint     NOT NULL DEFAULT 1 COMMENT '状态：1启用 0停用',
  `last_login_time` datetime    DEFAULT NULL COMMENT '最近登录时间',
  `created_at`      datetime    DEFAULT NULL COMMENT '创建时间',
  `updated_at`      datetime    DEFAULT NULL COMMENT '最近修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_username` (`username`),
  KEY `idx_user_role_id` (`role_id`),
  KEY `idx_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='平台用户';

INSERT INTO `sys_user` (`username`, `password`, `real_name`, `phone`, `role_id`, `status`, `last_login_time`, `created_at`, `updated_at`) VALUES
('admin',     'Pig@2026', '王建军', '13800138001', 1, 1, '2026-12-14 08:52:31', '2026-11-01 09:00:00', '2026-12-10 10:00:00'),
('zhangwei',  'Pig@2026', '张伟',   '13812345678', 2, 1, '2026-12-14 09:02:11', '2026-11-01 09:20:00', '2026-12-11 09:15:00'),
('liyan',     'Pig@2026', '李艳',   '13905516621', 3, 1, '2026-12-14 08:31:47', '2026-11-02 14:30:00', '2026-12-14 08:31:47'),
('chenqiang', 'Pig@2026', '陈强',   '13600783382', 3, 1, '2026-12-13 18:31:02', '2026-11-03 08:15:00', '2026-12-13 18:31:07'),
('zhaomin',   'Pig@2026', '赵敏',   '13711229876', 4, 1, '2026-12-13 17:20:39', '2026-11-05 10:45:00', '2026-12-13 17:20:45'),
('sunhaoran', 'Pig@2026', '孙浩然', '13500664412', 5, 0, '2026-12-03 17:41:05', '2026-11-12 16:10:00', '2026-12-13 18:31:07');

-- ---------------------------------------------------------------------
-- 3. 操作日志表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `operation_log`;
CREATE TABLE `operation_log` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `operator`    varchar(32)  NOT NULL COMMENT '操作人姓名',
  `module`      varchar(32)  NOT NULL COMMENT '所属模块，如 人员权限管理',
  `action_type` varchar(16)  NOT NULL COMMENT '操作类型：新增/修改/删除/查询/登录/备份/导出/停用',
  `ip`          varchar(64)  DEFAULT NULL COMMENT '来源 IP',
  `cost_ms`     int          NOT NULL DEFAULT 0 COMMENT '接口耗时（毫秒）',
  `result`      varchar(16)  NOT NULL DEFAULT '成功' COMMENT '执行结果：成功/失败',
  `detail`      varchar(512) DEFAULT NULL COMMENT '详细内容',
  `created_at`  datetime     NOT NULL COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_log_created_at` (`created_at`),
  KEY `idx_log_operator` (`operator`),
  KEY `idx_log_action_type` (`action_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='操作日志';

INSERT INTO `operation_log` (`operator`, `module`, `action_type`, `ip`, `cost_ms`, `result`, `detail`, `created_at`) VALUES
('王建军', '人员权限管理', '新增', '192.168.1.24',   68, '成功', '新增用户 zhaomin（赵敏），所属角色 审计专员', '2026-12-14 09:12:44'),
('张伟',   '系统基础配置', '修改', '192.168.1.31',   42, '成功', '告警短信开关 alarm_sms_enabled：false -> true', '2026-12-14 09:02:13'),
('李艳',   '操作日志审计', '查询', '192.168.1.42',   15, '成功', '查询条件：2026-12-14 00:00:00 ~ 2026-12-14 08:55:00，操作类型 修改，命中 3 条', '2026-12-14 08:55:31'),
('王建军', '角色定义管理', '修改', '192.168.1.24',   51, '成功', '为角色 OPERATOR（值班操作员）追加权限 backup:restore', '2026-12-14 08:47:02'),
('系统',   '系统备份与恢复', '备份', '10.10.0.5',   3260, '成功', '生成手动备份文件 system_base_20261213_221000.sql，大小 127.0 MB', '2026-12-13 22:10:58'),
('陈强',   '人员权限管理', '停用', '192.168.1.51',   55, '成功', '停用用户 sunhaoran（孙浩然），原因：离场轮换', '2026-12-13 18:31:07'),
('赵敏',   '操作日志审计', '导出', '192.168.1.62',  128, '成功', '导出 2026-12-13 操作日志 214 条，格式 CSV', '2026-12-13 17:20:45'),
('李艳',   '人员权限管理', '登录', '192.168.1.42',  210, '失败', '登录失败：账号 liyan 密码错误，当日累计失败 1 次', '2026-12-13 09:03:22');

-- ---------------------------------------------------------------------
-- 4. 系统基础配置表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `sys_config`;
CREATE TABLE `sys_config` (
  `id`           bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `config_key`   varchar(64)  NOT NULL COMMENT '配置键，如 platform_name',
  `config_name`  varchar(64)  NOT NULL COMMENT '配置名称，如 平台名称',
  `config_value` varchar(255) NOT NULL COMMENT '配置值，统一按字符串存储，开关类为 true/false',
  `value_type`   varchar(16)  NOT NULL DEFAULT '文本' COMMENT '值类型：文本/数字/开关/枚举',
  `description`  varchar(255) DEFAULT NULL COMMENT '配置说明',
  `editable`     tinyint      NOT NULL DEFAULT 1 COMMENT '是否允许页面修改：1可改 0只读',
  `updated_by`   varchar(32)  NOT NULL DEFAULT 'system' COMMENT '最近修改人',
  `updated_at`   datetime     DEFAULT NULL COMMENT '最近修改时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_config_key` (`config_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='系统基础配置';

INSERT INTO `sys_config` (`config_key`, `config_name`, `config_value`, `value_type`, `description`, `editable`, `updated_by`, `updated_at`) VALUES
('platform_name',           '平台名称',           '智慧养殖环境监控与预警系统', '文本', '显示在浏览器标题、基座顶栏与登录页',               1, '王建军', '2026-12-10 10:00:00'),
('barn_limit',              '栏舍数量上限',       '24',                   '数字', '超过上限后养殖业务子系统不允许新建栏舍',           1, '王建军', '2026-12-10 10:00:00'),
('data_retention_days',     '数据保留天数',       '180',                  '数字', '环境采集与操作日志的保留天数，超期由定时任务清理', 1, '张伟',   '2026-12-11 09:15:00'),
('alarm_sms_enabled',       '告警短信开关',       'true',                 '开关', '关闭后告警仅推送站内消息，不再发短信',             1, '张伟',   '2026-12-14 09:02:13'),
('system_theme',            '系统主题',           '绿色',                 '枚举', '可选 绿色 / 蓝色 / 深色，保存后刷新页面生效',      1, '王建军', '2026-12-08 15:40:00'),
('session_timeout_minutes', '登录超时（分钟）',   '30',                   '数字', '无操作超过该时长自动退出登录',                     1, '王建军', '2026-12-08 15:40:00');

-- ---------------------------------------------------------------------
-- 5. 备份记录表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `backup_record`;
CREATE TABLE `backup_record` (
  `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `file_name`   varchar(128) NOT NULL COMMENT '备份文件名，如 system_base_20261214_020000.sql',
  `file_size`   bigint       NOT NULL DEFAULT 0 COMMENT '文件大小（字节）',
  `backup_type` varchar(16)  NOT NULL DEFAULT '自动' COMMENT '备份类型：自动/手动',
  `status`      varchar(16)  NOT NULL DEFAULT '成功' COMMENT '状态：成功/进行中/失败',
  `operator`    varchar(32)  NOT NULL DEFAULT '系统' COMMENT '操作人',
  `remark`      varchar(255) DEFAULT NULL COMMENT '备注',
  `created_at`  datetime     NOT NULL COMMENT '备份创建时间',
  `restored_at` datetime     DEFAULT NULL COMMENT '最近一次被恢复的时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_backup_file_name` (`file_name`),
  KEY `idx_backup_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='备份记录';

INSERT INTO `backup_record` (`file_name`, `file_size`, `backup_type`, `status`, `operator`, `remark`, `created_at`, `restored_at`) VALUES
('system_base_20261214_020000.sql', 134742016, '自动', '成功', '系统',   '每日 02:00 定时全量备份',         '2026-12-14 02:00:00', NULL),
('system_base_20261213_221000.sql', 133169152, '手动', '成功', '王建军', '升级前手工备份',                   '2026-12-13 22:10:00', '2026-12-13 22:35:00'),
('system_base_20261213_020000.sql', 132120576, '自动', '成功', '系统',   '每日 02:00 定时全量备份',         '2026-12-13 02:00:00', NULL),
('system_base_20261212_020000.sql', 130023424, '自动', '失败', '系统',   '磁盘剩余空间不足 1GB，备份中断',   '2026-12-12 02:00:00', NULL);

-- ############################################################
-- 【2/6】环境感知与数据采集（env-monitor） -> 数据库 env_monitor
-- 源文件：pig-raising/env-monitor/sql/init.sql
-- ############################################################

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

-- ############################################################
-- 【3/6】预警告警与工单处置（alert-workorder） -> 数据库 alert_workorder
-- 源文件：pig-raising/alert-workorder/sql/init.sql
-- ############################################################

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

INSERT INTO warn_rule (rule_name, barn_id, metric, metric_name, unit, warn_min, warn_max, grade_minor_ratio, grade_major_ratio, grade_critical_ratio, enabled, remark) VALUES
('1号育肥舍空气温度预警', 1, 'temperature', '空气温度', '℃', 16.00, 28.00, 10.00, 25.00, 50.00, 1, '育肥猪适宜温度 16~28℃'),
('2号产房舍空气温度预警', 2, 'temperature', '空气温度', '℃', 18.00, 30.00, 10.00, 20.00, 40.00, 1, '产房温度要求更高'),
('圈舍空气湿度预警', NULL, 'humidity', '空气湿度', '%RH', 40.00, 80.00, 10.00, 25.00, 50.00, 1, '湿度过高易滋生病菌'),
('圈舍氨气浓度预警', NULL, 'nh3', '氨气浓度', 'ppm', 0.00, 20.00, 20.00, 50.00, 100.00, 1, '氨气超标影响畜禽呼吸道'),
('圈舍二氧化碳浓度预警', NULL, 'co2', '二氧化碳浓度', 'ppm', 0.00, 1500.00, 10.00, 25.00, 50.00, 1, NULL),
('圈舍饮水PH预警', NULL, 'ph', '饮水PH', '', 6.50, 8.50, 5.00, 10.00, 20.00, 1, '饮水PH适宜区间 6.5~8.5'),
('圈舍饮水温度预警', NULL, 'water_temp', '饮水温度', '℃', 10.00, 22.00, 10.00, 25.00, 50.00, 1, NULL),
('鸡舍光照强度预警', 3, 'light', '光照强度', 'lux', 10.00, 40.00, 25.00, 60.00, 120.00, 0, '蛋鸡光照管理，默认停用');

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

INSERT INTO push_channel (channel_code, channel_name, receiver, enabled, remark) VALUES
('SITE', '站内消息', '系统管理员', 1, '系统内部消息中心，默认开启'),
('SMS', '短信通知', '15776330571', 1, '发送至值班管理员手机'),
('EMAIL', '邮件通知', '18388246992@163.com', 1, '发送至运维邮箱'),
('WEBHOOK', '企业微信机器人', 'https://qyapi.weixin.qq.com/robot/send', 0, '对接企业微信告警群，默认关闭');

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

-- ############################################################
-- 【4/6】设备监控与联动控制（device-control） -> 数据库 device_control
-- 源文件：pig-raising/device-control/sql/init.sql
-- ############################################################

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

-- ############################################################
-- 【5/6】养殖业务管理（farm-business） -> 数据库 farm_business
-- 源文件：pig-raising/farm-business/sql/init.sql
-- ############################################################

-- 养殖业务管理子系统 建库脚本（可在空 MySQL 实例上重复执行）
CREATE DATABASE IF NOT EXISTS farm_business DEFAULT CHARACTER SET utf8mb4;
USE farm_business;

-- 智慧养殖业务管理子系统 表结构
CREATE TABLE IF NOT EXISTS barn (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    barn_no     VARCHAR(50)  NOT NULL COMMENT '栏舍编号',
    name        VARCHAR(100) NOT NULL COMMENT '栏舍名称',
    address     VARCHAR(255) COMMENT '地址',
    manager     VARCHAR(50) COMMENT '负责人',
    status      VARCHAR(20) DEFAULT 'ENABLED' COMMENT '状态 ENABLED启用 DISABLED停用',
    category    VARCHAR(20) DEFAULT 'LIVESTOCK' COMMENT '品类 LIVESTOCK畜禽 AQUATIC水产 GREENHOUSE设施种植',
    remark      VARCHAR(500) COMMENT '备注',
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='养殖栏舍';

CREATE TABLE IF NOT EXISTS zone (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    barn_id       BIGINT NOT NULL COMMENT '归属栏舍ID',
    zone_no       VARCHAR(50) NOT NULL COMMENT '分区编号',
    location      VARCHAR(100) COMMENT '位置',
    capacity      INT DEFAULT 0 COMMENT '容量',
    current_stock INT DEFAULT 0 COMMENT '当前存栏',
    zone_type     VARCHAR(30) COMMENT '分区类型',
    deleted       TINYINT DEFAULT 0,
    create_time   DATETIME,
    update_time   DATETIME,
    KEY idx_barn (barn_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='栏舍分区';

CREATE TABLE IF NOT EXISTS livestock (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    ear_tag     VARCHAR(50) NOT NULL COMMENT '个体耳标/编号',
    batch_no    VARCHAR(50) COMMENT '批次号',
    category    VARCHAR(20) DEFAULT 'LIVESTOCK' COMMENT '品类 LIVESTOCK畜禽 AQUATIC水产 GREENHOUSE设施种植',
    variety     VARCHAR(50) COMMENT '养殖/种植品种(生猪/肉鸡/草鱼/番茄等)',
    breed       VARCHAR(50) COMMENT '细分品种/品系',
    gender      VARCHAR(10) COMMENT '性别',
    birth_date  DATE COMMENT '出生日期/定植日期',
    entry_time  DATETIME COMMENT '入栏/入塘/定植时间',
    source      VARCHAR(100) COMMENT '来源',
    zone_id     BIGINT COMMENT '归属分区ID',
    weight      DECIMAL(8, 2) COMMENT '体重/产量估计(kg)',
    status      VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态 ACTIVE在栏 EXIT出栏 DEATH死亡',
    remark      VARCHAR(500) COMMENT '基础信息',
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    KEY idx_zone (zone_id),
    KEY idx_batch (batch_no),
    KEY idx_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='养殖/种植档案';

CREATE TABLE IF NOT EXISTS livestock_change (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    livestock_id  BIGINT NOT NULL COMMENT '档案ID',
    ear_tag       VARCHAR(50) COMMENT '耳标/编号',
    change_type   VARCHAR(20) NOT NULL COMMENT '变动类型 TRANSFER转栏 EXIT出栏 DEATH死亡',
    from_zone_id  BIGINT COMMENT '原分区',
    to_zone_id    BIGINT COMMENT '目标分区',
    change_time   DATETIME COMMENT '变动时间',
    reason        VARCHAR(255) COMMENT '原因',
    operator      VARCHAR(50) COMMENT '操作人',
    create_time   DATETIME,
    KEY idx_livestock (livestock_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='变动记录';

CREATE TABLE IF NOT EXISTS feeding_plan (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    plan_no     VARCHAR(50) COMMENT '计划编号',
    zone_id     BIGINT COMMENT '适用分区',
    batch_no    VARCHAR(50) COMMENT '适用批次',
    feed_name   VARCHAR(100) COMMENT '饲料/肥料名称',
    feed_amount DECIMAL(10, 2) COMMENT '投喂/施肥量(kg)',
    feed_time   DATETIME COMMENT '投喂/施肥时间',
    status      VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态 PENDING待执行 EXECUTED已执行',
    remark      VARCHAR(500) COMMENT '备注',
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    KEY idx_zone (zone_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='投喂/施肥计划';

CREATE TABLE IF NOT EXISTS feeding_record (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    plan_id     BIGINT COMMENT '关联计划ID',
    zone_id     BIGINT COMMENT '分区ID',
    batch_no    VARCHAR(50) COMMENT '批次号',
    feed_name   VARCHAR(100) COMMENT '饲料/肥料名称',
    feed_amount DECIMAL(10, 2) COMMENT '投喂/施肥量(kg)',
    feed_time   DATETIME COMMENT '投喂/施肥时间',
    source      VARCHAR(20) DEFAULT 'MANUAL' COMMENT '来源 MANUAL人工 DEVICE设备',
    operator    VARCHAR(50) COMMENT '操作人',
    remark      VARCHAR(500) COMMENT '备注',
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    KEY idx_feed_time (feed_time),
    KEY idx_zone (zone_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='实际投喂/施肥记录';

CREATE TABLE IF NOT EXISTS water_record (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    device_no    VARCHAR(50) COMMENT '设备编号',
    barn_id      BIGINT COMMENT '栏舍ID',
    zone_id      BIGINT COMMENT '分区ID',
    flow         DECIMAL(10, 2) COMMENT '流量(L/min)',
    water_temp   DECIMAL(5, 2) COMMENT '水温(℃)',
    quality      DECIMAL(10, 2) COMMENT '水质(TDS mg/L)',
    record_time  DATETIME COMMENT '采集时间',
    warning_flag TINYINT DEFAULT 0 COMMENT '是否异常 1是',
    create_time  DATETIME,
    KEY idx_record_time (record_time),
    KEY idx_device (device_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='饮水监测时序数据';

CREATE TABLE IF NOT EXISTS water_threshold (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    barn_id      BIGINT NOT NULL COMMENT '栏舍ID',
    flow_min     DECIMAL(10, 2) DEFAULT 0 COMMENT '流量下限',
    flow_max     DECIMAL(10, 2) DEFAULT 30 COMMENT '流量上限',
    temp_min     DECIMAL(5, 2) DEFAULT 8 COMMENT '水温下限',
    temp_max     DECIMAL(5, 2) DEFAULT 25 COMMENT '水温上限',
    quality_min  DECIMAL(10, 2) DEFAULT 0 COMMENT '水质下限',
    quality_max  DECIMAL(10, 2) DEFAULT 800 COMMENT '水质上限',
    enabled      TINYINT DEFAULT 1 COMMENT '是否启用',
    deleted      TINYINT DEFAULT 0,
    create_time  DATETIME,
    update_time  DATETIME
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='饮水阈值配置';

CREATE TABLE IF NOT EXISTS water_alert (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    device_no      VARCHAR(50) COMMENT '设备编号',
    barn_id        BIGINT COMMENT '栏舍ID',
    zone_id        BIGINT COMMENT '分区ID',
    alert_type     VARCHAR(50) COMMENT '异常类型',
    alert_value    VARCHAR(50) COMMENT '异常值',
    threshold_desc VARCHAR(100) COMMENT '阈值描述',
    alert_time     DATETIME COMMENT '告警时间',
    status         VARCHAR(20) DEFAULT 'UNHANDLED' COMMENT '状态 UNHANDLED待处理 HANDLED已处理',
    handle_remark  VARCHAR(255) COMMENT '处理说明',
    handle_time    DATETIME COMMENT '处理时间',
    deleted        TINYINT DEFAULT 0,
    create_time    DATETIME,
    KEY idx_alert_time (alert_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='饮水异常告警';

CREATE TABLE IF NOT EXISTS disease_report (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
    report_no     VARCHAR(50) COMMENT '上报编号',
    livestock_id  BIGINT COMMENT '档案ID',
    ear_tag       VARCHAR(50) COMMENT '耳标/编号/批次',
    batch_no      VARCHAR(50) COMMENT '批次号',
    zone_id       BIGINT COMMENT '分区ID',
    symptoms      VARCHAR(255) COMMENT '症状',
    report_time   DATETIME COMMENT '上报时间',
    description   TEXT COMMENT '描述',
    photos        TEXT COMMENT '照片(逗号分隔)',
    suggestion    VARCHAR(500) COMMENT '处理建议',
    status        VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态 PENDING待处理 HANDLED已处置',
    reporter      VARCHAR(50) COMMENT '上报人',
    handle_remark VARCHAR(500) COMMENT '处置说明',
    handle_time   DATETIME COMMENT '处置时间',
    deleted       TINYINT DEFAULT 0,
    create_time   DATETIME,
    update_time   DATETIME,
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='疫病/病虫害异常上报';

-- ========== 多品类 IoT 传感器监测 ==========
CREATE TABLE IF NOT EXISTS iot_metric (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(40) NOT NULL COMMENT '指标编码',
    name        VARCHAR(50) NOT NULL COMMENT '指标名称',
    category    VARCHAR(20) NOT NULL COMMENT '适用品类 LIVESTOCK/AQUATIC/GREENHOUSE',
    unit        VARCHAR(20) COMMENT '单位',
    sort        INT DEFAULT 0,
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    UNIQUE KEY uk_code_cat (code, category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='传感器指标字典';

CREATE TABLE IF NOT EXISTS iot_device (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_no    VARCHAR(50) NOT NULL COMMENT '设备编号',
    name         VARCHAR(100) COMMENT '设备名称',
    category     VARCHAR(20) NOT NULL COMMENT '品类',
    barn_id      BIGINT COMMENT '栏舍ID',
    zone_id      BIGINT COMMENT '分区ID',
    metrics      VARCHAR(255) COMMENT '监测指标(逗号分隔编码)',
    status       VARCHAR(20) DEFAULT 'ONLINE' COMMENT 'ONLINE在线 OFFLINE离线',
    last_online  DATETIME COMMENT '最后在线时间',
    deleted      TINYINT DEFAULT 0,
    create_time  DATETIME,
    update_time  DATETIME,
    UNIQUE KEY uk_device (device_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='IoT设备';

CREATE TABLE IF NOT EXISTS iot_record (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_no    VARCHAR(50) COMMENT '设备编号',
    category     VARCHAR(20) COMMENT '品类',
    barn_id      BIGINT COMMENT '栏舍ID',
    zone_id      BIGINT COMMENT '分区ID',
    metric_code  VARCHAR(40) COMMENT '指标编码',
    metric_name  VARCHAR(50) COMMENT '指标名称',
    metric_value DECIMAL(12, 3) COMMENT '指标值',
    unit         VARCHAR(20) COMMENT '单位',
    record_time  DATETIME COMMENT '采集时间',
    warning_flag TINYINT DEFAULT 0,
    create_time  DATETIME,
    KEY idx_record (record_time),
    KEY idx_device_metric (device_no, metric_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='IoT时序数据';

CREATE TABLE IF NOT EXISTS iot_threshold (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    category    VARCHAR(20) NOT NULL COMMENT '品类',
    metric_code VARCHAR(40) NOT NULL COMMENT '指标编码',
    barn_id     BIGINT COMMENT '栏舍ID(空=品类默认)',
    min_value   DECIMAL(12, 3) COMMENT '下限',
    max_value   DECIMAL(12, 3) COMMENT '上限',
    enabled     TINYINT DEFAULT 1,
    deleted     TINYINT DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    KEY idx_cat_metric (category, metric_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='IoT阈值配置';

CREATE TABLE IF NOT EXISTS iot_alert (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    device_no      VARCHAR(50),
    category       VARCHAR(20),
    barn_id        BIGINT,
    zone_id        BIGINT,
    metric_code    VARCHAR(40),
    metric_name    VARCHAR(50),
    alert_type     VARCHAR(50),
    alert_value    VARCHAR(50),
    threshold_desc VARCHAR(100),
    alert_time     DATETIME,
    status         VARCHAR(20) DEFAULT 'UNHANDLED',
    handle_remark  VARCHAR(255),
    handle_time    DATETIME,
    deleted        TINYINT DEFAULT 0,
    create_time    DATETIME,
    KEY idx_alert_time (alert_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='IoT异常告警';


-- 初始化演示数据（幂等：固定主键 + INSERT IGNORE）

-- ========== 栏舍（含三大品类） ==========
INSERT IGNORE INTO barn (id, barn_no, name, address, manager, status, category, remark, deleted, create_time, update_time) VALUES
(1, 'B001', '一号育肥舍', '昆明市呈贡区养殖基地A区', '张伟', 'ENABLED', 'LIVESTOCK', '标准化育肥栏舍', 0, NOW(), NOW()),
(2, 'B002', '二号育肥舍', '昆明市呈贡区养殖基地A区', '李强', 'ENABLED', 'LIVESTOCK', '', 0, NOW(), NOW()),
(3, 'B003', '三号保育舍', '昆明市呈贡区养殖基地B区', '王芳', 'ENABLED', 'LIVESTOCK', '保育阶段栏舍', 0, NOW(), NOW()),
(4, 'B004', '四号综合舍', '昆明市呈贡区养殖基地C区', '赵敏', 'ENABLED', 'LIVESTOCK', '家禽/牛羊兔综合养殖', 0, NOW(), NOW()),
(5, 'B101', '一号水产池', '昆明市宜良县水产基地东区', '孙磊', 'ENABLED', 'AQUATIC', '淡水鱼/虾主养塘', 0, NOW(), NOW()),
(6, 'B102', '二号水产池', '昆明市宜良县水产基地东区', '周婷', 'ENABLED', 'AQUATIC', '名特优品种养殖塘', 0, NOW(), NOW()),
(7, 'B201', '一号温室大棚', '昆明市晋宁区设施农业园A区', '吴昊', 'ENABLED', 'GREENHOUSE', '果菜种植温室', 0, NOW(), NOW()),
(8, 'B202', '二号温室大棚', '昆明市晋宁区设施农业园A区', '郑洁', 'ENABLED', 'GREENHOUSE', '叶菜/菌菇种植温室', 0, NOW(), NOW());

-- ========== 分区 ==========
INSERT IGNORE INTO zone (id, barn_id, zone_no, location, capacity, current_stock, zone_type, deleted, create_time, update_time) VALUES
(1, 1, 'Z-A01', '东侧', 200, 3, '育肥区', 0, NOW(), NOW()),
(2, 1, 'Z-A02', '西侧', 180, 4, '育肥区', 0, NOW(), NOW()),
(3, 2, 'Z-B01', '南侧', 150, 3, '保育区', 0, NOW(), NOW()),
(4, 2, 'Z-B02', '北侧', 150, 2, '产房', 0, NOW(), NOW()),
(5, 3, 'Z-C01', '中部', 120, 2, '保育区', 0, NOW(), NOW()),
(6, 4, 'Z-D01', '家禽区', 5000, 6, '家禽养殖', 0, NOW(), NOW()),
(7, 4, 'Z-D02', '草食区', 300, 6, '牛羊兔养殖', 0, NOW(), NOW()),
(8, 5, 'Z-E01', '主养塘', 5000, 5, '淡水鱼虾', 0, NOW(), NOW()),
(9, 5, 'Z-E02', '对虾塘', 3000, 2, '南美白对虾', 0, NOW(), NOW()),
(10, 6, 'Z-F01', '名特塘A', 2000, 4, '鲫鱼/黄颡鱼', 0, NOW(), NOW()),
(11, 6, 'Z-F02', '蟹塘', 1500, 2, '中华绒螯蟹', 0, NOW(), NOW()),
(12, 7, 'Z-G01', '果菜区', 2000, 7, '番茄/黄瓜/生菜', 0, NOW(), NOW()),
(13, 8, 'Z-G02', '叶菜菌菇区', 2000, 6, '平菇/草莓/辣椒', 0, NOW(), NOW());

-- ========== 养殖/种植档案（覆盖 18 品种） ==========
INSERT IGNORE INTO livestock (id, ear_tag, batch_no, category, variety, breed, gender, birth_date, entry_time, source, zone_id, weight, status, remark, deleted, create_time, update_time) VALUES
-- 生猪（已有演示数据）
(1, 'KM-2026-0001', 'BATCH-20261001', 'LIVESTOCK', '猪', '大白猪', '母', '2026-06-01', '2026-10-01 08:30:00', '基地自繁', 1, 95.50, 'ACTIVE', '体况良好', 0, NOW(), NOW()),
(2, 'KM-2026-0002', 'BATCH-20261001', 'LIVESTOCK', '猪', '长白猪', '公', '2026-06-05', '2026-10-01 08:30:00', '基地自繁', 1, 98.00, 'ACTIVE', '', 0, NOW(), NOW()),
(3, 'KM-2026-0003', 'BATCH-20261001', 'LIVESTOCK', '猪', '杜洛克', '母', '2026-06-10', '2026-10-01 08:30:00', '基地自繁', 1, 102.00, 'ACTIVE', '', 0, NOW(), NOW()),
(4, 'KM-2026-0004', 'BATCH-20261002', 'LIVESTOCK', '猪', '三元猪', '公', '2026-06-15', '2026-10-02 09:00:00', '外购', 2, 88.00, 'ACTIVE', '由一号栏舍转入', 0, NOW(), NOW()),
(5, 'KM-2026-0005', 'BATCH-20261002', 'LIVESTOCK', '猪', '大白猪', '母', '2026-06-20', '2026-10-02 09:00:00', '外购', 2, 91.00, 'ACTIVE', '', 0, NOW(), NOW()),
(6, 'KM-2026-0006', 'BATCH-20261002', 'LIVESTOCK', '猪', '长白猪', '母', '2026-06-22', '2026-10-02 09:00:00', '外购', 2, 89.50, 'ACTIVE', '', 0, NOW(), NOW()),
(7, 'KM-2026-0007', 'BATCH-20261002', 'LIVESTOCK', '猪', '三元猪', '公', '2026-06-25', '2026-10-02 09:00:00', '外购', 2, 93.00, 'ACTIVE', '', 0, NOW(), NOW()),
(8, 'KM-2026-0008', 'BATCH-20261101', 'LIVESTOCK', '猪', '大白猪', '母', '2026-09-01', '2026-11-01 10:00:00', '基地自繁', 3, 35.00, 'ACTIVE', '保育猪', 0, NOW(), NOW()),
(9, 'KM-2026-0009', 'BATCH-20261101', 'LIVESTOCK', '猪', '长白猪', '公', '2026-09-03', '2026-11-01 10:00:00', '基地自繁', 3, 36.50, 'ACTIVE', '', 0, NOW(), NOW()),
(10, 'KM-2026-0010', 'BATCH-20261101', 'LIVESTOCK', '猪', '杜洛克', '母', '2026-09-05', '2026-11-01 10:00:00', '基地自繁', 3, 34.00, 'ACTIVE', '', 0, NOW(), NOW()),
(11, 'KM-2026-0011', 'BATCH-20261102', 'LIVESTOCK', '猪', '三元猪', '母', '2026-09-10', '2026-11-02 10:30:00', '外购', 4, 32.00, 'ACTIVE', '', 0, NOW(), NOW()),
(12, 'KM-2026-0012', 'BATCH-20261102', 'LIVESTOCK', '猪', '大白猪', '公', '2026-09-12', '2026-11-02 10:30:00', '外购', 4, 33.50, 'ACTIVE', '', 0, NOW(), NOW()),
(13, 'KM-2026-0013', 'BATCH-20261103', 'LIVESTOCK', '猪', '长白猪', '母', '2026-09-15', '2026-11-03 11:00:00', '基地自繁', 5, 30.00, 'ACTIVE', '', 0, NOW(), NOW()),
(14, 'KM-2026-0014', 'BATCH-20261103', 'LIVESTOCK', '猪', '杜洛克', '公', '2026-09-18', '2026-11-03 11:00:00', '基地自繁', 5, 31.50, 'ACTIVE', '', 0, NOW(), NOW()),
(15, 'KM-2026-0015', 'BATCH-20261103', 'LIVESTOCK', '猪', '三元猪', '母', '2026-09-20', '2026-11-03 11:00:00', '基地自繁', 5, 108.00, 'EXIT', '已达出栏标准', 0, NOW(), NOW()),
(16, 'KM-2026-0016', 'BATCH-20261103', 'LIVESTOCK', '猪', '大白猪', '公', '2026-09-22', '2026-11-03 11:00:00', '基地自繁', 5, 96.00, 'DEATH', '突发疾病死亡', 0, NOW(), NOW()),
-- 肉鸡
(17, 'BR-2026-0001', 'BR-BATCH-001', 'LIVESTOCK', '鸡', '白羽肉鸡', '公', '2026-10-10', '2026-10-10 09:00:00', '外购鸡苗', 6, 1.80, 'ACTIVE', '', 0, NOW(), NOW()),
(18, 'BR-2026-0002', 'BR-BATCH-001', 'LIVESTOCK', '鸡', '白羽肉鸡', '母', '2026-10-10', '2026-10-10 09:00:00', '外购鸡苗', 6, 1.70, 'ACTIVE', '', 0, NOW(), NOW()),
(19, 'BR-2026-0003', 'BR-BATCH-001', 'LIVESTOCK', '鸡', '白羽肉鸡', '公', '2026-10-10', '2026-10-10 09:00:00', '外购鸡苗', 6, 1.85, 'ACTIVE', '', 0, NOW(), NOW()),
-- 蛋鸡
(20, 'LR-2026-0001', 'LR-BATCH-001', 'LIVESTOCK', '鸡', '海兰褐', '母', '2026-05-01', '2026-07-01 08:00:00', '外购', 6, 1.60, 'ACTIVE', '产蛋高峰期', 0, NOW(), NOW()),
(21, 'LR-2026-0002', 'LR-BATCH-001', 'LIVESTOCK', '鸡', '海兰褐', '母', '2026-05-01', '2026-07-01 08:00:00', '外购', 6, 1.55, 'ACTIVE', '', 0, NOW(), NOW()),
(22, 'LR-2026-0003', 'LR-BATCH-001', 'LIVESTOCK', '鸡', '海兰褐', '母', '2026-05-01', '2026-07-01 08:00:00', '外购', 6, 1.65, 'ACTIVE', '', 0, NOW(), NOW()),
-- 肉牛
(23, 'BC-2026-0001', 'BC-BATCH-001', 'LIVESTOCK', '牛', '西门塔尔', '公', '2025-08-10', '2026-03-15 10:00:00', '外购', 7, 420.00, 'ACTIVE', '育肥中', 0, NOW(), NOW()),
(24, 'BC-2026-0002', 'BC-BATCH-001', 'LIVESTOCK', '牛', '西门塔尔', '母', '2025-08-12', '2026-03-15 10:00:00', '外购', 7, 390.00, 'ACTIVE', '', 0, NOW(), NOW()),
-- 肉羊
(25, 'WS-2026-0001', 'WS-BATCH-001', 'LIVESTOCK', '羊', '湖羊', '母', '2026-01-15', '2026-04-20 09:00:00', '自繁', 7, 38.00, 'ACTIVE', '', 0, NOW(), NOW()),
(26, 'WS-2026-0002', 'WS-BATCH-001', 'LIVESTOCK', '羊', '湖羊', '公', '2026-01-15', '2026-04-20 09:00:00', '自繁', 7, 42.00, 'ACTIVE', '', 0, NOW(), NOW()),
-- 肉兔
(27, 'RB-2026-0001', 'RB-BATCH-001', 'LIVESTOCK', '兔', '伊拉兔', '公', '2026-09-01', '2026-09-15 10:00:00', '自繁', 7, 2.30, 'ACTIVE', '', 0, NOW(), NOW()),
(28, 'RB-2026-0002', 'RB-BATCH-001', 'LIVESTOCK', '兔', '伊拉兔', '母', '2026-09-01', '2026-09-15 10:00:00', '自繁', 7, 2.20, 'ACTIVE', '', 0, NOW(), NOW()),
-- 草鱼
(29, 'CT-2026-0001', 'CT-BATCH-001', 'AQUATIC', '草鱼', '脆肉鲩', '未知', '2026-04-01', '2026-05-10 08:00:00', '外购鱼苗', 8, 2.50, 'ACTIVE', '', 0, NOW(), NOW()),
(30, 'CT-2026-0002', 'CT-BATCH-001', 'AQUATIC', '草鱼', '脆肉鲩', '未知', '2026-04-01', '2026-05-10 08:00:00', '外购鱼苗', 8, 2.40, 'ACTIVE', '', 0, NOW(), NOW()),
(31, 'CT-2026-0003', 'CT-BATCH-001', 'AQUATIC', '草鱼', '脆肉鲩', '未知', '2026-04-01', '2026-05-10 08:00:00', '外购鱼苗', 8, 2.55, 'ACTIVE', '', 0, NOW(), NOW()),
-- 鲈鱼
(32, 'BS-2026-0001', 'BS-BATCH-001', 'AQUATIC', '鲈鱼', '加州鲈', '未知', '2026-05-01', '2026-06-01 09:00:00', '外购', 8, 0.80, 'ACTIVE', '', 0, NOW(), NOW()),
(33, 'BS-2026-0002', 'BS-BATCH-001', 'AQUATIC', '鲈鱼', '加州鲈', '未知', '2026-05-01', '2026-06-01 09:00:00', '外购', 8, 0.75, 'ACTIVE', '', 0, NOW(), NOW()),
-- 南美白对虾
(34, 'SP-2026-0001', 'SP-BATCH-001', 'AQUATIC', '南美白对虾', '凡纳滨对虾', '未知', '2026-06-01', '2026-07-01 08:30:00', '外购虾苗', 9, 0.03, 'ACTIVE', '', 0, NOW(), NOW()),
(35, 'SP-2026-0002', 'SP-BATCH-001', 'AQUATIC', '南美白对虾', '凡纳滨对虾', '未知', '2026-06-01', '2026-07-01 08:30:00', '外购虾苗', 9, 0.03, 'ACTIVE', '', 0, NOW(), NOW()),
-- 鲫鱼
(36, 'CC-2026-0001', 'CC-BATCH-001', 'AQUATIC', '鲫鱼', '银鲫', '未知', '2026-04-15', '2026-05-15 09:00:00', '外购', 10, 0.60, 'ACTIVE', '', 0, NOW(), NOW()),
(37, 'CC-2026-0002', 'CC-BATCH-001', 'AQUATIC', '鲫鱼', '银鲫', '未知', '2026-04-15', '2026-05-15 09:00:00', '外购', 10, 0.58, 'ACTIVE', '', 0, NOW(), NOW()),
-- 黄颡鱼
(38, 'YC-2026-0001', 'YC-BATCH-001', 'AQUATIC', '黄颡鱼', '全雄黄颡鱼', '未知', '2026-05-10', '2026-06-10 09:00:00', '外购', 10, 0.45, 'ACTIVE', '', 0, NOW(), NOW()),
(39, 'YC-2026-0002', 'YC-BATCH-001', 'AQUATIC', '黄颡鱼', '全雄黄颡鱼', '未知', '2026-05-10', '2026-06-10 09:00:00', '外购', 10, 0.42, 'ACTIVE', '', 0, NOW(), NOW()),
-- 中华绒螯蟹
(40, 'EC-2026-0001', 'EC-BATCH-001', 'AQUATIC', '中华绒螯蟹', '大闸蟹', '未知', '2026-02-01', '2026-03-01 10:00:00', '外购蟹苗', 11, 0.15, 'ACTIVE', '', 0, NOW(), NOW()),
(41, 'EC-2026-0002', 'EC-BATCH-001', 'AQUATIC', '中华绒螯蟹', '大闸蟹', '未知', '2026-02-01', '2026-03-01 10:00:00', '外购蟹苗', 11, 0.16, 'ACTIVE', '', 0, NOW(), NOW()),
-- 番茄
(42, 'TM-2026-0001', 'TM-BATCH-001', 'GREENHOUSE', '番茄', '樱桃番茄', '未知', '2026-08-01', '2026-09-01 08:00:00', '自育苗', 12, NULL, 'ACTIVE', '定植500株', 0, NOW(), NOW()),
(43, 'TM-2026-0002', 'TM-BATCH-001', 'GREENHOUSE', '番茄', '樱桃番茄', '未知', '2026-08-01', '2026-09-01 08:00:00', '自育苗', 12, NULL, 'ACTIVE', '', 0, NOW(), NOW()),
(44, 'TM-2026-0003', 'TM-BATCH-001', 'GREENHOUSE', '番茄', '樱桃番茄', '未知', '2026-08-01', '2026-09-01 08:00:00', '自育苗', 12, NULL, 'ACTIVE', '已挂果', 0, NOW(), NOW()),
-- 黄瓜
(45, 'CU-2026-0001', 'CU-BATCH-001', 'GREENHOUSE', '黄瓜', '水果黄瓜', '未知', '2026-09-01', '2026-10-01 09:00:00', '外购苗', 12, NULL, 'ACTIVE', '定植300株', 0, NOW(), NOW()),
(46, 'CU-2026-0002', 'CU-BATCH-001', 'GREENHOUSE', '黄瓜', '水果黄瓜', '未知', '2026-09-01', '2026-10-01 09:00:00', '外购苗', 12, NULL, 'ACTIVE', '', 0, NOW(), NOW()),
-- 生菜
(47, 'LT-2026-0001', 'LT-BATCH-001', 'GREENHOUSE', '生菜', '奶油生菜', '未知', '2026-10-01', '2026-10-20 09:00:00', '自育苗', 12, NULL, 'ACTIVE', '定植2000株', 0, NOW(), NOW()),
(48, 'LT-2026-0002', 'LT-BATCH-001', 'GREENHOUSE', '生菜', '奶油生菜', '未知', '2026-10-01', '2026-10-20 09:00:00', '自育苗', 12, NULL, 'ACTIVE', '', 0, NOW(), NOW()),
-- 平菇
(49, 'OM-2026-0001', 'OM-BATCH-001', 'GREENHOUSE', '平菇', '黑平', '未知', '2026-09-15', '2026-10-10 10:00:00', '自制菌棒', 13, NULL, 'ACTIVE', '500棒', 0, NOW(), NOW()),
(50, 'OM-2026-0002', 'OM-BATCH-001', 'GREENHOUSE', '平菇', '黑平', '未知', '2026-09-15', '2026-10-10 10:00:00', '自制菌棒', 13, NULL, 'ACTIVE', '', 0, NOW(), NOW()),
-- 草莓
(51, 'SB-2026-0001', 'SB-BATCH-001', 'GREENHOUSE', '草莓', '红颜', '未知', '2026-08-20', '2026-09-15 09:00:00', '外购苗', 13, NULL, 'ACTIVE', '定植800株', 0, NOW(), NOW()),
(52, 'SB-2026-0002', 'SB-BATCH-001', 'GREENHOUSE', '草莓', '红颜', '未知', '2026-08-20', '2026-09-15 09:00:00', '外购苗', 13, NULL, 'ACTIVE', '', 0, NOW(), NOW()),
-- 辣椒
(53, 'CP-2026-0001', 'CP-BATCH-001', 'GREENHOUSE', '辣椒', '螺丝椒', '未知', '2026-08-10', '2026-09-10 09:00:00', '自育苗', 13, NULL, 'ACTIVE', '定植400株', 0, NOW(), NOW()),
(54, 'CP-2026-0002', 'CP-BATCH-001', 'GREENHOUSE', '辣椒', '螺丝椒', '未知', '2026-08-10', '2026-09-10 09:00:00', '自育苗', 13, NULL, 'ACTIVE', '', 0, NOW(), NOW());

INSERT IGNORE INTO livestock_change (id, livestock_id, ear_tag, change_type, from_zone_id, to_zone_id, change_time, reason, operator, create_time) VALUES
(1, 4, 'KM-2026-0004', 'TRANSFER', 1, 2, NOW() - INTERVAL 5 DAY, '调整存栏密度', '张伟', NOW() - INTERVAL 5 DAY),
(2, 15, 'KM-2026-0015', 'EXIT', 5, NULL, NOW() - INTERVAL 3 DAY, '达到出栏标准', '李强', NOW() - INTERVAL 3 DAY),
(3, 16, 'KM-2026-0016', 'DEATH', 5, NULL, NOW() - INTERVAL 2 DAY, '突发疾病死亡', '王芳', NOW() - INTERVAL 2 DAY);

INSERT IGNORE INTO feeding_plan (id, plan_no, zone_id, batch_no, feed_name, feed_amount, feed_time, status, remark, deleted, create_time, update_time) VALUES
(1, 'FP-20261208001', 1, 'BATCH-20261001', '育肥猪配合饲料', 120.00, NOW() + INTERVAL 2 HOUR, 'PENDING', '每日两次', 0, NOW(), NOW()),
(2, 'FP-20261208002', 2, 'BATCH-20261002', '育肥猪配合饲料', 110.00, NOW() + INTERVAL 3 HOUR, 'PENDING', '', 0, NOW(), NOW()),
(3, 'FP-20261207003', 3, 'BATCH-20261101', '保育猪教槽料', 60.00, NOW() - INTERVAL 1 DAY, 'EXECUTED', '', 0, NOW(), NOW()),
(4, 'FP-20261208004', 8, 'CT-BATCH-001', '草鱼膨化料', 25.00, NOW() + INTERVAL 1 HOUR, 'PENDING', '', 0, NOW(), NOW()),
(5, 'FP-20261208005', 12, 'TM-BATCH-001', '水溶复合肥', 15.00, NOW() + INTERVAL 4 HOUR, 'PENDING', '滴灌追肥', 0, NOW(), NOW());

INSERT IGNORE INTO feeding_record (id, plan_id, zone_id, batch_no, feed_name, feed_amount, feed_time, source, operator, remark, deleted, create_time) VALUES
(1, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 100.00, NOW() - INTERVAL 6 DAY, 'MANUAL', '张伟', '', 0, NOW()),
(2, NULL, 2, 'BATCH-20261002', '育肥猪配合饲料', 100.00, NOW() - INTERVAL 6 DAY, 'MANUAL', '张伟', '', 0, NOW()),
(3, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 110.00, NOW() - INTERVAL 5 DAY, 'MANUAL', '张伟', '', 0, NOW()),
(4, NULL, 2, 'BATCH-20261002', '育肥猪配合饲料', 110.00, NOW() - INTERVAL 5 DAY, 'MANUAL', '张伟', '', 0, NOW()),
(5, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 105.00, NOW() - INTERVAL 4 DAY, 'MANUAL', '张伟', '', 0, NOW()),
(6, NULL, 3, 'BATCH-20261101', '保育猪教槽料', 105.00, NOW() - INTERVAL 4 DAY, 'MANUAL', '王芳', '', 0, NOW()),
(7, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 115.00, NOW() - INTERVAL 3 DAY, 'DEVICE', '自动饲喂机', '', 0, NOW()),
(8, NULL, 2, 'BATCH-20261002', '育肥猪配合饲料', 115.00, NOW() - INTERVAL 3 DAY, 'DEVICE', '自动饲喂机', '', 0, NOW()),
(9, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 120.00, NOW() - INTERVAL 2 DAY, 'DEVICE', '自动饲喂机', '', 0, NOW()),
(10, NULL, 2, 'BATCH-20261002', '育肥猪配合饲料', 120.00, NOW() - INTERVAL 2 DAY, 'MANUAL', '李强', '', 0, NOW()),
(11, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 130.00, NOW() - INTERVAL 1 DAY, 'DEVICE', '自动饲喂机', '', 0, NOW()),
(12, NULL, 3, 'BATCH-20261101', '保育猪教槽料', 130.00, NOW() - INTERVAL 1 DAY, 'MANUAL', '王芳', '', 0, NOW()),
(13, NULL, 1, 'BATCH-20261001', '育肥猪配合饲料', 90.00, NOW() - INTERVAL 6 HOUR, 'DEVICE', '自动饲喂机', '', 0, NOW()),
(14, NULL, 2, 'BATCH-20261002', '育肥猪配合饲料', 90.00, NOW() - INTERVAL 5 HOUR, 'MANUAL', '李强', '', 0, NOW()),
(15, NULL, 8, 'CT-BATCH-001', '草鱼膨化料', 20.00, NOW() - INTERVAL 1 DAY, 'MANUAL', '孙磊', '', 0, NOW()),
(16, NULL, 12, 'TM-BATCH-001', '水溶复合肥', 12.00, NOW() - INTERVAL 2 DAY, 'MANUAL', '吴昊', '滴灌', 0, NOW());

INSERT IGNORE INTO water_threshold (id, barn_id, flow_min, flow_max, temp_min, temp_max, quality_min, quality_max, enabled, deleted, create_time, update_time) VALUES
(1, 1, 5.00, 30.00, 8.00, 25.00, 0.00, 800.00, 1, 0, NOW(), NOW()),
(2, 2, 5.00, 25.00, 8.00, 25.00, 0.00, 800.00, 1, 0, NOW(), NOW()),
(3, 3, 3.00, 20.00, 10.00, 26.00, 0.00, 800.00, 1, 0, NOW(), NOW());

INSERT IGNORE INTO water_record (id, device_no, barn_id, zone_id, flow, water_temp, quality, record_time, warning_flag, create_time) VALUES
(1, 'DEV-001', 1, 1, 18.20, 15.50, 420.00, NOW() - INTERVAL 11 HOUR, 0, NOW()),
(2, 'DEV-001', 1, 1, 19.50, 16.00, 430.00, NOW() - INTERVAL 10 HOUR, 0, NOW()),
(3, 'DEV-001', 1, 1, 20.10, 16.50, 440.00, NOW() - INTERVAL 9 HOUR, 0, NOW()),
(4, 'DEV-001', 1, 1, 21.80, 17.20, 450.00, NOW() - INTERVAL 8 HOUR, 0, NOW()),
(5, 'DEV-001', 1, 1, 22.40, 18.00, 460.00, NOW() - INTERVAL 7 HOUR, 0, NOW()),
(6, 'DEV-001', 1, 1, 24.60, 19.50, 470.00, NOW() - INTERVAL 6 HOUR, 0, NOW()),
(7, 'DEV-001', 1, 1, 26.30, 21.00, 480.00, NOW() - INTERVAL 5 HOUR, 0, NOW()),
(8, 'DEV-001', 1, 1, 35.20, 22.00, 490.00, NOW() - INTERVAL 4 HOUR, 1, NOW()),
(9, 'DEV-001', 1, 1, 27.10, 23.50, 500.00, NOW() - INTERVAL 3 HOUR, 0, NOW()),
(10, 'DEV-001', 1, 1, 25.40, 26.80, 510.00, NOW() - INTERVAL 2 HOUR, 1, NOW()),
(11, 'DEV-001', 1, 1, 23.80, 24.00, 520.00, NOW() - INTERVAL 1 HOUR, 0, NOW()),
(12, 'DEV-001', 1, 1, 22.60, 23.00, 515.00, NOW(), 0, NOW()),
(13, 'DEV-002', 2, 3, 15.10, 18.20, 390.00, NOW() - INTERVAL 3 HOUR, 0, NOW()),
(14, 'DEV-002', 2, 3, 16.80, 18.60, 410.00, NOW() - INTERVAL 2 HOUR, 0, NOW()),
(15, 'DEV-002', 2, 3, 17.20, 19.00, 405.00, NOW() - INTERVAL 1 HOUR, 0, NOW()),
(16, 'DEV-003', 3, 5, 12.50, 20.10, 360.00, NOW() - INTERVAL 1 HOUR, 0, NOW());

INSERT IGNORE INTO water_alert (id, device_no, barn_id, zone_id, alert_type, alert_value, threshold_desc, alert_time, status, handle_remark, handle_time, deleted, create_time) VALUES
(1, 'DEV-001', 1, 1, '流量超限', '35.2 L/min', '0 ~ 30 L/min', NOW() - INTERVAL 4 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(2, 'DEV-001', 1, 1, '水温超限', '26.8 ℃', '8 ~ 25 ℃', NOW() - INTERVAL 2 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(3, 'DEV-002', 2, 3, '水质超限', '950 mg/L', '0 ~ 800 mg/L', NOW() - INTERVAL 1 DAY, 'HANDLED', '已更换水源并复检', NOW() - INTERVAL 20 HOUR, 0, NOW());

INSERT IGNORE INTO disease_report (id, report_no, livestock_id, ear_tag, batch_no, zone_id, symptoms, report_time, description, photos, suggestion, status, reporter, handle_remark, handle_time, deleted, create_time, update_time) VALUES
(1, 'DR-20261208001', 8, 'KM-2026-0008', 'BATCH-20261101', 3, '食欲下降、精神萎靡', NOW() - INTERVAL 5 HOUR, '巡栏发现该猪只采食量明显下降，卧地不起，体温偏高。', NULL, '建议隔离观察并测量体温', 'PENDING', '王芳', NULL, NULL, 0, NOW(), NOW()),
(2, 'DR-20261207002', 12, 'KM-2026-0012', 'BATCH-20261102', 4, '皮肤出现红斑', NOW() - INTERVAL 1 DAY, '背部及腹部出现散在红斑，疑似皮肤感染。', NULL, '建议隔离并使用抗菌药物', 'HANDLED', '赵敏', '已隔离观察并给药，症状缓解', NOW() - INTERVAL 20 HOUR, 0, NOW(), NOW()),
(3, 'DR-20261208003', NULL, 'BATCH-20261001', 'BATCH-20261001', 1, '咳嗽、体温升高', NOW() - INTERVAL 2 HOUR, '同批次多只出现咳嗽症状，需排查呼吸道疾病。', NULL, '建议全群巡查、加强通风消毒', 'PENDING', '张伟', NULL, NULL, 0, NOW(), NOW());

-- ========== 传感器指标字典（22 行：18 指标 × 适用品类） ==========
INSERT IGNORE INTO iot_metric (id, code, name, category, unit, sort, deleted, create_time, update_time) VALUES
-- 畜禽 7 项
(1,  'air_temp',      '空气温度',   'LIVESTOCK',  '℃',     1, 0, NOW(), NOW()),
(2,  'air_humidity',  '空气湿度',   'LIVESTOCK',  '%RH',   2, 0, NOW(), NOW()),
(3,  'nh3',           '氨气',       'LIVESTOCK',  'ppm',   3, 0, NOW(), NOW()),
(4,  'co2',           '二氧化碳',   'LIVESTOCK',  'ppm',   4, 0, NOW(), NOW()),
(5,  'h2s',           '硫化氢',     'LIVESTOCK',  'ppm',   5, 0, NOW(), NOW()),
(6,  'light',         '光照',       'LIVESTOCK',  'lux',   6, 0, NOW(), NOW()),
(7,  'dust',          '粉尘',       'LIVESTOCK',  'mg/m³', 7, 0, NOW(), NOW()),
-- 水产 7 项
(8,  'water_temp',    '水温',       'AQUATIC',    '℃',     1, 0, NOW(), NOW()),
(9,  'dissolved_oxygen','溶解氧',    'AQUATIC',    'mg/L',  2, 0, NOW(), NOW()),
(10, 'ph',            'pH',         'AQUATIC',    '',      3, 0, NOW(), NOW()),
(11, 'ammonia_n',     '氨氮',       'AQUATIC',    'mg/L',  4, 0, NOW(), NOW()),
(12, 'nitrite',       '亚硝酸盐',   'AQUATIC',    'mg/L',  5, 0, NOW(), NOW()),
(13, 'turbidity',     '浊度',       'AQUATIC',    'NTU',   6, 0, NOW(), NOW()),
(14, 'salinity',      '盐度',       'AQUATIC',    '‰',     7, 0, NOW(), NOW()),
-- 设施 8 项
(15, 'air_temp',      '空气温度',   'GREENHOUSE', '℃',     1, 0, NOW(), NOW()),
(16, 'air_humidity',  '空气湿度',   'GREENHOUSE', '%RH',   2, 0, NOW(), NOW()),
(17, 'soil_temp',     '土壤温度',   'GREENHOUSE', '℃',     3, 0, NOW(), NOW()),
(18, 'soil_moisture', '土壤水分',   'GREENHOUSE', '%',     4, 0, NOW(), NOW()),
(19, 'light',         '光照',       'GREENHOUSE', 'lux',   5, 0, NOW(), NOW()),
(20, 'co2',           '二氧化碳',   'GREENHOUSE', 'ppm',   6, 0, NOW(), NOW()),
(21, 'soil_ph',       '土壤pH',     'GREENHOUSE', '',      7, 0, NOW(), NOW()),
(22, 'ec',            'EC电导率',   'GREENHOUSE', 'mS/cm', 8, 0, NOW(), NOW());

-- ========== 各品类默认阈值（barn_id NULL 表示品类默认） ==========
INSERT IGNORE INTO iot_threshold (id, category, metric_code, barn_id, min_value, max_value, enabled, deleted, create_time, update_time) VALUES
-- 畜禽
(1,  'LIVESTOCK',  'air_temp',      NULL, 15.0,  30.0,  1, 0, NOW(), NOW()),
(2,  'LIVESTOCK',  'air_humidity',  NULL, 40.0,  75.0,  1, 0, NOW(), NOW()),
(3,  'LIVESTOCK',  'nh3',           NULL, 0.0,   25.0,  1, 0, NOW(), NOW()),
(4,  'LIVESTOCK',  'co2',           NULL, 300.0, 1500.0,1, 0, NOW(), NOW()),
(5,  'LIVESTOCK',  'h2s',           NULL, 0.0,   10.0,  1, 0, NOW(), NOW()),
(6,  'LIVESTOCK',  'light',         NULL, 50.0,  30000.0,1,0, NOW(), NOW()),
(7,  'LIVESTOCK',  'dust',          NULL, 0.0,   10.0,  1, 0, NOW(), NOW()),
-- 水产
(8,  'AQUATIC',    'water_temp',    NULL, 18.0,  30.0,  1, 0, NOW(), NOW()),
(9,  'AQUATIC',    'dissolved_oxygen',NULL,5.0,  12.0,  1, 0, NOW(), NOW()),
(10, 'AQUATIC',    'ph',            NULL, 6.5,   8.5,   1, 0, NOW(), NOW()),
(11, 'AQUATIC',    'ammonia_n',     NULL, 0.0,   0.6,   1, 0, NOW(), NOW()),
(12, 'AQUATIC',    'nitrite',       NULL, 0.0,   0.3,   1, 0, NOW(), NOW()),
(13, 'AQUATIC',    'turbidity',     NULL, 0.0,   50.0,  1, 0, NOW(), NOW()),
(14, 'AQUATIC',    'salinity',      NULL, 0.0,   10.0,  1, 0, NOW(), NOW()),
-- 设施
(15, 'GREENHOUSE', 'air_temp',      NULL, 15.0,  32.0,  1, 0, NOW(), NOW()),
(16, 'GREENHOUSE', 'air_humidity',  NULL, 50.0,  85.0,  1, 0, NOW(), NOW()),
(17, 'GREENHOUSE', 'soil_temp',     NULL, 15.0,  28.0,  1, 0, NOW(), NOW()),
(18, 'GREENHOUSE', 'soil_moisture', NULL, 40.0,  80.0,  1, 0, NOW(), NOW()),
(19, 'GREENHOUSE', 'light',         NULL, 100.0, 40000.0,1,0, NOW(), NOW()),
(20, 'GREENHOUSE', 'co2',           NULL, 300.0, 1000.0,1, 0, NOW(), NOW()),
(21, 'GREENHOUSE', 'soil_ph',       NULL, 5.5,   7.5,   1, 0, NOW(), NOW()),
(22, 'GREENHOUSE', 'ec',            NULL, 0.5,   2.5,   1, 0, NOW(), NOW());

-- ========== IoT 设备（每品类 2 台演示设备） ==========
INSERT IGNORE INTO iot_device (id, device_no, name, category, barn_id, zone_id, metrics, status, last_online, deleted, create_time, update_time) VALUES
(1, 'IOT-L-001', '一号舍环境监测站', 'LIVESTOCK',  1, 1, 'air_temp,air_humidity,nh3,co2,h2s,light,dust', 'ONLINE', NOW(), 0, NOW(), NOW()),
(2, 'IOT-L-002', '四号舍环境监测站', 'LIVESTOCK',  4, 6, 'air_temp,air_humidity,nh3,co2,light,dust',       'ONLINE', NOW(), 0, NOW(), NOW()),
(3, 'IOT-A-001', '一号塘水质监测站', 'AQUATIC',    5, 8, 'water_temp,dissolved_oxygen,ph,ammonia_n,nitrite,turbidity,salinity', 'ONLINE', NOW(), 0, NOW(), NOW()),
(4, 'IOT-A-002', '二号塘水质监测站', 'AQUATIC',    6, 10,'water_temp,dissolved_oxygen,ph,ammonia_n,nitrite,turbidity', 'ONLINE', NOW(), 0, NOW(), NOW()),
(5, 'IOT-G-001', '一号温室环境站',   'GREENHOUSE', 7, 12,'air_temp,air_humidity,soil_temp,soil_moisture,light,co2,soil_ph,ec', 'ONLINE', NOW(), 0, NOW(), NOW()),
(6, 'IOT-G-002', '二号温室环境站',   'GREENHOUSE', 8, 13,'air_temp,air_humidity,soil_temp,soil_moisture,light,co2,soil_ph,ec', 'ONLINE', NOW(), 0, NOW(), NOW());

-- ========== IoT 时序演示数据（每台设备关键指标近 24 小时） ==========
INSERT IGNORE INTO iot_record (id, device_no, category, barn_id, zone_id, metric_code, metric_name, metric_value, unit, record_time, warning_flag, create_time) VALUES
-- IOT-L-001 畜禽：空气温度
(1,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 22.5, '℃',   NOW() - INTERVAL 6 HOUR, 0, NOW()),
(2,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 24.1, '℃',   NOW() - INTERVAL 5 HOUR, 0, NOW()),
(3,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 26.8, '℃',   NOW() - INTERVAL 4 HOUR, 0, NOW()),
(4,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 31.5, '℃',   NOW() - INTERVAL 3 HOUR, 1, NOW()),
(5,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 27.0, '℃',   NOW() - INTERVAL 2 HOUR, 0, NOW()),
(6,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'air_temp', '空气温度', 25.3, '℃',   NOW() - INTERVAL 1 HOUR, 0, NOW()),
-- IOT-L-001 畜禽：氨气
(7,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'nh3', '氨气', 8.0, 'ppm', NOW() - INTERVAL 3 HOUR, 0, NOW()),
(8,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'nh3', '氨气', 22.0, 'ppm', NOW() - INTERVAL 2 HOUR, 1, NOW()),
(9,  'IOT-L-001', 'LIVESTOCK', 1, 1, 'nh3', '氨气', 15.0, 'ppm', NOW() - INTERVAL 1 HOUR, 0, NOW()),
-- IOT-L-001 畜禽：二氧化碳
(10, 'IOT-L-001', 'LIVESTOCK', 1, 1, 'co2', '二氧化碳', 1200, 'ppm', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(11, 'IOT-L-001', 'LIVESTOCK', 1, 1, 'co2', '二氧化碳', 1650, 'ppm', NOW() - INTERVAL 1 HOUR, 1, NOW()),
-- IOT-L-002 畜禽：空气湿度
(12, 'IOT-L-002', 'LIVESTOCK', 4, 6, 'air_humidity', '空气湿度', 68.0, '%RH', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(13, 'IOT-L-002', 'LIVESTOCK', 4, 6, 'air_humidity', '空气湿度', 80.5, '%RH', NOW() - INTERVAL 1 HOUR, 1, NOW()),
-- IOT-A-001 水产：水温 / 溶解氧 / pH / 氨氮
(14, 'IOT-A-001', 'AQUATIC', 5, 8, 'water_temp', '水温', 25.2, '℃', NOW() - INTERVAL 4 HOUR, 0, NOW()),
(15, 'IOT-A-001', 'AQUATIC', 5, 8, 'water_temp', '水温', 28.6, '℃', NOW() - INTERVAL 3 HOUR, 0, NOW()),
(16, 'IOT-A-001', 'AQUATIC', 5, 8, 'water_temp', '水温', 31.2, '℃', NOW() - INTERVAL 2 HOUR, 1, NOW()),
(17, 'IOT-A-001', 'AQUATIC', 5, 8, 'dissolved_oxygen', '溶解氧', 6.5, 'mg/L', NOW() - INTERVAL 3 HOUR, 0, NOW()),
(18, 'IOT-A-001', 'AQUATIC', 5, 8, 'dissolved_oxygen', '溶解氧', 4.2, 'mg/L', NOW() - INTERVAL 2 HOUR, 1, NOW()),
(19, 'IOT-A-001', 'AQUATIC', 5, 8, 'dissolved_oxygen', '溶解氧', 5.8, 'mg/L', NOW() - INTERVAL 1 HOUR, 0, NOW()),
(20, 'IOT-A-001', 'AQUATIC', 5, 8, 'ph', 'pH', 7.4, '', NOW() - INTERVAL 3 HOUR, 0, NOW()),
(21, 'IOT-A-001', 'AQUATIC', 5, 8, 'ammonia_n', '氨氮', 0.4, 'mg/L', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(22, 'IOT-A-001', 'AQUATIC', 5, 8, 'ammonia_n', '氨氮', 0.8, 'mg/L', NOW() - INTERVAL 1 HOUR, 1, NOW()),
-- IOT-A-002 水产：亚硝酸盐 / 浊度
(23, 'IOT-A-002', 'AQUATIC', 6, 10, 'nitrite', '亚硝酸盐', 0.2, 'mg/L', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(24, 'IOT-A-002', 'AQUATIC', 6, 10, 'nitrite', '亚硝酸盐', 0.45, 'mg/L', NOW() - INTERVAL 1 HOUR, 1, NOW()),
(25, 'IOT-A-002', 'AQUATIC', 6, 10, 'turbidity', '浊度', 30.0, 'NTU', NOW() - INTERVAL 1 HOUR, 0, NOW()),
-- IOT-G-001 设施：空气温度 / 土壤温度 / 土壤水分 / EC
(26, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'air_temp', '空气温度', 26.5, '℃', NOW() - INTERVAL 3 HOUR, 0, NOW()),
(27, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'air_temp', '空气温度', 33.5, '℃', NOW() - INTERVAL 2 HOUR, 1, NOW()),
(28, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'soil_temp', '土壤温度', 22.0, '℃', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(29, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'soil_moisture', '土壤水分', 35.0, '%', NOW() - INTERVAL 2 HOUR, 1, NOW()),
(30, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'soil_moisture', '土壤水分', 55.0, '%', NOW() - INTERVAL 1 HOUR, 0, NOW()),
(31, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'ec', 'EC电导率', 1.8, 'mS/cm', NOW() - INTERVAL 1 HOUR, 0, NOW()),
-- IOT-G-002 设施：土壤pH / 光照 / CO2
(32, 'IOT-G-002', 'GREENHOUSE', 8, 13, 'soil_ph', '土壤pH', 6.8, '', NOW() - INTERVAL 2 HOUR, 0, NOW()),
(33, 'IOT-G-002', 'GREENHOUSE', 8, 13, 'light', '光照', 25000, 'lux', NOW() - INTERVAL 1 HOUR, 0, NOW()),
(34, 'IOT-G-002', 'GREENHOUSE', 8, 13, 'co2', '二氧化碳', 450, 'ppm', NOW() - INTERVAL 1 HOUR, 0, NOW());

-- ========== IoT 异常告警演示 ==========
INSERT IGNORE INTO iot_alert (id, device_no, category, barn_id, zone_id, metric_code, metric_name, alert_type, alert_value, threshold_desc, alert_time, status, handle_remark, handle_time, deleted, create_time) VALUES
(1, 'IOT-L-001', 'LIVESTOCK',  1, 1,  'air_temp',         '空气温度', '超上限', '31.5 ℃',   '15 ~ 30 ℃',       NOW() - INTERVAL 3 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(2, 'IOT-L-001', 'LIVESTOCK',  1, 1,  'nh3',              '氨气',     '超上限', '22.0 ppm',  '0 ~ 25 ppm',      NOW() - INTERVAL 2 HOUR, 'HANDLED', '已加强通风换气', NOW() - INTERVAL 1 HOUR, 0, NOW()),
(3, 'IOT-A-001', 'AQUATIC',    5, 8,  'dissolved_oxygen', '溶解氧',   '低于下限', '4.2 mg/L', '5 ~ 12 mg/L',     NOW() - INTERVAL 2 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(4, 'IOT-A-001', 'AQUATIC',    5, 8,  'ammonia_n',        '氨氮',     '超上限', '0.8 mg/L',  '0 ~ 0.6 mg/L',    NOW() - INTERVAL 1 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(5, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'air_temp',         '空气温度', '超上限', '33.5 ℃',   '15 ~ 32 ℃',       NOW() - INTERVAL 2 HOUR, 'UNHANDLED', NULL, NULL, 0, NOW()),
(6, 'IOT-G-001', 'GREENHOUSE', 7, 12, 'soil_moisture',    '土壤水分', '低于下限', '35.0 %',  '40 ~ 80 %',       NOW() - INTERVAL 2 HOUR, 'HANDLED', '已开启滴灌补水', NOW() - INTERVAL 1 HOUR, 0, NOW());

-- ############################################################
-- 【6/6】数据统计与报表分析（stat-report） -> 数据库 stat_report
-- 源文件：pig-raising/stat-report/sql/init.sql
-- ############################################################

-- =====================================================================
-- 数据统计与报表分析子系统（stat-report）建库脚本
-- 负责人：陶玮   前端端口 3105   后端端口 8105   库名 stat_report   Redis db5
-- 执行方式：mysql -u root -p < init.sql
-- 说明：本子系统不重复存放采集原始数据，采集明细仍由 env-monitor 的 sensor_data 提供；
--       本库只保存统计加工后的结果（报表任务、能耗日汇总），符合「只在自己库内建表」的约定。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS stat_report DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE stat_report;

-- ---------------------------------------------------------------------
-- 1. 报表生成任务表
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS stat_report_task;
CREATE TABLE stat_report_task (
  id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '任务编号',
  report_name   VARCHAR(120) NOT NULL COMMENT '报表名称',
  report_type   VARCHAR(10)  NOT NULL COMMENT '报表类型：日报/周报/月报',
  period_start  DATE         NOT NULL COMMENT '统计周期起',
  period_end    DATE         NOT NULL COMMENT '统计周期止',
  unit_scope    VARCHAR(200) DEFAULT NULL COMMENT '统计范围（分类或监测单元）',
  status        VARCHAR(10)  NOT NULL DEFAULT '生成中' COMMENT '状态：生成中/已完成/失败',
  progress      INT          NOT NULL DEFAULT 0 COMMENT '生成进度 0-100',
  row_count     INT          NOT NULL DEFAULT 0 COMMENT '统计明细行数',
  pass_rate     DECIMAL(5,2) NOT NULL DEFAULT 0 COMMENT '加权达标率（%）',
  created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  finished_at   DATETIME     DEFAULT NULL COMMENT '完成时间',
  conclusion    VARCHAR(500) DEFAULT NULL COMMENT '自动生成的结论摘要',
  PRIMARY KEY (id),
  KEY idx_status (status),
  KEY idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报表生成任务表';

-- ---------------------------------------------------------------------
-- 2. 能耗日汇总表（分项用 item1~item4 承载，名称按分类映射）
--    畜禽：通风/降温/供暖/照明   水产：增氧/水泵/投饵/照明   种植：卷帘/补光/加温/灌溉
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS stat_energy_daily;
CREATE TABLE stat_energy_daily (
  id            BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
  stat_date     DATE          NOT NULL COMMENT '统计日期',
  category      VARCHAR(20)   NOT NULL COMMENT '分类：livestock/aquatic/planting',
  unit_code     VARCHAR(20)   NOT NULL COMMENT '监测单元编号',
  unit_name     VARCHAR(60)   NOT NULL COMMENT '监测单元名称',
  species       VARCHAR(30)   NOT NULL COMMENT '品种',
  item1         DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '分项1（kWh）',
  item2         DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '分项2（kWh）',
  item3         DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '分项3（kWh）',
  item4         DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '分项4（kWh）',
  electric_kwh  DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '合计用电（kWh）',
  water_m3      DECIMAL(10,1) NOT NULL DEFAULT 0 COMMENT '用水量（m³）',
  cost_yuan     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '折算费用（元）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_date_unit (stat_date, unit_code),
  KEY idx_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='能耗日汇总表';

-- ---------------------------------------------------------------------
-- 3. 演示数据：最近 7 天 × 18 个监测单元（3 大类 × 6 品种），共 126 条
-- ---------------------------------------------------------------------
INSERT INTO stat_energy_daily (stat_date, category, unit_code, unit_name, species, item1, item2, item3, item4, electric_kwh, water_m3, cost_yuan) VALUES
('2026-12-08', 'livestock', 'L01', '一号育肥猪舍', '生猪', 29, 20, 15, 7, 71, 7.9, 81.46),
('2026-12-08', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 32, 13, 28, 8, 81, 9.8, 96.24),
('2026-12-08', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 35, 12, 17, 9, 73, 11.7, 98.78),
('2026-12-08', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 28, 11, 14, 6, 59, 9.6, 80.44),
('2026-12-08', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 31, 10, 19, 7, 67, 11.5, 93.86),
('2026-12-08', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 34, 9, 14, 8, 65, 13.4, 100.48),
('2026-12-08', 'aquatic', 'W01', '一号鱼塘', '草鱼', 48.6, 19, 5, 4, 76.6, 187, 837.49),
('2026-12-08', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 34.6, 22, 5, 3, 64.6, 188, 833.53),
('2026-12-08', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 36.7, 25, 6, 4, 71.7, 209, 926.56),
('2026-12-08', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 38.8, 18, 4, 3, 63.8, 230, 1009.38),
('2026-12-08', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 40.9, 21, 5, 4, 70.9, 211, 934.41),
('2026-12-08', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 43, 24, 6, 3, 76, 232, 1026.08),
('2026-12-08', 'planting', 'P01', '一号温室', '番茄', 7, 21, 17, 12, 57, 43.8, 222.72),
('2026-12-08', 'planting', 'P02', '二号温室', '黄瓜', 8, 18, 14, 10, 50, 42.4, 212.08),
('2026-12-08', 'planting', 'P03', '三号温室', '生菜', 9, 23, 19, 8, 59, 49, 245.92),
('2026-12-08', 'planting', 'P04', '食用菌棚', '平菇', 6, 4, 12, 11, 33, 43.6, 205.56),
('2026-12-08', 'planting', 'P05', '草莓棚', '草莓', 7, 21, 27, 9, 64, 50.2, 254.36),
('2026-12-08', 'planting', 'P06', '四号温室', '辣椒', 8, 18, 14, 12, 52, 48.8, 240.32),
('2026-12-09', 'livestock', 'L01', '一号育肥猪舍', '生猪', 26, 15, 16, 8, 65, 8.9, 81.58),
('2026-12-09', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 29, 8, 29, 9, 75, 10.8, 96.36),
('2026-12-09', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 32, 14, 18, 6, 70, 8.7, 84.14),
('2026-12-09', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 35, 13, 15, 7, 70, 10.6, 92.12),
('2026-12-09', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 28, 10, 16, 8, 62, 12.5, 94.66),
('2026-12-09', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 31, 9, 17, 9, 66, 14.4, 105.36),
('2026-12-09', 'aquatic', 'W01', '一号鱼塘', '草鱼', 38.5, 26, 5, 3, 72.5, 204, 906.1),
('2026-12-09', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 40.6, 19, 6, 4, 69.6, 185, 824.33),
('2026-12-09', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 42.6, 22, 4, 3, 71.6, 206, 913.89),
('2026-12-09', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 44.7, 25, 5, 4, 78.7, 227, 1006.92),
('2026-12-09', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 46.8, 18, 6, 3, 73.8, 208, 923.78),
('2026-12-09', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 48.9, 21, 4, 4, 77.9, 229, 1014.77),
('2026-12-09', 'planting', 'P01', '一号温室', '番茄', 8, 22, 18, 9, 57, 44.8, 226.92),
('2026-12-09', 'planting', 'P02', '二号温室', '黄瓜', 9, 19, 15, 12, 55, 43.4, 219.68),
('2026-12-09', 'planting', 'P03', '三号温室', '生菜', 6, 16, 12, 10, 44, 42, 206.32),
('2026-12-09', 'planting', 'P04', '食用菌棚', '平菇', 7, 9, 17, 8, 41, 48.6, 232),
('2026-12-09', 'planting', 'P05', '草莓棚', '草莓', 8, 18, 24, 11, 61, 47.2, 239.72),
('2026-12-09', 'planting', 'P06', '四号温室', '辣椒', 9, 23, 19, 9, 60, 53.8, 266.76),
('2026-12-10', 'livestock', 'L01', '一号育肥猪舍', '生猪', 33, 17, 17, 9, 76, 9.9, 93.26),
('2026-12-10', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 26, 8, 26, 6, 66, 7.8, 77.64),
('2026-12-10', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 29, 14, 15, 7, 65, 9.7, 84.94),
('2026-12-10', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 32, 13, 12, 8, 65, 11.6, 92.92),
('2026-12-10', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 35, 12, 17, 9, 73, 13.5, 106.34),
('2026-12-10', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 28, 11, 18, 6, 63, 11.4, 90.72),
('2026-12-10', 'aquatic', 'W01', '一号鱼塘', '草鱼', 44.4, 23, 6, 4, 77.4, 201, 896.83),
('2026-12-10', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 46.5, 26, 4, 3, 79.5, 222, 986.46),
('2026-12-10', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 48.6, 19, 5, 4, 76.6, 203, 904.69),
('2026-12-10', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 34.6, 22, 5, 3, 64.6, 204, 900.73),
('2026-12-10', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 36.7, 25, 6, 4, 71.7, 225, 993.76),
('2026-12-10', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 38.8, 18, 4, 3, 63.8, 246, 1076.58),
('2026-12-10', 'planting', 'P01', '一号温室', '番茄', 9, 19, 15, 11, 54, 41.8, 212.28),
('2026-12-10', 'planting', 'P02', '二号温室', '黄瓜', 6, 16, 12, 9, 43, 40.4, 198.92),
('2026-12-10', 'planting', 'P03', '三号温室', '生菜', 7, 21, 17, 12, 57, 47, 236.16),
('2026-12-10', 'planting', 'P04', '食用菌棚', '平菇', 8, 6, 14, 10, 38, 45.6, 217.36),
('2026-12-10', 'planting', 'P05', '草莓棚', '草莓', 9, 23, 29, 8, 69, 52.2, 266.16),
('2026-12-10', 'planting', 'P06', '四号温室', '辣椒', 6, 16, 12, 11, 45, 46.8, 227.16),
('2026-12-11', 'livestock', 'L01', '一号育肥猪舍', '生猪', 30, 17, 14, 6, 67, 6.9, 74.54),
('2026-12-11', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 33, 10, 27, 7, 77, 8.8, 89.32),
('2026-12-11', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 26, 9, 16, 8, 59, 10.7, 85.06),
('2026-12-11', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 29, 8, 13, 9, 59, 12.6, 93.04),
('2026-12-11', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 32, 14, 18, 6, 70, 10.5, 91.7),
('2026-12-11', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 35, 13, 19, 7, 74, 12.4, 102.4),
('2026-12-11', 'aquatic', 'W01', '一号鱼塘', '草鱼', 34.3, 20, 6, 3, 63.3, 178, 790.64),
('2026-12-11', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 36.4, 23, 4, 4, 67.4, 199, 881.63),
('2026-12-11', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 38.5, 26, 5, 3, 72.5, 220, 973.3),
('2026-12-11', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 40.6, 19, 6, 4, 69.6, 201, 891.53),
('2026-12-11', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 42.6, 22, 4, 3, 71.6, 222, 981.09),
('2026-12-11', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 44.7, 25, 5, 4, 78.7, 243, 1074.12),
('2026-12-11', 'planting', 'P01', '一号温室', '番茄', 6, 16, 12, 8, 42, 38.8, 191.52),
('2026-12-11', 'planting', 'P02', '二号温室', '黄瓜', 7, 21, 17, 11, 56, 45.4, 228.76),
('2026-12-11', 'planting', 'P03', '三号温室', '生菜', 8, 22, 18, 9, 57, 48, 240.36),
('2026-12-11', 'planting', 'P04', '食用菌棚', '平菇', 9, 7, 15, 12, 43, 46.6, 224.96),
('2026-12-11', 'planting', 'P05', '草莓棚', '草莓', 6, 16, 22, 10, 54, 45.2, 226.56),
('2026-12-11', 'planting', 'P06', '四号温室', '辣椒', 7, 21, 17, 8, 53, 51.8, 253.6),
('2026-12-12', 'livestock', 'L01', '一号育肥猪舍', '生猪', 27, 19, 15, 7, 68, 7.9, 79.42),
('2026-12-12', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 30, 12, 28, 8, 78, 9.8, 94.2),
('2026-12-12', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 33, 11, 17, 9, 70, 11.7, 96.74),
('2026-12-12', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 26, 8, 10, 6, 50, 9.6, 74.32),
('2026-12-12', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 29, 14, 15, 7, 65, 11.5, 92.5),
('2026-12-12', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 32, 13, 16, 8, 69, 13.4, 103.2),
('2026-12-12', 'aquatic', 'W01', '一号鱼塘', '草鱼', 40.2, 27, 4, 4, 75.2, 215, 954.14),
('2026-12-12', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 42.3, 20, 5, 3, 70.3, 196, 871),
('2026-12-12', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 44.4, 23, 6, 4, 77.4, 217, 964.03),
('2026-12-12', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 46.5, 26, 4, 3, 79.5, 238, 1053.66),
('2026-12-12', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 48.6, 19, 5, 4, 76.6, 219, 971.89),
('2026-12-12', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 34.6, 22, 5, 3, 64.6, 220, 967.93),
('2026-12-12', 'planting', 'P01', '一号温室', '番茄', 7, 17, 13, 10, 47, 39.8, 199.12),
('2026-12-12', 'planting', 'P02', '二号温室', '黄瓜', 8, 22, 18, 8, 56, 46.4, 232.96),
('2026-12-12', 'planting', 'P03', '三号温室', '生菜', 9, 19, 15, 11, 54, 45, 225.72),
('2026-12-12', 'planting', 'P04', '食用菌棚', '平菇', 6, 4, 12, 9, 31, 43.6, 204.2),
('2026-12-12', 'planting', 'P05', '草莓棚', '草莓', 7, 21, 27, 12, 67, 50.2, 256.4),
('2026-12-12', 'planting', 'P06', '四号温室', '辣椒', 8, 18, 14, 10, 50, 48.8, 238.96),
('2026-12-13', 'livestock', 'L01', '一号育肥猪舍', '生猪', 34, 14, 16, 8, 72, 8.9, 86.34),
('2026-12-13', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 27, 12, 31, 9, 79, 10.8, 99.08),
('2026-12-13', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 30, 11, 14, 6, 61, 8.7, 78.02),
('2026-12-13', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 33, 10, 11, 7, 61, 10.6, 86),
('2026-12-13', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 26, 9, 16, 8, 59, 12.5, 92.62),
('2026-12-13', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 29, 8, 17, 9, 63, 14.4, 103.32),
('2026-12-13', 'aquatic', 'W01', '一号鱼塘', '草鱼', 46.2, 24, 5, 3, 78.2, 212, 943.58),
('2026-12-13', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 48.2, 27, 6, 4, 85.2, 193, 868.54),
('2026-12-13', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 34.3, 20, 6, 3, 63.3, 194, 857.84),
('2026-12-13', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 36.4, 23, 4, 4, 67.4, 215, 948.83),
('2026-12-13', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 38.5, 26, 5, 3, 72.5, 236, 1040.5),
('2026-12-13', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 40.6, 19, 6, 4, 69.6, 217, 958.73),
('2026-12-13', 'planting', 'P01', '一号温室', '番茄', 8, 22, 18, 12, 60, 44.8, 228.96),
('2026-12-13', 'planting', 'P02', '二号温室', '黄瓜', 9, 19, 15, 10, 53, 43.4, 218.32),
('2026-12-13', 'planting', 'P03', '三号温室', '生菜', 6, 16, 12, 8, 42, 42, 204.96),
('2026-12-13', 'planting', 'P04', '食用菌棚', '平菇', 7, 9, 17, 11, 44, 48.6, 234.04),
('2026-12-13', 'planting', 'P05', '草莓棚', '草莓', 8, 22, 28, 9, 67, 51.2, 260.6),
('2026-12-13', 'planting', 'P06', '四号温室', '辣椒', 9, 19, 15, 12, 55, 49.8, 246.56),
('2026-12-14', 'livestock', 'L01', '一号育肥猪舍', '生猪', 31, 14, 19, 9, 73, 9.9, 91.22),
('2026-12-14', 'livestock', 'L02', '一号肉鸡舍', '肉鸡', 34, 14, 26, 6, 80, 7.8, 87.16),
('2026-12-14', 'livestock', 'L03', '一号蛋鸡舍', '蛋鸡', 27, 13, 15, 7, 62, 9.7, 82.9),
('2026-12-14', 'livestock', 'L04', '肉牛育肥舍', '肉牛', 30, 12, 12, 8, 62, 11.6, 90.88),
('2026-12-14', 'livestock', 'L05', '肉羊育肥舍', '肉羊', 33, 11, 17, 9, 70, 13.5, 104.3),
('2026-12-14', 'livestock', 'L06', '肉兔养殖舍', '肉兔', 26, 8, 14, 6, 54, 11.4, 84.6),
('2026-12-14', 'aquatic', 'W01', '一号鱼塘', '草鱼', 36.1, 21, 5, 4, 66.1, 189, 838.75),
('2026-12-14', 'aquatic', 'W02', '二号鱼塘', '鲈鱼', 38.2, 24, 6, 3, 71.2, 210, 930.42),
('2026-12-14', 'aquatic', 'W03', '对虾养殖池', '南美白对虾', 40.2, 27, 4, 4, 75.2, 231, 1021.34),
('2026-12-14', 'aquatic', 'W04', '三号鱼塘', '鲫鱼', 42.3, 20, 5, 3, 70.3, 212, 938.2),
('2026-12-14', 'aquatic', 'W05', '四号鱼塘', '黄颡鱼', 44.4, 23, 6, 4, 77.4, 233, 1031.23),
('2026-12-14', 'aquatic', 'W06', '河蟹养殖塘', '中华绒螯蟹', 46.5, 26, 4, 3, 79.5, 254, 1120.86),
('2026-12-14', 'planting', 'P01', '一号温室', '番茄', 9, 19, 15, 9, 52, 41.8, 210.92),
('2026-12-14', 'planting', 'P02', '二号温室', '黄瓜', 6, 20, 16, 12, 54, 44.4, 223.2),
('2026-12-14', 'planting', 'P03', '三号温室', '生菜', 7, 17, 13, 10, 47, 43, 212.56),
('2026-12-14', 'planting', 'P04', '食用菌棚', '平菇', 8, 10, 18, 8, 44, 49.6, 238.24),
('2026-12-14', 'planting', 'P05', '草莓棚', '草莓', 9, 19, 25, 11, 64, 48.2, 245.96),
('2026-12-14', 'planting', 'P06', '四号温室', '辣椒', 6, 16, 12, 9, 43, 46.8, 225.8);

-- ---------------------------------------------------------------------
-- 4. 演示数据：三条已完成的报表任务
-- ---------------------------------------------------------------------
INSERT INTO stat_report_task (report_name, report_type, period_start, period_end, unit_scope, status, progress, row_count, pass_rate, created_at, finished_at, conclusion) VALUES
('环境统计周报（2026-12-08 ~ 2026-12-14）', '周报', '2026-12-08', '2026-12-14', '畜禽养殖', '已完成', 100, 42, 96.80, NOW(), NOW(), '本期覆盖 6 个监测单元、7 项环境指标，加权达标率 96.8%，超标集中在 13—15 时与 4—6 时。'),
('环境统计日报（2026-12-13）', '日报', '2026-12-13', '2026-12-13', '水产养殖', '已完成', 100, 7, 97.55, NOW(), NOW(), '溶解氧达标率 96.2%，凌晨 4—6 时出现 2 段缺氧，已通知开启增氧机。'),
('环境统计日报（2026-12-12）', '日报', '2026-12-12', '2026-12-12', '设施种植', '已完成', 100, 8, 97.03, NOW(), NOW(), '土壤水分达标率 95.6%，建议缩短灌溉间隔并对 3 号温室复核滴头。');

-- 校验：应分别返回 126 条能耗记录与 3 条报表任务
-- SELECT COUNT(*) FROM stat_energy_daily;
-- SELECT COUNT(*) FROM stat_report_task;


-- ============================================================
-- 导入结果校验：应输出 6 行，每库一行
-- ============================================================
SET FOREIGN_KEY_CHECKS = 1;

SELECT table_schema AS `数据库`,
       COUNT(*)     AS `表数量`,
       SUM(table_rows) AS `数据行数(估算)`
FROM information_schema.tables
WHERE table_schema IN ('system_base','env_monitor','alert_workorder','device_control','farm_business','stat_report')
GROUP BY table_schema
ORDER BY FIELD(table_schema,'system_base','env_monitor','alert_workorder','device_control','farm_business','stat_report');
