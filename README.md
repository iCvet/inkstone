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
cd backend; .\mvnw.cmd verify    # 另含集成测试（Testcontainers：MySQL、Redis、RabbitMQ）与 JaCoCo 覆盖率检查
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
