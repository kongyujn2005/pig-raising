-- =====================================================================
-- 云铸智造执行系统（YunZhu MES）数据库结构
-- 兼容：H2 2.x (MODE=MySQL) / MySQL 8.0
-- 命名：sys_ 系统 / bd_ 基础数据 / od_ 销售订单 / wo_ 生产执行
--       st_ 库存物流 / qc_ 质量 / dev_ 设备采集
-- =====================================================================

drop table if exists sys_user;
drop table if exists bd_workshop;
drop table if exists bd_line;
drop table if exists bd_device;
drop table if exists bd_process;
drop table if exists bd_material;
drop table if exists bd_warehouse;
drop table if exists bd_route;
drop table if exists od_customer;
drop table if exists od_sales_order;
drop table if exists wo_work_order;
drop table if exists wo_task;
drop table if exists wo_report;
drop table if exists st_batch;
drop table if exists st_inventory;
drop table if exists st_txn;
drop table if exists qc_inspection;
drop table if exists qc_defect;
drop table if exists dev_telemetry;
drop table if exists dev_alarm;

-- ---------------------------------------------------------------------
-- 系统用户
-- ---------------------------------------------------------------------
create table sys_user (
    id          bigint auto_increment primary key,
    username    varchar(50)  not null,
    password    varchar(128) not null,
    real_name   varchar(50),
    role        varchar(20)  not null,
    phone       varchar(20),
    status      int          default 1,
    create_time datetime,
    update_time datetime
);
create unique index uk_sys_user_username on sys_user (username);

-- ---------------------------------------------------------------------
-- 基础数据：车间 / 产线 / 设备
-- ---------------------------------------------------------------------
create table bd_workshop (
    id          bigint auto_increment primary key,
    code        varchar(32)  not null,
    name        varchar(64)  not null,
    manager     varchar(32),
    status      int          default 1,
    remark      varchar(255),
    create_time datetime,
    update_time datetime
);

create table bd_line (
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

create table bd_device (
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
create table bd_process (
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

create table bd_material (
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

create table bd_warehouse (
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
create table bd_route (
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
create table od_customer (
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

create table od_sales_order (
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
create table wo_work_order (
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

create table wo_task (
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

create table wo_report (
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
create table st_batch (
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

create table st_inventory (
    id           bigint auto_increment primary key,
    material_id  bigint not null,
    warehouse_id bigint not null,
    qty          int    default 0,
    update_time  datetime
);

create table st_txn (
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
create table qc_inspection (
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

create table qc_defect (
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
create table dev_telemetry (
    id           bigint auto_increment primary key,
    device_id    bigint not null,
    temperature  decimal(8, 2),
    speed        decimal(8, 2),
    output_count int,
    run_seconds  int,
    status       varchar(20),
    collect_time datetime
);
create index idx_telemetry_device_time on dev_telemetry (device_id, collect_time);

create table dev_alarm (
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
