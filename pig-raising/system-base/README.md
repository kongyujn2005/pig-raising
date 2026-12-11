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
| 负责人 | 待指定 |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端启动方式：待补充
- 前端启动方式：待补充（前端端口固定 3106）

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
