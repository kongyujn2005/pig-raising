# 系统基础支撑 —— 后端（system-base-backend）

人员权限、角色与菜单授权、操作日志审计、系统基础配置、备份与恢复的子系统后端，供 `frontend`（端口 `3106`）与微前端基座 `portal`（端口 `3000`）直接跨源调用。

| 项目 | 值 |
| --- | --- |
| 后端端口 | `8106` |
| 接口前缀 | `/api`（`server.servlet.context-path`） |
| 数据库 | MySQL `system_base` |
| Redis | 共用实例 `localhost:6379`，db `5` |

## 一、技术栈

- JDK 11 + Spring Boot 2.7.18（**不要升级到 3.x，3.x 要求 JDK 17**）
- MyBatis-Plus 3.5.3.1（只用 `BaseMapper` 与条件构造器，无 XML）
- MySQL 8 驱动 `mysql-connector-java 8.0.33`、Spring Data Redis、Lombok、Validation

## 二、目录结构

```
backend/
├── pom.xml
└── src/main/
    ├── java/com/pigraising/systembase/
    │   ├── SystemBaseApplication.java      # 启动类，@MapperScan 扫描 mapper 包
    │   ├── common/                         # Result 统一返回体、全局异常处理
    │   ├── config/                         # CORS、MyBatis-Plus 分页插件
    │   ├── controller/                     # 5 个控制器
    │   ├── dto/                            # PageResult、用户/角色/配置/备份请求体
    │   ├── entity/                         # 5 张表对应实体
    │   ├── mapper/                         # 5 个 BaseMapper
    │   └── service/                        # 业务查询与更新
    └── resources/application.yml
```

## 三、启动步骤

### 1. 初始化数据库

```bash
mysql -uroot -p < ../sql/init.sql
```

脚本会创建 `system_base` 库、5 张表与演示数据；采用 `DROP TABLE IF EXISTS` 后重建，可重复执行，**重跑会清空表内数据**。

### 2. 修改本机数据库账号

编辑 `src/main/resources/application.yml`：

```yaml
spring:
  datasource:
    username: root   # 改成你本机 MySQL 的用户名
    password: root   # 改成你本机 MySQL 的密码
```

连接串已固定为 `jdbc:mysql://localhost:3306/system_base`，若本机 MySQL 不在 3306 端口，同时修改 `url` 中的端口。Redis db 固定 `5`，也按需改 `spring.redis` 下的 host / port。

### 3. 启动

```bash
mvn spring-boot:run
```

或先打包再运行：

```bash
mvn -DskipTests package
java -jar target/system-base-backend-1.0.0.jar
```

启动后接口地址为 `http://localhost:8106/api/...`。

> 本机没装 MySQL 时，启动阶段可能正常，但调用接口会报 `Communications link failure`。这属于环境问题，不是代码问题：先装 MySQL 并执行 `sql/init.sql`。本项目**没有**改用 H2 或内存库。

## 四、接口清单

所有接口统一返回：

```json
{ "code": 200, "message": "操作成功", "data": ... }
```

失败时 `code` 为 `400`（参数不合法 / 账号或编码重复）/ `404`（记录不存在）/ `500`（服务端异常）。

### 1. 人员权限（`/users`）

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/users` | `keyword`、`roleId`、`status`、`pageNum`、`pageSize` | 用户分页，返回 `{total, rows}`；`keyword` 同时匹配账号 / 姓名 / 手机号，后两个分页参数默认第 1 页、每页 10 条 |
| GET | `/api/users/{id}` | — | 用户详情 |
| POST | `/api/users` | body：`{username,password,realName,phone,roleId,status}` | 新增用户，`username` 重复返回 400；`password` 留空用默认密码，`status` 缺省为 1 |
| PUT | `/api/users/{id}` | 同上（`username` 不生效） | 编辑用户 |
| DELETE | `/api/users/{id}` | — | 删除用户 |
| PUT | `/api/users/{id}/status` | body：`{status}` | 启用（1）/ 停用（0），不传则在两者间切换 |
| PUT | `/api/users/{id}/password` | — | 重置密码，返回新密码字符串 |

### 2. 角色定义（`/roles`）

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/roles` | — | 角色列表，元素含 `menuCount`（按 `menuKeys` 统计） |
| GET | `/api/roles/{id}` | — | 角色详情 |
| POST | `/api/roles` | body：`{roleCode,roleName,description,menuKeys,status}` | 新增角色，`roleCode` 重复返回 400 |
| PUT | `/api/roles/{id}` | 同上 | 编辑角色；传 `menuKeys` 即覆盖授权，传空串表示取消全部授权 |
| DELETE | `/api/roles/{id}` | — | 删除角色 |
| PUT | `/api/roles/{id}/status` | body：`{status}` | 启用 / 停用角色，不传则切换 |

### 3. 操作日志（`/logs`）

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/logs` | `operator`、`actionType`、`beginTime`、`endTime`、`pageNum`、`pageSize` | 日志分页，返回 `{total, rows}`；时间格式 `yyyy-MM-dd HH:mm:ss`，`operator` 为模糊匹配 |
| GET | `/api/logs/{id}` | — | 日志详情 |
| POST | `/api/logs` | body：`OperationLog`（`operator`、`module`、`actionType`、`detail` 等） | 补录一条日志，`operator` 缺省「系统」、`result` 缺省「成功」、`createdAt` 缺省当前时间 |
| DELETE | `/api/logs/{id}` | — | 删除日志（审计清理用） |

### 4. 系统配置（`/configs`）

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/configs` | — | 配置项列表，按 id 正序，含 `configKey`、`configValue`、`valueType`、`description` |
| PUT | `/api/configs` | body：`[{id,configValue}]` | 批量保存，返回 `{updated: n}` |
| PUT | `/api/configs/{id}` | body：`{configValue,updatedBy}` | 更新单个配置项 |

### 5. 备份与恢复（`/backups`）

| 方法 | 路径 | 参数 | 说明 |
| --- | --- | --- | --- |
| GET | `/api/backups` | — | 备份记录列表，按创建时间倒序 |
| GET | `/api/backups/{id}` | — | 备份记录详情 |
| POST | `/api/backups` | body 可省略：`{backupType,operator,remark}` | 立即备份，生成 `system_base_yyyyMMdd_HHmmss.sql` 记录，状态「成功」 |
| PUT | `/api/backups/{id}/restore` | — | 恢复备份，刷新 `restoredAt`（真实回滚需运维执行） |
| DELETE | `/api/backups/{id}` | — | 删除备份记录 |

示例：

```bash
curl "http://localhost:8106/api/users?keyword=张&status=1&pageNum=1&pageSize=10"

curl "http://localhost:8106/api/logs?operator=王建军&actionType=修改&beginTime=2026-12-14%2000:00:00&endTime=2026-12-14%2023:59:59"

curl -X POST "http://localhost:8106/api/users" -H "Content-Type: application/json" -d "{\"username\":\"wangjianjun\",\"realName\":\"王建军\",\"phone\":\"13800138002\",\"roleId\":2}"

curl -X PUT "http://localhost:8106/api/roles/3" -H "Content-Type: application/json" -d "{\"roleCode\":\"OPERATOR\",\"roleName\":\"值班操作员\",\"menuKeys\":\"user:list,log:list\"}"

curl -X PUT "http://localhost:8106/api/configs" -H "Content-Type: application/json" -d "[{\"id\":4,\"configValue\":\"false\"}]"

curl -X POST "http://localhost:8106/api/backups" -H "Content-Type: application/json" -d "{\"backupType\":\"手动\",\"operator\":\"王建军\"}"
```

## 五、约定说明

- **跨域**：`config/CorsConfig` 对所有路径放开来源、方法与请求头，并允许携带凭证，子应用 `3106` 与基座 `3000` 都可直接调用。
- **字段命名**：实体字段为驼峰（`realName`、`roleCode`、`actionType`、`costMs`、`configKey`、`fileName`），`application.yml` 已开启 `map-underscore-to-camel-case`，自动对应表字段 `real_name`、`role_code`、`action_type`、`cost_ms`、`config_key`、`file_name`。
- **时间格式**：`LocalDateTime` 字段用 `@JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")`，与前端展示格式一致。
- **角色名称填充**：`SysUserService` 查询时按 `role_id` 批量补 `roleName`（非表字段，`@TableField(exist = false)`），前端无需二次请求角色表。
- **菜单权限**：以逗号分隔的权限标识存储在 `sys_role.menu_keys`，如 `user:list,backup:create`；`menuCount` 由后端统计后返回。菜单树本身由前端维护（`frontend/src/mock/system.js` 的 `menuTree`），后端暂未提供 `/roles/menus`。
- **密码**：演示库明文存储，实体上 `@JsonIgnore` 保证接口不返回密码；重置密码返回新密码字符串供管理员告知本人。

## 六、已知限制

- **无鉴权**：未接入登录与权限校验，`operator` 等字段依赖前端传入或使用默认值（`系统` / `system`），菜单权限仅作为数据展示，不做接口级拦截。
- **备份是台账**：`/backups` 只维护记录，不调用 `mysqldump`，也不生成真实文件；`/backups/{id}/restore` 仅刷新 `restored_at`。
- **操作日志不自动落库**：未写统一拦截器，日志表由 `sql/init.sql` 演示数据与 `POST /api/logs` 补录共同维护。
- **状态取值**：用户与角色 `status` 用 `1` 启用 / `0` 停用；日志 `result` 取 `成功` / `失败`，`actionType` 取 `新增` / `修改` / `删除` / `查询` / `登录` / `备份` / `导出` / `停用`，与前端字典需保持一致。

## 七、常见问题

| 现象 | 原因与处理 |
| --- | --- |
| `Communications link failure` | 本机 MySQL 未启动或库不存在，启动 MySQL 后执行 `sql/init.sql` |
| `Access denied for user` | `application.yml` 中账号密码与本机不一致 |
| `Port 8106 was already in use` | 8106 已被占用（端口分配表已锁定，不要改端口），关掉占用进程 |
| 打包日志提示 mysql 驱动 relocated | MySQL 官方已迁移坐标，`mysql:mysql-connector-java` 会自动重定位到 `com.mysql:mysql-connector-j:8.0.33`，仅警告不影响构建 |
