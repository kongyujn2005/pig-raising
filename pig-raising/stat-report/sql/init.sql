-- =====================================================================
-- 数据统计与报表分析子系统（stat-report）建库脚本
-- 交付系统：云铸智造执行系统（YunZhu MES）
--
-- 用法：
--   mysql -uroot -p < sql/init.sql
--   （或在客户端里整段执行）
--
-- 说明：
--   1. 建库、建表均带 IF NOT EXISTS，数据使用 INSERT IGNORE，
--      可在空实例或已有数据的库上重复执行，不会删除任何已有数据；
--   2. 库名固定为 stat_report（见 docs/端口分配表.md）；
--   3. 演示账号密码均为 123456（SHA-256 存储）。
-- =====================================================================

CREATE DATABASE IF NOT EXISTS stat_report DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE stat_report;


-- ---------------------------------------------------------------------
-- 系统用户
-- ---------------------------------------------------------------------
create table if not exists sys_user (
    id          bigint auto_increment primary key,
    username    varchar(50)  not null,
    password    varchar(128) not null,
    real_name   varchar(50),
    role        varchar(20)  not null,
    phone       varchar(20),
    status      int          default 1,
    create_time datetime,
    update_time datetime,
    unique key uk_sys_user_username (username)
);

-- ---------------------------------------------------------------------
-- 基础数据：车间 / 产线 / 设备
-- ---------------------------------------------------------------------
create table if not exists bd_workshop (
    id          bigint auto_increment primary key,
    code        varchar(32)  not null,
    name        varchar(64)  not null,
    manager     varchar(32),
    status      int          default 1,
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

create table if not exists bd_line (
    id          bigint auto_increment primary key,
    code        varchar(32) not null,
    name        varchar(64) not null,
    workshop_id bigint      not null,
    leader      varchar(32),
    status      int         default 1,
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

create table if not exists bd_device (
    id           bigint auto_increment primary key,
    code         varchar(32) not null,
    name         varchar(64) not null,
    line_id      bigint,
    dev_type     varchar(32),
    model        varchar(64),
    status       varchar(20) default 'IDLE',
    ip           varchar(32),
    install_date datetime,
    remark       varchar(255),
    create_time  datetime,
    update_time  datetime
);

-- ---------------------------------------------------------------------
-- 基础数据：工序 / 物料 / 仓库 / 工艺路线
-- ---------------------------------------------------------------------
create table if not exists bd_process (
    id          bigint auto_increment primary key,
    code        varchar(32) not null,
    name        varchar(64) not null,
    proc_type   varchar(32),
    std_hours   decimal(8, 2) default 0,
    workshop_id bigint,
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

create table if not exists bd_material (
    id           bigint auto_increment primary key,
    code         varchar(32) not null,
    name         varchar(64) not null,
    spec         varchar(128),
    unit         varchar(16),
    mat_type     varchar(32),
    safety_stock int,
    price        decimal(12, 2),
    remark       varchar(255),
    create_time  datetime,
    update_time  datetime
);

create table if not exists bd_warehouse (
    id          bigint auto_increment primary key,
    code        varchar(32) not null,
    name        varchar(64) not null,
    wh_type     varchar(32),
    location    varchar(128),
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

-- 物料工艺路线：工单下达时按此生成工序任务
create table if not exists bd_route (
    id          bigint auto_increment primary key,
    material_id bigint not null,
    seq_no      int    not null,
    process_id  bigint not null,
    std_hours   decimal(8, 2),
    remark      varchar(255)
);

-- ---------------------------------------------------------------------
-- 销售订单
-- ---------------------------------------------------------------------
create table if not exists od_customer (
    id          bigint auto_increment primary key,
    code        varchar(32) not null,
    name        varchar(64) not null,
    contact     varchar(32),
    phone       varchar(32),
    address     varchar(255),
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

create table if not exists od_sales_order (
    id            bigint auto_increment primary key,
    order_no      varchar(32) not null,
    customer_id   bigint      not null,
    material_id   bigint      not null,
    qty           int         not null,
    delivery_date datetime,
    status        varchar(20) default 'NEW',
    remark        varchar(255),
    create_time   datetime,
    update_time   datetime
);

-- ---------------------------------------------------------------------
-- 生产工单 / 工序任务 / 报工
-- ---------------------------------------------------------------------
create table if not exists wo_work_order (
    id             bigint auto_increment primary key,
    order_no       varchar(32) not null,
    sales_order_id bigint,
    material_id    bigint      not null,
    workshop_id    bigint,
    plan_qty       int         not null,
    done_qty       int         default 0,
    good_qty       int         default 0,
    bad_qty        int         default 0,
    status         varchar(20) default 'DRAFT',
    priority       int         default 2,
    plan_start     datetime,
    plan_end       datetime,
    remark         varchar(255),
    create_time    datetime,
    update_time    datetime
);

create table if not exists wo_task (
    id            bigint auto_increment primary key,
    work_order_id bigint not null,
    seq_no        int    not null,
    process_id    bigint not null,
    device_id     bigint,
    plan_qty      int,
    done_qty      int         default 0,
    operator      varchar(32),
    status        varchar(20) default 'PENDING',
    plan_start    datetime,
    plan_end      datetime,
    remark        varchar(255)
);

create table if not exists wo_report (
    id            bigint auto_increment primary key,
    task_id       bigint,
    work_order_id bigint not null,
    report_qty    int    not null,
    good_qty      int    not null,
    bad_qty       int    default 0,
    operator      varchar(32),
    report_time   datetime,
    remark        varchar(255)
);

-- ---------------------------------------------------------------------
-- 库存 / 批次 / 出入库流水
-- ---------------------------------------------------------------------
create table if not exists st_batch (
    id          bigint auto_increment primary key,
    batch_no    varchar(48) not null,
    material_id bigint      not null,
    supplier    varchar(64),
    in_qty      int,
    remain_qty  int,
    in_date     datetime,
    status      varchar(20) default 'NORMAL',
    remark      varchar(255)
);

create table if not exists st_inventory (
    id           bigint auto_increment primary key,
    material_id  bigint not null,
    warehouse_id bigint not null,
    qty          int    default 0,
    update_time  datetime
);

create table if not exists st_txn (
    id           bigint auto_increment primary key,
    txn_no       varchar(48) not null,
    material_id  bigint      not null,
    warehouse_id bigint,
    batch_no     varchar(48),
    txn_type     varchar(20) not null,
    qty          int         not null,
    ref_no       varchar(48),
    operator     varchar(32),
    txn_time     datetime,
    remark       varchar(255)
);

-- ---------------------------------------------------------------------
-- 质量管理：检验单 / 缺陷
-- ---------------------------------------------------------------------
create table if not exists qc_inspection (
    id            bigint auto_increment primary key,
    inspect_no    varchar(48) not null,
    work_order_id bigint,
    task_id       bigint,
    material_id   bigint,
    batch_no      varchar(48),
    inspect_qty   int,
    qualified_qty int,
    defect_qty    int,
    result        varchar(20),
    inspector     varchar(32),
    inspect_time  datetime,
    remark        varchar(255)
);

create table if not exists qc_defect (
    id            bigint auto_increment primary key,
    inspection_id bigint,
    defect_type   varchar(64),
    qty           int,
    description   varchar(255),
    image_url     varchar(255),
    create_time   datetime
);

-- ---------------------------------------------------------------------
-- 设备数据采集 / 报警
-- ---------------------------------------------------------------------
create table if not exists dev_telemetry (
    id           bigint auto_increment primary key,
    device_id    bigint not null,
    temperature  decimal(8, 2),
    speed        decimal(8, 2),
    output_count int,
    run_seconds  int,
    status       varchar(20),
    collect_time datetime,
    key idx_telemetry_device_time (device_id, collect_time)
);

create table if not exists dev_alarm (
    id          bigint auto_increment primary key,
    device_id   bigint      not null,
    alarm_code  varchar(32),
    alarm_level varchar(20),
    message     varchar(255),
    alarm_time  datetime,
    handled     int         default 0,
    handle_time datetime,
    handler     varchar(32),
    remark      varchar(255)
);


insert ignore into sys_user (id, username, password, real_name, role, phone, status, create_time, update_time) values
(1, 'admin',    '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '系统管理员', 'ADMIN',    '13800000001', 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'planner',  '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '张工',       'PLANNER',  '13800000002', 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'operator', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '李师傅',     'OPERATOR', '13800000003', 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(4, 'qc',       '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', '王工',       'QC',       '13800000004', 1, '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_workshop (id, code, name, manager, status, remark, create_time, update_time) values
(1, 'WS01', '冲压车间', '陈刚', 1, '负责金属件下料与冲压成型', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'WS02', '注塑车间', '刘海', 1, '负责塑料件注塑与修边',     '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'WS03', '组装车间', '赵敏', 1, '负责整机装配、检测与包装', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_line (id, code, name, workshop_id, leader, status, remark, create_time, update_time) values
(1, 'L01', '冲压一线', 1, '陈刚', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'L02', '冲压二线', 1, '孙强', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'L03', '注塑一线', 2, '刘海', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(4, 'L04', '注塑二线', 2, '周涛', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(5, 'L05', '组装一线', 3, '赵敏', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(6, 'L06', '组装二线', 3, '吴磊', 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_device (id, code, name, line_id, dev_type, model, status, ip, install_date, remark, create_time, update_time) values
(1, 'D001', '200T 冲压机',   1, '冲压设备', 'JP-200T', 'RUNNING', '192.168.10.11', '2025-03-12 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'D002', '160T 冲压机',   2, '冲压设备', 'JP-160T', 'FAULT',   '192.168.10.12', '2025-03-12 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'D003', '注塑机 A',      3, '注塑设备', 'HT-380',  'RUNNING', '192.168.10.13', '2025-05-20 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(4, 'D004', '注塑机 B',      4, '注塑设备', 'HT-260',  'IDLE',    '192.168.10.14', '2025-05-20 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(5, 'D005', '组装线体-1',    5, '组装设备', 'ASM-01',  'RUNNING', '192.168.10.15', '2025-07-01 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(6, 'D006', '组装线体-2',    6, '组装设备', 'ASM-02',  'RUNNING', '192.168.10.16', '2025-07-01 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(7, 'D007', '三坐标检测台',  5, '检测设备', 'CMM-500', 'IDLE',    '192.168.10.17', '2025-09-15 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(8, 'D008', '自动包装机',    6, '包装设备', 'PK-100',  'RUNNING', '192.168.10.18', '2025-09-15 00:00:00', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_process (id, code, name, proc_type, std_hours, workshop_id, remark, create_time, update_time) values
(1, 'P01', '下料',        '冲压', 0.20, 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'P02', '冲压成型',    '冲压', 0.35, 1, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'P03', '注塑成型',    '注塑', 0.50, 2, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(4, 'P04', '去毛刺/修边', '后处理', 0.15, 2, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(5, 'P05', '整机组装',    '组装', 0.40, 3, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(6, 'P06', '焊接固定',    '组装', 0.25, 3, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(7, 'P07', '功能检测',    '检测', 0.18, 3, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(8, 'P08', '包装入库',    '包装', 0.12, 3, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_material (id, code, name, spec, unit, mat_type, safety_stock, price, remark, create_time, update_time) values
(1, 'M001', '铝合金外壳',   'AL-6061', '件', '半成品', 500,  12.50, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'M002', '塑料底座',     'ABS',     '件', '半成品', 800,  3.20,  '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'M003', '控制面板 PCB', 'PCB-4L',  '件', '半成品', 300,  45.00, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(4, 'M004', 'M3*8 螺丝',    'M3*8',    '个', '辅料',   5000, 0.05,  '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(5, 'M005', '线束总成',     'XH-24P',  '套', '半成品', 200,  8.80,  '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(6, 'M006', '电源模块',     '5V/2A',   '个', '半成品', 200,  26.00, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(7, 'M007', '智能电表',     'DT-200',  '台', '成品',   0,    380.00, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(8, 'M008', '温湿度传感器', 'TH-100',  '台', '成品',   0,    240.00, '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into bd_warehouse (id, code, name, wh_type, location, remark, create_time, update_time) values
(1, 'WH01', '原材料库',   '原料库',   'A 区 1-3 号库位', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'WH02', '半成品库',   '半成品库', 'B 区 4-6 号库位', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'WH03', '成品库',     '成品库',   'C 区 1-2 号库位', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

-- 智能电表（M007）工艺路线
insert ignore into bd_route (id, material_id, seq_no, process_id, std_hours, remark) values
(1, 7, 10, 1, 0.20, ''),
(2, 7, 20, 2, 0.35, ''),
(3, 7, 30, 4, 0.15, ''),
(4, 7, 40, 5, 0.40, ''),
(5, 7, 50, 6, 0.25, ''),
(6, 7, 60, 7, 0.18, ''),
(7, 7, 70, 8, 0.12, '');
-- 温湿度传感器（M008）工艺路线
insert ignore into bd_route (id, material_id, seq_no, process_id, std_hours, remark) values
(8,  8, 10, 3, 0.50, ''),
(9,  8, 20, 4, 0.15, ''),
(10, 8, 30, 5, 0.40, ''),
(11, 8, 40, 7, 0.18, ''),
(12, 8, 50, 8, 0.12, '');

insert ignore into od_customer (id, code, name, contact, phone, address, remark, create_time, update_time) values
(1, 'C001', '华东电子科技有限公司', '王经理', '13900001111', '江苏省苏州市工业园区', '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(2, 'C002', '中原仪表集团',         '李经理', '13900002222', '河南省郑州市高新区',   '', '2026-11-01 09:00:00', '2026-11-01 09:00:00'),
(3, 'C003', '南方智造装备公司',     '赵经理', '13900003333', '广东省东莞市松山湖',   '', '2026-11-01 09:00:00', '2026-11-01 09:00:00');

insert ignore into od_sales_order (id, order_no, customer_id, material_id, qty, delivery_date, status, remark, create_time, update_time) values
(1, 'SO202612001', 1, 7, 500, '2026-12-20 00:00:00', 'PRODUCING', '首批交付', '2026-12-01 09:00:00', '2026-12-01 09:00:00'),
(2, 'SO202612002', 2, 7, 300, '2026-12-25 00:00:00', 'PRODUCING', '',         '2026-12-02 09:00:00', '2026-12-02 09:00:00'),
(3, 'SO202612003', 3, 8, 400, '2026-12-18 00:00:00', 'PRODUCING', '',         '2026-12-03 09:00:00', '2026-12-03 09:00:00'),
(4, 'SO202612004', 1, 8, 200, '2026-12-30 00:00:00', 'NEW',       '',         '2026-12-05 09:00:00', '2026-12-05 09:00:00'),
(5, 'SO202612005', 2, 7, 800, '2027-01-10 00:00:00', 'NEW',       '',         '2026-12-06 09:00:00', '2026-12-06 09:00:00');

insert ignore into wo_work_order (id, order_no, sales_order_id, material_id, workshop_id, plan_qty, done_qty, good_qty, bad_qty, status, priority, plan_start, plan_end, remark, create_time, update_time) values
(1, 'WO20261207001', 1, 7, 3, 500, 480, 470, 10, 'RUNNING',   1, '2026-12-07 08:00:00', '2026-12-10 18:00:00', '加急',       '2026-12-06 16:00:00', '2026-12-08 09:20:00'),
(2, 'WO20261207002', 2, 7, 3, 300, 0,   0,   0,  'DRAFT',     2, '2026-12-11 08:00:00', '2026-12-14 18:00:00', '',           '2026-12-07 09:00:00', '2026-12-07 09:00:00'),
(3, 'WO20261207003', 3, 8, 2, 400, 300, 292, 8,  'RUNNING',   1, '2026-12-07 08:00:00', '2026-12-09 18:00:00', '',           '2026-12-06 16:00:00', '2026-12-08 08:40:00'),
(4, 'WO20261207004', 4, 8, 2, 200, 0,   0,   0,  'DRAFT',     3, '2026-12-15 08:00:00', '2026-12-18 18:00:00', '',           '2026-12-07 10:00:00', '2026-12-07 10:00:00'),
(5, 'WO20261206001', 1, 7, 3, 200, 200, 195, 5,  'COMPLETED', 2, '2026-12-02 08:00:00', '2026-12-05 18:00:00', '已完工待入库', '2026-12-01 16:00:00', '2026-12-06 17:40:00'),
(6, 'WO20261206002', 3, 8, 2, 100, 100, 98,  2,  'CLOSED',    3, '2026-12-02 08:00:00', '2026-12-04 18:00:00', '',           '2026-12-01 16:10:00', '2026-12-05 10:00:00'),
(7, 'WO20261208001', 5, 7, 3, 150, 0,   0,   0,  'DRAFT',     2, '2026-12-12 08:00:00', '2026-12-16 18:00:00', '',           '2026-12-08 08:00:00', '2026-12-08 08:00:00'),
(8, 'WO20261208002', 4, 8, 2, 120, 0,   0,   0,  'DRAFT',     3, '2026-12-13 08:00:00', '2026-12-17 18:00:00', '',           '2026-12-08 08:10:00', '2026-12-08 08:10:00');

-- 工单工序任务：WO1（智能电表，7 道工序）
insert ignore into wo_task (id, work_order_id, seq_no, process_id, device_id, plan_qty, done_qty, operator, status, plan_start, plan_end, remark) values
(1, 1, 10, 1, 1, 500, 500, '李师傅', 'DONE',    '2026-12-07 08:00:00', '2026-12-07 10:00:00', ''),
(2, 1, 20, 2, 1, 500, 500, '李师傅', 'DONE',    '2026-12-07 10:00:00', '2026-12-07 14:00:00', ''),
(3, 1, 30, 4, 3, 500, 480, '王强',   'RUNNING', '2026-12-07 14:00:00', '2026-12-08 10:00:00', ''),
(4, 1, 40, 5, 5, 500, 0,   '',       'PENDING', '2026-12-08 10:00:00', '2026-12-09 10:00:00', ''),
(5, 1, 50, 6, 5, 500, 0,   '',       'PENDING', '2026-12-09 10:00:00', '2026-12-09 16:00:00', ''),
(6, 1, 60, 7, 7, 500, 0,   '',       'PENDING', '2026-12-09 16:00:00', '2026-12-10 10:00:00', ''),
(7, 1, 70, 8, 8, 500, 0,   '',       'PENDING', '2026-12-10 10:00:00', '2026-12-10 18:00:00', '');
-- WO3（温湿度传感器，5 道工序）
insert ignore into wo_task (id, work_order_id, seq_no, process_id, device_id, plan_qty, done_qty, operator, status, plan_start, plan_end, remark) values
(8,  3, 10, 3, 3, 400, 400, '周涛', 'DONE',    '2026-12-07 08:00:00', '2026-12-07 12:00:00', ''),
(9,  3, 20, 4, 4, 400, 300, '周涛', 'RUNNING', '2026-12-07 12:00:00', '2026-12-08 12:00:00', ''),
(10, 3, 30, 5, 5, 400, 0,   '',     'PENDING', '2026-12-08 12:00:00', '2026-12-09 12:00:00', ''),
(11, 3, 40, 7, 7, 400, 0,   '',     'PENDING', '2026-12-09 12:00:00', '2026-12-10 08:00:00', ''),
(12, 3, 50, 8, 8, 400, 0,   '',     'PENDING', '2026-12-10 08:00:00', '2026-12-10 18:00:00', '');
-- WO5（已完工）
insert ignore into wo_task (id, work_order_id, seq_no, process_id, device_id, plan_qty, done_qty, operator, status, plan_start, plan_end, remark) values
(13, 5, 10, 1, 1, 200, 200, '李师傅', 'DONE', '2026-12-02 08:00:00', '2026-12-02 10:00:00', ''),
(14, 5, 20, 2, 1, 200, 200, '李师傅', 'DONE', '2026-12-02 10:00:00', '2026-12-03 10:00:00', ''),
(15, 5, 30, 4, 3, 200, 200, '王强',   'DONE', '2026-12-03 10:00:00', '2026-12-03 16:00:00', ''),
(16, 5, 40, 5, 5, 200, 200, '赵敏',   'DONE', '2026-12-04 08:00:00', '2026-12-04 18:00:00', ''),
(17, 5, 50, 6, 5, 200, 200, '赵敏',   'DONE', '2026-12-05 08:00:00', '2026-12-05 12:00:00', ''),
(18, 5, 60, 7, 7, 200, 200, '王工',   'DONE', '2026-12-05 12:00:00', '2026-12-06 14:00:00', ''),
(19, 5, 70, 8, 8, 200, 200, '孙丽',   'DONE', '2026-12-06 14:00:00', '2026-12-06 17:30:00', '');

-- 报工记录（近一周，用于产量趋势）
insert ignore into wo_report (id, task_id, work_order_id, report_qty, good_qty, bad_qty, operator, report_time, remark) values
(1,  13, 5, 200, 196, 4, '李师傅', '2026-12-02 10:00:00', ''),
(2,  14, 5, 200, 195, 5, '李师傅', '2026-12-03 10:00:00', ''),
(3,  15, 5, 200, 198, 2, '王强',   '2026-12-03 16:00:00', ''),
(4,  16, 5, 200, 197, 3, '赵敏',   '2026-12-04 18:00:00', ''),
(5,  17, 5, 200, 199, 1, '赵敏',   '2026-12-05 12:00:00', ''),
(6,  1,  1, 500, 492, 8, '李师傅', '2026-12-07 10:00:00', ''),
(7,  2,  1, 500, 495, 5, '李师傅', '2026-12-07 14:00:00', ''),
(8,  3,  1, 480, 470, 10, '王强',  '2026-12-08 09:20:00', ''),
(9,  8,  3, 400, 396, 4, '周涛',   '2026-12-07 12:00:00', ''),
(10, 9,  3, 300, 292, 8, '周涛',   '2026-12-08 08:40:00', ''),
(11, 18, 5, 200, 196, 4, '王工',   '2026-12-06 14:00:00', ''),
(12, 19, 5, 200, 195, 5, '孙丽',   '2026-12-06 17:30:00', '');

-- 物料批次
insert ignore into st_batch (id, batch_no, material_id, supplier, in_qty, remain_qty, in_date, status, remark) values
(1, 'B20261120001', 1, '江苏宏达金属', 2000, 1600, '2026-11-20 09:00:00', 'NORMAL', ''),
(2, 'B20261120002', 2, '东莞塑胶制品', 2000, 1700, '2026-11-20 10:00:00', 'NORMAL', ''),
(3, 'B20261121001', 3, '深圳精工 PCB', 800,  620,  '2026-11-21 09:30:00', 'NORMAL', ''),
(4, 'B20261122001', 4, '标准件五金厂', 20000, 18500, '2026-11-22 11:00:00', 'NORMAL', ''),
(5, 'B20261122002', 5, '苏州线束科技', 600,  480,  '2026-11-22 14:00:00', 'NORMAL', ''),
(6, 'B20261123001', 6, '广州电源科技', 500,  420,  '2026-11-23 09:00:00', 'NORMAL', '');

-- 库存
insert ignore into st_inventory (id, material_id, warehouse_id, qty, update_time) values
(1, 1, 1, 1600,  '2026-12-08 08:00:00'),
(2, 2, 1, 1700,  '2026-12-08 08:00:00'),
(3, 3, 2, 620,   '2026-12-08 08:00:00'),
(4, 4, 1, 18500, '2026-12-08 08:00:00'),
(5, 5, 2, 480,   '2026-12-08 08:00:00'),
(6, 6, 2, 420,   '2026-12-08 08:00:00'),
(7, 7, 3, 195,   '2026-12-08 08:00:00'),
(8, 8, 3, 88,    '2026-12-08 08:00:00');

-- 出入库流水（OUT 的 ref_no 记录工单号，用于批次 → 工单 → 质量的全链路溯源）
insert ignore into st_txn (id, txn_no, material_id, warehouse_id, batch_no, txn_type, qty, ref_no, operator, txn_time, remark) values
(1,  'TXN20261120001', 1, 1, 'B20261120001', 'IN',  2000,  '', '仓管小刘', '2026-11-20 09:10:00', '采购入库'),
(2,  'TXN20261120002', 2, 1, 'B20261120002', 'IN',  2000,  '', '仓管小刘', '2026-11-20 10:10:00', '采购入库'),
(3,  'TXN20261121001', 3, 2, 'B20261121001', 'IN',  800,   '', '仓管小刘', '2026-11-21 09:40:00', '采购入库'),
(4,  'TXN20261122001', 4, 1, 'B20261122001', 'IN',  20000, '', '仓管小刘', '2026-11-22 11:10:00', '采购入库'),
(5,  'TXN20261122002', 5, 2, 'B20261122002', 'IN',  600,   '', '仓管小刘', '2026-11-22 14:10:00', '采购入库'),
(6,  'TXN20261123001', 6, 2, 'B20261123001', 'IN',  500,   '', '仓管小刘', '2026-11-23 09:10:00', '采购入库'),
(7,  'TXN20261202001', 1, 1, 'B20261120001', 'OUT', 400,   'WO20261206001', '李师傅', '2026-12-02 08:10:00', '生产领料'),
(8,  'TXN20261202002', 2, 1, 'B20261120002', 'OUT', 300,   'WO20261206001', '李师傅', '2026-12-02 08:12:00', '生产领料'),
(9,  'TXN20261202003', 3, 2, 'B20261121001', 'OUT', 180,   'WO20261206001', '李师傅', '2026-12-02 08:15:00', '生产领料'),
(10, 'TXN20261207001', 1, 1, 'B20261120001', 'OUT', 600,   'WO20261207001', '李师傅', '2026-12-07 08:10:00', '生产领料'),
(11, 'TXN20261207002', 5, 2, 'B20261122002', 'OUT', 120,   'WO20261207001', '李师傅', '2026-12-07 08:12:00', '生产领料'),
(12, 'TXN20261207003', 6, 2, 'B20261123001', 'OUT', 80,    'WO20261207003', '周涛',   '2026-12-07 08:15:00', '生产领料'),
(13, 'TXN20261206001', 7, 3, '',              'IN',  195,   'WO20261206001', '孙丽',   '2026-12-06 17:45:00', '完工入库'),
(14, 'TXN20261205001', 8, 3, '',              'IN',  98,    'WO20261206002', '吴磊',   '2026-12-05 10:10:00', '完工入库');

-- 质量检验
insert ignore into qc_inspection (id, inspect_no, work_order_id, task_id, material_id, batch_no, inspect_qty, qualified_qty, defect_qty, result, inspector, inspect_time, remark) values
(1, 'QC20261204001', 5, 16, 7, 'PRD-20261204-01', 100, 100, 0,  'PASS', '王工', '2026-12-04 17:00:00', '过程检验'),
(2, 'QC20261205001', 5, 19, 7, 'PRD-20261205-01', 100, 98,  2,  'PASS', '王工', '2026-12-05 16:00:00', '过程检验'),
(3, 'QC20261206001', 5, 19, 7, 'PRD-20261206-01', 200, 195, 5,  'PASS', '王工', '2026-12-06 17:30:00', '完工检验'),
(4, 'QC20261207001', 1, 3,  7, 'PRD-20261207-01', 480, 470, 10, 'PASS', '王工', '2026-12-08 09:30:00', '工序检验'),
(5, 'QC20261207002', 3, 9,  8, 'PRD-20261207-02', 300, 292, 8,  'PASS', '王工', '2026-12-08 08:50:00', '工序检验');

insert ignore into qc_defect (id, inspection_id, defect_type, qty, description, image_url, create_time) values
(1, 1, '外观划伤', 0, '抽检未发现异常', '', '2026-12-04 17:00:00'),
(2, 2, '外观划伤', 1, '外壳表面轻微划伤', '', '2026-12-05 16:00:00'),
(3, 2, '尺寸超差', 1, '面板与底座间隙超出公差', '', '2026-12-05 16:00:00'),
(4, 3, '外观划伤', 3, '包装前搬运造成划伤', '', '2026-12-06 17:30:00'),
(5, 3, '焊接不良', 2, '焊点虚焊，需返修', '', '2026-12-06 17:30:00'),
(6, 4, '外观划伤', 6, '去毛刺工序残留毛刺', '', '2026-12-08 09:30:00'),
(7, 4, '焊接不良', 4, '焊缝不连续', '', '2026-12-08 09:30:00'),
(8, 5, '功能不良', 5, '传感器零点漂移超限', '', '2026-12-08 08:50:00');

-- 设备报警
insert ignore into dev_alarm (id, device_id, alarm_code, alarm_level, message, alarm_time, handled, handle_time, handler, remark) values
(1, 2, 'ALM-OVERHEAT', 'HIGH',   '主轴温度超过 85℃ 上限，设备停机', '2026-12-07 09:20:00', 0, null, null, ''),
(2, 4, 'ALM-PRESSURE', 'MEDIUM', '注塑压力波动超过 ±8%',             '2026-12-07 10:05:00', 0, null, null, ''),
(3, 7, 'ALM-CALIBRATE','LOW',    '三坐标检测台需按计划校准',         '2026-12-06 15:40:00', 1, '2026-12-06 16:00:00', '王工', '已校准'),
(4, 1, 'ALM-VIBRATION','MEDIUM', '冲压机振动值偏高，建议检查模具',   '2026-12-08 11:12:00', 0, null, null, ''),
(5, 5, 'ALM-MATERIAL', 'LOW',    '组装线体 1 缺料提醒',               '2026-12-08 08:30:00', 1, '2026-12-08 08:45:00', '赵敏', '已补料');

-- 设备采集（最近几帧，之后由模拟器持续写入）
insert ignore into dev_telemetry (id, device_id, temperature, speed, output_count, run_seconds, status, collect_time) values
(1, 1, 62.40, 1280.00, 12, 300, 'RUNNING', '2026-12-08 11:00:00'),
(2, 2, 88.10, 0.00,    0,  0,   'FAULT',   '2026-12-08 11:00:00'),
(3, 3, 45.20, 960.00,  8,  300, 'RUNNING', '2026-12-08 11:00:00'),
(4, 4, 38.60, 0.00,    0,  120, 'IDLE',    '2026-12-08 11:00:00'),
(5, 5, 33.10, 1520.00, 20, 300, 'RUNNING', '2026-12-08 11:00:00'),
(6, 6, 34.80, 1480.00, 18, 300, 'RUNNING', '2026-12-08 11:00:00'),
(7, 7, 26.50, 0.00,    0,  0,   'IDLE',    '2026-12-08 11:00:00'),
(8, 8, 31.20, 1100.00, 15, 300, 'RUNNING', '2026-12-08 11:00:00');
