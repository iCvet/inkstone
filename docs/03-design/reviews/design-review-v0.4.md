# 评审记录 — 技术设计 V0.4（技术评审会）

| 项目 | 内容 |
|---|---|
| 评审类型 | 技术评审 |
| 评审对象 | docs/03-design/architecture.md V0.4、api.md V0.3 及 api/ 下 15 个分册（V0.1～V0.2）、database.md V0.4、schema.sql、seed.sql、coding-standards.md V0.3 |
| 评审日期 | 2026-11-27（终审 2026-11-28） |
| 参与角色 | 产品经理（需求覆盖度检查）、技术负责人甲（架构、编码规范、数据库）、技术负责人乙（接口设计）；处理：架构师（总体设计 + 接口包 A1 / A2 / A3） |
| 最终决策人 | 用户 |

> 说明：本记录于 2026-11-28 收尾时被项目经理的脚本误截断（只保留了文件头与评审结论，随 ef0c254 提交），同日依据原始评审意见与各架构师的修订报告重建。处理说明为修订报告的摘要；逐处修改以各文档修订记录为准。

## 检查结论摘要
- 产品经理：范围内验收标准基本都有落点；高风险业务规则（孤品锁定、支付与取消、CHG-002、售后与结算、监管、导购、脱敏）理解正确；用户决策全部落实；无范围蔓延。必须修改 2 条、建议 12 条。
- 技术负责人甲：设计成熟度高、可进入任务拆分；database.md 与 schema.sql 逐项比对无差异，seed.sql 与 schema 匹配、能支撑 G-1 演示前准备。必须修改 5 条、建议 10 条。
- 技术负责人乙：接口质量高；错误码无重号、预留码未改号；NFR-007 的 8 类数据越权均返回「不存在」；CHG-002 落地正确。必须修改 5 条、建议 15 条。
- 合计：必须修改 12 条（TL-A01 与 TL-B01 为同一问题），建议 37 条；全部采纳并已修订。

## 用户决策
| 日期 | 事项 | 决策 |
|---|---|---|
| 2026-11-27 | 同源三端安全风险（TL-A11） | 接受并缓解：CSP、各端 Cookie Path 收窄、Nginx 只代理必要路径、springdoc 仅 dev 开启；登记 RISK-04；迁移云主机或购买固定域名时再拆子域名 |
| 2026-11-27 | 模拟支付截止后点「成功」（TL-B06 / B07） | 按已到期拒绝，提示「支付时间已到」，与沙箱行为一致 |
| 2026-11-27 | 解除违规、解除冻结是否通知商家（PM-D05） | 发站内消息；PRD 修改走 CHG-003 |
| 2026-11-27 | 游客会话归入提前到 Sprint 1B（PM-D14） | 不改 PRD，看板与 P4 任务注明「按 GQ-01 提前实现，验收仍按 REQ-016-AC4」 |
| 2026-11-27 | 导购来源兜底（PM-D03） | 只附得分最高的 1～2 条，留痕标记，评测与抽检按「未引用」统计 |
| 2026-11-28 | 种子数据 D-Q1～D-Q3 | 按推荐：时点快照由测试重放生成；9 条知识条目占位以「已发布」放入并注明待运营核实；演示图片由 T-001 准备占位图 |

## 评审意见
处理人：总 = 总体设计架构师（框架文件），A1 / A2 / A3 = 对应接口包架构师。

| 编号 | 提出角色 | 位置 | 问题描述 | 级别 | 建议改法 | 处理结论 | 处理说明 |
|---|---|---|---|---|---|---|---|
| TL-A01 / TL-B01 | 技术负责人 | architecture 5.1、payment 6.1、coding-standards 5-4 | 支付结果处理先锁支付单再锁订单，与取消 / 发起支付的「订单 → 支付单」顺序相反，并发时死锁 | 必须修改 | 定全局加锁顺序；支付结果处理先无锁读订单 ID 再按序加锁；补并发必测场景 | 已采纳（已修订） | 总：coding-standards 5-4 / 8.3、architecture 3.8 / 5.1 写入全局顺序「令牌 → 买家 → 订单 → 支付单 → 售后单 → 结算记录 → 商品 / SKU」。A2：trade.md 1.2.7；payment.md 6.1 改为无锁读订单 ID → 锁订单 → 锁支付单 → 查重 → 判定 → 插入，API-231 / 237、6.3、API-201、settlement API-303 同步 |
| TL-A02 | 技术负责人 | architecture 3.5 / 5.3、database 4.0 / 4.52、coding-standards 5-10 | 扫描器「批量 SKIP LOCKED + 逐条独立事务」自相矛盾 | 必须修改 | 无锁取 ID → 每条独立事务 SKIP LOCKED 复核 → 外部调用放事务外 | 已采纳（已修订） | 总：按建议改写 architecture 3.5 / 5.3、database 4.0 规则 8 / 4.52、coding-standards 5-10 |
| TL-A03 | 技术负责人 | architecture 3.2、settlement 第 6 节 | 生命周期监听由下层实现，违反依赖方向；方法名不一致 | 必须修改 | 暂停 / 恢复自动确认由 aftersale 直接调用下层；监听只由 settlement 实现 | 已采纳（已修订） | 总：architecture 3.2 改为 aftersale 直接调用 fulfillment，`AftersaleLifecycleListener` 只由 settlement 实现，方法名统一为 onEnteredActive / onLeftActive / onRefundSucceeded |
| TL-A04 | 技术负责人 | database 4.37 / 5.10、schema、payment 6.1 | 支付通知去重流程两处相反，`DUPLICATE` 无法落库 | 必须修改 | 统一为加锁 → 查重 → 判定 → 按结果插入 | 已采纳（已修订） | 总：database 4.37 / 5.10 与 schema CHECK 删除 `DUPLICATE`。A2：payment 6.1 重复通知只记日志不落库 |
| TL-A05 | 技术负责人 | coding-standards 5-11 / 6-9、database 1.4 | `DATETIME(0)` 对毫秒四舍五入进位 | 必须修改 | Clock 截断到秒 | 已采纳（已修订） | 总：采用注入的 Clock 截断到秒，写入 coding-standards 5-11 / 6-9、database 1.4 |
| TL-B02 | 技术负责人 | trade API-202、fulfillment 自动确认 | 「有进行中售后」在锁外判断，锁内不复核 | 必须修改 | 条件更新加暂停条件或锁内复核 | 已采纳（已修订） | A2：API-202 与自动确认扫描的条件更新加 `auto_confirm_paused_at IS NULL`，0 行时按锁内复核返回 18010 / 18413 / 18409；写明并发集成测试场景。总：coding-standards 8.3 补必测场景 |
| TL-B03 | 技术负责人 | system API-397～403 | 测试辅助接口部分未鉴权，经穿透公网可达 | 必须修改 | 全部 `/test-support/**` 校验令牌，不符返回 404 | 已采纳（已修订） | A1：system.md 第 1 节通用规则，API-397～403 全部校验 `X-Test-Support-Token`（须等于 `INKSTONE_TEST_SUPPORT_TOKEN`，未配置时全部拒绝），不符返回 HTTP 404 无响应体，错误码写法统一。总：api.md 1.2、architecture 6.6 同步 |
| TL-B04 | 技术负责人 | 多个分册与 database / schema | 接口字段与列名同义不同名；`apply_seq` 不存在 | 必须修改 | 统一方向，处理 `apply_seq` | 已采纳（已修订） | 项目经理定口径：接口字段一律与列名同名。总：api.md 1.4、coding-standards 第 2 节、database 4.0 规则 12；`apply_seq` 不落库按 `order_item_id` 计数派生。A1 / A2 / A3：各分册逐表对照改名（如 `cs_hours`、`buyer_remark`、`invalid_at`、`settle_base_amount`、`reject_reason`、`is_photo_pledged`、`knowledge_entry_id` 等） |
| TL-B05 | 技术负责人 | supervise API-358～361、trade 4.2 / 4.4 | 运营端订单详情另起结构、与 `OrderDetail` 不一致 | 必须修改 | 复用 A2 结构 | 已采纳（已修订） | A2：trade.md 4.4 写明 OPS 视图字段清单。A3：API-359 返回 `OrderDetail`（OPS 视图）+ `aftersale_details`；API-358 = `OrderSummary` + 附加字段；API-360 = `LogisticsTrace`；API-361 = `AftersaleSummary` + `is_refund_exception` |
| PM-D01 | 产品经理 | guide / cs / message / supervise | 4 个分册缺「验收标准 → 承载」对照表 | 必须修改 | 每个分册补对照表 | 已采纳（已修订） | A3：guide.md 第 8 节（REQ-014、016～023，76 条）、cs.md 第 7 节、supervise.md 第 7 节（REQ-042-AC1～AC8）、message.md 第 7 节（REQ-043、045 等） |
| PM-D02 | 产品经理 | guide 6.6 / 6.7、architecture 3.6 | 导购验收依赖的固定表述未登记 | 必须修改 | 登记固定表述清单并纳入版本锁定 | 已采纳（已修订） | A3：guide.md 6.8 新增 FS-01～FS-41，按服务端固定回复 / 服务端插入 / 服务端标记 / 提示词固定句四种方式逐条对应 AC，清单变化须新建提示词版本 |
| TL-A06 | 技术负责人 | architecture 3.5 / 3.8 / 3.9.2、ADR-015 | outbox 投递器持锁方式不清 | 建议 | 租约方式 | 已采纳（已修订） | 总：architecture 3.5 / 3.9.2 / 5.5、ADR-015、coding-standards 5-15 改为租约投递 |
| TL-A07 | 技术负责人 | database 4.39 / 6、architecture 3.9 | TK 生成时机不统一 | 建议 | 插入 `pay_refund` 时生成 | 已采纳（已修订） | 总：`channel_refund_no` 改 NOT NULL，插入时生成、重试沿用。A2：模拟渠道与沙箱均以 TK 幂等 |
| TL-A08 | 技术负责人 | architecture 3.8、coding-standards 5-3 | 标准品扣库存不校验在售 | 建议 | 条件带在售状态 | 已采纳（已修订） | 总：coding-standards 5-3、architecture 3.8。A2：扣减带 `p.status='ON_SALE'` 与价格条件 |
| TL-A09 | 技术负责人 | database 8.1、seed.sql、API-397 | `INSERT IGNORE` 静默跳过 CHECK 违规；重置方式未定义 | 建议 | 改写法；明确重置步骤 | 已采纳（已修订） | 总：seed.sql 全部改为 `INSERT … ON DUPLICATE KEY UPDATE id = id`，database 8.1 补种子集成测试。A1：API-397 写明 7 步重置 |
| TL-A10 | 技术负责人 | architecture 8.1 / 第 4 节、coding-standards 第 10 节 | T-001 命令不能直接执行 | 建议 | 按意见修正 | 已采纳（已修订） | 总：architecture 8.1、coding-standards 第 10 节（Boot 4 starter 名、Testcontainers 坐标）修正 |
| TL-A11 | 技术负责人 | architecture 6.1、api.md 1.2、deploy/nginx | 同源三端风险未登记 | 建议 | CSP、Cookie Path、代理白名单、登记风险 | 已采纳（已修订） | 用户已决策接受并缓解。总：architecture 6.1、RISK-04、api.md 1.2 / 1.3（WebSocket 端点改到各端 API 前缀下）。A1：account.md Set-Cookie Path 收窄。A3：message.md 端点同步 |
| TL-A12 | 技术负责人 | guide 1.6、architecture 13.5 | 客户端 IP 取值规则不具体 | 建议 | `set_real_ip_from` + 只信 X-Real-IP | 已采纳（已修订） | 总：architecture 6.1。A3：guide.md 同步 |
| TL-A13 | 技术负责人 | architecture 3.2 / 3.3、coding-standards 3.1 | common 鉴权拦截器缺端口 | 建议 | `SessionResolver` | 已采纳（已修订） | 总：architecture 3.2、coding-standards 3.1 |
| TL-A14 | 技术负责人 | architecture 3.5、database 4.35 | 沙箱补查过于频繁 | 建议 | 退避 + `next_query_at` | 已采纳（已修订） | 总：`pay_payment.next_query_at` 及索引，architecture 3.5 |
| TL-A15 | 技术负责人 | 多处 | 过期表述 | 建议 | 更正 | 已采纳（已修订） | 总：依据版本、文件头、`is_ever_ordered` 注释等更正 |
| TL-B06 / B07 | 技术负责人 | payment API-232、19410 | 模拟支付截止后仍可成功；文案不符 | 建议 | 截止后拒绝，「支付时间已到」 | 已采纳（已修订） | 用户已决策。A2：API-232 在 now ≥ 最早 `pay_deadline` 时返回 19410。总：api.md 2.4 文案 |
| TL-B08 | 技术负责人 | trade API-201、fulfillment API-254、aftersale API-274 | CLOSED 套用语义不符的专用码 | 建议 | 用 MM409 | 已采纳（已修订） | A2：分别改为 18409 / 18409 / 21409 |
| TL-B09 | 技术负责人 | aftersale API-271 / 282、api.md 1.9 | 先锁后校验归属等顺序问题 | 建议 | 调整顺序 | 已采纳（已修订） | A2：API-271 改为参数 → 幂等 → 无锁归属 → 锁内读状态 → 业务校验；API-282 凭证校验后移。总：api.md 1.8 / 1.9、coding-standards 6-1 |
| TL-B10 | 技术负责人 | aftersale API-279 | `return_address_id` 自相矛盾 | 建议 | 可选，缺省默认，无默认 21015 | 已采纳（已修订） | A2：按建议修改 |
| TL-B11 | 技术负责人 | guide 1.3、API-142 | 流卡住后重试失效；同会话并发多流 | 建议 | 超时视为失败；单流 | 已采纳（已修订） | 总：`gd_session.streaming_answer_id` 与扫描清理（超时口径 P-13 + 30 秒）。A3：受理时条件占位，占不上返回 40902 |
| TL-B12 | 技术负责人 | cs API-174 / 184 | 幂等判断晚于业务校验 | 建议 | 前移 | 已采纳（已修订） | A3：改为参数 → 归属 → 幂等 → 业务校验 → 写入 |
| TL-B13 | 技术负责人 | api.md 2.1 等 | 不存在类错误码口径不一 | 建议 | 总纲写明 | 已采纳（已修订） | 总：api.md 2.1 写明口径。A1 / A2 / A3 各自核对（A3 新增 15401、15402） |
| TL-B14 | 技术负责人 | api.md 1.5、guide / cs | 游标分页未写入总纲 | 建议 | 增加游标分页 | 已采纳（已修订） | 总：api.md 1.5。A3：统一 `before_message_id` / `after_message_id` / `limit` |
| TL-B15 | 技术负责人 | 全部分册 | 类型、店铺对象、主键写法不统一 | 建议 | JSON 类型名、ShopBrief、`<资源>_id` | 已采纳（已修订） | 总：api.md 1.4 定义 `ShopBrief` 与 `object（结构名）` / `array（元素类型）` 写法。A1 / A2 / A3 各分册统一 |
| TL-B16 | 技术负责人 | settlement API-302、database 5.17 | `SETTLEMENT_HOLD` 说法不一 | 建议 | 二选一 | 已采纳（已修订） | A2：派生显示、不写日志。总：database 5.17 注明不落库 |
| TL-B17 | 技术负责人 | catalog API-042、trade API-197 | 注释不符；`shop_notes` 未校验 | 建议 | 修正、补校验 | 已采纳（已修订） | A1：API-042 注释改正。A2：`shop_notes[].shop_id` 不属于令牌返回 40001 |
| TL-B18 | 技术负责人 | account API-001 | 忘记密码给未注册号码发短信 | 建议 | 直接返回 10012 | 已采纳（已修订） | A1：按建议修改 |
| TL-B19 | 技术负责人 | api.md 2.1 与各分册 | 422 / 409 划分不统一 | 建议 | 补判定口径 | 已采纳（已修订） | 总：api.md 2.1。A1：12012 改为 422（不改号）；A2 / A3 核对无变化 |
| TL-B20 | 技术负责人 | 多处 | 整洁问题 | 建议 | 一并修正 | 已采纳（已修订） | 总 / A1 / A2 / A3 各自修正本方文件 |
| PM-D03 | 产品经理 | architecture 3.6、guide 6.7 | 来源兜底问题 | 建议 | 1～2 条 + 标记 | 已采纳（已修订） | 用户已决策。总：`gd_message.is_source_fallback`、architecture 3.6。A3：guide 1.7 / 6.5、API-152 / 153 |
| PM-D04 | 产品经理 | architecture 3.6 | 历史回答原文进入主模型 | 建议 | 只保留摘要 | 已采纳（已修订） | 总：architecture 3.6。A3：guide 1.7 |
| PM-D05 | 产品经理 | supervise API-353 / 357、message 5.5 / 5.6 | 解除违规、解除冻结不发消息 | 建议 | 补事件与消息 | 已采纳（已修订） | 用户已决策发消息。总：database 5.14 / 5.19、schema。A3：API-353 / 357 发布 `product.violation_lifted` / `shop.unfrozen`，message 5.5 / 5.6 载荷与模板。PRD 修改走 CHG-003 |
| PM-D06 | 产品经理 | trade 第 7 节 | 覆盖表漏 REQ-009-AC2 / AC3 / AC6 | 建议 | 补行 | 已采纳（已修订） | A2：已补 |
| PM-D07 | 产品经理 | trade API-197 | 改价窗口按旧价成单 | 建议 | 条件带价格 | 已采纳（已修订） | A2：锁定与扣减条件带 `price = expected_price`，不一致返回 18004 |
| PM-D08 | 产品经理 | guide 1.6 / 2.1 | 15501 两种含义矛盾 | 建议 | 分开写 | 已采纳（已修订） | A3：guide 2.1 分流前 / 流内 |
| PM-D09 | 产品经理 | guide、supervise | 过期表述 | 建议 | 更正 | 已采纳（已修订） | A3：已改为结论与当前版本 |
| PM-D10 | 产品经理 | guide 1.4 / 6.7 | 商品对比无回答形态 | 建议 | 增加形态 | 已采纳（已修订） | A3：6.7 新增「商品对比（S2）」形态 |
| PM-D11 | 产品经理 | guide 6.7 | 送礼追问无状态控制 | 建议 | 记录追问次数 | 已采纳（已修订） | 总：`gd_session.recommend_followup_count`。A3：达 2 轮或买家拒答强制推荐 |
| PM-D12 | 产品经理 | architecture ADR-010 | REQ-044 规则 5、7 无落点 | 建议 | 补充 | 已采纳（已修订） | 总：ADR-010 补充 |
| PM-D13 | 产品经理 | message 5.6 | 售后桌面通知与 PG-063 不一致 | 建议 | 对齐 | 已采纳（已修订） | A3：改为「{商品名}（{售后单号}，{时刻}）」 |
| PM-D14 | 产品经理 | PRD REQ-016 规则 8 | API-144 提前到 1B | 建议 | 不改 PRD | 已采纳 | 用户已决策；项目经理在看板登记 |

## 修订后版本
architecture.md V0.5、api.md V0.4、database.md V0.5、coding-standards.md V0.4、api/ 下 15 个分册 V0.2～V0.4；终审通过后统一升为 V1.0。

## 评审结论
- **结论**：通过（用户终审，2026-11-28）。12 条必须修改项与 37 条建议全部采纳并已修订。设计定稿：architecture.md、api.md 及 api/ 下 15 个分册、database.md、coding-standards.md 升为 V1.0，状态「已评审」；schema.sql、seed.sql 与 database.md V1.0 一致。
- **决策人意见**：通过；种子数据 D-Q1～D-Q3 按推荐执行。
- **遗留事项**：
  1. CHG-003：PRD REQ-043 规则 1 商家站内消息补「解除违规、解除冻结」（设计已按此承载）。
  2. schema.sql / seed.sql 尚未在真实 MySQL 8.4 上执行，T-001 工程初始化时验证（需先安装 Docker Desktop）。
  3. NFR-019 备案证明：截取网信办备案公告中通义千问条目（Q-02），T-001 前完成。
