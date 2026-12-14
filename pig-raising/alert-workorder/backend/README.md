# 预警告警与工单处置 —— 后端（alert-workorder-backend）

异常预警判定、告警等级划分、多渠道告警推送、告警日志记录、预警工单创建、分派流转与闭环处置的子系统后端，供 `frontend`（端口 `3102`）与微前端基座 `portal`（端口 `3000`）直接跨源调用。

| 项目 | 值 |
| --- | --- |
| 后端端口 | `8102` |
| 接口前缀 | `/api`（`server.servlet.context-path`） |
| 数据库 | MySQL `alert_workorder` |
| Redis | 共用实例 `localhost:6379`，db `2` |

## 一、技术栈

- JDK 11 + Spring Boot 2.7.18（**不要升级到 3.x，3.x 要求 JDK 17**）
- MyBatis-Plus 3.5.3.1（只用 `BaseMapper` 与条件构造器，无 XML）
- MySQL 8 驱动 `mysql-connector-java 8.0.33`、Spring Data Redis、Lombok、Validation

## 二、目录结构

```
backend/
├── pom.xml
└── src/main/
    ├── java/com/pigraising/alertworkorder/
    │   ├── AlertWorkorderApplication.java  # 启动类，@MapperScan 扫描 mapper 包
    │   ├── common/                         # Result 统一返回体、全局异常处理
    │   ├── config/                         # CORS、MyBatis-Plus 分页插件
    │   ├── controller/                     # 5 个控制器
    │   ├── dto/                            # PageResult、各请求体、判定命中结果
    │   ├── entity/                         # 6 张表对应实体
    │   ├── mapper/                         # 6 个 BaseMapper
    │   └── service/                        # 业务查询、判定与工单流转
    └── resources/application.yml
```

## 三、启动步骤

### 1. 初始化数据库

```bash
mysql -uroot -p < ../sql/init.sql
```

脚本会创建 `alert_workorder` 库、6 张表与演示数据；采用 `DROP TABLE IF EXISTS` 后重建，可重复执行，**重跑会清空表内数据**。

### 2. 修改本机数据库账号

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    username: root   # 改成你本机 MySQL 的用户名
    password: root   # 改成你本机 MySQL 的密码
```

连接串已固定为 `jdbc:mysql://localhost:3306/alert_workorder`，若本机 MySQL 不在 3306 端口，同时修改 `url` 中的端口。Redis db 固定 `2`，也按需改 `spring.redis` 下的 host / port。

### 3. 启动

```bash
mvn spring-boot:run
```

或先打包再运行：

```bash
mvn -DskipTests package
java -jar target/alert-workorder-backend-1.0.0.jar
```

启动后接口地址为 `http://localhost:8102/api/...`。

> 本机没装 MySQL 时，启动阶段可能正常，但调用接口会报 `Communications link failure`。这属于环境问题，不是代码问题：先装 MySQL 并执行 `sql/init.sql`。本项目**没有**改用 H2 或内存库。

## 四、接口清单

所有接口统一返回：

```json
{ "code": 200, "message": "操作成功", "data": ... }
```

失败时 `code` 为 `400`（参数不合法或状态不允许）/ `404`（记录不存在）/ `500`（服务端异常）。

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/alarm/rules` | — | 告警规则列表 |
| PUT | `/api/alarm/rules/{id}/toggle` | — | 启用 / 停用规则，无需请求体 |
| GET | `/api/alarm/levels` | — | 告警等级列表，按 `sortNo` 升序 |
| PUT | `/api/alarm/levels/{id}` | body：`{name,color,responseMinutes,escalateCondition,sortNo}` | 更新等级，`color`、`responseMinutes` 必填 |
| GET | `/api/push/channels` | — | 推送渠道列表 |
| PUT | `/api/push/channels/{id}/toggle` | — | 启用 / 停用渠道 |
| POST | `/api/push/channels/{id}/test` | — | 测试推送，刷新 `lastPushTime` 并返回渠道 |
| GET | `/api/alarm/logs` | `level`、`beginTime`、`endTime`、`pageNum`、`pageSize` | 告警日志分页，返回 `{total, rows}`；时间格式 `yyyy-MM-dd HH:mm:ss`，后三个参数可省略（默认第 1 页、每页 10 条） |
| GET | `/api/alarm/judge` | — | 执行一次判定，返回命中规则数组（只读，不落库） |
| GET | `/api/workorders` | `status` | 工单列表，`status` 取 `待分派` / `处理中` / `已闭环`，可省略 |
| POST | `/api/workorders` | body：`{barn,description,priority,sourceAlarm,assignee,deadline}` | 创建工单，`barn`、`description` 必填；`assignee` 有值则直接进入处理中 |
| GET | `/api/workorders/{id}/flows` | — | 工单流转记录，按时间正序 |
| PUT | `/api/workorders/{id}/dispatch` | body：`{assignee,deadline}` | 分派工单，状态置为处理中 |
| PUT | `/api/workorders/{id}/close` | body：`{remark,result}` | 闭环工单，`remark` 必填，记录闭环时间 |

`/api/alarm/judge` 返回元素形如：

```json
{
  "ruleId": 2,
  "ruleName": "氨气超限预警",
  "metric": "氨气",
  "conditionDesc": "氨气 > 20.0",
  "actualValue": 26.4,
  "thresholdValue": 20.0,
  "duration": 3
}
```

示例：

```bash
curl "http://localhost:8102/api/alarm/logs?level=严重&beginTime=2026-12-14%2000:00:00&endTime=2026-12-14%2023:59:59&pageNum=1&pageSize=10"

curl -X PUT "http://localhost:8102/api/alarm/rules/2/toggle"

curl -X PUT "http://localhost:8102/api/workorders/1/dispatch" -H "Content-Type: application/json" -d "{\"assignee\":\"张伟\",\"deadline\":\"2026-12-14 18:00:00\"}"

curl -X PUT "http://localhost:8102/api/workorders/1/close" -H "Content-Type: application/json" -d "{\"remark\":\"已开窗通风并复测\",\"result\":\"已恢复正常\"}"
```

## 五、约定说明

- **跨域**：`config/CorsConfig` 对所有路径放开来源、方法与请求头，并允许携带凭证，子应用 `3102` 与基座 `3000` 都可直接调用。
- **字段命名**：实体字段为驼峰（`conditionDesc`、`actualValue`、`orderNo`、`closedAt`），`application.yml` 已开启 `map-underscore-to-camel-case`，自动对应表字段 `condition_desc`、`actual_value`、`order_no`、`closed_at`。
- **时间格式**：`LocalDateTime` 字段用 `@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")`，与前端展示格式一致。
- **工单号**：`WO` + `yyyyMMdd` + 3 位当日流水，如 `WO20261214001`；流水按当天已建工单数 + 1 生成。
- **判定逻辑**：`/alarm/judge` 取 `enabled = 1` 的规则，从 `condition_desc` 解析运算符与阈值（支持 `>` `>=` `<` `<=` 与 `≥` `≤`），与当前实测值比较，命中即返回；解析失败或缺实测值的规则跳过。
- **工单流转**：创建、分派、闭环会自动追加 `work_order_flow` 记录，节点分别为 `创建` / `分派` / `闭环`。

## 六、已知限制

- **判定用的实测值是固定样本**：本子系统不负责数据采集，`AlarmJudgeService.SAMPLE_VALUES` 中写死了温度、湿度、氨气等演示值，待接入「环境感知与数据采集」子系统的实时上报后替换即可。
- **推送只是留痕**：`/push/channels/{id}/test` 不接真实短信、语音网关，仅刷新 `last_push_time`。
- **判定结果不落库**：`/alarm/judge` 为只读接口，既不写 `alarm_log` 也不累加 `hit_count`；告警日志由后续对接采集侧或手工补录。
- **无鉴权**：未接入登录与权限，操作人字段（`assignee`、`operator`）依赖前端传入或使用固定值（`系统` / `调度员` / `处置人`）。
- **状态取值固定为中文枚举**：`待分派` / `处理中` / `已闭环`，`priority` 取 `低` / `中` / `高`，与前端字典需保持一致。

## 七、常见问题

| 现象 | 原因与处理 |
| --- | --- |
| `Communications link failure` | 本机 MySQL 未启动或库不存在，启动 MySQL 后执行 `sql/init.sql` |
| `Access denied for user` | `application.yml` 中账号密码与本机不一致 |
| `Port 8102 was already in use` | 8102 已被占用（端口分配表已锁定，不要改端口），关掉占用进程 |
| 打包日志提示 mysql 驱动 relocated | MySQL 官方已迁移坐标，`mysql:mysql-connector-java` 会自动重定位到 `com.mysql:mysql-connector-j:8.0.33`，仅警告不影响构建 |
