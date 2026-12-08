# inkstone-mall

砚台文化电商平台（多商家入驻的砚台 / 石茶盘 / 石雕摆件电商，含 AI 导购）。需求、设计与计划见 `docs/`，协作流程见 [WORKFLOW.md](WORKFLOW.md)。

## 后端本地开发

命令在 PowerShell 中执行（Git Bash 中把 `.\mvnw.cmd` 换成 `./mvnw`），与 `docs/03-design/architecture.md` 8.1 一致。**所有后端命令都在 `backend/` 目录下执行**（本地私有配置按相对路径 `./config/application-local.yml` 加载）。

### 前置要求
- JDK 21（`java -version`；Maven 使用 `JAVA_HOME` 指向的 JDK 21）
- Docker Desktop 已启动（`docker version`），WSL2 内存 ≥ 6GB

### 安装依赖
```powershell
cd backend; .\mvnw.cmd -q -DskipTests dependency:go-offline
```

### 启动依赖服务
```powershell
docker compose -f deploy/docker-compose.dev.yml up -d     # 在仓库根目录执行
docker compose -f deploy/docker-compose.dev.yml down      # 停止（保留数据；加 -v 删除数据卷）
```
| 服务 | 本机地址 | 说明 |
|---|---|---|
| MySQL 8.4 | `127.0.0.1:3307` | 库 `inkstone_dev`、`inkstone_test`；账号 `inkstone`；utf8mb4、时区 +08:00（`deploy/mysql/my.cnf`） |
| Redis 8 | `127.0.0.1:6380` | 需密码；无持久化 |
| RabbitMQ 4 | `127.0.0.1:5673`，管理界面 http://localhost:15673 | 虚拟主机 `/inkstone-dev` |

各服务的开发口令是 `deploy/docker-compose.dev.yml` 中的本机缺省值（只绑定 127.0.0.1），可用同名环境变量覆盖；演示 / 测试环境不使用这些缺省值。

### 本地私有配置
`backend/config/application-local.example.yml` 复制为同目录下的 `application-local.yml`（已被 `.gitignore` 忽略）后按需填写：键名与环境变量同名（`INKSTONE_DB_PASSWORD`、`INKSTONE_REDIS_PASSWORD`、`INKSTONE_RABBITMQ_PASSWORD`、`INKSTONE_LLM_API_KEY` 等），不填的键使用 `application-dev.yml` 中对应开发容器的缺省值。不要把真实口令或密钥提交到仓库。

### 数据库迁移与种子
```powershell
cd backend; .\mvnw.cmd -Pdev flyway:migrate
```
- 应用启动时也会自动执行迁移。版本迁移在 `src/main/resources/db/migration`（基线 `V202612041803__baseline.sql` 由 `docs/03-design/schema.sql` 生成），种子在 `db/seed/base`（全部环境）与 `db/seed/demo`（dev / test / demo）。
- 插件连接参数取环境变量 `INKSTONE_DB_URL`、`INKSTONE_DB_USERNAME`、`INKSTONE_DB_PASSWORD`，缺省为开发容器 `jdbc:mysql://127.0.0.1:3307/inkstone_dev`。
- 开发库可用 `.\mvnw.cmd -Pdev flyway:clean` 清空后重新迁移（只在 dev 允许）。

### 启动后端
```powershell
cd backend; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```
- http://localhost:8080 ；健康检查 http://localhost:8080/actuator/health （数据库为必需项；Redis / RabbitMQ 为信息项，不可用时显示 `DEGRADED`，整体仍为 `UP`）
- 接口文档 http://localhost:8080/swagger-ui.html （只在 dev 开启）
- 日志：控制台 + `backend/logs/inkstone.log`（按天滚动，保留 30 天）

### 运行测试
```powershell
cd backend; .\mvnw.cmd test      # 单元测试 + ArchUnit 架构测试
.\mvnw.cmd verify               # 另含集成测试（Testcontainers：MySQL、Redis、RabbitMQ）与 JaCoCo 覆盖率检查
```
- 覆盖率报告：`backend/target/site/jacoco/index.html`
- 集成测试的数据库改用本机库（architecture.md 8.2）：`.\mvnw.cmd verify "-Dinkstone.it.db=local"`，连接取环境变量 `INKSTONE_IT_DB_URL`（缺省 `jdbc:mysql://127.0.0.1:3306/inkstone_test`）、`INKSTONE_DB_USERNAME`、`INKSTONE_DB_PASSWORD`；Redis 与 RabbitMQ 仍用容器。

### 代码检查
```powershell
cd backend; .\mvnw.cmd spotless:check    # 修复：.\mvnw.cmd spotless:apply
```

### 构建
```powershell
cd backend; .\mvnw.cmd -DskipTests package    # 输出 backend/target/inkstone.jar
```

## 前端本地开发

命令在 PowerShell 中执行，与 `docs/03-design/architecture.md` 8.1 一致。**所有前端命令都在 `frontend/` 目录下执行**（npm workspaces：`apps/buyer`、`apps/merchant`、`apps/ops` 三个应用与 `packages/shared` 共享包）。

### 前置要求
- Node 22.12+（`node -v`），npm 11（`npm -v`）；`frontend/.npmrc` 固定使用 npm 官方源并开启 `engine-strict`
- 联调时后端已启动（见上文「启动后端」，http://localhost:8080）

### 安装依赖
```powershell
cd frontend; npm ci
```
- 依赖版本以已提交的 `package-lock.json` 为准，安装一律用 `npm ci`。
- 已知问题：npm 11.3.0 在**没有锁文件**时解析 Vitest 4.1 的可选 peer 依赖会报 `Cannot read properties of null (reading 'edgesOut')`（npm 自身缺陷，新版已修复）。有锁文件时 `npm ci` / `npm install` 均正常；如需重新生成锁文件，可用 `npx npm@11.21.3 install --package-lock-only`，或先升级 npm。

### 启动开发服务器
```powershell
cd frontend; npm run dev:buyer       # 买家端 http://localhost:5173/
cd frontend; npm run dev:merchant    # 商家后台 http://localhost:5174/merchant/
cd frontend; npm run dev:ops         # 运营后台 http://localhost:5175/ops/
```
- Vite 开发代理把 `/api`（含 `/api/v1/buyer/ws`、`/api/v1/merchant/ws` 的 WebSocket 升级）与 `/files` 转发到后端，使三端与接口同源；不代理 `/ws`（architecture.md 8.1）。代理目标缺省 `http://localhost:8080`，可用环境变量覆盖：`$env:INKSTONE_DEV_PROXY_TARGET = 'http://localhost:9090'`。
- `/actuator` 不经前端代理，健康检查直接访问后端 http://localhost:8080/actuator/health。

### 测试、检查与构建
```powershell
cd frontend; npm run test            # Vitest（jsdom）+ v8 覆盖率；packages/shared 行覆盖 < 80% 时失败
cd frontend; npm run lint            # ESLint 9（eslint-plugin-vue + typescript-eslint，禁用 v-html）；修复：npm run lint -- --fix
cd frontend; npm run format:check    # Prettier 3；修复：npm run format
cd frontend; npm run typecheck       # vue-tsc（配置文件 + 各应用 + shared）
cd frontend; npm run build           # 输出 apps/<应用>/dist（merchant 基路径 /merchant/，ops 基路径 /ops/）
```
- 覆盖率报告：`frontend/coverage/index.html`
- 组件 / 单元测试与源码同目录，命名 `*.spec.ts`（coding-standards 8.1）。
- Windows 客户端（`apps/desktop`、`dev:desktop` / `dist:desktop`）在 Sprint 4 的 T-118 建立。
