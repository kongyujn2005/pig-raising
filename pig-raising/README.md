# 智慧养殖环境监控与预警系统（pig-raising）

小组课设主仓库。全组采用「统一微前端基座 + 六个独立子系统」的协作方式：`portal` 是唯一对外前端入口（端口 `3000`），六个子系统各自开发、分别运行在 `3101`–`3106`，由基座按需加载。

## 一、技术选型

| 层 | 选型 |
| --- | --- |
| 前端框架 | Vue 3 + Vite |
| UI 组件库 | Element Plus |
| 路由 | vue-router 4（基座使用 hash 模式） |
| 微前端 | wujie-vue3（Wujie 无界，开启 `sync` + `alive`） |
| 基座端口 | 固定 3000（`strictPort`） |
| 数据库 / 缓存 | MySQL 共用实例、各自建库；Redis 共用实例、不同 db 号 |

## 二、项目总览

- **统一入口**：组员只访问 `http://localhost:3000`，左侧两级菜单由 `portal/src/apps.js` 注册表驱动，内容区用 Wujie 加载子系统，同页无刷新切换。
- **独立开发**：每个子系统自成一目录，含 `backend` / `frontend` / `sql` / `README.md`，前端端口与后端端口互不重叠。
- **接入开关**：`apps.js` 中 `enabled: false` 表示「待接入」，菜单显示灰标并在内容区提示；置为 `true` 并填好 `url` 后即正式加载。
- **容错**：已启用但地址不可达时，内容区提示「子系统未启动，请检查地址」并提供重试按钮，不会白屏。

## 三、六个子系统与模块

```
pig-raising
│
├── portal                       统一微前端基座（端口 3000，全组唯一入口）
│
├── env-monitor                  环境感知与数据采集（前端 3101 / 后端 8101 / env_monitor）
│   └── 传感器通信对接、环境数据采集、数据清洗过滤、实时数据展示、
│       阈值参数配置、阈值模板管理、历史数据存储
│
├── alert-workorder              预警告警与工单处置（前端 3102 / 后端 8102 / alert_workorder）
│   └── 异常预警判定、告警等级划分、多渠道告警推送、告警日志记录、
│       预警工单创建、工单分派流转、工单闭环处置
│
├── device-control               设备监控与联动控制（前端 3103 / 后端 8103 / device_control）
│   └── 自动调控联动、联动策略配置、设备台账管理、设备在线监测、
│       设备远程控制、设备故障告警、视频监控联动
│
├── farm-business                养殖业务管理（前端 3104 / 后端 8104 / farm_business）
│   └── 养殖栏舍管理、栏舍分区管理、畜禽档案管理、饲喂管理、
│       饮水监测、养殖健康分析、疫病异常上报
│
├── stat-report                  数据统计与报表分析（前端 3105 / 后端 8105 / stat_report）
│   └── 数据查询导出、统计分析报表、能耗统计、环境趋势分析、告警统计分析
│
└── system-base                  系统基础支撑（前端 3106 / 后端 8106 / system_base）
    └── 人员权限管理、角色定义管理、操作日志审计、系统基础配置、系统备份与恢复
```

## 四、目录结构

```
pig-raising/
├── README.md                    本文件：项目总览、结构、启动顺序、分配表
├── docs/
│   ├── 端口分配表.md            端口、库名、Redis db 号与分配规则
│   ├── 接入基座指南.md          子系统接入的四步流程与自检清单
│   └── 组员上传指引.md          克隆地址、目录地址、上传三步与 PR 链接
│
├── sql/                         统一初始化脚本（跨子系统，非某个组员私有）
│   ├── init-all.sql             六库一键建库 + 导入演示数据，可重复执行
│   └── init-all.cmd             Windows 一键入口（自动定位 mysql.exe）
│
├── portal/                      微前端基座
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js           端口 3000 + 代理示例注释
│   └── src/
│       ├── main.js              入口：Element Plus、Wujie、路由注册
│       ├── apps.js              子系统注册表（6 条，接入开关在此）
│       ├── router.js            hash 路由，?app=&module= 记录当前子系统
│       └── views/
│           └── Portal.vue       顶部栏 + 左侧两级菜单 + Wujie 内容区
│
├── env-monitor/                 ┐
├── alert-workorder/             │  每个子系统结构一致：
├── device-control/              │  ├── backend/    后端工程代码
├── farm-business/               │  ├── frontend/   前端工程代码（Vue3 + Vite + Element Plus）
├── stat-report/                 │  ├── sql/        建库脚本 init.sql
└── system-base/                 ┘  └── README.md   子系统说明（含端口、库名、启动方式）
```

## 五、启动顺序

1. **基础设施**：启动共用的 MySQL 与 Redis 实例。
2. **一键建库**：执行统一初始化脚本，一次建齐 6 个库、46 张表与演示数据（可重复执行，重跑只重置演示数据）。
3. **子系统后端**：各组员启动自己的后端服务（`8101`–`8106`，按分配表）。
4. **子系统前端**：各组员启动自己的前端（`3101`–`3106`），`vite.config.js` 的 `server` 需带 `cors: true`。
5. **基座**：最后启动基座，作为全组统一访问入口。

```bash
# 一键建库（Windows，默认 root 密码 123456；换密码：init-all.cmd 你的密码）
pig-raising\sql\init-all.cmd

# 一键建库（macOS / Linux，或任意平台有 mysql 客户端时）
mysql -uroot -p123456 --default-character-set=utf8mb4 < pig-raising/sql/init-all.sql

# 基座启动
cd pig-raising/portal
npm install
npm run dev          # http://localhost:3000
```

建库脚本说明：`sql/init-all.sql` 由六个子系统的 `sql/init.sql` 按固定顺序拼接而成，脚本末尾会输出每库的表数量与数据行数用于自检；本机 MySQL 密码不是 `123456` 时，用 `pig-raising\sql\init-all.cmd <密码>` 或 `mysql -uroot -p < init-all.sql` 指定。各子系统仍可单独执行自己的 `sql/init.sql` 建库。

后端启动时若 `application.yml` 中的密码与本机不一致，用 `--spring.datasource.password=<本机密码>` 覆盖，不要提交改过密码的配置。

子系统未启动时基座依然可以打开，菜单照常展示，仅该子系统内容区提示未接入或未启动，因此基座可以随时先行启动调试。

## 六、访问入口

| 入口 | 地址 | 说明 |
| --- | --- | --- |
| 平台统一入口 | http://localhost:3000 | 全组唯一对外前端入口，基座自带两级菜单 |
| 子系统前端（直连调试） | http://localhost:3101 – 3106 | 仅用于各子系统独立调试，不作为交付入口 |
| 子系统后端 | http://localhost:8101 – 8106 | 由各子系统前端或基座代理访问 |

## 七、目录分配表

| 子系统名 | 目录名 | 前端端口 | 后端端口 | 库名 | Redis db 号 | 负责人 | 接入状态 |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 环境感知与数据采集 | env-monitor | 3101 | 8101 | env_monitor | 1 | 刘杞（@yuan123-12） | 已接入 |
| 预警告警与工单处置 | alert-workorder | 3102 | 8102 | alert_workorder | 2 | 尹俊皓（@kama-beep） | 已接入 |
| 设备监控与联动控制 | device-control | 3103 | 8103 | device_control | 3 | 刘志怡（@Liu-zhiyi-sys） | 已接入（需 JDK 21+） |
| 养殖业务管理 | farm-business | 3104 | 8104 | farm_business | 4 | 李程辉（@lichenghui2005） | 已接入 |
| 数据统计与报表分析 | stat-report | 3105 | 8105 | stat_report | 5 | 陶玮（@cantebiopsicosocial-pixel） | 已接入（部分页面为演示数据） |
| 系统基础支撑 | system-base | 3106 | 8106 | system_base | 6 | 孔昱瑾（@kongyujn2005） | 已接入 |

规则：基座固定 `3000`；前端 `3100` 段、后端 `8100` 段，编号错开且末两位对齐；MySQL 共用实例、各自建库；Redis 共用实例、不同 db 号（`db0` 保留给基座与公共缓存）。详见 [docs/端口分配表.md](./docs/端口分配表.md)。

## 八、协作规范

1. 只在**自己的子系统目录**内提交，不修改他人目录；`portal` 与 `docs` 的改动先在群里同步。
2. 分支命名 `feat/<子系统目录名>`，通过 PR 合并到 `main`。
3. 禁止提交 `node_modules`、`dist`、`target` 与日志文件。
4. 接入基座只需组长改一处：`portal/src/apps.js` 中对应记录的 `url` 与 `enabled`。
5. 上传与接入细节见 [docs/组员上传指引.md](./docs/组员上传指引.md) 与 [docs/接入基座指南.md](./docs/接入基座指南.md)。
