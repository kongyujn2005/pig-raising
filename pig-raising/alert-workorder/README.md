# 预警告警与工单处置（alert-workorder）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 预警告警与工单处置 |
| 目录名 | alert-workorder |
| 负责模块 | 异常预警判定、告警等级划分、多渠道告警推送、告警日志记录、预警工单创建、工单分派流转、工单闭环处置 |
| 前端端口 | 3102 |
| 后端端口 | 8102 |
| MySQL 库名 | alert_workorder |
| 负责人 | 刘杞（@yuan123-12） |
| 接入状态 | 待接入（待组长在 `portal/src/apps.js` 中置 `enabled: true`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 前端：`cd frontend && npm install && npm run dev`（端口固定 3102，`cors: true` 已开启，`/api` 代理到 `http://localhost:8102`）
- 前端构建：`cd frontend && npm run build`（产物在 `frontend/dist`，单文件经典脚本，供基座 Wujie 加载）
- 后端：`cd backend && mvn spring-boot:run`（端口 8102，接口前缀 `/api`）
- 数据库：`mysql -uroot -p < sql/init.sql`（建库 alert_workorder，含 6 张表与演示数据，详见 `backend/README.md`）

工程配置与 env-monitor 前端保持一致：`base` 写死为 `http://localhost:3102/`、`strictPort: true`、`build` 使用 `iife` + `inlineDynamicImports`，并保留构建期 `classicScriptTag` 插件，保证基座通过 Wujie 加载时不出现空白页。

## 已实现模块

| 模块 | 路由（子应用内） | 说明 |
| --- | --- | --- |
| 运行总览 | `#/dashboard` | 今日告警、待处置、待分派、工单闭环率等统计卡片，告警趋势、等级分布、圈舍排名与最近告警 |
| 实时监测 | `#/monitor` | 各圈舍设备最新数据与正常/偏高/偏低状态，支持模拟上报触发「采集→判定→告警→建单」链路 |
| 预警规则 | `#/rules` | 指标正常上下限、超限比例分级阈值，全局与圈舍专属规则的新增、修改、启停与删除 |
| 告警中心 | `#/alarms` | 告警分页筛选（等级/状态/圈舍/关键词/时间）、告警详情、忽略、转工单与推送记录 |
| 工单处置 | `#/orders` | 工单分页与详情、分派、处置、验收（驳回退回 / 通过闭环并关闭关联告警）与流转时间线 |
| 推送与配置 | `#/settings` | 站内消息/短信/邮件/企业微信通道启停、推送日志重发、运维人员与圈舍基础数据 |

前端已与后端联调，数据统一经 `frontend/src/api/index.js`（axios，`baseURL: '/api'`）访问本子系统后端与 MySQL `alert_workorder` 库，页面中不再使用 mock 数据。

## 接口说明

前端统一以 `/api` 为前缀请求（vite 代理到 `http://localhost:8102`），主要接口如下：

| 模块 | 接口 |
| --- | --- |
| 运行总览 | `GET /api/dashboard/overview`、`/alarm-trend`、`/level-distribution`、`/barn-ranking`、`/order-status` |
| 实时监测 | `GET /api/sensor/latest`、`/sensor/devices`、`/sensor/data`；`POST /api/sensor/report`、`/sensor/simulate` |
| 预警规则 | `GET/POST /api/rules`；`PUT /api/rules/{id}`、`/rules/{id}/toggle`；`DELETE /api/rules/{id}` |
| 告警中心 | `GET /api/alarms`、`/alarms/{id}`；`POST /api/alarms/{id}/ignore`、`/alarms/{id}/order` |
| 工单处置 | `GET /api/orders`、`/orders/{id}`；`POST /api/orders/from-alarm`、`/orders/{id}/assign`、`/handle`、`/accept` |
| 推送与配置 | `GET /api/push/channels`、`/push/logs`；`PUT /api/push/channels/{id}`；`POST /api/push/logs/{id}/resend`；`GET /api/base/staff`、`/base/barns` |

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url`（`http://localhost:3102`）并将 `enabled` 置为 `true`。

Wujie 加载子应用的三条硬性要求（本子系统已满足）：

1. `base` 必须是绝对地址 `http://localhost:3102/`，否则资源会去基座 3000 下找而 404；
2. 构建产物必须是单文件经典脚本（`format: 'iife'` + `inlineDynamicImports: true`，并由 `classicScriptTag` 插件去掉 `type="module"`）；
3. `server.cors` 必须为 `true`，否则基座取不到 HTML。

验证请用 Chrome / Edge 等真实浏览器，Electron 内嵌预览窗口不执行 Wujie 注入的脚本，会误判为空白。
