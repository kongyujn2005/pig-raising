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
| 接入状态 | 待接入（`portal/src/apps.js` 中仍为 `enabled: false`，原因见文末「已知问题」） |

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

## 已知问题（Wujie 集成）

现象：基座（3000）用 Wujie 加载本子应用时，子应用 HTML 与 CSS 能注入影子 DOM，但入口脚本未执行，`#app` 为空。
排查结论：
- 子应用独立访问 http://localhost:3101 一切正常（7 个模块均可操作），排除业务代码问题
- 已排除：CORS（`Access-Control-*` 头正常）、ESM 动态 import（已打成单 chunk IIFE）、`type="module"` 脚本（已改为普通 `<script>`）、基座 dev server 状态（已重启）
- 剩余怀疑：Wujie 1.0.29 在 Electron 内核下对注入脚本的执行与 Vue 挂载目标（影子 DOM 内 `#app`）的配合

下一步可选方案：
1. 换 wujie 版本（1.0.22 / 1.0.19）复测
2. 子应用入口显式使用 `window.__WUJIE` 提供的挂载点
3. 改用 qiankun / micro-app 作为基座方案（需全组同步改）

在问题定位前，`apps.js` 中本子系统保持 `enabled: false`，避免基座内容区空白。
