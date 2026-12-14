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
| Redis db 号 | 5 |
| 负责人 | 陶玮（@cantebiopsicosocial-pixel） |
| 接入状态 | 代码已上传，等待组长合并后在 `portal/src/apps.js` 启用菜单 |

## 目录约定

```
stat-report/
├─ backend/     Spring Boot 2.7 + MyBatis-Plus，端口 8105，context-path /api
├─ frontend/    Vue3 + Vite + Element Plus + ECharts，端口 3105
├─ sql/         init.sql：建库 + 建表 + 演示数据
└─ README.md
```

## 启动方式

### 1. 建库（先执行，只需一次）

```bash
mysql -u root -p < sql/init.sql
```

脚本会创建 `stat_report` 库、两张表（`stat_report_task` 报表任务、`stat_energy_daily` 能耗日汇总），
并写入 7 天 × 18 个监测单元共 126 条能耗演示数据与 3 条报表任务。

### 2. 启动后端（8105）

```bash
cd backend
mvn spring-boot:run
# 或先打包：mvn -DskipTests package，再 java -jar target/stat-report-backend-1.0.0.jar
```

- 接口前缀：`http://localhost:8105/api`
- 本机 MySQL 密码与 `application.yml`（root/root）不一致时，用
  `mvn spring-boot:run -Dspring-boot.run.arguments=--spring.datasource.password=<本机密码>` 覆盖，**不要提交改过的密码**

### 3. 启动前端（3105）

```bash
cd frontend
npm install          # 首次；国内可加 --registry=https://registry.npmmirror.com
npm run dev          # http://localhost:3105
```

基座（3000）通过 Wujie 加载本子系统，`vite.config.js` 的 `base`、`strictPort`、`cors`、
`/api` 代理、iife 单文件打包与「模块脚本改经典脚本」插件均沿用 env-monitor 的约定，**只改了端口号**。

## 后端接口清单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/stats/overview` | 概览 KPI（监测单元、传感器在线、达标率、7 日能耗与费用） |
| GET | `/api/report/tasks?limit=10` | 报表中心列表 |
| GET | `/api/report/tasks/{id}` | 单个报表任务（前端轮询生成进度） |
| POST | `/api/report/tasks` | 提交报表生成请求（异步，定时任务推进进度） |
| GET | `/api/energy/daily?days=7&category=` | 能耗明细（按分类过滤） |
| GET | `/api/energy/summary?days=7&category=` | 能耗汇总（总用电、总用水、总费用、分项合计） |

统一响应结构 `{ code, message, data }`，`code=200` 为成功。

## 前端说明

- 页面：概览、数据查询导出、统计分析报表、能耗统计、环境趋势分析、告警统计分析；
- 覆盖三大类 18 个品种：畜禽（生猪/肉鸡/蛋鸡/肉牛/肉羊/肉兔）、水产（草鱼/鲈鱼/南美白对虾/鲫鱼/黄颡鱼/中华绒螯蟹）、
  设施种植（番茄/黄瓜/生菜/平菇/草莓/辣椒），共 20 项环境指标，各类阈值口径独立；
- 数据访问统一走 `src/api/`（`index.js` 封装 fetch 与统一响应解包，`stat.js` 定义本子系统接口），
  页面不写后端绝对地址；
- 演示阶段页面默认用 `src/mock/data.js` 生成的数据渲染，后端可用时概览页顶部 KPI 自动改用真实统计结果，
  后续把各页取数函数替换为 `src/api/stat.js` 的方法即可完成联调。

## 自检记录

- 前端 `npm run build` 通过；`dist/index.html` 中为普通 `<script src="http://localhost:3105/assets/...">`（非 type="module"）
- 后端 `mvn -DskipTests package` 通过，产物 `target/stat-report-backend-1.0.0.jar`
- `sql/init.sql` 在本机 MySQL 8.4 执行通过，`stat_energy_daily` 126 行、`stat_report_task` 3 行
- 未提交 `node_modules`、`dist`、`target` 与日志文件

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。

- 菜单名：数据统计与报表分析
- 前端地址：http://localhost:3105
- 后端端口：8105
