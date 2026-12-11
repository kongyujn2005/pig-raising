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
| 负责人 | 待指定 |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端启动方式：待补充
- 前端启动方式：待补充（前端端口固定 3102）

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
