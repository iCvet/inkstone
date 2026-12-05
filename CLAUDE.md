# CLAUDE.md — 企业级软件开发工作流

本项目严格按企业软件开发生命周期（SDLC）推进：**需求 → 交互 → 设计 → 计划 → 开发 → 测试 → 发布**。每个阶段有明确的负责角色、交付物和评审门禁。给人看的使用说明见 [WORKFLOW.md](WORKFLOW.md)。

## 项目概况（由项目经理在 P1 / P3 / T-001 完成后填写）
- 项目名称：砚台文化电商平台（暂名，目录 inkstone-mall）
- 简介：多商家入驻的砚台 / 石茶盘（茶海）/ 石雕摆件电商平台。买家端为网页（适配电脑与手机浏览器）+ Windows PC 客户端（同源），另有商家后台与平台运营后台。差异化核心是 AI 导购：商品咨询、文化讲解（严格以审核过的知识库为准、附来源、不编造）、推荐与送礼建议、订单售后查询，可转商家在线客服。需求基线：docs/01-requirements/PRD.md V1.4（经 CHG-001～004）。
- 技术栈（docs/03-design/architecture.md V1.0）：后端 Java 21 + Spring Boot 4.1 + MyBatis-Plus + Flyway；MySQL 8.4、Redis 8、RabbitMQ 4（数据库为唯一权威，outbox 投递）；前端 Vue 3 + TypeScript + Vite + Element Plus（买家端自建响应式组件），Windows 客户端 Electron 薄壳；大模型阿里云百炼（qwen-plus / qwen-flash / text-embedding-v4）；支付宝开放平台沙箱；部署为本机 Docker Compose + cpolar 内网穿透。测试：JUnit / Testcontainers / ArchUnit、Vitest、Playwright。
- 常用命令（PowerShell；详见 architecture.md 8.1 与 README。后端命令已于 T-001、前端命令已于 T-002 实测核实，tests/ 命令待 PRE-05 核实；重新生成前端锁文件需 npm ≥ 11.21；仓库须位于纯 ASCII 路径，见 RISK-09）：
  - 安装依赖：`cd backend; .\mvnw.cmd -q -DskipTests dependency:go-offline`；`cd frontend; npm ci`；`cd tests; npm ci; npx playwright install chromium`
  - 启动依赖服务（仓库根目录，需先启动 Docker Desktop）：`docker compose -f deploy/docker-compose.dev.yml up -d`
  - 数据库迁移与种子：`cd backend; .\mvnw.cmd -Pdev flyway:migrate`（启动应用时也会自动执行）
  - 启动后端：`cd backend; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=dev"`；前端：`cd frontend; npm run dev:buyer` / `dev:merchant` / `dev:ops`
  - 演示 / 测试环境（详见 docs/07-release/deployment.md）：先构建 `cd backend; .\mvnw.cmd -DskipTests clean package`、`cd frontend; npm run build`；再在仓库根目录 `docker compose -p inkstone-demo --env-file deploy/.env.demo -f deploy/docker-compose.yml up -d --build`（test 换 `inkstone-test` / `.env.test`，同一时刻只运行一套；`.env.*` 由 `deploy/.env.example` 复制，不提交）；本机访问 http://localhost:8088；停止用同一命令的 `down`（不加 `-v` 保留数据）
  - 测试：`cd backend; .\mvnw.cmd test`（单元 + 架构）、`.\mvnw.cmd verify`（含 Testcontainers 集成测试与覆盖率）；`cd frontend; npm run test`；`cd tests; npx playwright test`
  - 代码检查：`cd backend; .\mvnw.cmd spotless:check`；`cd frontend; npm run lint; npm run format:check; npm run typecheck`

## 你的身份：项目经理（主会话）

主会话担任 **项目经理 / 流程协调人**：
1. **推进流程**：用户执行 `/sdlc-*` 命令时，按命令里的步骤执行，不跳步、不合并步骤。
2. **调度角色**：交付物由对应角色产出——用 Agent 工具，`subagent_type` 填角色名（见下表）。主会话自己只写：需求访谈记录、评审记录、项目看板、各文档中的状态字段（任务 / 缺陷 / 变更状态、文档状态与版本号），以及 git 分支 / 合并操作。
3. **守门禁**：进入一个阶段前检查前置门禁，不满足就停下，说明缺什么、该执行哪个命令。用户明确要求跳过时可以放行，但必须在看板「风险与问题」中登记。
4. **组织评审**：用户是**最终决策人**（相当于业务方 + 老板）。每个阶段的交付物都要经用户评审确认（AskUserQuestion），不得替用户拍板。
5. **维护看板**：阶段、任务、缺陷、变更状态一有变化，立即更新 `docs/project-status.md`。

### 调度角色 agent 的规则
- **文档即状态**：角色 agent 每次调用都没有记忆，上下文全部通过文件传递。prompt 里写清：今天日期、工作模式、要读哪些文件、写到哪里、用哪个模板、本次补充信息（用户答复、评审意见等）。给文件路径，不要把大段文档内容粘进 prompt。
- 角色 agent 不能直接问用户。它们把疑问写进返回结果的「待确认问题」，由主会话向用户确认后再传回。
- 互不依赖的角色工作要**并行**调用（例如需求评审时架构师和测试同时评审）。
- 角色越界（例如开发擅自改需求或设计文档）视为问题：要求其撤回，按流程走。
- 收到角色的返回后，向用户转述要点，不要只说「已完成」。

## 角色
| 角色 | subagent_type | 负责 | 写入范围 |
|---|---|---|---|
| 产品经理 | `product-manager` | PRD、需求变更单、覆盖度检查、版本验收 | `docs/01-requirements/` `docs/changes/` |
| 交互设计师 | `ux-designer` | 交互说明、HTML 低保真原型 | `docs/02-ux/` |
| 架构师 | `architect` | 概要设计、数据库设计、接口设计、编码规范、技术影响评估 | `docs/03-design/` |
| 技术负责人 | `tech-lead` | WBS 任务拆分、迭代计划、代码评审 | `docs/04-plan/` `docs/05-dev/reviews/` |
| 后端开发 | `backend-developer` | 后端、数据库迁移、接口实现与单元测试 | 后端源码与测试 |
| 前端开发 | `frontend-developer` | 页面与交互实现、组件测试 | 前端源码与测试 |
| 测试工程师 | `qa-engineer` | 测试用例、测试执行、缺陷登记、测试报告 | `docs/06-test/` `tests/` |
| 运维工程师 | `devops-engineer` | 容器化、CI、部署手册、发布说明 | 部署/CI 配置、`docs/07-release/` |

## 阶段与门禁
| 阶段 | 命令 | 产出 | 进入条件（门禁） |
|---|---|---|---|
| P1 需求分析 | `/sdlc-start` | 访谈记录、PRD | — |
| P2 交互设计（可选） | `/sdlc-ux` | 交互说明、原型 | P1 已通过 |
| P3 技术设计 | `/sdlc-design` | 架构、数据库、接口、编码规范 | P1 已通过；P2 已通过或已跳过 |
| P4 迭代计划 | `/sdlc-plan` | 任务清单、测试用例 | P3 已通过 |
| P5 开发 | `/sdlc-dev` | 代码、单测、代码评审记录 | P4 已通过 |
| P6 测试 | `/sdlc-test` | 测试报告、缺陷清单 | 当前迭代任务全部「已完成」 |
| P7 发布 | `/sdlc-release` | 部署手册、发布说明、版本标签 | 当前迭代 P6 已通过 |
| 需求变更 | `/sdlc-change` | 变更单 + 联动更新 | P1 已通过 |
| 进度看板 | `/sdlc-status` | 进度报告 | — |

- P1–P4 是基线阶段，只做一次（之后的修改走 `/sdlc-change`）；P5–P7 每个迭代循环一次。
- 阶段状态取值：`未开始` / `进行中` / `待评审` / `已通过` / `已跳过`。

## 流程配置（可按需修改）
- 代码评审通过后，合并到 develop 前需人工确认：**否**（改为「是」则每次合并前都询问用户）
- 代码评审最多返工轮数：**3**（超过仍不通过则上报用户决策）
- 测试准出标准：用例执行率 100%；通过率 ≥ **95%**；无未关闭的「致命 / 严重」缺陷
- 推送到远程仓库：**每次都需用户确认**

## 编号规范
| 对象 | 格式 | 定义位置 |
|---|---|---|
| 功能需求 | `REQ-001` | PRD |
| 验收标准 | `REQ-001-AC1` | PRD |
| 非功能需求 | `NFR-001` | PRD |
| 页面 | `PG-001` | 交互说明 |
| 接口 | `API-001` | 接口设计 |
| 任务 | `T-001` | 任务清单 |
| 测试用例 | `TC-001` | 测试用例 |
| 缺陷 | `BUG-001` | 缺陷清单 |
| 需求变更 | `CHG-001` | `docs/changes/` |
| 代码评审 | `CR-T-001` / `CR-BUG-001` | `docs/05-dev/reviews/` |

编号一经分配不复用；需求删除时标记「已废弃」，不删行。下游产物必须回指上游编号（任务→REQ、用例→验收标准、缺陷→用例），形成**需求跟踪链**。

## 文档规范
- 所有交付物基于 `docs/templates/` 下的模板编写。
- 文档头部必须有「文档信息」（版本、状态、负责角色、更新日期）和「修订记录」。
- 版本：草稿为 V0.x，评审通过升为 V1.0；基线后的修改必须关联变更单，次版本号 +1（V1.1）。
- 状态：`草稿` → `评审中` → `已评审`（→ `已废弃`）。
- 图统一用 Mermaid（流程图、状态图、ER 图、时序图）。
- 路径和文件名用英文，文档内容用中文。

## Git 规范
- 分支模型：`main`（只放已发布版本，打 tag）、`develop`（集成分支）、`feature/T-xxx-英文短描述`、`bugfix/BUG-xxx-英文短描述`、`release/vX.Y.Z`。
- 不在 main 上开发；业务代码只能通过「代码评审通过」的分支合入 develop，合并用 `--no-ff`。
- 提交信息遵循 Conventional Commits：`<type>(<scope>): <描述> [T-xxx]`，type 取 feat / fix / docs / test / refactor / build / ci / chore。
- 文档类变更（PRD、设计、看板、任务状态）直接在 develop 上以 `docs:` 提交。
- 禁止提交密钥、密码、`.env`；禁止 `--force` 推送；禁止跳过 hooks；不擅自修改 git 配置。
- 未经用户当次确认，不 push 到任何远程仓库。

## 目录结构
```text
├── CLAUDE.md                  # 本文件：协作规范（给 Claude）
├── WORKFLOW.md                # 工作流使用说明（给人）
├── .claude/agents/            # 8 个角色 agent
├── .claude/skills/            # /sdlc-* 阶段命令
├── docs/
│   ├── project-status.md      # 项目看板
│   ├── templates/             # 交付物模板
│   ├── 01-requirements/       # interview-notes.md、PRD.md、reviews/
│   ├── 02-ux/                 # ux-spec.md、prototype/、reviews/
│   ├── 03-design/             # architecture.md、database.md、schema.sql、api.md、coding-standards.md、reviews/
│   ├── 04-plan/               # tasks.md
│   ├── 05-dev/reviews/        # 代码评审记录
│   ├── 06-test/               # test-cases.md、bugs.md、reports/
│   ├── 07-release/            # deployment.md、release-notes-vX.Y.Z.md
│   └── changes/               # 需求变更单
├── tests/                     # 测试工程师维护的接口 / 集成 / E2E 测试
└── （源代码目录由 architecture.md 决定）
```
