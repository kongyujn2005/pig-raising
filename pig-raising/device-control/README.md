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
| 接入状态 | 已接入（`portal/src/apps.js` 中 `enabled: true`） |

## 目录约定

- `backend/`：后端工程代码
- `frontend/`：前端工程代码（Vue3 + Vite + Element Plus）
- `sql/`：建库与初始化脚本，建库脚本统一命名 `init.sql`

## 启动方式

### 后端（端口 8103，接口前缀 /api）

```bash
cd backend
mvn -DskipTests package
java -jar target/farm-device-monitor-1.0.0.jar
```

- 需要 **JDK 21 及以上**（Spring Boot 3.5），本机默认 JDK 若是 11，构建与启动前先切换 `JAVA_HOME`
- 数据库名固定 `device_control`，建库脚本见 `sql/init.sql`
- 本机 MySQL 密码与配置不一致时，用启动参数覆盖，不要提交改过的密码：
  `java -jar target/farm-device-monitor-1.0.0.jar --spring.datasource.password=<本机密码>`
- 运行期环境数据由内置模拟引擎生成，未安装 MySQL 时接口仍可正常演示

### 前端（端口 3103）

```bash
cd frontend
npm install
npm run dev
```

- 开发地址：http://localhost:3103/
- 统一通过 `/api` 代理到后端 8103
- 构建产物为 IIFE 经典脚本，供基座 Wujie 加载；提交前执行 `npm run build` 自检

## 接入基座

代码上传完成后，在群里报「菜单名 + 前端地址 + 后端端口」，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
