# 砚台文化电商平台（inkstone-mall）

> 让每一方砚台的来历、石品与寓意都讲得清楚、查得到出处。

![状态](https://img.shields.io/badge/状态-开发中-orange)
![Java](https://img.shields.io/badge/Java-21-007396)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F)
![Vue](https://img.shields.io/badge/Vue-3-4FC08D)
![MySQL](https://img.shields.io/badge/MySQL-8.4-4479A1)

面向砚台、石茶盘（茶海）和石雕摆件的**多商家电商平台**，包含买家端、商家后台和平台运营后台，并以 **AI 导购**讲解商品背后的文化。

砚台的价值很大程度上取决于它的文化背景：产自哪个坑口、有什么石品花纹、雕的是什么题材、寓意是什么。综合电商通常只展示参数和图片，买家看不懂，送礼的人说不出好在哪，匠人也缺少讲故事的渠道。本项目想解决的就是这个问题。

> [!NOTE]
> 项目处于**早期开发阶段**：需求、交互、技术设计和迭代计划已完成，代码目前是工程骨架与公共基础件，业务页面和接口尚未实现，也没有在线演示。下文「核心特点」描述的是设计目标，实际进度见[开发进度](#开发进度)。

**目录**：[核心特点](#核心特点) · [界面原型](#界面原型) · [技术栈](#技术栈) · [系统架构](#系统架构) · [开发进度](#开发进度) · [快速开始](#快速开始) · [目录结构](#目录结构) · [项目文档](#项目文档) · [后端本地开发](#后端本地开发) · [前端本地开发](#前端本地开发)

## 核心特点

- **有据可查的 AI 导购**：提供商品咨询、文化讲解、推荐与送礼建议、订单与售后查询。文化讲解只以审核过的知识库为依据，回答附来源，没有依据就如实说不知道；解决不了时可转商家人工客服。
- **文化档案与知识库**：商家为商品录入文化档案，平台审核通过后才对买家和导购生效；平台另外维护通用砚文化知识库。
- **孤品交易**：一物一图一价，下单即锁定，超时自动释放，以数据库条件更新防止超卖。
- **完整交易闭环**：下单、支付、发货、确认收货、售后退款、佣金与结算台账。
- **三端协同**：买家端适配电脑和手机浏览器，并提供 Windows 客户端；商家与平台运营各有独立后台。

支付、物流、短信均按可替换的外部能力设计，演示期使用模拟实现或沙箱，**不涉及真实收款、发货和打款**。

## 界面原型

以下为低保真交互原型，不是最终界面。完整原型在 [docs/02-ux/prototype](docs/02-ux/prototype)，克隆仓库后用浏览器打开其中的 `index.html` 即可点击浏览。

**商品详情与 AI 导购**：在商品页询问题材寓意，回答附来源

![商品详情页与 AI 导购原型](docs/assets/prototype-product-detail.png)

**文化档案审核（运营后台）**：审核通过的内容才会成为讲解依据

![文化档案审核页原型](docs/assets/prototype-archive-review.png)

## 技术栈

| 层次 | 选型 |
|---|---|
| 后端 | Java 21、Spring Boot 4.1、MyBatis-Plus、Flyway |
| 数据与消息 | MySQL 8.4、Redis 8、RabbitMQ 4 |
| 前端 | Vue 3、TypeScript、Vite、Pinia；后台使用 Element Plus，买家端自建响应式组件 |
| Windows 客户端（计划中） | Electron |
| 大模型（计划中） | 阿里云百炼：通义千问 + 文本向量 |
| 支付 | 模拟支付；计划接入支付宝沙箱 |
| 测试 | JUnit、Testcontainers、ArchUnit、Vitest、Playwright |
| 部署 | Docker Compose、Nginx、cpolar 内网穿透 |

## 系统架构

```mermaid
flowchart LR
    Buyer["买家端<br/>网页 / Windows 客户端"] --> Nginx
    Merchant["商家后台"] --> Nginx
    Ops["运营后台"] --> Nginx
    Nginx["Nginx"] --> App["Spring Boot<br/>模块化单体"]
    App --> DB[("MySQL<br/>业务状态唯一来源")]
    App --> Redis[("Redis<br/>缓存 · 限流 · 推送")]
    App --> MQ[("RabbitMQ<br/>异步事件")]
    App --> LLM["大模型<br/>阿里云百炼"]
    App --> Ext["支付 · 物流 · 短信<br/>模拟或沙箱"]
```

- **模块化单体**：按业务划分模块，依赖只能自上而下，由 ArchUnit 测试强制检查。
- **数据库是唯一权威**：Redis 不可用时降级运行；事件先与业务数据同事务写入数据库（Outbox），再投递到 RabbitMQ。
- **导购由服务端组装来源**：先检索知识库，再生成回答并标注出处。

设计细节与取舍见[概要设计](docs/03-design/architecture.md)。

## 开发进度

| 迭代 | 内容 | 计划版本 | 状态 |
|---|---|---|---|
| Sprint 1A | 交易链路 + 内容后台 | v0.1.0 | 进行中 |
| Sprint 1B | AI 导购（商品咨询、文化讲解）+ 物流轨迹 | v0.2.0 | 未开始 |
| Sprint 2 | 标准品、搜索、购物车、售后、结算、导购推荐与订单查询 | v0.3.0 | 未开始 |
| Sprint 3 | 商家入驻、店铺、在线客服、转人工 | v0.4.0 | 未开始 |
| Sprint 4 | Windows 客户端、平台监管、文化知识浏览、支付宝沙箱 | v1.0.0 | 未开始 |

已完成的主要是工程基础：前后端工程、数据库结构与种子数据、容器化环境、幂等与 Redis 降级、事件投递、定时扫描框架等。逐项进度见[项目看板](docs/project-status.md)。

## 快速开始

需要 JDK 21、Node.js 22.12+（npm 11）和 Docker Desktop。以下命令在 PowerShell 中执行；仓库请放在**纯英文路径**下。

```powershell
git clone -b develop https://github.com/iCvet/inkstone.git
cd inkstone
docker compose -f deploy/docker-compose.dev.yml up -d
```

启动后端（首次启动会自动建表并写入种子数据）：

```powershell
cd backend; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"
```

另开一个终端，在仓库根目录启动买家端：

```powershell
cd frontend; npm ci; npm run dev:buyer
```

- 买家端：http://localhost:5173/ （目前只有骨架页面）
- 接口文档：http://localhost:8080/swagger-ui.html

更多命令见下文的[后端](#后端本地开发)与[前端](#前端本地开发)说明；整套容器化部署见[部署手册](docs/07-release/deployment.md)。

## 目录结构

```text
├── backend/     后端（Spring Boot 模块化单体）
├── frontend/    前端：apps/buyer、merchant、ops 与 packages/shared
├── deploy/      Docker Compose、Nginx、cpolar 与演示素材
├── docs/        需求、交互、设计、计划、测试与发布文档
└── .claude/     AI 协作角色与流程命令
```

## 项目文档

| 文档 | 内容 |
|---|---|
| [产品需求文档](docs/01-requirements/PRD.md) | 目标、范围、业务流程、功能与验收标准 |
| [交互说明](docs/02-ux/ux-spec.md) | 页面清单、流程与交互规则 |
| [概要设计](docs/03-design/architecture.md) | 架构、关键流程、设计决策 |
| [数据库设计](docs/03-design/database.md) / [接口设计](docs/03-design/api.md) | 表结构与接口约定 |
| [编码规范](docs/03-design/coding-standards.md) | 前后端代码约定 |
| [任务清单](docs/04-plan/tasks.md) / [测试用例](docs/06-test/test-cases.md) | 迭代拆分与测试设计 |

本项目使用 [Claude Code](https://claude.com/claude-code) 按企业软件开发流程推进：由 AI 分别承担产品、设计、架构、开发、测试等角色，关键节点由人评审决策。流程说明见 [WORKFLOW.md](WORKFLOW.md)。

分支约定：`develop` 为日常开发的集成分支，`main` 只存放已发布版本。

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
