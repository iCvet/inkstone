---
name: sdlc-design
description: 企业开发流程 P3「技术设计」：确认技术选型 → 架构师产出概要设计、数据库设计（含 DDL）、接口设计和编码规范 → 技术评审会（产品经理查需求覆盖、技术负责人查可实现性）→ 用户终审。PRD 评审通过后、开始写代码前使用。
argument-hint: "[可选：技术栈偏好，如 Java 17 + Spring Boot 3 + MySQL 8 + Vue 3]"
---

# P3 技术设计

用户的技术栈偏好：$ARGUMENTS

## 0. 门禁
- 读 `docs/project-status.md`：P1 必须「已通过」。
- P2 必须「已通过」或「已跳过」。P2 为「未开始」时：PRD 有用户界面 → 用 AskUserQuestion 问用户先做交互设计（`/sdlc-ux`）还是跳过；纯 API → 直接标记跳过。
- P3 状态改为「进行中」。

## 1. 技术选型确认
- 上面给出了技术栈偏好时直接采用，未覆盖的部分交给架构师推荐。
- 否则用 AskUserQuestion 问一轮（最多 4 题，每题都提供「由架构师推荐」选项并放在第一个）：
  1. 后端语言与框架（结合用户熟悉的技术给出 2–3 个主流选项）
  2. 数据库
  3. 前端技术（PRD 有界面时）
  4. 部署方式（本机 Docker Compose / 云服务器 / 暂不考虑）
- 用户的选择是架构师必须遵守的硬约束。

## 2. 架构师设计
调用 `architect`（模式：技术设计），prompt 写明：今天日期；技术选型约束；读取 `docs/01-requirements/PRD.md`、`docs/01-requirements/interview-notes.md`、`docs/02-ux/ux-spec.md`（如存在）以及 `docs/templates/` 下的 architecture、database、api、coding-standards 模板；写入 `docs/03-design/` 下 architecture.md、database.md、schema.sql、api.md、coding-standards.md，版本 V0.1。
返回的待确认问题中需要用户决定的（尤其是影响成本或复杂度的取舍），用 AskUserQuestion 确认后调用 `architect`（模式：处理评审意见）更新。

## 3. 技术评审会
**并行**调用（只提意见，不改文档）：
- `product-manager`（模式：覆盖度检查，检查对象为 `docs/03-design/` 全部文档）：每条 REQ 和验收标准是否都有设计落点，业务规则是否被正确理解。
- `tech-lead`（模式：技术评审）：可实现性、可拆分性、表设计、接口一致性、安全、过度设计、文档间一致性。

主会话汇总意见，按 `docs/templates/review-record.md` 写入 `docs/03-design/reviews/design-review-v<版本>.md`。
调用 `architect`（模式：处理评审意见）处理全部「必须修改」项，在评审记录填写处理结论。

## 4. 用户终审
向用户展示：技术栈表、架构概要（模块划分）、数据库表清单、接口数量与分组、关键设计决策与取舍、风险，以及 5 个设计文件的链接。用 AskUserQuestion 询问评审结论：
- **通过** → 5 个文件升为 V1.0、状态「已评审」；评审记录填写结论
- **修改后再审** → 收集意见，回到第 2 步（模式：处理评审意见）
- **驳回** → 记录原因，必要时回到第 1 步重新选型

## 5. 收尾
- 更新 `docs/project-status.md`：P3 = 已通过（日期、评审记录链接）、评审与决策记录。
- 在 `CLAUDE.md`「项目概况」填写技术栈，以及 architecture.md「本地开发约定」中的常用命令（注明「T-001 完成后核实」）。
- 提交：`docs: 技术设计 V1.0 评审通过`。
- 下一步：`/sdlc-plan`（可先 `/clear`）。
