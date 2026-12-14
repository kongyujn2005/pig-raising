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
