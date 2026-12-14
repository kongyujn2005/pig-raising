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
