# 部署手册 — 砚台文化电商平台（inkstone-mall）演示 / 测试环境

## 文档信息
| 项目 | 内容 |
|---|---|
| 适用版本 | v0.1.0（Sprint 1A 内部集成版）起；本文为 T-003 初稿，P7 发布时由运维工程师补全版本相关内容 |
| 文档版本 | V0.5 |
| 状态 | 草稿 |
| 负责角色 | 运维工程师 |
| 更新日期 | 2026-12-16 |
| 依据 | architecture.md 第 6、7 节与 8.1；tasks.md T-003、T-006；api/system.md 第 7 节第 6 项 |

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-12-04 | 初稿（T-003）：环境要求、配置项、首次部署、test / demo 切换、升级与回滚、部署验证、Nginx JSON 访问日志与 NFR-002 提取、穿透地址变化处理、GQ-04 真实 IP 验证步骤 | 运维工程师 | — |
| V0.2 | 2026-12-04 | 按 CR-T-003 第 1 轮修改：网关 413 / 502 / 504 返回统一 JSON（41301 / 50301），补验证项；转发头清理说明；GQ-04 伪造验证改为必做并补「cpolar 不追加或原样转发 XFF」的处置；`INKSTONE_PUBLIC_BASE_URL` 改为必填；局域网暴露期间的 XFF 采信提示 | 运维工程师 | — |
| V0.3 | 2026-12-08 | T-006 运维小修（architecture.md V1.4 6.3）：Nginx 以 `X-Request-Id: $request_id` 向应用传递请求 ID，JSON 访问日志追加 `request_id` 字段；补充按 `request_id` 关联 Nginx 访问日志、应用日志与响应体的排障方法与验证项 | 运维工程师 | — |
| V0.4 | 2026-12-16 | 依据「设计澄清（CR-T-010 第 1 轮）」（architecture.md V1.15 7.2、7.5、13.22）：app 堆上限由 1GB 改为 768MB；容器启动前清空 `/tmp` | 运维工程师 | — |
| V0.5 | 2026-12-16 | 依据「设计澄清（CR-T-010 第 2 轮）」（architecture.md V1.17 ADR-016、7.2、7.5、13.24）：app 主进程堆上限 768MB 改为 512MB，容器仍为 1.5GB，上传处理子进程另有 512MB 堆；app 镜像改为两阶段构建、放入展开后的 JAR（`inkstone.jar` + `lib/`）；新增 `OOMKilled=true` 的判断方法（8.4） | 运维工程师 | — |

## 1. 部署架构概览
演示机（Windows 11 + Docker Desktop）上以 Docker Compose 运行一套环境，对外只经 cpolar 隧道暴露 Nginx（architecture.md 7.2）。

```mermaid
flowchart LR
    U["浏览器 / Windows 客户端"] -->|HTTPS| CP["cpolar 云端<br/>https://xxxx.cpolar.top"]
    CP --> CPS["cpolar 本地服务<br/>→ localhost:8088"]
    CPS --> N["nginx（inkstone-nginx:版本号）<br/>127.0.0.1:8088 → 80"]
    N -->|"/api/v1/（含 SSE、WebSocket）"| A["app（inkstone-app:版本号）<br/>容器网络 8080"]
    A --> M[("mysql 8.4<br/>卷 mysql-data")]
    A --> R[("redis 8<br/>无持久化")]
    A --> Q[("rabbitmq 4<br/>卷 rabbitmq-data<br/>管理 127.0.0.1:15672")]
    A --- F[("卷 files")]
    N ---|"/files/pub/ 只读"| F
    DA["demo-assets（一次性）"] -.->|"复制演示图片、回填 sha256"| F
```

| 服务 | 镜像 | 端口 | 内存上限 | 数据 |
|---|---|---|---|---|
| nginx | `inkstone-nginx:<版本号>`（基于 `nginx:1.28.3-alpine`，含三端静态包） | 本机 `127.0.0.1:8088` → 80 | 128MB | 只读挂载 files、downloads 卷 |
| app | `inkstone-app:<版本号>`（基于 `eclipse-temurin:21.0.13.1_2-jre-alpine`，非 root 用户 10001；两阶段构建，镜像内为展开后的 `/app/inkstone.jar` + `/app/lib/`，启动命令不变） | 仅容器网络 8080 | 1.5GB（主进程堆 512MB，上传处理子进程堆 512MB、同一时刻 1 个；启动时清空容器内 `/tmp`） | files 卷 `/data/files`、app-logs 卷 `/app/logs` |
| mysql | `mysql:8.4.13` | 仅容器网络 3306 | 1GB | mysql-data 卷 |
| redis | `redis:8.12.0-alpine` | 仅容器网络 6379 | 300MB | 无持久化，`maxmemory 256mb`、`allkeys-lru` |
| rabbitmq | `rabbitmq:4.4.1-management` | 仅容器网络 5672；管理界面 `127.0.0.1:15672` | 512MB | rabbitmq-data 卷 |
| demo-assets | `mysql:8.4.13`（一次性任务） | — | — | 复制演示图片到 files 卷、回填种子 sha256 后退出 |

- test 与 demo 共用 `deploy/docker-compose.yml`，以 Compose 项目名（`inkstone-test` / `inkstone-demo`）和 env 文件（`deploy/.env.test` / `deploy/.env.demo`）区分：数据卷（如 `inkstone-demo_mysql-data`）、数据库名、RabbitMQ 虚拟主机、Redis 实例都各自独立。**同一时刻只运行其中一套**（都占用本机 8088）。
- 开发依赖容器（`docker-compose.dev.yml`，项目 `inkstone-dev`：3307 / 6380 / 5673 / 15673）可与其中一套同时运行，端口不冲突。
- 所有容器 `restart: unless-stopped`；容器日志按 `max-size 20m`、`max-file 5` 轮转。

### 1.1 Nginx 路径规则
| 路径 | 处理 |
|---|---|
| `/` | 买家端静态包（SPA 回退到 `/index.html`） |
| `/merchant/`、`/ops/` | 商家后台、运营后台静态包（各自回退到本端 `index.html`）；`/merchant`、`/ops` 301 到带斜杠路径 |
| `/assets/`、`/merchant/assets/`、`/ops/assets/` | 构建产物（文件名带哈希），缓存 1 年；HTML 一律 `Cache-Control: no-cache` |
| `/files/pub/` | files 卷 `public/` 目录（公开图片），缓存 30 天 |
| `/downloads/` | downloads 卷（Windows 客户端安装包，T-130 放入） |
| `/api/v1/` | 反向代理到 app；读超时 60 秒。网关自身错误返回统一 JSON：请求体超过 110MB → HTTP 413 + `code=41301`「文件过大」（api.md 1.10）；app 不可达 / 超时（502 / 504）→ HTTP 503 + `code=50301`「服务暂不可用，请稍后重试」；`request_id` 为 Nginx 生成的 32 位十六进制串。应用自己返回的错误原样透传。向应用传 `X-Real-IP`、`X-Forwarded-Proto: https`、`X-Request-Id`（= Nginx `$request_id`，覆盖客户端同名头；应用沿用为本次请求 ID，见 8.3） |
| `/api/v1/buyer/guide/` | 同上，关闭代理缓冲（SSE 流式输出） |
| `/api/v1/buyer/ws`、`/api/v1/merchant/ws` | WebSocket 升级，读写超时 1 小时 |
| `/actuator`、`/swagger-ui`、`/v3/api-docs`、`/api/` 下非 v1 路径、`/files/` 下其他目录 | 一律 404 |
| `/healthz` | 仅容器内健康检查使用（按 TCP 对端判断，外部访问 404） |

- 上传上限 `client_max_body_size 110m`。
- 所有响应都带 architecture.md 6.1 规定的 `Content-Security-Policy`、`X-Content-Type-Options: nosniff`、`Referrer-Policy: same-origin`。
- 向应用只传 `X-Real-IP`（经 real_ip 处理后的客户端地址）与 `X-Forwarded-Proto: https`；客户端自带的 `X-Forwarded-For`、`X-Real-IP`、`Forwarded`、`X-Forwarded-Host`、`X-Forwarded-Port`、`X-Forwarded-Prefix` 不会透传（前者被覆盖，其余被清空）。

## 2. 环境要求
| 项目 | 要求 |
|---|---|
| 操作系统 | Windows 11（演示机，开机不休眠）；仓库位于纯 ASCII 路径（RISK-09） |
| Docker / Docker Compose | Docker Desktop（WSL2 后端，开机自启），Compose v2；实测 Docker Engine 29.10.1、Compose v5.8.1 |
| 构建工具 | JDK 21、Node 22.12+（在本机构建后端 JAR 与前端静态包，见 4.2） |
| CPU / 内存 / 磁盘 | 4 核以上；WSL2 分配内存 ≥ 6GB（各容器上限合计约 3.5GB）；磁盘可用 ≥ 10GB（镜像约 2.2GB + 数据卷 + 日志） |
| 开放端口 | 本机 `127.0.0.1:8088`（Nginx，cpolar 指向此端口）、`127.0.0.1:15672`（RabbitMQ 管理界面）；不对局域网开放（局域网测量时见 3.2） |
| 网络 | 可访问 Docker Hub（首次拉取镜像）；app 需访问阿里云百炼（T-046 起）与支付宝沙箱网关（Sprint 4） |
| 其他 | cpolar 客户端已安装并作为 Windows 服务运行，隧道指向 `localhost:8088`（`deploy/cpolar/README.md`） |

## 3. 配置项
env 文件由 `deploy/.env.example` 复制得到：`deploy/.env.demo`（演示）、`deploy/.env.test`（测试），均被 `.gitignore` 忽略，**不得提交**。口令用随机生成的强口令，demo 与 test 不共用。

### 3.1 env 文件中的变量
| 环境变量 | 说明 | demo 取值 / 默认 | test 取值 | 必填 | 敏感 |
|---|---|---|---|---|---|
| `COMPOSE_PROJECT_NAME` | Compose 项目名，与命令行 `-p` 一致 | `inkstone-demo` | `inkstone-test` | 是 | 否 |
| `INKSTONE_PROFILE` | Spring profile（`SPRING_PROFILES_ACTIVE`） | `demo` | `test` | 是 | 否 |
| `INKSTONE_VERSION` | 镜像标签 = 版本号（与 `backend/pom.xml` 一致） | `0.1.0-SNAPSHOT` | 同左 | 是 | 否 |
| `INKSTONE_PUBLIC_BASE_URL` | 穿透地址，唯一一处配置（回调地址、允许来源、下载链接） | `https://xxxx.cpolar.top`（未填时 `up` 报错；仅本机排障可填 `http://localhost:8088`，此时支付回调地址与允许来源均为本机地址） | 同左 | 是 | 否 |
| `INKSTONE_HTTP_BIND` | Nginx 发布地址 | `127.0.0.1` | 同左 | 否 | 否 |
| `INKSTONE_HTTP_PORT` | Nginx 本机端口 | `8088` | 同左 | 否 | 否 |
| `INKSTONE_RABBITMQ_MANAGEMENT_PORT` | RabbitMQ 管理界面本机端口（只绑 127.0.0.1） | `15672` | 同左 | 否 | 否 |
| `INKSTONE_DB_NAME` | 数据库名 | `inkstone_demo` | `inkstone_test` | 是 | 否 |
| `INKSTONE_DB_USERNAME` | 应用数据库账号 | `inkstone` | 同左 | 是 | 否 |
| `INKSTONE_DB_PASSWORD` | 应用数据库口令 | — | — | 是 | **是** |
| `INKSTONE_MYSQL_ROOT_PASSWORD` | MySQL root 口令（仅首次初始化与运维使用） | — | — | 是 | **是** |
| `INKSTONE_REDIS_PASSWORD` | Redis 口令 | — | — | 是 | **是** |
| `INKSTONE_RABBITMQ_USERNAME` | RabbitMQ 账号 | `inkstone` | 同左 | 是 | 否 |
| `INKSTONE_RABBITMQ_PASSWORD` | RabbitMQ 口令 | — | — | 是 | **是** |
| `INKSTONE_RABBITMQ_VHOST` | RabbitMQ 虚拟主机 | `/inkstone-demo` | `/inkstone-test` | 是 | 否 |
| `INKSTONE_BOOTSTRAP_OPS_PASSWORD` | 运营种子账号初始密码（只写入 `password_hash` 为空的种子账号） | — | — | 是（T-012 起） | **是** |
| `INKSTONE_BOOTSTRAP_MERCHANT_PASSWORD` | 商家种子账号初始密码 | — | — | 是（T-012 起） | **是** |
| `INKSTONE_LLM_API_KEY` | 阿里云百炼 API Key | 空（导购按模型不可用降级） | 同左 | T-046 起 | **是** |
| `INKSTONE_TEST_SUPPORT_TOKEN` | 测试辅助接口令牌（请求头 `X-Test-Support-Token`） | 留空 | 随机长字符串 | test 必填 | **是** |

> 首次启动后修改 `INKSTONE_DB_PASSWORD`、`INKSTONE_MYSQL_ROOT_PASSWORD`、`INKSTONE_RABBITMQ_*` 不会改动已初始化的数据卷中的账号口令（官方镜像只在首次初始化时创建账号）。需要改口令时先在容器内改账号口令，再改 env 文件并重建 app。

### 3.2 Compose 内固定的变量（不在 env 文件中填写）
| 变量 | 取值 | 说明 |
|---|---|---|
| `INKSTONE_DB_URL` | `jdbc:mysql://mysql:3306/${INKSTONE_DB_NAME}?connectionTimeZone=Asia/Shanghai&forceConnectionTimeZoneToSession=true&characterEncoding=UTF-8` | — |
| `INKSTONE_REDIS_HOST` / `PORT` | `redis` / `6379` | — |
| `INKSTONE_RABBITMQ_HOST` / `PORT` | `rabbitmq` / `5672` | — |
| `INKSTONE_LOG_DIR` | `/app/logs` | app-logs 卷，按天滚动保留 30 天 |
| `INKSTONE_FILE_ROOT` | `/data/files` | files 卷挂载点（`public/`、`private/`）；后端文件上传任务落地时读取（当前版本尚未使用） |
| `TZ` / `-Duser.timezone` | `Asia/Shanghai` | NFR-018 |
| `JAVA_OPTS` | `-Xms256m -Xmx512m -XX:+UseG1GC -XX:+ExitOnOutOfMemoryError …` | 主进程堆上限 512MB；容器上限仍为 1.5GB，其中上传处理子进程（同一时刻 1 个）另有 512MB 堆，不受此项控制（architecture.md 7.2、ADR-016）；见 `deploy/app/Dockerfile`。容器每次启动前执行 `rm -rf /tmp/*` 清空临时文件（`/tmp` 不是卷，7.5） |

局域网性能测量（architecture.md 6.2）：临时把 `INKSTONE_HTTP_BIND` 改为 `0.0.0.0` 后 `up -d nginx`，测量结束**立即**改回 `127.0.0.1` 并再次 `up -d nginx`。Windows 防火墙首次会提示放行。
> 注意：局域网客户端经 Docker Desktop 转发后，Nginx 看到的对端同样是受信的 Docker 网关，**其自带的 `X-Forwarded-For` 也会被采信**（可冒充任意客户端 IP）。局域网暴露期间不执行限流类、伪造 IP 类安全用例（如 TC-235），也不要在不受信的网络中开启。

## 4. 首次部署
命令均在**仓库根目录**的 PowerShell 中执行。

### 4.1 准备 env 文件
```powershell
copy deploy\.env.example deploy\.env.demo
notepad deploy\.env.demo      # 替换全部 <...> 占位值；INKSTONE_PUBLIC_BASE_URL 填穿透地址
```
test 环境同理复制为 `deploy\.env.test`，并把 `COMPOSE_PROJECT_NAME`、`INKSTONE_PROFILE`、`INKSTONE_DB_NAME`、`INKSTONE_RABBITMQ_VHOST` 改为 test 取值（见 3.1），填写 `INKSTONE_TEST_SUPPORT_TOKEN`。

### 4.2 构建后端 JAR 与前端静态包
镜像只复制本机构建产物，不在镜像内联网下载 Maven / npm 依赖（architecture.md 7.3）：
```powershell
cd backend; .\mvnw.cmd -DskipTests clean package; cd ..     # 输出 backend\target\inkstone.jar
cd frontend; npm ci; npm run build; cd ..                   # 输出 frontend\apps\{buyer,merchant,ops}\dist
```

### 4.3 构建镜像并启动
```powershell
docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml up -d --build
docker compose -p inkstone-demo ps
```
- 启动顺序：mysql / redis / rabbitmq 健康 → app（Flyway 迁移 + 种子，健康检查 `/actuator/health`）健康 → nginx 与 demo-assets。
- 首次启动（含 Flyway 建 51 张表与种子）本机实测约 25 秒完成；拉取基础镜像另计。
- `ps` 中 5 个常驻服务均为 `(healthy)`；demo-assets 执行完即退出（`docker compose -p inkstone-demo ps -a` 中为 `Exited (0)`）。

### 4.4 cpolar 隧道
按 `deploy/cpolar/README.md` 创建指向 `localhost:8088` 的隧道，把公网地址写入 `INKSTONE_PUBLIC_BASE_URL` 后执行 `docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml up -d app`。

### 4.5 切换 test / demo
同一时刻只运行一套。切换时先停当前环境（`down` 不带 `-v`，保留数据卷），再启动另一套：
```powershell
docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml down
docker compose -p inkstone-test --env-file deploy/.env.test -f deploy/docker-compose.yml up -d --build
```
- 数据卷以项目名为前缀（`inkstone-demo_*` / `inkstone-test_*`），切换不影响对方数据。
- 停止环境：`docker compose -p <项目名> --env-file deploy/.env.<环境> -f deploy/docker-compose.yml down`；**加 `-v` 会删除该环境的全部数据卷（数据库、文件、消息），不可恢复**，仅在需要彻底重建时使用。

## 5. 升级部署
1. **备份**：执行 `deploy/scripts/backup.ps1`（T-060 提供）。脚本就绪前手工备份数据库（先在容器内导出再复制出来，避免 PowerShell 重定向改变文件编码）：
   ```powershell
   docker compose -p inkstone-demo exec -T mysql sh -c 'mysqldump -uroot -p"$MYSQL_ROOT_PASSWORD" --single-transaction --routines --databases "$MYSQL_DATABASE" > /tmp/backup.sql'
   docker compose -p inkstone-demo cp mysql:/tmp/backup.sql D:\inkstone-backup\demo-<日期>.sql
   docker compose -p inkstone-demo exec -T mysql rm /tmp/backup.sql
   ```
2. **拉取新版本**：切到要发布的版本（tag）；修改 env 文件中的 `INKSTONE_VERSION` 为新版本号。
3. **构建**：按 4.2 构建 JAR 与静态包。
4. **迁移与重启**：`docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml up -d --build`。数据库迁移由 app 启动时 Flyway 自动执行（只前进）；迁移失败时 app 不会变为健康，`up` 报依赖服务不健康，此时查看 `logs app` 并按第 6 节回滚。
5. **验证**：按第 7 节检查；旧版本镜像（旧标签）保留，供回滚使用。

## 6. 回滚方案
- **应用回滚**（数据库无不兼容变更时）：把 env 文件的 `INKSTONE_VERSION` 改回上一版本号，执行 `docker compose -p <项目名> --env-file deploy/.env.<环境> -f deploy/docker-compose.yml up -d`（**不带 `--build`**，直接使用本机已有的旧标签镜像）。
- **数据库**：Flyway 迁移只前进，不提供自动回退。迁移脚本须保持向后兼容（先加列 / 表、后删），使上一版本应用可在新结构上运行；无法兼容时，用升级前的备份恢复（`restore.ps1`，T-060），再按上一条回滚应用。
- **文件与消息**：files 卷、rabbitmq-data 卷不随版本变化；Redis 无持久化，重启后自动重建。

## 7. 部署验证
| 检查项 | 命令 / 方法 | 预期结果 |
|---|---|---|
| 容器健康 | `docker compose -p inkstone-demo ps` | nginx、app、mysql、redis、rabbitmq 均为 `(healthy)` |
| 演示图片 | `docker compose -p inkstone-demo logs demo-assets` | `已安装 24 张演示图片…sha256 已按实际内容回填`，退出码 0 |
| 三端首页 | 浏览器访问 `http://localhost:8088/`、`/merchant/`、`/ops/` 及穿透地址 | 200，页面正常 |
| 接口 | `curl.exe -s http://localhost:8088/api/v1/<任一路径>` | 后端统一响应 JSON（含 `code`、`request_id`、`server_time`）；`request_id` 为 32 位小写十六进制（经 Nginx 时应用沿用 Nginx 的值） |
| 请求 ID 贯通 | 取上一步响应体的 `request_id`，按 8.3 在 Nginx 访问日志与应用日志中检索 | 两处日志各能检索到该请求，且三处 `request_id` 相同 |
| 安全头 | `curl.exe -sI http://localhost:8088/` 或浏览器开发者工具 Network → 响应头 | 含 `Content-Security-Policy`、`X-Content-Type-Options`、`Referrer-Policy` |
| 不暴露路径 | `curl.exe -s -o NUL -w "%{http_code}" http://localhost:8088/actuator/health`（`/swagger-ui.html`、`/v3/api-docs` 同） | 404 |
| 公开图片 | `http://localhost:8088/files/pub/demo/p101-1.jpg` | 200 `image/jpeg` |
| 上传超限 | Git Bash：`head -c 120000000 /dev/zero \| curl -s -i -X POST -H 'Content-Type: application/octet-stream' --data-binary @- http://localhost:8088/api/v1/merchant/files` | HTTP 413，`Content-Type: application/json`，响应体 `code=41301`、`message=文件过大`，带安全头 |
| 应用不可用 | `docker compose -p inkstone-demo stop app` 后 `curl.exe -s -i http://localhost:8088/api/v1/x`，验证后 `up -d` 恢复 | HTTP 503，响应体 `code=50301` |
| RabbitMQ | `http://localhost:15672`（env 中的 RabbitMQ 账号） | 只有本环境的虚拟主机 |

## 8. 日志与排障
### 8.1 日志位置
| 日志 | 查看方式 |
|---|---|
| Nginx 访问日志（JSON 行） | `docker compose -p inkstone-demo logs nginx --no-log-prefix` |
| 应用日志 | `docker compose -p inkstone-demo logs app`（控制台）；文件在 app-logs 卷 `/app/logs/inkstone.log`（`docker compose -p inkstone-demo exec app tail -n 200 /app/logs/inkstone.log`） |
| MySQL / Redis / RabbitMQ | `docker compose -p inkstone-demo logs <服务名>` |

### 8.2 Nginx JSON 访问日志与 NFR-002 提取
每个请求一行 JSON（architecture.md 6.3，PRE-10）：

```json
{"time":"2026-12-05T11:24:33+08:00","method":"GET","uri":"/api/v1/buyer/ws","status":404,"request_time":0.010,"upstream_response_time":"0.010","body_bytes_sent":168,"client_ip":"172.19.0.1","peer_ip":"172.19.0.1","xff":"","host":"localhost","user_agent":"curl/8.21.0","request_id":"5f0c3a9e2b7d41c8a1e6d0b4c9f27a13"}
```

| 字段 | 含义 |
|---|---|
| `time` | 请求完成时刻（北京时间） |
| `method`、`uri` | 方法与路径（不含查询串） |
| `status` | 状态码 |
| `request_time` | Nginx 总耗时（秒，含客户端传输） |
| `upstream_response_time` | **NFR-002 服务端处理时间**（秒，字符串；静态资源请求为空串） |
| `body_bytes_sent` | 响应体字节数 |
| `client_ip` | 经 real_ip 处理后的客户端 IP（即传给应用的 `X-Real-IP`） |
| `peer_ip` | 实际 TCP 对端（cpolar 本地客户端 / 本机请求均为 Docker 网关地址） |
| `xff` | 收到的原始 `X-Forwarded-For`（GQ-04、TC-235 排障用） |
| `host`、`user_agent` | 请求 Host 与 UA |
| `request_id` | Nginx 生成的请求 ID（32 位小写十六进制，T-006 起）；代理到应用的请求经 `X-Request-Id` 传给应用，与应用日志、响应体 `request_id` 相同；网关生成的 41301 / 50301 响应也用此值 |

提取压测期间的接口日志（architecture.md 8.1「性能统计」）：
```bash
# Git Bash（输出 UTF-8 无 BOM；Windows PowerShell 5.1 的 > 重定向会写成 UTF-16，不建议使用）
docker compose -p inkstone-test logs nginx --no-log-prefix --since 2026-12-05T10:00:00+08:00 | grep '"uri":"/api/v1/' > tests/perf/out/nginx-access.jsonl
```
按「方法 + 路径模板」统计 `upstream_response_time` 的 P95 由 `tests/perf` 脚本完成（测试工程师维护）。

### 8.3 按 request_id 关联日志
demo / test 环境中，Nginx 对 `/api/v1/` 的代理请求以 `proxy_set_header X-Request-Id $request_id` 覆盖客户端同名头；应用 `RequestIdFilter` 收到 32 位小写十六进制的 `X-Request-Id` 时沿用它（写入 MDC 与响应 `request_id`），否则自行生成（dev 直连时为 UUID）。因此同一请求在三处的 `request_id` 相同（architecture.md 6.3）：

| 位置 | 形式 |
|---|---|
| 响应体 | `"request_id":"<32 位十六进制>"`（用户反馈问题时请其提供，或从浏览器开发者工具中取得） |
| Nginx 访问日志 | JSON 行中的 `"request_id":"<同一值>"` |
| 应用日志 | 每行第 4 段方括号 `[<同一值>]`（格式：时间 级别 [线程] [request_id] [端] [账号 ID] 类 - 消息） |

```bash
# Git Bash；把 <RID> 换成响应体中的 request_id，<项目名> 为 inkstone-demo 或 inkstone-test
docker compose -p <项目名> logs nginx --no-log-prefix | grep '"request_id":"<RID>"'
docker compose -p <项目名> logs app --no-log-prefix | grep '<RID>'
# 应用日志文件（超出控制台保留范围时）
docker compose -p <项目名> exec app grep '<RID>' /app/logs/inkstone.log
```
- Nginx 日志中能检索到、应用日志中检索不到：请求未到达应用（网关生成的 413 / 503、静态资源或一律 404 的路径），按访问日志的 `status`、`upstream_response_time` 判断。
- 应用日志里的 `request_id` 是 UUID 格式（含 `-`）：请求未经过 Nginx（dev 直连），或 Nginx 配置未生效（检查 `snippets/proxy-app.conf` 是否被对应 location 引用、nginx 镜像是否已重建）。
- 测试报告或开发说明引用日志时，`client_ip`、`peer_ip`、`xff` 只保留 IP 前两段，不附 `user_agent`。

### 8.4 常见错误与处理
| 现象 | 原因 | 处理 |
|---|---|---|
| `up` 报 `required variable ... is missing` | env 文件缺少必填变量 | 对照 3.1 补齐 |
| 构建报 `backend/target/inkstone.jar: not found` 或 `dist: not found` | 未在本机构建 | 先执行 4.2 |
| `Bind for 127.0.0.1:8088 failed: port is already allocated` | 另一套环境仍在运行，或其他程序占用 8088 | `docker compose -p <另一项目> down`；或改 `INKSTONE_HTTP_PORT`（cpolar 隧道同步修改） |
| `dependency failed to start: container ... app ... is unhealthy` | 应用启动失败（数据库口令、迁移失败等） | `docker compose -p <项目名> logs app` 查看；口令与数据卷首次初始化时不一致见 3.1 提示 |
| demo-assets 退出码非 0 | 种子中有图片文件缺失，或数据库口令错误 | 查看 `logs demo-assets`；补齐 `deploy/demo-assets/public/demo/` 中的文件后重新 `up -d` |
| 接口返回 503 + `code=50301`（网关生成，`request_id` 为 32 位十六进制） | app 正在重启、不可用或响应超时 | `ps` 查看 app 状态；Nginx 通过 Docker DNS 动态解析 app，app 恢复后自动恢复，无需重启 Nginx |
| `docker inspect` 显示 app `OOMKilled=true` | 容器内存不足时系统先终止「上传处理子进程」（它把自己的 `oom_score_adj` 设为 1000），Docker 仍会把容器标记为 OOMKilled；这**不一定**表示应用被终止 | 结合容器状态与重启次数判断：`docker inspect -f '{{.State.Status}} {{.RestartCount}} {{.State.OOMKilled}}' <app 容器>`。状态为 `running`、`RestartCount` 未增加、健康检查正常时，只是子进程被结束，该次上传返回处理失败，应用无需处理；`RestartCount` 增加或状态为 `exited` 才是应用被终止，以应用日志中的退出码 137 或 `OutOfMemoryError` 为准（architecture.md 7.2）。若主进程堆持续不足，按 7.2 走设计澄清（容器 2GB、堆 1GB），不要自行调大 `-Xmx` |
| 穿透地址打不开 | cpolar 服务未运行、隧道未在线或地址已变化 | 见第 9 节与 `deploy/cpolar/README.md` |
| 健康详情 | `/actuator` 对外 404；需要时在容器内查看：`docker compose -p <项目名> exec app wget -q -O - http://127.0.0.1:8080/actuator/health` | — |

## 9. 穿透地址变化时的处理（architecture.md 7.4）
1. 在 cpolar 管理界面（`http://localhost:9200`）「在线隧道列表」取得新地址。
2. 修改 `deploy/.env.<环境>` 的 `INKSTONE_PUBLIC_BASE_URL`，执行 `docker compose -p <项目名> --env-file deploy/.env.<环境> -f deploy/docker-compose.yml up -d app`（只重建 app，约 30 秒）。
3. 支付宝沙箱无需改控制台配置（回调地址随每笔支付生成，未通知的支付由补查任务补齐）。
4. Windows 客户端修改 `%APPDATA%\inkstone-mall\config.json` 的 `server_url`，或以 `--server-url=<新地址>` 启动。
5. 三端会话 Cookie 绑定旧域名，需要重新登录。

## 10. 真实 IP 验证（GQ-04，演示机所有者执行）
目的：确认经穿透地址访问时，Nginx 取到的客户端 IP（`client_ip`，即传给应用的 `X-Real-IP`）是访问者的公网 IP，以及 cpolar 是否追加 `X-Forwarded-For`（PRE-10）。

1. 启动 demo（或 test）环境，cpolar 隧道在线，记下穿透地址。
2. 准备两台**不同网络**的设备，例如：手机关闭 Wi-Fi 用移动数据；另一台电脑 / 手机连家庭或公司宽带。在每台设备上先打开 `https://ip.cn`、`https://myip.ipip.net` 之类的查询页面，记下各自公网 IP。
3. 每台设备分别访问 `https://<穿透地址>/api/v1/gq04-check-<设备名>`（返回 404 JSON 属正常，只用于产生日志），再打开买家端首页。
4. 在演示机 PowerShell（仓库根目录）执行：
   ```powershell
   docker compose -p inkstone-demo logs nginx --no-log-prefix | Select-String 'gq04-check'
   ```
5. 对照每行的字段：
   - `xff`：cpolar 传来的 `X-Forwarded-For`。为空 → cpolar 未传递；非空 → 记录其内容（是否以设备公网 IP 结尾）。
   - `peer_ip`：应为 Docker 网关地址（如 `172.19.0.1`）。
   - `client_ip`：Nginx 最终采信的客户端 IP，也就是传给应用的 `X-Real-IP`。**与第 2 步记下的公网 IP 一致 → 取到真实 IP**；等于 `peer_ip` 或 cpolar 服务器地址 → 取不到。
6. **伪造验证（必做，TL-A12、TC-235 前置）**：在任一设备（不是演示机本机）执行 `curl -H "X-Forwarded-For: 1.2.3.4" https://<穿透地址>/api/v1/gq04-forge`，再用第 4 步的命令（把 `gq04-check` 换成 `gq04-forge`）查看日志：
   - `client_ip` 为该设备公网 IP（或 cpolar 地址）、`xff` 形如 `1.2.3.4, <设备公网 IP>` → 安全，cpolar 在末尾追加了真实来源；
   - **`client_ip` 等于 `1.2.3.4` → 不安全**：cpolar 没有追加真实来源（原样转发了客户端的 XFF），客户端可伪造 IP 绕过通用 IP 限流与导购每 IP 限流。
   - 第 5 步中 `xff` 为空（cpolar 不传 XFF）时，伪造请求的 `client_ip` 必然等于伪造值，同样属于不安全。
7. 应用侧：当前版本应用尚未记录 `X-Real-IP`（客户端 IP 解析器 `ClientIpResolver` 由 T-006 实现）。Nginx 已确认只向应用传 `X-Real-IP = client_ip`，因此本次以 Nginx 日志 `client_ip` 为准；T-006 合入后可在 `docker compose -p inkstone-demo logs app` 中复核限流日志里的 IP。
8. 把两台设备的公网 IP、日志行（可隐去 IP 后两段）、伪造验证结果和结论（取到 / 取不到；安全 / 不安全）交给项目经理记入开发说明。
9. **处置**：
   - **取不到真实 IP，但伪造验证安全**（`client_ip` 为 cpolar 地址或网关）：保持 Nginx 配置不变；在 test / demo 配置中把每 IP 导购上限设为与全站一致（T-055 实现限流时提供配置项），REQ-016-AC9 改在本机 / 局域网验收。
   - **cpolar 不追加 XFF（`xff` 为空），或原样转发客户端 XFF（伪造验证不安全）**：在 `deploy/nginx/conf.d/inkstone.conf` 中删除 `real_ip_header X-Forwarded-For;`（若 cpolar 用其他请求头携带真实来源且经实测不可伪造，改为该头），使 `client_ip` 退化为 Docker 网关地址、客户端伪造的头不再生效；重建 nginx（`up -d --build nginx`），重做第 6 步确认 `client_ip` 不再等于伪造值；再按上一条的兜底配置处理（每 IP 上限 = 全站，REQ-016-AC9 本机 / 局域网验收）。该修改须经补充代码评审后 T-003 才能标记「已完成」（CR-T-003）。

## 11. 常见问题
- **能否同时运行 test 与 demo？** 不能（都占用 8088，cpolar 只指向一处；Q-13）。如确需并行，需要第二个端口与第二条隧道，不在当前设计内。
- **`down` 会丢数据吗？** 不带 `-v` 不会：数据库、文件、消息都在命名卷中保留；Redis 不持久化，重启后由应用重建。
- **演示图片在哪里？** 源文件在 `deploy/demo-assets/public/demo/`，每次 `up` 由 demo-assets 复制到 files 卷并回填 `sys_file.sha256`，详见 `deploy/demo-assets/README.md`。
