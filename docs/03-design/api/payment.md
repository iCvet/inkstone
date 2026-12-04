# 接口分册 G08 — 支付与退款异常（payment）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.2 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A2） |
| 依据 | PRD V1.4（CHG-004：REQ-046-AC6 回归清单与等价操作、REQ-027 规则 2 与 AC6 前置、NFR-010 衡量方式）；PRD V1.2（REQ-027 规则 5～7、REQ-028、REQ-029 规则 3、REQ-035 规则 6～7、REQ-046；4.2.1、4.2.9）、交互说明 V1.1（buyer-trade.md PG-012～PG-014、PG-021；ops.md PG-233、0.4.2；ux-spec 5.7.2、5.7.3）、api.md、architecture.md（3.4、3.5、3.8、3.9、5.1、5.3、5.4、5.5）、database.md（4.35～4.39、5.10、5.19、第 6 节）、技术评审记录 design-review-v0.4、设计澄清 PRE-10（test-cases.md 9.2 B 类 TF-Q03 / TF-Q04 / TF-Q05(2)） |
| 更新日期 | 2026-12-03 |

> 本册是 api.md 第 4 节 G08 的分册，遵守 api.md 第 1、2 节及 trade.md 1.2「A2 共用约定」。编号段 API-230～API-249，本版使用 API-230～API-237，API-238～API-249 保留。`refund.requested` 事件载荷由本册定义（4.4）。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿：19xxx 错误码；8 个接口（收银台、发起支付、模拟支付结果、支付结果查询、支付宝沙箱异步通知、退款异常列表 / 详情 / 重新发起）；共享结构（支付信息、异常款项退回、退款记录、`refund.requested` 载荷）；支付结果统一处理（验签、幂等、乱序与退回原因判定）、取消前确认、退款执行与补偿；测试辅助需求 | 架构师 | — |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：第 7 节测试辅助需求分配为 system.md API-401 / API-402；交接中退款补偿索引改为 `pay_refund(status, next_check_at)`（与 database.md 4.39 一致）；模拟通道的通道侧状态已登记于 architecture.md 3.9.1；API-235～237 由 aftersale 模块实现（architecture.md 3.3） | 架构师 | — |
| V0.3 | 2026-11-27 | 处理技术评审意见：(1) 6.1 支付结果统一处理改为「无锁读订单 ID → 按 ID 升序锁订单 → 锁支付单 → 查重 → 判定 → 按最终结果插入 `pay_notify`」，重复通知不落库（`DUPLICATE` 已删除），与全局加锁顺序一致（TL-A01 / TL-B01、TL-A04）；API-231、API-237、6.3 的加锁顺序同步核对；(2) API-232 在 now ≥ 最早 `pay_deadline` 时拒绝「模拟支付成功」，19410 文案改为「支付时间已到」（TL-B06 / B07，用户决策）；(3) 渠道退款单号 `TK` 在插入 `pay_refund` 时生成，同一业务单据的重试沿用首次的 TK，模拟渠道也以 TK 幂等（TL-A07）；`refund.requested.channel_refund_no` 恒不为空；(4) 字段与列名同名：`fail_reason` → `failure_reason`、`invalidated_at` → `invalid_at`（TL-B04）；`ShopBrief`、JSON 类型名（TL-B15）；(5) 幂等键位置前移到参数校验之后（TL-B09 / 总纲）；退回单不存在的 40401 用法按总纲口径说明（TL-B13）；整洁问题（TL-B20） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | 设计澄清 PRE-10：(1) 第 7 节模拟通道开关补 `mock_create_mode`（`UNAVAILABLE` → API-231 返回 19501，TF-Q03）；(2) 6.1 第 2a 步写明统一处理向调用方返回「重复」结果，API-401 响应 `handle_result=DUPLICATE`（仅响应取值，不落库，TF-Q04）；(3) 新增 7.1「沙箱渠道的故障构造与豁免」（TF-Q05(2)）；不改接口契约与表结构 | 架构师 | 设计澄清 PRE-10 |
| V1.2 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；不改接口契约与表结构）项 12：(1) 7.1 新增「REQ-046-AC6 回归清单 27 条 → 沙箱执行 / 豁免」逐条对照表：沙箱执行 17 条（16 条非故障类 + REQ-028-AC4 两入口判重的等价构造）、可选执行 1 条（REQ-029-AC4）、豁免 9 条（由模拟渠道结果代表），并写明 REQ-028-AC1「页面地址不变、弹层在收银台内」在沙箱下不适用；(2) API-231 第 5 步与 7.1 补 `time_expire` 约束：沙箱适配器按「真实当前时间 +（最早 `pay_deadline` − `Clock.now()`）」换算，使 test profile 推进时钟（system.md API-404）后支付宝侧的过期时刻与平台剩余时长一致；沙箱回归期间不建议推进时钟；(3) API-231 关联需求补 REQ-027-AC6（CHG-004 修改前置）、REQ-046-AC6；第 8 节覆盖检查 REQ-046-AC6 指向 7.1 对照表 | 架构师 | CHG-004 |

---

## 1. 本组约定
| 接口 | 实现模块 | 说明 |
|---|---|---|
| API-230～API-234 | payment | 订单状态读写经 trade service（payment → trade） |
| API-235～API-237 退款异常 | **aftersale** | 列表同时包含售后退款（`as_aftersale`）与异常款项退回（`pay_return_back`），需要读写上层的售后单，故由 aftersale 模块实现（读 `pay_*` 属于 architecture.md 3.2 允许的「下层表 JOIN」；退回单的重新发起调用 payment service） |

- **渠道**：`MOCK`（模拟支付，1A 起）、`ALIPAY_SANDBOX`（支付宝沙箱，S4；按配置 `inkstone.payment.channels.*.enabled` 启用，运营后台不提供开关，A-32）。前端展示名「模拟支付」「支付宝（沙箱）」。
- **有效支付单**：一个订单同一时刻最多一个 `PENDING` 支付单（REQ-028 规则 12）。每次发起支付都生成新的支付单，同时把涉及订单的旧 `PENDING` 支付单置 `INVALID` 并在通道侧关闭。合并支付 = 一个支付单覆盖多个订单（`pay_payment_order`）；任一订单取消时整张支付单失效（REQ-027 规则 7）。
- **回调地址**：`notify_url = INKSTONE_PUBLIC_BASE_URL + /api/v1/callbacks/payments/alipay-sandbox`；`return_url = INKSTONE_PUBLIC_BASE_URL + /pay/result?pay_no={pay_no}`（买家端 PG-013 路由），逐笔生成（api.md 1.2）。
- **密钥**：支付宝沙箱应用私钥与支付宝公钥只从环境变量 / 挂载文件读取，不出现在任何响应与日志中（REQ-046 规则 7）。

---

## 2. 本组错误码（19xxx）
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 19003 | 422 | 部分订单当前不可支付，请刷新后重试 | 合并支付（多个订单）时任一订单已支付 / 已取消 / 已到期；`data.items[]`：`{order_no, status, problem: PAID / CANCELLED / EXPIRED}` |
| 19404 | 404 | 支付单不存在 | 支付单不存在或不属于当前买家（NFR-007） |
| 19409 | 409 | 该记录已被处理 | 退款异常重新发起时记录已不在失败状态（他人已重新发起，PG-233） |
| 19410 | 409 | 支付时间已到 | 发起支付、或提交「模拟支付成功」时 now ≥ 订单（合并支付为最早一笔）的 `pay_deadline`（REQ-028 规则 10，NFR-018 截止时刻起按已到期处理；用户 2026-11-27 决策：与沙箱 `time_expire` 行为一致）；前端随即刷新收银台，按实际状态显示「正在确认支付结果」/「订单已超时取消」/「订单已支付」 |
| 19413 | 409 | 支付单已失效，请重新发起支付 | 对非 `PENDING` 的支付单提交模拟支付结果（已被新支付单替代、订单已取消） |
| 19501 | 503 | 支付通道暂不可用，请稍后重试 | 模拟支付通道不可用（REQ-028 规则 9） |
| 19502 | 503 | 该支付方式暂不可用，请选择其他支付方式 | 支付宝沙箱下单失败或超时（REQ-046 异常与边界、AC4） |

引用：18404 订单不存在、18411 订单已支付、18412 订单已取消（trade.md，同一问题一个码）；21404（aftersale.md）；40001、40401、40902 等（api.md 2.2）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-230 | GET | `/api/v1/buyer/payments/cashier` | 收银台信息 | 买家（本人订单） | REQ-028 规则 1、2、10；REQ-027 规则 2；REQ-046 规则 2 | PG-012 | 1A（合并 S2，沙箱 S4） |
| API-231 | POST | `/api/v1/buyer/payments` | 发起支付（含合并支付） | 买家（本人订单） | REQ-028 规则 3、9、12；REQ-027 规则 2、7；REQ-046 规则 3 | PG-012、PG-020（合并支付）、PG-021（去支付） | 1A（合并 S2，沙箱 S4） |
| API-232 | POST | `/api/v1/buyer/payments/{pay_no}/mock-result` | 模拟支付结果（成功 / 失败） | 买家（本人支付单） | REQ-028 规则 3～5 | PG-012-L1 | 1A |
| API-233 | GET | `/api/v1/buyer/payments/{pay_no}` | 支付结果查询（含沙箱「确认中」） | 买家（本人支付单） | REQ-028 规则 4；REQ-046 规则 3 | PG-013、PG-014 回跳 | 1A（确认中 S4） |
| API-234 | POST | `/api/v1/callbacks/payments/alipay-sandbox` | 支付宝沙箱异步通知 | 支付通道（验签） | REQ-046 规则 1、4；REQ-028 规则 4、6～8 | — | S4 |
| API-235 | GET | `/api/v1/ops/refund-exceptions` | 退款异常列表 | 运营 | REQ-035 规则 7；REQ-028 规则 11；REQ-046 规则 5 | PG-233 | 1A（售后退款 S2，沙箱 S4） |
| API-236 | GET | `/api/v1/ops/refund-exceptions/{biz_no}` | 退款异常详情 | 运营 | 同上 | PG-233-L1 | 同上 |
| API-237 | POST | `/api/v1/ops/refund-exceptions/{biz_no}/retry` | 重新发起退款 / 退回 | 运营 | REQ-035 规则 7（AC4）；REQ-028 规则 11（AC8）；4.2.9 | PG-233、PG-233-L1 | 同上 |

模拟通道的「测试工具发送支付通知」等测试辅助能力已分配为 system.md API-401、API-402（需求见第 7 节）。

---

## 4. 共享结构

### 4.1 支付信息 `PaymentBrief`（订单详情 `payment` 字段）
| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `channel` | string | 全部 | `MOCK` / `ALIPAY_SANDBOX`（「模拟支付」/「支付宝（沙箱）」，REQ-046-AC1） |
| `paid_at` | string | 全部 | 支付时间 |
| `pay_no` | string | 商家、运营 | 使订单入账的支付单号 |
| `channel_trade_no` | string | 运营 | 渠道交易号 |

### 4.2 异常款项退回 `ReturnBackBrief`（订单详情 `return_backs[]`、PG-020 卡片简写）
| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `reason` | string | 全部 | `ORDER_CANCELLED` / `PAYMENT_INVALID` / `DUPLICATE_PAYMENT` / `AMOUNT_MISMATCH`（database.md 5.10）；买家端文案按 ux-spec 5.7.3 由前端映射 |
| `amount` | string | 全部 | 退回金额 = 该笔到账全额 |
| `buyer_status` | string | 全部 | `RETURNING`（退回中或退回失败，买家端不区分）/ `RETURNED` |
| `channel` | string | 全部 | 原路退回渠道（提示附「原路退回至「模拟支付」」） |
| `returned_at` | string \| null | 全部 | 退回成功时间 |
| `return_no` | string | 运营 | 退回单号 `TH…`（买家端不显示单号） |
| `status` | string | 运营 | `RETURNING` / `RETURNED` / `FAILED` |
| `pay_no` | string | 运营 | 到账的支付单号 |

合并支付单的退回单关联多个订单，**每个订单的详情都返回该条**（ux-spec 5.7.3）；「支付单已失效后到账」且订单仍为待支付时，页面依据订单状态追加「本订单仍待支付…」与「去支付」。

### 4.3 退款记录 `RefundRecord`（售后详情、退款异常详情）
每次发起（含运营重新发起）一条，对应 `pay_refund` 一行。

| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `amount` | string | 全部 | 退款金额 |
| `channel` | string | 全部 | 原支付渠道（「模拟支付（原路退回）」/「支付宝（沙箱）（原路退回）」，ux-spec 5.7.2） |
| `status` | string | 全部 | `PROCESSING` / `SUCCEEDED` / `FAILED`（database.md 5.10）；买家端 `FAILED` 显示「退款异常 · 退款暂未成功，平台正在处理，无需您操作」 |
| `requested_at` | string | 全部 | 发起时间 |
| `completed_at` | string \| null | 全部 | 成功 / 失败时间（退款时间） |
| `channel_refund_no` | string | 全部 | `TK…`（插入退款请求时生成，同一单据重试沿用）；买家端标签「退款单号」，商家 / 运营端「渠道退款单号」 |
| `initiator_type` | string | 商家、运营 | `SYSTEM` / `OPS` |
| `failure_reason` | string \| null | 运营 | 渠道返回的失败原因 |

### 4.4 事件载荷 `refund.requested`
**生产方**：aftersale（售后进入「退款中」：商家同意仅退款、P-04 到期自动同意仅退款、商家确认收到退货、P-06 到期自动确认；运营重新发起退款）、payment（异常款项退回单生成；运营重新发起退回）。**消费方**：payment 退款执行消费者（队列 `inkstone.refund`）。事件信封见 architecture.md 3.9.2，`aggregate_type` = `AFTERSALE` / `RETURN_BACK`。

| 字段 | 类型 | 说明 |
|---|---|---|
| `refund_id` | integer | `pay_refund.id`（本次退款请求；消费者以它为准读取最新状态） |
| `biz_type` | string | `AFTERSALE` / `RETURN_BACK`（database.md 5.10） |
| `biz_id` | integer | 售后单 ID / 退回单 ID |
| `biz_no` | string | `SH…` / `TH…`（日志与排查用） |
| `pay_no` | string | 原支付单号（原路退回的依据，REQ-046 规则 5、6） |
| `channel` | string | 原支付渠道；关闭沙箱后已用沙箱支付的订单仍为 `ALIPAY_SANDBOX`（REQ-046-AC5） |
| `channel_trade_no` | string | 原渠道交易号 |
| `amount` | string | 本次退款金额 |
| `channel_refund_no` | string | 渠道退款单号 `TK…`：**插入 `pay_refund` 时由平台生成**（TL-A07），作为退款请求号传给渠道（模拟渠道、沙箱都以它幂等）；同一业务单据的重试沿用首次的 TK |
| `attempt_no` | integer | 该业务单据第几次发起（1 起） |
| `initiator_type` | string | `SYSTEM` / `OPS` |

示例：
```json
{"event_id":"6f1c…","event_type":"refund.requested","occurred_at":"2026-11-29T10:05:33+08:00","aggregate_type":"AFTERSALE","aggregate_id":7002,"payload":{"refund_id":3101,"biz_type":"AFTERSALE","biz_id":7002,"biz_no":"SH2026112509300001","pay_no":"ZF2026112114353901","channel":"MOCK","channel_trade_no":"MOCK2026112114354001","amount":"6800.00","channel_refund_no":"TK2026112910053301","attempt_no":1,"initiator_type":"SYSTEM"}}
```
消费幂等：只处理 `pay_refund.status = PROCESSING` 的请求，重复投递直接确认（第 6.3 节）。

---

## 5. 接口详情

### API-230 收银台信息
- **方法与路径**：`GET /api/v1/buyer/payments/cashier`
- **说明**：收银台按订单号集合展示：1 个订单为单笔支付，多个为合并支付（购物车拆单后，或从「我的订单」勾选）。已支付的订单再次进入时返回 `PAID`，前端跳转订单详情（REQ-028 异常与边界）。
- **关联需求**：REQ-028 规则 1、2、10（AC5）；REQ-027 规则 2、7（AC1）；REQ-046 规则 2（AC3）；REQ-010 规则 8
- **关联页面**：PG-012
- **权限**：买家（本人订单）
- **请求参数**：`order_nos`（query，string，必填：逗号分隔的订单号，1–20 个，去重，每个 16 位数字）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `cashier_state` | string | `PAYABLE`（可支付）/ `PAY_CONFIRMING`（已到截止时刻、系统正在向通道确认，按钮不可用，PM-B07）/ `PAID`（全部已支付）/ `TIMEOUT_CANCELLED`（单笔，超时取消）/ `CANCELLED`（单笔，其他原因取消）/ `MERGE_INVALID`（多笔中有不可支付的订单：「本次合并支付已失效」） |
  | `orders` | array | `[{order_no, shop: ShopBrief, item_summary, payable_amount, pay_deadline, status, cancel_reason}]`；`item_summary` 为首件商品名 +「等 N 件」 |
  | `invalid_order_nos` | array（string） | `MERGE_INVALID` 时不可支付的订单号（页面说明哪笔已取消） |
  | `total_amount` | string | 应付合计（合并支付为各订单之和，REQ-027-AC1） |
  | `pay_deadline` | string | 单笔为该订单截止；合并为最早一笔的截止（PG-012） |
  | `channels` | array | 已启用渠道 `[{channel: "MOCK"}, {channel: "ALIPAY_SANDBOX"}]`，按此顺序；未启用沙箱时只有 `MOCK`（REQ-046-AC3） |
  | `is_sandbox_enabled` | boolean | 决定演示提示文案（REQ-028 规则 1、REQ-046 规则 2） |

- **判定规则**：单笔：`PENDING_PAYMENT` 且 now < `pay_deadline` → `PAYABLE`；`PENDING_PAYMENT` 且 now ≥ `pay_deadline` → `PAY_CONFIRMING`；已支付各状态 → `PAID`；`CANCELLED` 且原因 `SYSTEM_PAY_TIMEOUT` → `TIMEOUT_CANCELLED`；其他 `CANCELLED` → `CANCELLED`。多笔：全部已支付 → `PAID`；任一不是 `PENDING_PAYMENT` → `MERGE_INVALID`；否则按最早截止判定 `PAYABLE` / `PAY_CONFIRMING`。
- **响应示例**（G-1 第 5 步）：
  ```json
  {"code":0,"message":"ok","data":{"cashier_state":"PAYABLE","orders":[{"order_no":"2026112114351201","shop":{"shop_id":1,"shop_name":"墨石斋"},"item_summary":"端溪麻子坑 蝠寿双全随形砚","payable_amount":"6800.00","pay_deadline":"2026-11-21T15:05:12+08:00","status":"PENDING_PAYMENT","cancel_reason":null}],"invalid_order_nos":[],"total_amount":"6800.00","pay_deadline":"2026-11-21T15:05:12+08:00","channels":[{"channel":"MOCK"}],"is_sandbox_enabled":false},"request_id":"…","server_time":"2026-11-21T14:35:13+08:00"}
  ```
- **副作用**：无
- **错误码**：40001、18404（任一订单不属于当前买家或不存在，整体返回，不泄露其他订单）

### API-231 发起支付
- **方法与路径**：`POST /api/v1/buyer/payments`
- **说明**：买家在收银台点击支付方式即调用（不另设「立即支付」按钮，ux-spec 4.2）。每次调用生成新的支付单，涉及订单的旧 `PENDING` 支付单随即失效并在通道侧关闭（REQ-028 规则 12）。单笔订单从「我的订单」单独支付时，它所在的仍有效的合并支付单失效，合并中的其他订单保持待支付（REQ-027 异常与边界）。
- **关联需求**：REQ-028 规则 3、9、12（AC1、AC9 页面部分）；REQ-027 规则 2、7（AC4、AC6；PRD V1.4 规则 2 与 AC6 前置按「选择支付方式时生成合并支付单」，CHG-004，与本接口一致）；REQ-046 规则 2、3（AC1、AC4、AC6 沙箱回归，7.1）；REQ-042-AC7
- **关联页面**：PG-012（单笔 / 合并）、PG-020「合并支付」、PG-021「去支付」
- **权限**：买家（本人订单）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `Idempotency-Key` | header | string | 是 | UUID | 前端每次点击支付方式生成一个（api.md 1.8） |
  | `order_nos` | body | array（string） | 是 | 1–20 个，去重，16 位数字 | 订单号；多个即合并支付 |
  | `channel` | body | string | 是 | 白名单：**当前已启用**的渠道（`MOCK`，启用沙箱时另有 `ALIPAY_SANDBOX`）；否则 40001 | 支付方式 |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `pay_no` | string | 新支付单号 `ZF…`（PG-012-L1 显示） |
  | `channel` | string | — |
  | `amount` | string | 应付金额（各订单之和） |
  | `order_nos` | array（string） | 覆盖的订单 |
  | `action` | object | `{type: "MOCK_DIALOG"}`：收银台内弹出 PG-012-L1，地址不变（REQ-028-AC1）；`{type: "REDIRECT", redirect_url}`：跳转支付宝沙箱收银页 PG-014（REQ-046 规则 3） |

- **响应示例**：
  ```json
  {"code":0,"message":"ok","data":{"pay_no":"ZF2026112114353901","channel":"MOCK","amount":"6800.00","order_nos":["2026112114351201"],"action":{"type":"MOCK_DIALOG"}},"request_id":"…","server_time":"2026-11-21T14:35:39+08:00"}
  ```
- **校验顺序**：
  1. 参数（含渠道白名单、`Idempotency-Key` 格式）。
  2. 幂等键（trade.md 1.2.1）：同键返回首次结果；处理中 40902。
  3. 归属：任一订单不属于当前买家 → 18404。
  4. 订单状态（单笔返回专用码；多笔返回 19003 并列出问题订单）：已支付 → 18411；已取消 → 18412；now ≥ `pay_deadline` → 19410。
  5. **外部调用（事务外）**：先生成支付单号，调用通道 `create`（模拟通道为本地处理；沙箱通道生成签名的收银页地址，`time_expire` 设为订单截止时刻中最早者，避免截止后仍能付款；**换算口径**（CHG-004）：`time_expire` = 真实当前时间 +（最早 `pay_deadline` − `Clock.now()`），生产 / 演示环境二者相同，test profile 推进时钟（system.md API-404）后支付宝侧过期时刻仍与平台剩余时长一致）。失败 / 超时（5 秒）→ `MOCK` 返回 19501、`ALIPAY_SANDBOX` 返回 19502；**此时旧支付单仍有效、未写入任何数据**。
  6. 事务（加锁顺序按 trade.md 1.2.7：订单 → 支付单）：按订单 ID 升序锁订单（`FOR UPDATE`），复核仍为 `PENDING_PAYMENT` 且未到期（不满足 → 返回第 4 步对应的码，并对第 5 步已创建的通道交易尽力 `close`）→ 按支付单 ID 升序锁涉及订单的全部 `PENDING` 支付单并置 `INVALID`（`invalid_at`）→ 插入新支付单（`PENDING`，金额 = 各订单应付之和）与 `pay_payment_order`。
  7. 事务提交后对被置为 `INVALID` 的支付单调用通道 `close`（失败只记日志；之后若仍到账，按第 6.1 节转异常款项退回）。
- **幂等**：`Idempotency-Key`（同键 10 分钟内返回同一支付单）；不同键视为新的支付意图，生成新支付单并使旧单失效（REQ-028 规则 12）。Redis 不可用时，重复请求最多再生成一张支付单并使前一张失效，任一时刻有效支付单仍只有一张，不会重复扣款入账。
- **副作用**：支付单失效与生成；无事件；无推送。
- **错误码**：40001、40902、18404、18411、18412、19003、19410、19501、19502

### API-232 模拟支付结果
- **方法与路径**：`POST /api/v1/buyer/payments/{pay_no}/mock-result`
- **说明**：PG-012-L1 的「模拟支付成功」「模拟支付失败」。成功时由模拟通道生成**与真实通知同结构**的支付成功通知，进入第 6.1 节统一处理入口（与沙箱回调、主动查询相同），保证 Sprint 4 换成沙箱时流程不变（REQ-046-AC6）。
- **关联需求**：REQ-028 规则 3～5（AC1、AC2）；REQ-010 规则 4（AC4）
- **关联页面**：PG-012-L1 → PG-013
- **权限**：买家（本人支付单）
- **请求参数**：`pay_no`（path）；`result`（body，必填，`SUCCESS` / `FAILED`）
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `pay_no` | string | — |
  | `pay_status` | string | `PAID` / `FAILED` / `INVALID`（成功通知被判为需要退回时，见下） |
  | `order_nos` | array（string） | 覆盖的订单（成功后前端进入 PG-013） |
  | `paid_at` | string \| null | — |

- **校验顺序**：参数 → 归属（19404）→ 渠道必须为 `MOCK`（否则 19404，不暴露其他渠道单据）→ 支付单状态：`PAID` 且本次为 `SUCCESS` → 直接返回已支付结果（重复点击）；`INVALID` / `FAILED` → 19413 → 本次为 `SUCCESS` 且 now ≥ 所覆盖订单中最早的 `pay_deadline` → **19410「支付时间已到」**，不生成通知、订单与支付单不变（TL-B06 / B07，用户决策：与沙箱到期后无法付款一致；`FAILED` 不受此限）→ 处理。
- **处理**：`SUCCESS`：模拟通道把该支付单标为通道侧已付款，生成渠道交易号（`MOCK` + 16 位数字）与通知，调用第 6.1 节统一处理。正常情况下结果为入账（订单 → 待发货、孤品 → 已售出）。若与超时取消同时发生而被判为需要退回，返回 `pay_status=INVALID`，前端刷新订单（订单详情显示退回提示）。`FAILED`：支付单 → `FAILED`（终态），订单保持待支付、倒计时继续（REQ-028 规则 5、AC2），前端关闭弹层并提示「支付失败，请重试」。
- **幂等**：支付单状态条件更新；统一处理按「渠道 + 渠道交易号」去重。
- **副作用**：见第 6.1 节（`order.paid` 事件、或异常款项退回单与 `refund.requested`）。
- **错误码**：40001、19404、19410、19413

### API-233 支付结果查询
- **方法与路径**：`GET /api/v1/buyer/payments/{pay_no}`
- **说明**：PG-013 支付结果页（含合并支付）。沙箱付款后回跳时平台可能尚未收到通知：页面按 `status=PENDING` 显示「支付结果确认中」，每 2 秒轮询本接口（`sync=true`），最长 60 秒，确认后自动更新为「支付成功」或「支付失败」，买家无需刷新（REQ-046 规则 3）。
- **关联需求**：REQ-028 规则 4（AC1）；REQ-027 规则 5（AC2）；REQ-046 规则 3（AC1）
- **关联页面**：PG-013、PG-014 回跳
- **权限**：买家（本人支付单）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `pay_no` | path | string | 是 | `ZF` + 16 位数字 | — |
  | `sync` | query | boolean | 否 | 默认 false | true 且支付单为 `PENDING`、渠道为沙箱时，向通道主动 `query`（同一支付单 3 秒内最多一次，Redis 计时，不可用时进程内计时）；查到已付款按第 6.1 节处理后再返回 |

- **响应字段**：`pay_no`、`channel`、`status`（`PENDING` / `PAID` / `FAILED` / `INVALID`）、`amount`、`paid_at`、`orders`（`[{order_no, shop, item_summary, payable_amount, status}]`）、`return_back`（ReturnBackBrief \| null：通知到达时订单已取消等，结果页提示款项将原路退回）
- **副作用**：`sync=true` 时可能触发第 6.1 节处理；否则无。
- **错误码**：19404

### API-234 支付宝沙箱异步通知
- **方法与路径**：`POST /api/v1/callbacks/payments/alipay-sandbox`
- **说明**：支付宝开放平台沙箱的异步通知入口（`Content-Type: application/x-www-form-urlencoded`）。不使用 Cookie、不做 Origin 校验；响应体为纯文本 `success` / `failure`（支付宝规范），不使用统一响应结构。
- **关联需求**：REQ-046 规则 1、4、7；REQ-028 规则 4、6～8（经第 6.1 节）
- **权限**：支付通道（验签）
- **请求参数**（主要字段，其余按支付宝规范原样参与验签）：`notify_id`、`app_id`、`out_trade_no`（= 平台支付单号）、`trade_no`（渠道交易号）、`trade_status`、`total_amount`、`gmt_payment`、`sign_type`（`RSA2`）、`sign`
- **处理步骤**：
  1. **验签**：用支付宝公钥按 RSA2 校验 `sign`；`app_id` 必须等于配置值。失败 → 返回 `failure`，WARN 日志只记录 `notify_id` 与原因（不记录签名与密钥），不产生任何业务数据。
  2. `trade_status` 为 `TRADE_SUCCESS` / `TRADE_FINISHED` 才处理；`WAIT_BUYER_PAY`、`TRADE_CLOSED` 等直接返回 `success`（乱序到达的关闭通知不改变已入账的支付单）。
  3. `out_trade_no` 不存在 → 返回 `success` 并记 ERROR 日志（平台从未生成过该单号，不重试）。
  4. 调用第 6.1 节统一处理（渠道 `ALIPAY_SANDBOX`、渠道交易号 `trade_no`、金额 `total_amount`、到账时间 `gmt_payment`）。
  5. 处理事务提交后返回 `success`；处理异常返回 `failure`，由支付宝按其策略重试（重试到达时按「渠道 + 渠道交易号」去重）。
- **幂等与乱序**：`pay_notify` 上「渠道 + 渠道交易号」唯一（REQ-028 规则 7、AC4）；在支付单与订单锁内判定，晚到、重复、失效后到账、金额不一致都按第 6.1 节处理，订单状态只在条件满足时变化。
- **副作用**：见第 6.1 节。
- **错误码**：不适用（纯文本应答）

### API-235 退款异常列表
- **方法与路径**：`GET /api/v1/ops/refund-exceptions`
- **说明**：一个列表、两类记录：售后退款失败（售后单 `REFUND_FAILED`）与异常款项原路退回失败（退回单 `FAILED`）。只列出**曾经失败过**的记录（ops.md 0.4.2）。
- **关联需求**：REQ-035 规则 7（AC4）；REQ-028 规则 11（AC3、AC6～AC9 生成的退回单可查、AC8）；REQ-046 规则 5
- **关联页面**：PG-233
- **权限**：运营
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `tab` | query | string | 否 | `PENDING`（默认：退款异常 + 退回失败）/ `PROCESSING`（退款中 + 退回中）/ `DONE`（已退款 + 已退回）/ `ALL` | 页签 |
  | `biz_type` | query | string | 否 | `AFTERSALE` / `RETURN_BACK` | 类型 |
  | `shop_id` | query | integer | 否 | > 0 | 店铺（选项见 settlement.md API-305） |
  | `channel` | query | string | 否 | `MOCK` / `ALIPAY_SANDBOX` | 支付渠道 |
  | `from` / `to` | query | string | 否 | `YYYY-MM-DD`，`from ≤ to` | 最近失败日期 |
  | `keyword` | query | string | 否 | ≤ 20 字符 | 单号（`SH…` / `TH…`）或订单号，完整匹配 |
  | `page` / `page_size` | query | integer | 否 | api.md 1.5，默认 20 | — |

- **响应字段**：分页结构，按最近失败时间倒序；`items[]`：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `biz_type` | string | `AFTERSALE`（售后退款）/ `RETURN_BACK`（异常款项退回） |
  | `biz_no` | string | `SH…` / `TH…` |
  | `orders` | array | 关联订单 `[{order_no, shop: ShopBrief}]`（合并支付的退回单可能有多个） |
  | `buyer` | object | `{nickname, phone_masked}` |
  | `amount` | string | 售后申请的退款金额 / 到账全额 |
  | `channel` | string | 原支付渠道 |
  | `reason` | object | 售后：`{aftersale_type, aftersale_reason}`；退回：`{return_reason, payable_amount}`（金额不一致时页面附「应付 ¥X」） |
  | `status` | string | 售后单状态（`REFUND_FAILED` / `REFUNDING` / `REFUNDED`）或退回单状态（`FAILED` / `RETURNING` / `RETURNED`） |
  | `first_failed_at` / `last_failed_at` | string | 首次 / 最近失败时间 |
  | `last_failure_reason` | string \| null | 渠道返回的失败原因 |
  | `retry_count` | integer | 运营重新发起次数（不设上限） |
  | `channel_refund_no` | string | `TK…`（同一单据各次发起共用） |
  | `can_retry` | boolean | 处于失败状态 |

- **副作用**：无
- **错误码**：40001

### API-236 退款异常详情
- **方法与路径**：`GET /api/v1/ops/refund-exceptions/{biz_no}`
- **关联需求**：同 API-235　**关联页面**：PG-233-L1　**权限**：运营
- **请求参数**：`biz_no`（path，`SH` / `TH` + 16 位数字；前缀决定类型）
- **响应字段**：API-235 列表项全部字段，另加：`pay_no`；`arrived_at`（退回单：到账时间）/ `applied_at`（售后：申请时间）；`refund_records`（RefundRecord[]，运营视图，按发起时间倒序）；`buyer_display`（买家端当前展示：`{kind: "AFTERSALE_REFUND_FAILED" | "RETURN_BACK", reason, amount, buyer_status, channel}`，前端按 ux-spec 5.7.2 / 5.7.3 原样渲染）；`operation_records`（OperationRecord[]：退款失败（渠道原因）、运营重新发起、退款成功（渠道与渠道退款单号））。
- **副作用**：无
- **错误码**：40001、21404（售后单不存在）、40401（退回单不存在）

### API-237 重新发起退款 / 退回
- **方法与路径**：`POST /api/v1/ops/refund-exceptions/{biz_no}/retry`
- **说明**：按**原支付渠道**重新发起（REQ-046 规则 5、6），没有次数上限，首期不提供线下退款登记。执行是异步的：本接口返回「退款中 / 退回中」，前端随后轮询 API-236（每 1 秒，最多 10 秒）取得结果：成功 → Toast「✓ 已重新发起退款」后显示已退款；仍失败 → Toast「✕ 重新发起后仍失败：{原因}」。
- **关联需求**：REQ-035 规则 7（AC4）；REQ-037-AC7；REQ-028 规则 11（AC8）；4.2.3、4.2.9；NFR-014
- **关联页面**：PG-233、PG-233-L1
- **权限**：运营
- **请求参数**：`biz_no`（path）；`Idempotency-Key`（header，UUID，必填）
- **响应字段**：`biz_no`、`status`（`REFUNDING` / `RETURNING`）、`refund_id`
- **校验顺序**：参数 → 幂等键 → 存在（售后 21404；退回单 40401，见下）→ 状态必须为 `REFUND_FAILED` / `FAILED`（否则 19409「该记录已被处理」）→ 事务（加锁顺序按 trade.md 1.2.7）：售后类先无锁读订单 ID，锁订单 → 锁售后单；退回类锁退回单（不改订单状态，不锁订单）；条件更新 `REFUND_FAILED → REFUNDING`（或 `FAILED → RETURNING`），影响 0 行 → 19409；插入 `pay_refund`（`PROCESSING`，`initiator_type=OPS`，`initiator_ops_id`，`attempt_no` + 1，**沿用该单据首次的 `TK` 单号**）。
- **退回单不存在用 40401**：G08 的 `MM404`（19404）是支付单；退回单是本模块的第二种资源，按总纲口径（TL-B13：模块内非主资源且 `MM404` 文案不适用时用 40401）返回 40401。
- **幂等**：`Idempotency-Key` + 条件更新；两名运营同时点击只有一人成功，另一人 19409。
- **副作用**：事件 `refund.requested`（4.4，`initiator_type=OPS`）；操作日志 `REFUND_RETRY` / `RETURN_BACK_RETRY`（操作人运营，NFR-014）；售后单回到「退款中」后仍属进行中售后（结算记录保持待结算，REQ-037-AC7）；买家端 `buyer_status` 不变（退回）或回到「退款中」（售后）。
- **错误码**：40001、40902、19409、21404、40401

---

## 6. 支付与退款的内部处理（无 HTTP 接口）

### 6.1 支付结果统一处理（REQ-028 规则 4、6～8、13；REQ-027 规则 7；REQ-046 规则 4）
入口：模拟支付成功（API-232）、沙箱异步通知（API-234）、沙箱主动查询（API-233 `sync`、第 6.4 节补查）、取消前确认查到已付款（6.2）、测试工具注入通知（第 7 节）。输入：渠道、渠道交易号、支付单号、到账金额、到账时间。

在**同一事务**内：
1. **无锁读取**：按支付单号读支付单 ID，经 `pay_payment_order` 读出关联订单 ID。
2. **按全局加锁顺序加锁**（trade.md 1.2.7，与取消、发起支付相同，避免死锁）：按订单 ID 升序锁订单（`FOR UPDATE`）→ 锁支付单（`FOR UPDATE`）。
2a. **查重**：查 `pay_notify`「渠道 + 渠道交易号」已存在 → **重复通知**，不做任何变更、不插入任何行，直接成功应答（REQ-028 规则 7、AC4）。同一笔通知的并发请求在订单锁上串行，后到者在此处命中；唯一约束 `uk_pay_notify_channel_trade_no` 兜底（插入冲突 → 回滚后按重复处理）。重复通知只记 INFO 日志，不落库（`DUPLICATE` 枚举已删除，TL-A04）。统一处理方法向调用方返回内部结果「重复」（另两种为「入账」「退回」）：API-234 照常应答 `success`，API-232 返回已支付结果，测试辅助 API-401 把它映射为响应取值 `DUPLICATE`（system.md，PRE-10）。
3. 判定（按顺序取第一个成立的结果）：

   | 顺序 | 条件 | 结果 | `pay_return_back.reason` |
   |---|---|---|---|
   | 1 | 到账金额 ≠ 支付单应付金额 | 退回；`PENDING` 支付单置 `INVALID`；订单不变（REQ-028 规则 8、AC6） | `AMOUNT_MISMATCH` |
   | 2 | 支付单已是 `PAID`（同一支付单另一笔到账），或任一关联订单已被支付（待发货 / 已发货 / 已完成 / 已关闭） | 退回；订单不变（REQ-028 规则 6c、AC7） | `DUPLICATE_PAYMENT` |
   | 3 | 关联订单全部 `CANCELLED` | 退回；订单保持已取消（规则 6a、AC3；REQ-029-AC5） | `ORDER_CANCELLED` |
   | 4 | 支付单不是 `PENDING`（`INVALID` / `FAILED`），且存在仍为待支付的订单 | 退回；订单不变，仍待支付的订单需重新支付（规则 6b、AC9；REQ-027-AC6；REQ-042-AC7） | `PAYMENT_INVALID` |
   | 5 | 支付单 `PENDING`、金额一致、关联订单全部 `PENDING_PAYMENT` | **入账** | — |

   第 3 步判定完成后，按最终结果**插入一行 `pay_notify`**（`APPLIED` 或 `RETURN_BACK`）。入账不再判断 `pay_deadline`：截止前已发起、通道处理中的支付以通道结果为准（NFR-018 例外，REQ-029-AC4）。
4. **入账**：支付单 → `PAID`（渠道交易号、支付时间）；每个订单经 trade service `markPaid`：`PENDING_PAYMENT → PENDING_SHIPMENT`（条件更新），写 `paid_at`、入账支付单、**佣金比例快照 = 当前 P-08**（REQ-036 规则 2、REQ-038-AC1）；孤品 `LOCKED → SOLD`（product service，最后加锁，按商品 ID 升序）；`pay_notify` 记 `APPLIED`；每个订单发布一条 `order.paid`（载荷按 message.md 5.5：订单公共字段 + `paid_at`；买家 `ORDER_PAID`、商家 `NEW_PAID_ORDER`）；操作日志 `ORDER_PAY`。
5. **退回**：生成异常款项退回单（`TH…`，`RETURNING`，金额 = 到账全额，关联支付单与通知）；插入 `pay_refund`（`biz_type=RETURN_BACK`、`PROCESSING`、`SYSTEM`、渠道 = 到账渠道、`attempt_no=1`、此时生成 `TK` 单号）；`pay_notify` 记 `RETURN_BACK`；发布 `refund.requested`；操作日志 `RETURN_BACK_CREATE`。退回不计入平台代收，不影响结算（REQ-028 规则 14）。
6. 提交后应答成功；之后的消息生成与退款执行经事务外发表异步完成（architecture.md 5.5）。

### 6.2 取消前确认（`trade.OrderPaymentGuard` 的 payment 实现）
供买家取消（trade.md API-201）、超时取消、系统取消调用；在**事务外、不持锁**执行（architecture.md 3.8）：
1. 取该订单的 `PENDING` 支付单（最多一张）；没有 → 返回「未付款」。
2. 通道 `query`（超时 3 秒）：已付款 → 以查询结果调用 6.1（同一渠道交易号的后续通知会被判为重复）→ 返回「已付款」，调用方不取消（买家取消返回 18411）。
3. 未付款 → 通道 `close`，返回「未付款」，调用方在自己的事务中取消订单并使支付单失效。
4. 查询失败 / 超时 → 返回「确认失败」，调用方照常取消；之后到账按 6.1 退回（REQ-029-AC5）。

### 6.3 退款执行（`refund.requested` 消费者）与结果联动
1. 按 `refund_id` 读 `pay_refund`；不是 `PROCESSING` → 直接确认消息（重复投递）。
2. 事务外调用原渠道 `refund`（渠道 = 支付单渠道，与当前是否启用该渠道无关，REQ-046 规则 6、AC5）；以 `channel_refund_no`（TK）为退款请求号，渠道按 TK 幂等（同一 TK 重复请求返回同一结果）；模拟渠道默认立即成功，测试环境可配置为失败（REQ-035 规则 6）。
3. 新事务，加锁顺序按 trade.md 1.2.7：`AFTERSALE` 先无锁读订单 ID，锁订单 → 锁售后单；`RETURN_BACK` 锁退回单。然后条件更新 `pay_refund` `PROCESSING → SUCCEEDED / FAILED`（完成时间、`failure_reason`），在同一事务内调用 `payment.RefundResultListener`：
   - `AFTERSALE` → aftersale 实现（aftersale.md 第 6 节：售后 → 已退款 / 退款异常及订单、库存、结算联动）。
   - `RETURN_BACK` → payment 内实现：退回单 `RETURNING → RETURNED`（记录退回时间与 `TK`，发布 `return_back.returned`（载荷按 message.md 5.5），买家 `RETURN_BACK_DONE`）或 `→ FAILED`（进入 PG-233，买家端仍显示「正在原路退回」）。
4. 结果未知（渠道超时）→ 保持 `PROCESSING`，由 6.4 退款补偿主动查询。
5. 处理事务提交后 `ack`。

### 6.4 定时处理
| 处理 | 判定 | 处理逻辑 |
|---|---|---|
| 沙箱支付结果补查 | 沙箱支付单 `PENDING`、发起 ≥ 30 秒、订单未到期（architecture.md 3.5） | 主动 `query`，已付款按 6.1 处理（覆盖通知丢失与穿透地址变化，REQ-046 规则 3） |
| 退款补偿 | `pay_refund` 为 `PROCESSING` 超过 1 分钟 | 沙箱：`queryRefund` 后按 6.3 第 3 步落库；模拟：重新发布 `refund.requested`（消费者幂等） |

### 6.5 模拟通道的通道侧状态
模拟通道需要独立于平台数据的「通道侧交易状态」，才能演示与测试「通道已付款但通知被拦截」（REQ-029-AC4）与「查询超时」（AC5）。模拟适配器把通道侧状态存在 Redis（`ink:{env}:paymock:{pay_no}`，24 小时过期；不可用时进程内保存），它代表外部系统的状态，不是平台业务数据（已登记于 architecture.md 3.9.1）。

---

## 7. 测试辅助需求（已分配为 system.md API-401 注入支付通知、API-402 模拟通道行为开关，仅 `test` profile）
| 需求 | 参数 | 用于 |
|---|---|---|
| 注入支付通知 | `pay_no`、`amount`、`channel_trade_no`（可选，缺省生成新号；传入相同值可测重复通知） | 经 6.1 统一处理：REQ-028-AC3、AC4、AC6、AC7、AC9；REQ-027-AC6；REQ-042-AC7；REQ-029-AC5 |
| 模拟通道行为开关 | `notify_mode`：`DELIVER` / `INTERCEPT`（成功后只记通道侧已付款、不送达通知）；`query_mode`：`NORMAL` / `TIMEOUT`；`refund_mode`：`SUCCESS` / `FAIL`；`sandbox_create_mode`：`NORMAL` / `UNAVAILABLE`；`mock_create_mode`：`NORMAL` / `UNAVAILABLE`（PRE-10：模拟通道 `create` 失败 → API-231 返回 19501，旧支付单仍有效、订单保持待支付） | REQ-029-AC4、AC5；REQ-028-AC8；REQ-028 规则 9（19501）；REQ-035-AC4；REQ-037-AC7；REQ-046-AC4；NFR-013 |

### 7.1 沙箱渠道的故障构造与豁免（PRE-10，回复 TF-Q05(2)）
API-401 / API-402 只作用于模拟渠道。沙箱的通知由支付宝签名（平台无私钥，无法伪造），`time_expire` 使截止后无法付款，退款结果由支付宝决定，因此大部分故障无法在沙箱侧构造。**两渠道共用同一处理入口**（6.1 支付结果统一处理、6.2 取消前确认、6.3 退款执行），渠道只影响适配器（验签、下单、查询、退款调用），故异常判定由模拟渠道的用例代表；沙箱只验证适配器自身与正向链路。

| 场景 | 沙箱侧做法 | 结论 |
|---|---|---|
| 正向：下单跳转、付款、回跳「确认中」、通知入账、按原渠道退款成功（REQ-046-AC1～AC3、AC5） | 真实沙箱操作 | **沙箱执行** |
| 下单失败 / 超时 → 19502（REQ-046-AC4） | API-402 `sandbox_create_mode=UNAVAILABLE`（在适配器内模拟，不调用沙箱） | **沙箱执行**（已有开关） |
| 通知丢失 → 补查入账（REQ-046 规则 3） | 付款前停止 cpolar 隧道（或在 cpolar 管理界面暂停隧道），付款后恢复；通知无法送达，由回跳页 `sync=true` 查询或 6.4 补查入账 | **沙箱执行** |
| 同一笔交易经两个入口到达，只处理一次（REQ-028-AC4 在沙箱上的对应） | 付款后回跳页 `sync=true` 主动查询与异步通知必然先后到达同一「渠道 + 渠道交易号」，后到者按 6.1 第 2a 步判重；核对 `pay_notify` 只有 1 行、订单只入账 1 次 | **沙箱执行** |
| 验签失败（REQ-046 规则 1、7） | 向 API-234 提交篡改 / 自签的通知表单 | **沙箱执行**：返回 `failure`，无任何业务数据 |
| 晚到通知（订单已取消后到账）、支付单失效后到账、重复付款、金额不一致（REQ-028-AC3、AC6、AC7、AC9 的沙箱版本） | 无法构造（需支付宝签名；`time_expire` 阻止截止后付款；金额由平台下单决定） | **豁免**，由模拟渠道用例（API-401 注入）代表 |
| 取消前确认查询超时（REQ-029-AC5 的沙箱版本） | 无法可靠构造 | **豁免**，由 API-402 `query_mode=TIMEOUT` 代表 |
| 通知被拦截而通道已付款（REQ-029-AC4 的沙箱版本） | 与「通知丢失」同一机制（停隧道）；截止前未补查到时由取消前确认的主动查询入账 | **沙箱可选执行**；判定以模拟渠道 `notify_mode=INTERCEPT` 用例为准 |
| 沙箱退款失败 → 退款异常（REQ-035-AC4、REQ-037-AC7 的沙箱版本） | 无法构造 | **豁免**，由 API-402 `refund_mode=FAIL` 代表 |

- 豁免场景的代码路径由后端集成测试覆盖适配器层：用测试生成的 RSA 密钥对给构造的沙箱通知签名（应用在集成测试中配置对应公钥），覆盖 API-234 的验签 → 6.1 全部判定分支（建议纳入 S4 沙箱任务 T-127 的 DoD，由项目经理确认）。
- REQ-046-AC6 的回归清单（PRD V1.4，CHG-004）逐条对照见下表；其中「豁免」的在沙箱回归中不执行，测试报告逐条注明「由模拟渠道结果代表（payment.md 7.1）」。
- **时钟约束**（CHG-004）：支付宝按真实时间判定过期与发送通知。沙箱适配器按 API-231 第 5 步的换算口径设置 `time_expire`（建议纳入 T-127 DoD）；**沙箱回归期间不建议推进时钟**（API-404），需要缩短等待的 AC 用 API-398 调小 P-01～P-04 等参数（按真实时间等待）。

**REQ-046-AC6 回归清单对照（27 条）**——等价操作按 PRD REQ-046-AC6：「模拟支付弹层中点击「模拟支付成功」」→ 选择「{机构名}（沙箱）」、在沙箱收银页用沙箱买家账号完成支付、回到平台支付结果页；「点击「模拟支付失败」」→ 在沙箱收银页取消支付。

| # | 验收标准 | 类别 | 沙箱下的执行方式 | 结论 |
|---|---|---|---|---|
| 1 | REQ-027-AC2 合并支付成功 | 非故障 | 两店订单在收银台选沙箱，一次付款；核对两笔订单待发货、两家商家各看到本店一笔 | 沙箱执行 |
| 2 | REQ-027-AC4 合并支付前取消一单 | 非故障 | 取消发生在发起支付前，没有沙箱交易；之后对剩余订单单独用沙箱支付 | 沙箱执行 |
| 3 | REQ-027-AC6 已失效合并支付单到账 | 故障构造 | 需要对已失效（通道侧已 `close`）的 P1 产生到账通知，支付宝签名无法伪造 | **豁免**（API-401 注入） |
| 4 | REQ-028-AC1 支付成功 | 非故障 | 按等价操作执行；「选择模拟支付后页面地址不变、弹层出现在收银台内」**不适用**（沙箱收银页是独立页面，REQ-046 规则 3），其余断言照常 | 沙箱执行 |
| 5 | REQ-028-AC2 支付失败后重付 | 非故障 | 「模拟支付失败」→ 在沙箱收银页取消支付；回到收银台后再次选择沙箱完成支付 | 沙箱执行 |
| 6 | REQ-028-AC3 订单已取消后到账 | 故障构造 | `time_expire` 阻止截止后付款，无法构造 | **豁免**（API-401） |
| 7 | REQ-028-AC4 重复通知只处理一次 | 故障构造 | 等价构造：付款后回跳页 `sync=true` 主动查询与异步通知先后到达同一「渠道 + 渠道交易号」，后到者按 6.1 第 2a 步判重；核对 `pay_notify` 1 行、支付流水 1 条、G1 状态不变 | **沙箱执行** |
| 8 | REQ-028-AC5 收银台演示提示 | 非故障 | 提示文字按 REQ-046 规则 2 判定 | 沙箱执行 |
| 9 | REQ-028-AC6 金额不一致 | 故障构造 | 金额由平台下单决定，无法构造 | **豁免**（API-401） |
| 10 | REQ-028-AC7 重复付款 | 故障构造 | 旧支付单生成新单时已在通道侧 `close`，无法对两单都付款 | **豁免**（API-401） |
| 11 | REQ-028-AC8 退回失败与重新发起 | 故障构造 | 无法让支付宝退款失败 | **豁免**（API-402 `refund_mode=FAIL`） |
| 12 | REQ-028-AC9 失效支付单到账 | 故障构造 | 同 #10 | **豁免**（API-401） |
| 13 | REQ-029-AC1 买家取消 | 非故障 | 先在收银台选择沙箱生成支付单、不付款，再取消：取消前向沙箱 `trade.query` 并 `close` | 沙箱执行 |
| 14 | REQ-029-AC2 超时取消 | 非故障 | 同 #13 前置，等待超时（P-01 经 API-398 调为 2 分钟，按真实时间） | 沙箱执行 |
| 15 | REQ-029-AC4 通知被拦截而通道已付款 | 故障构造 | 停 cpolar 隧道后付款、截止后恢复，由取消前确认的主动查询入账 | **沙箱可选执行**；判定以模拟渠道 `notify_mode=INTERCEPT` 用例为准 |
| 16 | REQ-029-AC5 取消前确认超时 | 故障构造 | 无法可靠构造支付宝查询超时 | **豁免**（API-402 `query_mode=TIMEOUT`） |
| 17 | REQ-035-AC1 发货前仅退款 | 非故障 | 订单用沙箱支付，退款经沙箱原路退回 | 沙箱执行 |
| 18 | REQ-035-AC2 商家超时自动同意 | 非故障 | 同上（P-04 经 API-398 调小） | 沙箱执行 |
| 19 | REQ-035-AC3 退货退款 | 非故障 | 同上 | 沙箱执行 |
| 20 | REQ-035-AC4 退款失败 → 退款异常 | 故障构造 | 无法让支付宝退款失败 | **豁免**（API-402 `refund_mode=FAIL`） |
| 21 | REQ-035-AC7 部分退款回补库存 | 非故障 | 同 #17 | 沙箱执行 |
| 22 | REQ-035-AC8 发货前全额退款超时自动处理 | 非故障 | 同 #18 | 沙箱执行 |
| 23 | REQ-035-AC9 已发货全额仅退款 | 非故障 | 同 #17 | 沙箱执行 |
| 24 | REQ-035-AC10 已完成部分仅退款 | 非故障 | 同 #17 | 沙箱执行 |
| 25 | REQ-037-AC2 冻结期内退款冲减 | 非故障 | 同 #17 | 沙箱执行 |
| 26 | REQ-037-AC6 冻结期内全部退款 | 非故障 | 同 #17 | 沙箱执行 |
| 27 | REQ-037-AC7 期满后退款异常冲减 | 故障构造 | 无法让支付宝退款失败 | **豁免**（API-402 `refund_mode=FAIL`） |

合计：沙箱执行 17 条（16 条非故障类 + #7）、沙箱可选执行 1 条（#15）、豁免 9 条（#3、#6、#9～#12、#16、#20、#27）。豁免项的代码路径由适配器层集成测试覆盖（见上条）。

---

## 8. 覆盖检查
| 需求 / 验收标准 | 承载 |
|---|---|
| REQ-027-AC1、AC2 | API-230（合计）、API-231（合并支付单）、6.1 入账（全部订单待发货） |
| REQ-027-AC4、AC6 | trade.md API-201 使合并支付单失效；6.1 顺序 4（`PAYMENT_INVALID`）；API-231 单独支付 |
| REQ-028-AC1、AC2、AC5 | API-231、API-232、API-230、API-233 |
| REQ-028-AC3、AC6～AC9 | 6.1 判定表；API-235～API-237；第 7 节注入通知 |
| REQ-028-AC4 | 6.1 第 1 步去重 |
| REQ-029-AC4、AC5 | 6.2 取消前确认 + 第 7 节开关 |
| REQ-035-AC4、REQ-037-AC7 | 6.3 失败 → 退款异常；API-237 重新发起 |
| REQ-042-AC7 | trade.md 第 6 节系统取消 + 6.1 顺序 4 |
| REQ-046-AC1～AC6 | API-230（渠道列表）、API-231（REDIRECT）、API-233（确认中）、API-234（验签与入账）、6.3（按原渠道退款）、6.4（补查）；AC6 回归清单 27 条的沙箱执行 / 豁免见 7.1 对照表（CHG-004） |

页面：PG-012（API-230、API-231）、PG-012-L1（API-232）、PG-013（API-233）、PG-014（第三方页面；进出口为 API-231 的 `redirect_url` 与 `return_url` → PG-013）、PG-021 异常款项区块（trade.md API-200 `return_backs`）、PG-233 / PG-233-L1（API-235～API-237）。

## 9. 交接
| 对象 | 内容 |
|---|---|
| 数据库包（D） | (0) 本轮评审口径（design-review-v0.4）：`pay_notify.handle_result` 只有 `APPLIED` / `RETURN_BACK`（重复通知不落库）；`pay_refund.channel_refund_no` 在插入时生成、非空，同一单据重试沿用（TL-A07，请总体设计架构师同步 database.md 4.39 / 第 6 节「模拟渠道在成功时生成」的表述）；(1) `pay_return_back` 需能关联多个订单（经支付单的 `pay_payment_order` 推得即可，不另建表）；(2) `pay_refund` 需 `operator_id`（运营重新发起时）与「首次失败时间 / 重试次数」可由行数与时间推得；(3) 操作日志动作：`ORDER_PAY`、`RETURN_BACK_CREATE`、`RETURN_BACK_RETRY`、`REFUND_RETRY`；(4) 索引：`pay_payment(status, channel, created_at)`（沙箱补查）、`pay_refund(status, next_check_at)`（退款补偿，database.md 4.39 以 `next_check_at` 实现）、`pay_notify(channel, channel_trade_no)` 唯一 |
| A1 · system.md | 第 7 节测试辅助需求；私有文件签名 URL 由业务接口生成（本册不涉及私有文件） |
| A3 · message.md | `order.paid`（订单公共字段 + `paid_at`，合并支付每个订单一条）、`return_back.returned`（`return_back_id`、`return_no`、`buyer_id`、`order_nos`、`reason`、`amount`、`channel`、`returned_at`）载荷按 message.md 5.5 |
| A3 · supervise.md | `PaymentBrief`（4.1）、`ReturnBackBrief`（4.2，运营视图）、`RefundRecord`（4.3） |
