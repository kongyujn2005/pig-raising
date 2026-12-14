# 养殖业务管理（farm-business）

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 子系统名 | 养殖业务管理 |
| 目录名 | farm-business |
| 负责模块 | 养殖栏舍管理、栏舍分区管理、畜禽档案管理、饲喂管理、饮水监测、养殖健康分析、疫病异常上报 |
| 前端端口 | 3104 |
| 后端端口 | 8104 |
| MySQL 库名 | farm_business |
| 负责人 | 李程辉（@lichenghui2005） |
| 接入状态 | 待接入（`portal/src/apps.js` 中 `enabled: false`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

- 后端启动方式：待补充
- 前端启动方式：待补充（前端端口固定 3104）

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
