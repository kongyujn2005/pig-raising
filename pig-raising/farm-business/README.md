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

### 1. 初始化数据库

```bash
# 在空 MySQL 实例上执行（可重复执行，不会 DROP 已有库）
mysql -uroot -p < sql/init.sql
```

库名固定 `farm_business`；后端启动时也会自动建库建表并补种演示数据（`spring.sql.init`）。

### 2. 启动后端（端口 8104，context-path `/api`）

```bash
cd backend
mvn -DskipTests package
java -jar target/livestock-admin-1.0.0.jar
```

本机 MySQL 密码与 `application.yml` 不一致时用参数覆盖，不要改配置里的密码：

```bash
java -jar target/livestock-admin-1.0.0.jar --spring.datasource.password=你的密码
```

接口地址示例：`http://localhost:8104/api/barn/page`

### 3. 启动前端（端口 3104）

```bash
cd frontend
npm install
npm run dev
```

打开 `http://localhost:3104`。`vite.config.js` 已按基座要求配置：`base` 绝对地址、`strictPort`、`cors`、`/api` 代理到 8104、构建产物为 iife 经典脚本。

### 4. 构建自检

```bash
cd frontend && npm run build   # dist/index.html 中应为普通 <script src="http://localhost:3104/assets/...">
cd backend && mvn -DskipTests package
```

## 接入基座

| 项 | 值 |
| --- | --- |
| 菜单名 | 养殖业务管理 |
| 前端地址 | http://localhost:3104 |
| 后端端口 | 8104 |

代码合并后在群里报以上三项，由组长在 `portal/src/apps.js` 填写 `url` 并将 `enabled` 置为 `true`。
