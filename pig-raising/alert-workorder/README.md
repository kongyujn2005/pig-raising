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
| 异常预警判定 | `#/anomaly-judge` | 判定规则表（指标/条件/持续时长/等级）、启用开关、立即执行判定并列出命中项 |
| 告警等级划分 | `#/alarm-level` | 一般/较重/严重/紧急四级配置，可编辑颜色、响应时限、推送渠道、升级条件并保存 |
| 多渠道告警推送 | `#/multi-push` | 站内消息/短信/邮件/企业微信飞书渠道卡片、启用开关、测试发送、推送记录表 |
| 告警日志记录 | `#/alarm-log` | 告警日志表（时间/栏舍/指标/实测值/阈值/等级/状态）、时间与等级筛选、导出 CSV |
| 预警工单创建 | `#/workorder-create` | 由来源告警生成工单的表单（栏舍/问题描述/优先级/期望完成时间）与最近创建工单表 |
| 工单分派流转 | `#/workorder-dispatch` | 待分派工单表、分派弹窗（处理人 + 完成时限）、`el-timeline` 流转记录 |
| 工单闭环处置 | `#/workorder-close` | 处理中工单表、处置弹窗（处置措施/结果/耗时）、闭环后状态变更与提示 |

当前前端使用演示数据：数据集中在本子系统 `frontend/src/mock/alert.js`，数据访问层为 `frontend/src/api/alert.js`，页面只依赖 api 层方法；联调时按其中的 TODO 注释改为 `request.get/post(...)` 即可，页面无需改动。

## 接口说明

前端统一以 `/api` 为前缀请求（vite 代理到 8102），下表为前端方法与其对应的后端接口（后端实现见 `backend/README.md`）：

| 前端方法 | 后端接口 | 说明 |
| --- | --- | --- |
| `fetchJudgeRules` | `GET /api/alarm/rules` | 判定规则列表，`PUT /api/alarm/rules/{id}/toggle` 启停 |
| `runJudge` | `GET /api/alarm/judge` | 执行一次判定，返回命中规则数组（实测值暂用后端固定样本） |
| `fetchAlarmLevels` | `GET /api/alarm/levels` | 告警等级列表（按 `sortNo` 升序） |
| `saveAlarmLevels` | `PUT /api/alarm/levels/{id}` | 逐个保存颜色、响应时限、升级条件 |
| `fetchPushChannels` | `GET /api/push/channels` | 推送渠道及启停状态，`PUT /api/push/channels/{id}/toggle` 启停 |
| `testSendChannel` | `POST /api/push/channels/{id}/test` | 渠道测试发送（当前仅刷新推送时间，不接真实网关） |
| `fetchPushRecords` | 待后端补充 | 推送记录表，暂用前端演示数据 |
| `fetchAlarmLogs` | `GET /api/alarm/logs?level&beginTime&endTime&pageNum&pageSize` | 告警日志分页，返回 `{total, rows}` |
| `fetchAlarmSources` | `GET /api/alarm/logs?status=未处理` | 建单可选来源告警（按后端日志状态过滤） |
| `fetchRecentWorkorders` | `GET /api/workorders` | 工单列表，可带 `status` 过滤 |
| `createWorkorder` | `POST /api/workorders` | 由告警创建工单（`barn`、`description` 必填） |
| `fetchDispatchOrders` | `GET /api/workorders?status=待分派` | 待分派工单 |
| `fetchHandlers` | 待后端补充 | 处理人列表，暂用前端演示数据（后端 `assignee` 为字符串） |
| `fetchFlowRecords` | `GET /api/workorders/{id}/flows` | 工单流转记录，按时间正序 |
| `assignWorkorder` | `PUT /api/workorders/{id}/dispatch` | 分派，body `{assignee, deadline}` |
| `fetchProcessingOrders` | `GET /api/workorders?status=处理中` | 处理中工单 |
| `closeWorkorder` | `PUT /api/workorders/{id}/close` | 闭环，body `{remark, result}` |

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url`（`http://localhost:3102`）并将 `enabled` 置为 `true`。

Wujie 加载子应用的三条硬性要求（本子系统已满足）：

1. `base` 必须是绝对地址 `http://localhost:3102/`，否则资源会去基座 3000 下找而 404；
2. 构建产物必须是单文件经典脚本（`format: 'iife'` + `inlineDynamicImports: true`，并由 `classicScriptTag` 插件去掉 `type="module"`）；
3. `server.cors` 必须为 `true`，否则基座取不到 HTML。

验证请用 Chrome / Edge 等真实浏览器，Electron 内嵌预览窗口不执行 Wujie 注入的脚本，会误判为空白。
