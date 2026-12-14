# 设备监控与联动控制（device-control）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 设备监控与联动控制 |
| 目录名 | device-control |
| 负责模块 | 自动调控联动、联动策略配置、设备台账管理、设备在线监测、设备远程控制、设备故障告警、视频监控联动 |
| 前端端口 | 3103 |
| 后端端口 | 8103 |
| MySQL 库名 | device_control |
| 负责人 | 刘志怡（@Liu-zhiyi-sys） |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端启动方式：待补充
- 前端启动方式：待补充（前端端口固定 3103）

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
