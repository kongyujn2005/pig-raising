# 环境感知与数据采集（env-monitor）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 环境感知与数据采集 |
| 目录名 | env-monitor |
| 负责模块 | 传感器通信对接、环境数据采集、数据清洗过滤、实时数据展示、阈值参数配置、阈值模板管理、历史数据存储 |
| 前端端口 | 3101 |
| 后端端口 | 8101 |
| MySQL 库名 | env_monitor |
| 负责人 | 陶玮（@cantebiopsicosocial-pixel） |
| 接入状态 | 已接入（`portal/src/apps.js` 中 `enabled: true`，url 为 http://localhost:3101） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端：`cd backend && mvn spring-boot:run`（端口 8101，需先执行 `sql/init.sql` 建库）
- 前端：`cd frontend && npm install && npm run dev`（端口固定 3101，`cors: true` 已开启）
- 数据库：`mysql -u root -p < sql/init.sql`（建库 env_monitor 并写入示例数据）

## 已实现模块

| 模块 | 路由（子应用内） | 说明 |
| --- | --- | --- |
| 传感器通信对接 | `#/sensor-link` | 传感器台账、通信参数、在线状态与重连 |
| 环境数据采集 | `#/data-collect` | 采集任务、周期配置、立即采集 |
| 数据清洗过滤 | `#/data-clean` | 空值过滤、范围校验、去重规则开关与执行 |
| 实时数据展示 | `#/realtime` | 指标卡片、阈值越界标红、3 秒自动刷新 |
| 阈值参数配置 | `#/threshold-config` | 按栏舍与指标维护上下限与告警等级 |
| 阈值模板管理 | `#/threshold-template` | 模板卡片、新建模板、套用到栏舍 |
| 历史数据存储 | `#/history` | 条件查询、分页、导出 CSV |

当前前端演示数据集中在 `frontend/src/mock/env.js`，数据访问层为 `frontend/src/api/env.js`；后端接口就绪后按其中的 TODO 注释改为 `request.get(...)` 即可，页面无需改动。

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。

## 接入基座的必要条件（其它子系统请照抄）

Wujie 是把子应用的 HTML 注入基座页面再执行其中的脚本，因此子应用的构建配置必须满足三点，否则会出现「页面骨架进来了但内容空白」：

1. **资源必须用绝对地址**：`vite.config.js` 的 `base` 写死为 `http://localhost:<本子系统端口>/`。相对路径 `/assets/xxx.js` 会被解析到基座 3000 下，导致脚本 404。
2. **产物打成单文件经典脚本**：`build.rollupOptions.output` 使用 `format: 'iife'` + `inlineDynamicImports: true`，并加一个构建期插件把 `<script type="module" crossorigin>` 改成普通 `<script>`；`defer` 也不行，Wujie 会直接把它替换成注释。
3. **`server.cors` 必须为 `true`**，否则基座取不到 HTML。

另外：**验证请用 Chrome / Edge 等真实浏览器**。Trae、VS Code 这类基于 Electron 的内嵌预览窗口不执行 Wujie 注入的脚本，会误判为「空白」——本项目已实测：同一份产物在内嵌预览中是空白，在 Edge 中完全正常。
