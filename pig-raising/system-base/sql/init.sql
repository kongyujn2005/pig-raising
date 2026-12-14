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
