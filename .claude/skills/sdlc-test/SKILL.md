---
name: sdlc-test
description: 企业开发流程 P6「测试」：提测 → 测试工程师在 develop 最新代码上执行用例、编写自动化测试、登记缺陷、出具测试报告；缺陷修复后做回归测试；满足准出标准后由用户确认测试通过。迭代开发完成后、或缺陷修复后回归时使用。
argument-hint: "[留空 = 当前迭代全量测试 | regression = 回归测试]"
---

# P6 测试

参数：$ARGUMENTS

## 0. 门禁（提测）
- 读 `docs/project-status.md` 和 `docs/04-plan/tasks.md`。
- 全量测试：当前迭代任务必须全部「已完成」。有未完成任务时列出来，询问用户是否仍要提测；用户坚持则在看板「风险与问题」登记。
- `regression`：`docs/06-test/bugs.md` 中必须有「已修复」状态的缺陷，否则提示没有需要回归的缺陷。
- `git checkout develop`，工作区必须干净。
- 本迭代「P6 测试」改为「进行中」。
- 测试轮次 = `docs/06-test/reports/` 下本迭代已有报告数 + 1。

## 1. 测试执行
调用 `qa-engineer`（模式：测试执行，或 `regression` 时为回归测试），prompt 写明：
- 今天日期、迭代号、测试轮次、当前 develop 的 commit（`git rev-parse --short HEAD`）
- 读取：`docs/06-test/test-cases.md`、PRD、`docs/03-design/api.md`、architecture.md 的「本地开发约定」、CLAUDE.md「项目概况」、README
- 写入：`tests/` 下的自动化测试、test-cases.md 本轮结果列、bugs.md、`docs/06-test/reports/test-report-s<迭代>-r<轮次>.md`
- 返回：执行统计、新增缺陷列表、缺陷关闭 / 重开情况、测试结论

测试工程师报告环境无法搭建等阻塞问题时：判断是否属于工程问题（如启动脚本缺失），是则新建缺陷或任务交给开发修复，告诉用户后停止本轮。

## 2. 提交测试产物
在 develop 上提交：`test: Sprint <N> 第 <M> 轮测试`（包含 tests/ 下的自动化测试和 docs/06-test/ 的更新）。

## 3. 结果处理
向用户展示：执行统计表、缺陷统计（按严重程度）、新增缺陷列表、准出标准对照、测试结论、报告链接。
- **不满足准出标准**：看板「P6 测试」保持「进行中」。建议 `/sdlc-dev bugs` 修复后再 `/sdlc-test regression`。
- **满足准出标准**（CLAUDE.md「流程配置」）且测试结论为「准予发布」：用 AskUserQuestion 请用户确认 **测试通过** / **继续测试**（说明还要测什么）。
- 只剩「一般 / 轻微」缺陷但未满足通过率等标准时，用户可以选择**带缺陷发布**：在看板「风险与问题」登记，并要求这些缺陷写进发布说明的「已知问题」。

## 4. 收尾
- 测试通过后：看板本迭代「P6 测试」= 已通过；评审与决策记录补一行。
- 提交：`docs: Sprint <N> 测试通过`。
- 下一步：`/sdlc-release <版本号>`。
