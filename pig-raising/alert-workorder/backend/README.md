# 预警告警与工单处置 —— 后端（alert-workorder）

负责异常判定、告警分级、重复告警抑制、多渠道推送留痕，以及预警工单的创建、分派、处置与验收闭环。

| 项目 | 值 |
| --- | --- |
| 后端端口 | `8102` |
| 接口前缀 | `/api`（`server.servlet.context-path`） |
| 数据库 | MySQL `alert_workorder`（10 张表，含演示数据） |
| 前端 | Vue3 子应用 `3102`，基座 `portal` 端口 `3000` |

## 一、技术栈

- JDK 11 + Spring Boot 2.7.18（不要升级到 3.x，3.x 要求 JDK 17）
- MyBatis-Plus 3.5.3.2（`BaseMapper` + 条件构造器，无 XML）
- MySQL 8 驱动 `mysql-connector-j`、Lombok、Validation
- 未使用 Redis（告警抑制基于数据库查询实现）

## 二、目录结构

```
backend/
├── pom.xml
└── src/main/
    ├── java/com/smartfarm/warning/
    │   ├── WarningApplication.java      # 启动类，@MapperScan + @EnableScheduling
    │   ├── common/                      # Result、PageResult、全局异常、告警等级工具
    │   ├── config/                      # MyBatis-Plus 分页插件、跨域配置
    │   ├── controller/                  # 看板、传感器、规则、告警、推送、工单、基础数据
    │   ├── dto/                         # 请求体与查询参数
    │   ├── entity/                      # 10 张表对应实体
    │   ├── mapper/                      # 各表 Mapper
    │   └── service/                     # 判定、推送、工单、看板、传感器等业务逻辑
    └── resources/application.yml
```

## 三、启动步骤

### 1. 初始化数据库

```bash
mysql -uroot -p < ../sql/init.sql
```

脚本创建 `alert_workorder` 库、10 张表与演示数据；可重复执行，重跑会清空并重建表。

### 2. 数据库账号

`application.yml` 中默认 `root/root`。本机密码不同时，启动时覆盖，**不要提交改过的密码**：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.datasource.password=你的密码
```

### 3. 启动

```bash
mvn spring-boot:run
# 或
mvn -DskipTests package && java -jar target/alert-workorder.jar
```

启动后接口地址为 `http://localhost:8102/api/...`。

## 四、主要接口

统一返回 `{ "code": 200, "message": "success", "data": ... }`。

| 模块 | 方法与路径 | 说明 |
| --- | --- | --- |
| 运行总览 | `GET /api/dashboard/overview`、`/alarm-trend`、`/level-distribution`、`/barn-ranking`、`/order-status`、`/recent` | 统计卡片与图表数据 |
| 实时监测 | `GET /api/sensor/latest`、`/sensor/devices`、`/sensor/data` | 设备最新值与状态 |
| 设备上报 | `POST /api/sensor/report`、`/sensor/simulate` | 上报后立即执行判定，返回产生告警数 |
| 预警规则 | `GET/POST /api/rules`、`GET /api/rules/list`；`PUT /api/rules/{id}`、`/rules/{id}/toggle`；`DELETE /api/rules/{id}` | 规则维护 |
| 告警中心 | `GET /api/alarms`、`/alarms/{id}`；`POST /api/alarms/{id}/ignore`、`/alarms/{id}/order` | 分页筛选、忽略、转工单 |
| 推送 | `GET/PUT /api/push/channels`、`GET /api/push/logs`、`POST /api/push/logs/{id}/resend` | 通道启停与推送留痕 |
| 工单 | `GET /api/orders`、`/orders/{id}`；`POST /api/orders/from-alarm`、`/orders/{id}/assign`、`/handle`、`/accept` | 建单、分派、处置、验收 |
| 基础数据 | `GET /api/base/barns`、`/base/staff` | 圈舍与运维人员 |

## 五、核心业务规则

- **告警分级**：按超限比例 `|实测值−边界|/|边界|` 分级，规则中配置一般/较重/严重的分界比例，对应 1~4 级。
- **重复抑制**：同一规则、同一圈舍在 `warning.repeat-minutes`（默认 30 分钟）内只保留一条未关闭告警。
- **自动建单**：等级达到 `warning.auto-order-level`（默认 3 严重）时自动创建工单，并按等级设置处置时限（紧急 2h / 严重 6h / 较重 24h / 一般 48h）。
- **工单状态机**：`待分派 → 处理中 → 待验收 → 已闭环`，驳回退回处理中，验收通过同步关闭关联告警，全程写入 `work_order_flow` 流转记录。

## 六、常见问题

| 现象 | 原因与处理 |
| --- | --- |
| `Communications link failure` | 本机 MySQL 未启动或库不存在，启动后执行 `sql/init.sql` |
| `Access denied for user` | `application.yml` 账号密码与本机不一致，用启动参数覆盖 |
| `Port 8102 was already in use` | 8102 被占用（端口已锁定，不要修改），关闭占用进程 |
