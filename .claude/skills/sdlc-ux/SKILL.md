---
name: sdlc-ux
description: 企业开发流程 P2「交互设计」（可选）：交互设计师基于 PRD 产出交互说明和可点击的 HTML 低保真原型 → 产品经理做需求一致性检查 → 用户评审。PRD 通过后、项目有用户界面时使用；传 skip 可跳过本阶段。
argument-hint: "[skip]"
---

# P2 交互设计

参数：$ARGUMENTS

## 0. 门禁
- 读 `docs/project-status.md`，要求 P1「已通过」，否则提示先执行 `/sdlc-start` 并停止。
- 参数为 `skip`，或 PRD 的产品形态为纯 API / 无界面：P2 标记「已跳过」并写明原因，提交 `docs: 跳过交互设计阶段`，提示下一步 `/sdlc-design`，结束。
- P2 状态改为「进行中」。

## 1. 交互设计
调用 `ux-designer`（模式：交互设计），prompt 写明：今天日期；读取 `docs/01-requirements/PRD.md`、`docs/templates/ux-spec.md`；写入 `docs/02-ux/ux-spec.md`（V0.1）和 `docs/02-ux/prototype/`（入口 `index.html`）。
返回的待确认问题中需要用户决定的，用 AskUserQuestion 确认后，调用 `ux-designer`（模式：修订）更新。

## 2. 需求一致性检查
调用 `product-manager`（模式：覆盖度检查，检查对象为交互说明和原型）。
主会话把意见按 `docs/templates/review-record.md` 写入 `docs/02-ux/reviews/ux-review-v<版本>.md`。有「必须修改」项时调用 `ux-designer`（模式：修订）处理，并在评审记录填写处理结论。

## 3. 用户评审
- 告诉用户原型入口 `docs/02-ux/prototype/index.html`（可直接在浏览器打开；会话有内置浏览器时，直接打开给用户看）。
- 展示页面清单（编号｜名称｜关联需求）和关键交互决策。
- 用 AskUserQuestion 询问评审结论：**通过** / **修改后再审**（收集意见，回到第 1 步修订）/ **驳回**（记录原因，重新设计）。

## 4. 收尾
- 通过后：交互说明升为 V1.0、状态「已评审」；评审记录填写结论。
- 更新 `docs/project-status.md`：P2 = 已通过（日期、评审记录链接）、评审与决策记录。
- 提交：`docs: 交互设计 V1.0 评审通过`。
- 下一步：`/sdlc-design`。
