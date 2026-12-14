# 数据统计与报表分析（stat-report）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 数据统计与报表分析 |
| 目录名 | stat-report |
| 负责模块 | 数据查询导出、统计分析报表、能耗统计、环境趋势分析、告警统计分析 |
| 前端端口 | 3105 |
| 后端端口 | 8105 |
| MySQL 库名 | stat_report |
| 负责人 | 陶玮（@cantebiopsicosocial-pixel） |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`） |

## 交付内容

本目录交付完整工程：**云铸智造执行系统（YunZhu MES）**，其中的
「统计报表」与「生产看板」模块即本子系统承担的**数据统计与报表分析**职责，
包含产量统计（按日 / 按车间）、质量分析（合格率与缺陷类型分布）、设备报表（采集产量、
运行率、报警次数）、库存金额汇总，以及实时看板的多维指标聚合。

| 层次 | 技术 |
| --- | --- |
| 后端 | Spring Boot 2.7.18、MyBatis-Plus 3.5.3、JDK 8 |
| 前端 | Vue 3、Vite 5、Element Plus、ECharts、Pinia、Vue Router（hash 路由） |
| 数据库 | MySQL 8（库名 `stat_report`）；无 MySQL 时可用 `h2` profile 本地启动 |
| 鉴权 | JWT（HS256）+ 拦截器 + 角色控制 |

## 目录约定

- `backend/`：Spring Boot 后端工程（端口 8105，`server.servlet.context-path: /api`）
- `frontend/`：Vue3 + Vite + Element Plus 前端工程（端口 3105）
- `sql/`：`init.sql` —— 建库 `stat_report`、建表与演示数据，可重复执行
- `README.md`：本文件

后端业务模块：基础数据（车间/产线/设备/工序/物料/仓库/工艺路线）、销售订单、生产工单
（下达/派工/报工）、设备采集与报警、质量检验与批次溯源、库存物料、统计报表与看板。

## 启动方式

### 1. 初始化数据库

```bash
mysql -uroot -p < sql/init.sql
```

脚本会创建 `stat_report` 库并写入演示数据（含账号与近一周产量数据），重复执行不会删除已有数据。

### 2. 启动后端（8105）

```bash
cd backend
mvn spring-boot:run
# 或者：mvn -DskipTests package && java -jar target/stat-report-backend.jar
```

- 接口基地址：`http://localhost:8105/api`（context-path 固定 `/api`）
- 本机 MySQL 密码与 `application.yml` 不一致时，用参数覆盖，**不要提交改过的密码**：

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.datasource.password=<本机密码>
```

- 本机没有 MySQL 时可用内存库演示（数据不落库）：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 3. 启动前端（3105）

```bash
cd frontend
npm install
npm run dev      # http://localhost:3105
npm run build    # 产物在 frontend/dist，绝对 base + iife 普通 script
```

### 4. 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 管理员 |
| planner | 123456 | 计划员 |
| operator | 123456 | 操作工 |
| qc | 123456 | 质检员 |

## 接入基座（已按规范配置）

- `frontend/vite.config.js`：`base: 'http://localhost:3105/'`、`server.strictPort: true`、`server.cors: true`、
  `proxy /api → http://localhost:8105`、`build.target: es2015`、`cssCodeSplit: false`、
  `rollupOptions.output.format: 'iife'` + `inlineDynamicImports: true`，并带 `classicScriptTag` 插件把
  `<script type="module" crossorigin>` 换成普通 `<script>`（不使用 `defer`）。
- `frontend/src/router/index.js`：hash 路由，避免与基座路由冲突。
- 前端数据访问统一走 `src/api/`（axios 实例 `baseURL: '/api'`），页面里不写死后端地址。
- 后端 `server.servlet.context-path: /api`，拦截器只校验接口，放行 `/auth/login`、`/health`。

接入时在群里报：**菜单名「数据统计与报表分析」、前端地址 `http://localhost:3105`、后端端口 `8105`**，
由组长在 `portal/src/apps.js` 中填写 `url` 并将 `enabled` 置为 `true`。

## 接口约定

- 统一返回：`{ "code": 200, "msg": "操作成功", "data": ... }`，`code != 200` 时 `msg` 为错误原因。
- 登录：`POST /api/auth/login` → `data.token`，之后请求头携带 `Authorization: Bearer <token>`。
- 通用 CRUD：`GET /api/{module}/page|list|{id}`、`POST /api/{module}/save`、`PUT /api/{module}/update`、`DELETE /api/{module}/{id}`。
- 业务接口：`/api/work-order/{id}/release|start|close`、`/api/work-order/task/{taskId}/assign|report`、
  `/api/stock/issue|receive`、`/api/inspection`、`/api/trace/order/{orderNo}`、`/api/trace/batch/{batchNo}`、
  `/api/dashboard/*`、`/api/report/*`。

## 说明

- 设备采集数据由 `backend` 内的模拟器生成（每 5 秒一帧，含状态切换与报警），并每 30 秒为在制工单
  做一次采集自动报工，使看板与报表有持续变化的数据；可在 `application.yml` 的 `mes.simulator` 关闭。
- 提交内容不含 `node_modules`、`dist`、`target` 与日志文件。
