---
name: sdlc-release
description: 企业开发流程 P7「发布」：确认发布信息 → 创建 release 分支 → 运维工程师完成版本号、容器化、CI、部署手册和发布说明并做本地验证 → 产品经理版本验收 → 用户确认发布 → 合并 main、打版本标签、回合 develop。测试通过后发布版本时使用。
argument-hint: "[版本号，如 1.0.0]"
---

# P7 发布

版本号：$ARGUMENTS

## 0. 门禁
- 读 `docs/project-status.md`：当前迭代「P6 测试」必须「已通过」。
- `git checkout develop`，工作区必须干净。
- 版本号为空时按语义化版本给出建议：首次发布 1.0.0；之后新增功能升次版本号，只有修复升修订号。在第 1 步一起确认。

## 1. 确认发布信息
用 AskUserQuestion 问一轮：
1. 版本号（给出建议值）
2. 代码托管平台：Gitee / GitHub / 暂不托管（决定 CI 配置格式）
3. 部署目标：本机 Docker Compose / 云服务器（只出部署手册）/ 暂不部署
4. 发布后是否推送远程：推送 main、develop 和 tag / 不推送

## 2. 创建 release 分支
`git checkout -b release/vX.Y.Z`。看板本迭代「P7 发布」改为「进行中」。

## 3. 发布准备
调用 `devops-engineer`（模式：发布准备），prompt 写明：今天日期、版本号、托管平台、部署目标、当前分支；读取 architecture.md（部署架构）、CLAUDE.md、README、tasks.md、bugs.md、最新测试报告、`docs/templates/deployment.md` 和 `release-notes.md`；上一个版本标签（`git describe --tags --abbrev=0`，没有就从头开始）。
返回中有阻塞问题时：停下告诉用户；需要改业务代码的，按 `/sdlc-dev` 流程以缺陷形式修复后再继续。

## 4. 产品验收（UAT）
调用 `product-manager`（模式：版本验收）：读取 PRD、tasks.md、最新测试报告、bugs.md、`docs/07-release/release-notes-vX.Y.Z.md`；填写发布说明中的「产品验收结论」小节。
主会话在 release 分支上提交：`docs: vX.Y.Z 产品验收`。

## 5. 用户确认发布
展示：版本内容（新增功能、修复缺陷）、测试结论、已知问题、发布验证结果、产品验收结论、发布说明链接。
用 AskUserQuestion 询问：**确认发布** / **暂缓**（记录原因；release 分支保留，问题修复后重新执行本命令）。

## 6. 发布
确认后：
1. 在发布说明「发布审批」小节写入决策人（用户）、日期、结论，提交。
2. `git checkout main` → `git merge --no-ff release/vX.Y.Z -m "release: vX.Y.Z"`
3. `git tag -a vX.Y.Z -m "vX.Y.Z"`
4. `git checkout develop` → `git merge --no-ff release/vX.Y.Z -m "merge: release vX.Y.Z 回合 develop"`
5. `git branch -d release/vX.Y.Z`
6. 第 1 步选择了推送时：`git remote -v` 检查远程。有远程 → 列出即将执行的 push 命令，**再次向用户确认后**执行（不使用 `--force`）。没有远程 → 告诉用户如何添加（如 `git remote add origin <仓库地址>`），由用户提供地址，不要猜测。

## 7. 收尾
- 看板：本迭代「P7 发布」= 已完成、版本列填写；「当前版本」更新；版本发布记录补一行；评审与决策记录补一行。
- PRD 功能清单「状态」列：本版本验收通过的需求改为「已发布 vX.Y.Z」（状态字段，主会话直接更新）。
- 在 develop 上提交：`docs: vX.Y.Z 发布完成`。
- 下一步：还有迭代 → `/sdlc-plan`；有新需求 → `/sdlc-change`。
