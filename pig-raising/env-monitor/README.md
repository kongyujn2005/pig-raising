# env-monitor · 环境感知与数据采集

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 负责人 | 刘杞（@yuan123-12） |
| 前端端口 | 3101 |
| 后端端口 | 8101 |
| 数据库 | MySQL：`env_monitor` |
| 前端技术栈 | Vue3 + Vite + ECharts（构建产物为经典脚本，供基座 Wujie 加载） |
| 后端技术栈 | Spring Boot 2.7.18（Java 8）+ Spring JDBC + MySQL |
| 接入状态 | 已接入（前端走后端接口，未启动后端时自动回退内置演示数据） |

## 负责模块（7 个）

传感器通信对接、环境数据采集、数据清洗过滤、实时数据展示、阈值参数配置、阈值模板管理、历史数据存储。

## 目录结构

```
env-monitor/
├── backend/                 # Spring Boot 后端（端口 8101，context-path=/api）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/pigraising/envmonitor/
│       │   ├── EnvMonitorApplication.java   # 启动类
│       │   ├── common/Result.java           # 统一响应 {code,message,data}
│       │   ├── config/CorsConfig.java       # 全局跨域
│       │   └── controller/                  # 8 个接口控制器
│       └── resources/application.yml
├── frontend/                # Vue3 + Vite 前端（端口 3101）
│   ├── vite.config.js       # 经典脚本输出 + 绝对 base + cors + /api 代理
│   └── src/
│       ├── main.js / App.vue
│       ├── api/env.js       # 数据访问层（/api 前缀，超时回退演示数据）
│       ├── modules.js       # 七模块清单（与基座二级菜单一致）
│       └── prototype/       # 页面外壳与七模块视图渲染
├── sql/init.sql             # 建库 env_monitor + 7 张表 + 演示数据 + 24h 采集数据
└── README.md
```

## 启动方式

### 1. 数据库

```bash
mysql -u root -p < sql/init.sql
```

### 2. 后端（8101）

```bash
cd backend
# 修改 src/main/resources/application.yml 中数据库账号密码后：
mvn spring-boot:run
```

健康检查：`GET http://localhost:8101/api/health`

### 3. 前端（3101）

```bash
cd frontend
npm install
npm run dev
```

访问 `http://localhost:3101`（演示账号：任意密码 ≥ 6 位，或点击演示账号一键进入）。

前端数据统一走 `/api` 前缀（vite proxy → 8101）；后端未启动时接口超时，页面自动回退内置演示数据。

### 4. 接入基座（3000）

组长在 `portal/src/apps.js` 中已配置 url 与二级菜单。二级菜单通过 Wujie props 下发中文模块名，子应用轮询后路由到对应视图，七模块映射见 `frontend/src/modules.js`。

## 后端接口一览（context-path=/api）

| 接口 | 方法 | 说明 |
| --- | --- | --- |
| /api/health | GET | 健康检查 |
| /api/gateway/list | GET | 通信网关列表（传感器通信对接） |
| /api/sensor/list | GET | 传感器通信状态列表（传感器通信对接） |
| /api/collect/tasks | GET | 采集任务列表（环境数据采集） |
| /api/clean/rules | GET | 清洗规则列表（数据清洗过滤） |
| /api/env/realtime | GET | 各栏舍实时环境读数（实时数据展示） |
| /api/env/history?barn=A1&hours=24 | GET | 栏舍历史曲线（历史数据存储） |
| /api/threshold/list?barn=A1 | GET | 栏舍阈值配置（阈值参数配置） |
| /api/threshold/templates | GET | 阈值模板列表（阈值模板管理） |

响应统一为 `{code, message, data}`，code=0 表示成功。表设计详见 `docs/数据库总体设计.md` 3.2 节。
