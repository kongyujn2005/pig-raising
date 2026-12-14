# 系统基础支撑（system-base）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 系统基础支撑 |
| 目录名 | system-base |
| 负责模块 | 人员权限管理、角色定义管理、操作日志审计、系统基础配置、系统备份与恢复 |
| 前端端口 | 3106 |
| 后端端口 | 8106 |
| MySQL 库名 | system_base |
| Redis | 共用实例 `localhost:6379`，db `5` |
| 负责人 | 孔昱瑾（@kongyujn2005） |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`，url 待填 http://localhost:3106） |

## 目录约定

- `backend/`：后端工程代码（Spring Boot 2.7.18 + MyBatis-Plus，artifactId `system-base-backend`）
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 数据库：`mysql -u root -p < sql/init.sql`（建库 system_base、5 张表并写入演示数据，可重复执行）
- 后端：`cd backend && mvn spring-boot:run`（端口 8106，接口前缀 `/api`，需先建库）
- 前端：`cd frontend && npm install && npm run dev`（端口固定 3106，`cors: true` 已开启）

## 已实现模块

| 模块 | 路由（子应用内） | 说明 |
| --- | --- | --- |
| 人员权限管理 | `#/users` | 账号列表、按账号/姓名/手机号搜索、角色与状态筛选、新增/编辑弹窗、启用停用、重置密码 |
| 角色定义管理 | `#/roles` | 角色列表、菜单权限数统计、新增/编辑、el-tree 查看与调整授权菜单、启用停用 |
| 操作日志审计 | `#/logs` | 按时间范围/操作人/操作类型筛选、详情抽屉、导出 CSV |
| 系统基础配置 | `#/configs` | 平台名称、栏舍数量上限、数据保留天数、告警短信开关、系统主题、登录超时表单化编辑 + 配置项说明表格 |
| 系统备份与恢复 | `#/backups` | 备份记录列表、立即备份、恢复、下载、删除（前端 mock 交互） |

当前前端演示数据集中在 `frontend/src/mock/system.js`，数据访问层为 `frontend/src/api/system.js`；后端接口就绪后按其中的 TODO 注释改为 `request.get(...)` 即可，页面无需改动。

## 数据表

| 表名 | 说明 | 与其他表的关联 |
| --- | --- | --- |
| `sys_role` | 角色定义，`menu_keys` 存逗号分隔的菜单权限标识 | 被 `sys_user.role_id` 引用 |
| `sys_user` | 平台用户 | `role_id` -> `sys_role.id` |
| `operation_log` | 操作日志，按 `operator` / `action_type` / `created_at` 建索引 | 操作人冗余姓名，不强制外键 |
| `sys_config` | 键值配置，`config_key` 唯一 | — |
| `backup_record` | 备份台账，`file_name` 唯一 | — |

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。

## 接入基座的必要条件（与 env-monitor 完全一致）

Wujie 是把子应用的 HTML 注入基座页面再执行其中的脚本，因此子应用的构建配置必须满足三点，否则会出现「页面骨架进来了但内容空白」：

1. **资源必须用绝对地址**：`vite.config.js` 的 `base` 写死为 `http://localhost:3106/`。相对路径 `/assets/xxx.js` 会被解析到基座 3000 下，导致脚本 404。
2. **产物打成单文件经典脚本**：`build.rollupOptions.output` 使用 `format: 'iife'` + `inlineDynamicImports: true`，并加一个构建期插件把 `<script type="module" crossorigin>` 改成普通 `<script>`；`defer` 也不行，Wujie 会直接把它替换成注释。
3. **`server.cors` 必须为 `true`**，否则基座取不到 HTML。

另外：**验证请用 Chrome / Edge 等真实浏览器**。Trae、VS Code 这类基于 Electron 的内嵌预览窗口不执行 Wujie 注入的脚本，会误判为「空白」。

## 已知限制

- 前端按钮操作（启停、重置密码、立即备份、恢复、删除、保存配置）目前走 `api/system.js` 的内存 mock，刷新页面即回到初始演示数据。
- 后端未接入真实登录鉴权，密码字段仅用于重置演示，接口通过 `@JsonIgnore` 不返回给前端。
- 备份与恢复只维护台账记录，不真正执行 `mysqldump`。
