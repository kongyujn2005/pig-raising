# 智慧养殖环境监控与预警系统

课程设计小组项目主仓库。全组统一前端入口为微前端基座 `pig-raising/portal`，固定端口 **3000**。

## 仓库结构

```
pig-raising/
├── portal/            # 微前端基座（Vue3 + Vite + Element Plus + vue-router + wujie-vue3）
├── docs/              # 协作规范文档
│   ├── 端口分配表.md
│   ├── 接入基座指南.md
│   └── 组员上传指引.md
├── env-monitor/       # 环境感知与数据采集
├── alert-workorder/   # 预警告警与工单处置
├── device-control/    # 设备监控与联动控制
├── farm-business/     # 养殖业务管理
├── stat-report/       # 数据统计与报表分析
└── system-base/       # 系统基础支撑
```

每个子系统目录下统一包含 `backend/`、`frontend/`、`sql/` 三个子目录与一份 `README.md`。

## 快速开始

```bash
cd pig-raising/portal
npm install
npm run dev        # http://localhost:3000
```

## 端口与库分配

| 子系统 | 目录 | 前端端口 | 后端端口 | 数据库 |
| --- | --- | --- | --- | --- |
| 环境感知与数据采集 | env-monitor | 3101 | 8101 | env_monitor |
| 预警告警与工单处置 | alert-workorder | 3102 | 8102 | alert_workorder |
| 设备监控与联动控制 | device-control | 3103 | 8103 | device_control |
| 养殖业务管理 | farm-business | 3104 | 8104 | farm_business |
| 数据统计与报表分析 | stat-report | 3105 | 8105 | stat_report |
| 系统基础支撑 | system-base | 3106 | 8106 | system_base |

规则：基座固定 3000，前端 3100 段、后端 8100 段编号错开；MySQL 共用实例各自建库；Redis 共用实例使用不同 db 号。

## 文档入口

- 项目总览与完整模块结构：[pig-raising/README.md](pig-raising/README.md)
- 端口分配表：[pig-raising/docs/端口分配表.md](pig-raising/docs/端口分配表.md)
- 接入基座指南：[pig-raising/docs/接入基座指南.md](pig-raising/docs/接入基座指南.md)
- 组员上传指引：[pig-raising/docs/组员上传指引.md](pig-raising/docs/组员上传指引.md)

## 协作约定

- 只在本人负责的子系统目录内提交，不修改他人目录与 `portal` 公共代码
- 禁止提交 `node_modules`、`dist`、`target` 及日志文件
- 子系统接入后由组长在 `pig-raising/portal/src/apps.js` 中填写 `url` 并将 `enabled` 置为 `true`
