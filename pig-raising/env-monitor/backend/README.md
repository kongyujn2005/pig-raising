# 环境感知与数据采集 —— 后端（env-monitor-backend）

传感器接入、定时采集、数据清洗、实时/历史数据、阈值配置的子系统后端，供 `frontend`（端口 `3101`）与微前端基座 `portal`（端口 `3000`）直接跨源调用。

| 项目 | 值 |
| --- | --- |
| 后端端口 | `8101` |
| 接口前缀 | `/api`（`server.servlet.context-path`） |
| 数据库 | MySQL `env_monitor` |
| Redis | 共用实例 `localhost:6379`，db `1` |

## 一、技术栈

- JDK 11 + Spring Boot 2.7.18（**不要升级到 3.x，3.x 要求 JDK 17**）
- MyBatis-Plus 3.5.3.1（只用 `BaseMapper` 与条件构造器，无 XML）
- MySQL 8 驱动 `mysql-connector-java 8.0.33`、Spring Data Redis、Lombok、Validation

## 二、目录结构

```
backend/
├── pom.xml
└── src/main/
    ├── java/com/pigraising/envmonitor/
    │   ├── EnvMonitorApplication.java      # 启动类，@MapperScan 扫描 mapper 包
    │   ├── common/                         # Result 统一返回体、全局异常处理
    │   ├── config/                         # CORS、MyBatis-Plus 分页插件
    │   ├── controller/                      # 5 个控制器
    │   ├── dto/                            # RealtimeMetric、PageResult 等出入参
    │   ├── entity/                         # 6 张表对应实体
    │   ├── mapper/                         # 6 个 BaseMapper
    │   └── service/                        # 业务查询与更新
    └── resources/application.yml
```

## 三、启动步骤

### 1. 初始化数据库

```bash
mysql -uroot -p < ../sql/init.sql
```

脚本会创建 `env_monitor` 库、6 张表与演示数据；采用 `DROP TABLE IF EXISTS` 后重建，可重复执行，**重跑会清空表内数据**。

### 2. 修改本机数据库账号

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    username: root   # 改成你本机 MySQL 的用户名
    password: root   # 改成你本机 MySQL 的密码
```

连接串已固定为 `jdbc:mysql://localhost:3306/env_monitor`，若本机 MySQL 不在 3306 端口，同时修改 `url` 中的端口。Redis db 固定 `1`，也按需改 `spring.redis` 下的 host / port。

### 3. 启动

```bash
mvn spring-boot:run
```

或先打包再运行：

```bash
mvn -DskipTests package
java -jar target/env-monitor-backend-1.0.0.jar
```

启动后接口地址为 `http://localhost:8101/api/...`。

> 本机没装 MySQL 时，启动阶段可能正常，但调用接口会报 `Communications link failure`。这属于环境问题，不是代码问题：先装 MySQL 并执行 `sql/init.sql`。本项目**没有**改用 H2 或内存库。

## 四、接口清单

所有接口统一返回：

```json
{ "code": 200, "message": "操作成功", "data": ... }
```

失败时 `code` 为 `400`（参数不合法）/ `404`（记录不存在）/ `500`（服务端异常）。

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/sensors` | — | 传感器列表 |
| GET | `/api/collect/tasks` | — | 采集任务列表 |
| GET | `/api/clean/rules` | — | 清洗规则列表 |
| GET | `/api/data/realtime` | — | 实时指标数组，元素含 `key,label,value,unit,min,max,trend` |
| GET | `/api/data/realtime/rows` | — | 最新 10 条上报记录 |
| GET | `/api/data/history` | `sensorCode`、`beginTime`、`endTime`、`pageNum`、`pageSize` | 历史数据分页，返回 `{total, rows}`；时间格式 `yyyy-MM-dd HH:mm:ss`，后三个参数可省略（默认第 1 页、每页 10 条） |
| GET | `/api/thresholds` | — | 阈值配置列表 |
| GET | `/api/threshold/templates` | — | 阈值模板列表 |
| PUT | `/api/thresholds/{id}` | body：`{min,max,unit,level,updatedBy}` | 更新阈值，`min` 与 `max` 必填且下限必须小于上限 |
| PUT | `/api/collect/tasks/{id}/status` | body：`{status}` | 启停采集任务，`status` 取 `运行中` / `已暂停`；不传则在两者间切换 |

示例：

```bash
curl "http://localhost:8101/api/data/history?sensorCode=TH-001&beginTime=2026-12-14%2000:00:00&endTime=2026-12-14%2023:59:59&pageNum=1&pageSize=10"

curl -X PUT "http://localhost:8101/api/collect/tasks/3/status" -H "Content-Type: application/json" -d "{\"status\":\"运行中\"}"
```

## 五、约定说明

- **跨域**：`config/CorsConfig` 对所有路径放开来源、方法与请求头，并允许携带凭证，子应用 `3101` 与基座 `3000` 都可直接调用。
- **字段命名**：实体字段为驼峰（`sensorCode`、`collectTime`、`lastTime`），`application.yml` 已开启 `map-underscore-to-camel-case`，自动对应表字段 `sensor_code`、`collect_time`、`last_time`；`collect_task.rows_count` 通过 `@TableField("rows_count")` 映射为 `rows`，`threshold.min_value/max_value` 映射为 `min/max`。
- **时间格式**：`LocalDateTime` 字段用 `@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")`，与前端展示格式一致。
- **实时指标计算**：取每种指标最近一条有值的记录作为当前值，与上一条同指标记录比较，相差不足 1% 记为 `平稳`，否则为 `上升` / `下降`；上下限优先取 `threshold` 表中对应指标，缺失时用默认值。

## 六、常见问题

| 现象 | 原因与处理 |
| --- | --- |
| `Communications link failure` | 本机 MySQL 未启动或库不存在，启动 MySQL 后执行 `sql/init.sql` |
| `Access denied for user` | `application.yml` 中账号密码与本机不一致 |
| `Port 8101 was already in use` | 8101 已被占用（端口分配表已锁定，不要改端口），关掉占用进程 |
| 打包日志提示 mysql 驱动 relocated | MySQL 官方已迁移坐标，`mysql:mysql-connector-java` 会自动重定位到 `com.mysql:mysql-connector-j:8.0.33`，仅警告不影响构建 |
