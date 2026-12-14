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

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端启动方式：待补充
- 前端启动方式：待补充（前端端口固定 3105）

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
