# 接口分册 G07 — 购物车、下单与买家订单（trade）

## 文档信息
| 项目 | 内容 |
|---|---|
| 版本 | V1.6 |
| 状态 | 已评审 |
| 负责角色 | 架构师（接口包 A2） |
| 依据 | PRD V1.4（CHG-004：REQ-025 规则 5、异常与边界、AC5 / AC6；REQ-033 规则 2、异常与边界、AC5）；PRD V1.2（REQ-010、REQ-025～REQ-030、REQ-033；4.2.1）、CHG-002 第 4.1 节（要点 2-1～2-3）、交互说明 V1.1（buyer-trade.md PG-010～PG-013、PG-020、PG-021）、api.md（总纲）、architecture.md（3.2、3.5、3.8、3.9、5.1、5.3）、database.md（4.31～4.34、5.8、5.9、5.18、5.19、第 6 节）、技术评审记录 design-review-v0.4；设计澄清（CR-T-006）：api.md V1.8 1.8；设计澄清（CR-T-132 遗留）：api.md V1.9 1.8 |
| 更新日期 | 2026-12-09 |

> 本册是 api.md 第 4 节 G07 的分册，遵守 api.md 第 1、2 节。编号段 API-190～API-229，本版使用 API-190～API-202，API-203～API-229 保留。**第 1.2 节是 A2 五个分册（trade / payment / fulfillment / aftersale / settlement）的共用约定**，其他四册直接引用。

## 修订记录
| 版本 | 日期 | 修订内容 | 修订人 | 关联变更 |
|---|---|---|---|---|
| V0.1 | 2026-11-26 | 初稿（事件载荷已按 message.md 5.5 对齐）：A2 共用约定（幂等键处理、视图与脱敏、读模型组装端口、操作记录、事件载荷）；17xxx / 18xxx 错误码；13 个接口（购物车 6、确认订单与提交 2、买家订单 5）；共享结构（订单商品快照、订单摘要、收货信息、订单详情三种视图、操作记录）；定时处理与内部调用；覆盖检查 | 架构师 | CHG-002（取消原因必选与白名单 18001，校验先于加锁与支付通道调用） |
| V0.2 | 2026-11-26 | 一致性核对（2026-11-26）：1.2.4 `OperationRecord` 以 system.md 4.3 为统一定义（增加 `action_label`）；第 8 节交接中确认订单与订单的关联改为按 `trd_order.checkout_id` 查询，与 database.md 4.32 一致 | 架构师 | — |
| V0.3 | 2026-11-27 | 处理技术评审意见：(1) 1.2.7 新增全局加锁顺序（TL-B01）；(2) 字段与列名同名：`buyer_note` → `buyer_remark`（TL-B04）；(3) 店铺对象统一为 `ShopBrief`、类型只用 JSON 类型名（TL-B15）；(4) 4.4 写明 `OrderDetail` 的 `OPS` 视图字段，供 supervise.md API-359 直接返回（TL-B05）；(5) API-197：`shop_notes[].shop_id` 须属于令牌（TL-B17）、孤品与标准品锁定带价格条件（PM-D07）、标准品扣减带商品在售与店铺营业条件（TL-A08）、按 SKU ID 升序加锁；(6) API-201：`CLOSED` 改返回 18409（TL-B08），锁内顺序为订单 → 支付单 → 商品；(7) API-202：条件更新加 `auto_confirm_paused_at IS NULL`，影响 0 行时锁内复核返回 18010 / 18413 / 18409（TL-B02）；(8) 覆盖表补 REQ-009-AC2 / AC3 / AC6（PM-D06）；(9) 整洁问题（TL-B20） | 架构师 | design-review-v0.4 |
| V0.4 | 2026-11-28 | 一致性小修（架构师，经项目经理授权）：API-196 响应示例中地址对象主键 `id` 改为 `address_id`（TL-B15 主键写 `<资源>_id`） | 架构师 | design-review-v0.4 |
| V1.0 | 2026-11-28 | 技术评审通过（用户终审），状态改为「已评审」；评审记录 reviews/design-review-v0.4.md | 项目经理 | — |
| V1.1 | 2026-12-03 | CHG-004 联动（已批准，PRD V1.4；不改表结构，接口只做加法）：(1) 项 16（修正设计缺口）：4.6 购物车项状态改为**按条目 SKU 判定售罄**——商品级状态优先，商品在售时该条目 SKU 可售库存 = 0 即 `INVALID` / `SOLD_OUT`（「已失效 · 已售罄」），不受同商品其他 SKU 影响；API-192 在截断前先判断该 SKU 可售库存 > 0，否则 17004（`data.state = SOLD_OUT`），避免截出数量 0；API-193 同样返回 17004；17004 触发说明同步；(2) 项 13：API-192 响应新增 `cap_reason`（`null` / `STOCK` / `MAX_QUANTITY`），`is_capped` 保留；API-193 契约不变（`quantity` > 99 仍为 40001，17003 只表示超过可售库存），页面按 `max_quantity` / `available_stock` 本地拦截并区分两种提示；(3) 项 14：API-202 在订单锁内判断 `Clock.now() >= auto_confirm_at`，满足时按 `AUTO_CONFIRMED` 完成（`complete_method` 可返回 `AUTO_CONFIRMED`）；18413 的 `data` 增加 `complete_method`；「完成订单」收敛为 `TradeOrderService.completeReceipt(orderId, method)`，API-202 与 fulfillment 自动确认扫描共用同一条件更新；按完成方式发布 `order.confirmed` / `order.auto_confirmed` 并写操作日志（截止后由买家触发的，操作人为系统）；4.5 `can_confirm_receipt` 说明、第 6 节、第 7 节覆盖检查、第 8 节交接同步；(4) API-190 / 192 / 193 / 195 / 202 关联需求回指 PRD V1.4 新增 / 修改的 AC | 架构师 | CHG-004 |
| V1.2 | 2026-12-05 | 设计澄清（RISK-07 ①，tasks.md R-16；**接口契约不变**）：第 6 节新增内部方法 `TradeOrderService.pauseAutoConfirm / resumeAutoConfirm`（自动确认计时的暂停与顺延恢复由 trade 承担，aftersale 直接调用；与 architecture.md V1.4 3.2、fulfillment.md V1.2 第 6 节、aftersale.md V1.1 1.1 一致） | 架构师 | 设计澄清（CR-T-001 / CR-T-002 / CR-T-003、RISK-07） |
| V1.3 | 2026-12-05 | 设计澄清 RQ-15（与 api.md V1.5 2.5 对齐）：API-197 的 18004 失败示例删除多写的 `sku_id`（立即购买只有一个 SKU，`data` 只有 `current_price`）；错误码表不变 | 架构师 | 设计澄清 RQ-15 |
| V1.4 | 2026-12-07 | 设计澄清（T-004 开发；**接口契约不变**）：API-200 响应示例 `items[].aftersale_entry` 补齐 `apply_count` / `apply_limit`（原示例漏写；字段以 aftersale.md 4.3 字段表为准）；4.5 末尾写明售后入口的完整字段 | 架构师 | 设计澄清（T-004 开发） |
| V1.5 | 2026-12-08 | 设计澄清（CR-T-006；**接口契约不变**）：1.2.1 第 3、4 步同步 api.md V1.8 1.8——「处理中」占位 60 秒、首次结果 10 分钟（只在占位仍存在时写入）、业务已成功但结果写不进去时尽力删除占位 | 架构师 | 设计澄清（CR-T-006） |
| V1.6 | 2026-12-09 | 设计澄清（CR-T-132 遗留；**接口契约不变**）：1.2.1 第 4 步同步 api.md V1.9 1.8——写入首次结果与删除占位只作用于本请求自己的占位；业务校验失败时删除占位失败不影响返回该业务错误码（CR-T-132 建议 1、3） | 架构师 | 设计澄清（CR-T-132 遗留） |

---

## 1. 本组约定

### 1.1 范围与实现模块
| 接口 | 实现模块（architecture.md 3.3） | 说明 |
|---|---|---|
| API-190～API-195 购物车 | cart | 商品实时状态取自 product / catalog（下层） |
| API-196、API-197 确认订单与提交 | trade | 锁库存经 product service（条件更新） |
| API-198～API-202 买家订单 | trade | 详情中的支付、退回、物流、售后区块由上层模块经只读扩展端口提供（1.2.3）；完成订单统一经 `TradeOrderService.completeReceipt`（第 6 节，CHG-004） |

### 1.2 A2 共用约定（payment / fulfillment / aftersale / settlement 分册同样适用）

#### 1.2.1 幂等键（api.md 1.8 的落地方式）
带 `Idempotency-Key` 的接口为 API-231、API-237、API-271、API-303（API-197 以 `checkout_token` 幂等，不用此头），统一按下列步骤处理。幂等键的查询与占位位于参数校验之后、归属与业务校验之前（api.md 1.9 已写明幂等占位可前置）：
1. 请求头缺失或不是 UUID → 40001（`field=Idempotency-Key`）。
2. 查 Redis 键：已有**完成结果** → 直接返回首次结果（HTTP 状态与 `code` 相同）；处于**处理中** → 40902。
3. 未命中 → `SET NX` 写入「处理中」占位（**60 秒**过期，api.md V1.8 1.8），然后按各接口「校验顺序」执行。
4. 成功 → 写入首次结果（**10 分钟**过期，只在**本请求自己的**占位仍存在时写入，api.md V1.9 1.8）；**业务校验失败 → 删除本请求的占位（只删自己的），不缓存错误结果；删除失败不影响返回该业务错误码**（买家修正后重新提交时前端会生成新键，旧键也不应锁死）；业务已成功但首次结果写不进去（序列化失败、Redis 中断）→ 尽力删除占位，删不掉由 60 秒过期兜底（api.md 1.8）。
5. Redis 不可用 → 跳过 2～4，由各接口写明的业务唯一约束 / 条件更新兜底（api.md 1.8）。

占位只是请求去重标记，不属于 api.md 1.9 所说的「副作用」；业务校验失败时不产生任何业务数据变化。

#### 1.2.2 视图与脱敏（api.md 1.13）
订单、售后、退回、结算的共享结构按「视图」返回不同字段，脱敏一律在服务端完成：

| 视图 | 使用方 | 手机号 | 收货地址 | 其他差异 |
|---|---|---|---|---|
| `BUYER` | 买家本人（PG-020～PG-023） | 完整 | 完整 | 不返回支付单号、渠道交易号、退回单号、失败原因；退回状态「退回失败」显示为「退回中」；操作人为运营时只返回 `operator_type=OPS`（前端显示「平台」，不出现运营账号，ux-spec 6.17） |
| `MERCHANT_FULL` | 商家：订单为 `PENDING_SHIPMENT` / `SHIPPED` 的订单详情、发货弹层 | 完整 | 完整 | 含支付单号、操作记录 |
| `MERCHANT_MASKED` | 商家：列表、其他状态的订单详情、售后、客服订单卡片 | 脱敏 `138****0001` | 只到区县（不返回 `detail`） | 同上 |
| `OPS` | 运营：监管（A3 G13）、退款异常、结算 | 脱敏 | 只到区县 | 含支付单号、渠道交易号、退回单号与失败原因 |
| `GUIDE` | 导购订单查询（A3 G05，service 层） | 脱敏 | 只到区县 | 同 `BUYER`，但收货信息按脱敏返回（REQ-020 规则 7） |

商家视图由服务端按**读取时**的订单状态决定（`MERCHANT_FULL` 或 `MERCHANT_MASKED`），响应中以 `receiver.is_masked` 标明。

#### 1.2.3 读模型组装（只读扩展端口）
订单详情 / 列表需要上层模块的数据（支付信息与异常款项退回 → payment；发货信息 → fulfillment；售后记录与售后入口 → aftersale；结算记录摘要 → settlement）。按 architecture.md 3.2 的依赖倒置方式，trade 定义只读端口 `OrderViewContributor`（按订单 ID **批量**提供区块，避免列表 N+1），由上述模块实现；同理 fulfillment 定义 `ShipmentGuard`（发货前判断「有进行中的仅退款售后」，由 aftersale 实现）。这两个端口只读、不改状态，需在 architecture.md 3.2 的端口清单中补登（见返回的框架变更建议）。

#### 1.2.4 操作记录 `OperationRecord`
订单、售后、结算、退回单详情中的「操作记录 / 处理记录」统一用此结构（数据来自 `sys_operation_log`，部分条目由状态字段派生，如「冻结期满 · 保持待结算」）。**全平台统一定义见 system.md 4.3**（2026-11-26 一致性核对按字段并集合并，增加 `action_label`），下表与之相同。

| 字段 | 类型 | 说明 |
|---|---|---|
| `occurred_at` | string | 时刻 |
| `operator_type` | string | `BUYER` / `MERCHANT` / `OPS` / `SYSTEM`（database.md 5.1） |
| `operator_name` | string \| null | 买家昵称 / 店铺名 / 运营账号；`SYSTEM` 为 null；`BUYER` 视图中运营为 null |
| `action` | string | 动作编码（database.md 5.17，本包需要的编码见各分册「交接」节） |
| `action_label` | string | 动作中文名（服务端按 database.md 5.17 映射） |
| `note` | string \| null | 说明：原因、修改前 → 修改后、批次号等（已按视图脱敏） |

前端按 ux-spec 6.17 渲染操作人：「买家（{昵称}）」「{店铺名}」「运营管理员（{账号}）」「系统」；买家端运营显示为「平台」。

#### 1.2.5 事件与载荷
- 各接口「副作用」列出事务内经 `EventPublisher` 写入事务外发表的事件类型（database.md 5.19）。
- 通知类事件的载荷字段与文案模板**以 A3 的 `api/message.md` 5.5 为准**（A2 各分册不另定义，只在「副作用」中写明按 5.5 提供）。要点：订单类事件带「订单公共」字段 `order_id`、`order_no`、`buyer_id`、`shop_id`、`shop_name`、`merchant_id`、`first_product_name`（首个商品名称快照，标准品不含规格）、`product_line_count`（订单商品**行数**）及各事件的时刻字段；`aftersale.status_changed` 用 `change`（`AGREED` / `AUTO_AGREED` / `REJECTED` / `INSPECTION_FAILED` / `REFUNDED` / `REFUND_FAILED` / `CLOSED`）+ `to_status` 表达变化，只有这 7 种变化发布；合并支付与按店铺批量结算均为每个订单 / 每条记录一条事件。不放完整手机号与地址。
- `refund.requested` 的载荷由本包在 payment.md 第 4.4 节定义。

#### 1.2.6 状态码、编号与类型
状态、原因、渠道等一律返回 database.md 第 5 节编码，展示文字由前端 shared 包按字典映射（ux-spec 5.7.1 的三端取消原因写法也由前端按端映射）。订单号 16 位数字，`ZF` / `SH` / `JS` / `PC` / `TH` / `TK` + 16 位数字（database.md 第 6 节）。示例数据取自 ux-spec 6.13：墨石斋 `shop_id=1`、青石居 `shop_id=2`、G1 `product_id=1001`、`sku_id=5001`。

字段类型只写 JSON 类型名（`string` / `integer` / `number` / `boolean` / `object` / `array` / `null`）；具名结构写作 `object（结构名）`、`array（元素类型）`。店铺对象统一为 `ShopBrief`（`{shop_id, shop_name, logo_url?}`，api.md 统一定义）；资源主键字段写 `<资源>_id`。接口字段与数据库列同义时同名（如 `buyer_remark`、`invalid_at`、`failure_reason`、`settle_base_amount`、`reject_reason`）。

#### 1.2.7 全局加锁顺序（TL-A01 / TL-B01，与 architecture.md 3.8 一致）
同一事务需要锁多类行时，一律按：**确认订单令牌 → 买家 → 订单（ID 升序）→ 支付单（ID 升序）→ 售后单 → 结算记录 → 商品 / SKU（ID 升序）**。需要先知道要锁哪些行时，先**无锁读取** ID（如由支付单经 `pay_payment_order` 读订单 ID、由售后单读订单 ID），再按上述顺序加锁并在锁内复核状态。外部调用（支付通道、物流）一律在事务外。各接口的「校验顺序」均遵守本顺序；并发必测场景见 coding-standards.md 8.3。

---

## 2. 本组错误码

### 2.1 17xxx 购物车
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 17001 | 422 | 购物车已满（50 件），请先清理 | 已有 50 条时加入新的一条（REQ-025 规则 2） |
| 17002 | 422 | 该孤品已在购物车中 | 重复加入同一孤品（REQ-025-AC4） |
| 17003 | 422 | 已达库存上限 | 修改数量超过该 SKU 可售库存；`data.max_quantity`。`quantity` 超过 99 属参数错误（40001），页面在本地拦截并提示「单件商品最多购买 99 件」（CHG-004，API-193） |
| 17004 | 422 | 该商品当前不可购买 | 加入或修改时商品已被拍下 / 已售出 / 已下架（含违规下架、店铺冻结）/ 已售罄，或**所选 SKU 可售库存为 0**（同商品其他 SKU 有货也是如此，CHG-004）；`data.state`、`data.invalid_reason`（4.6） |
| 17404 | 404 | 购物车商品不存在 | 购物车项不存在或不属于当前买家（NFR-007） |

### 2.2 18xxx 确认订单与订单
| 错误码 | HTTP | 文案 | 触发 |
|---|---|---|---|
| 18001 | 422 | 请选择取消原因 | **预留码**：取消原因缺失、空值、系统原因编码、任意字符串（REQ-029 规则 1、AC6、AC7；CHG-002 要点 2-2） |
| 18002 | 422 | 该孤品已被其他买家拍下 | 立即购买提交时孤品已锁定 / 已售出（REQ-010 规则 2、AC1） |
| 18003 | 422 | 库存不足，当前仅剩 {available} 件 | 立即购买提交时标准品库存不足；`data.available` |
| 18004 | 422 | 价格已变化，当前价格 ¥{current_price} | 立即购买提交时 `expected_price` ≠ 当前价格（REQ-026 规则 4、AC2）；`data.current_price` |
| 18005 | 422 | 商品已下架 | 立即购买提交时商品已下架 / 违规下架 / 已删除 / 店铺已冻结（REQ-026 异常与边界） |
| 18006 | 422 | 您有 {pending_count} 笔待支付订单，请先完成支付或取消 | 待支付订单数 + 本次将生成的订单数 > P-09（REQ-010 规则 7、AC6、AC8）；`data.pending_count`、`data.limit` |
| 18007 | 422 | 请先勾选确认：该商品不支持七天无理由退货 | 订单含孤品而未带确认（REQ-026 规则 8、AC5、AC7；REQ-027-AC5）；`data.unconfirmed_sku_ids` |
| 18010 | 422 | 订单有进行中的售后，暂不能确认收货 | REQ-033 规则 3、AC4 |
| 18011 | 422 | 部分商品无法下单，本次未生成任何订单 | 购物车结算时任一商品校验失败（REQ-027 规则 3、AC3）；`data.problem_items[]`（`sku_id`、`problem`：`LOCKED` / `OFF_SHELF` / `STOCK_INSUFFICIENT` / `PRICE_CHANGED`，及 `available`、`current_price`） |
| 18404 | 404 | 订单不存在 | 订单（含订单商品）不存在或不属于当前账号（NFR-007、REQ-030-AC3）；**A2 各分册中订单归属失败统一用此码** |
| 18409 | 409 | 订单状态已变化，请刷新后重试 | 条件更新影响 0 行、或请求时订单状态不满足且不属于下列专用码 |
| 18410 | 409 | 确认订单页已失效，请返回重新下单 | `checkout_token` 不存在、不属于当前买家或已过期（有效期 = P-01） |
| 18411 | 409 | 订单已支付 | 取消时发现已付款（REQ-029 异常与边界）；**payment.md 发起支付时同样返回此码**（同一问题一个码，api.md 2.1） |
| 18412 | 409 | 订单已取消 | 重复取消；对已取消订单发起支付 |
| 18413 | 409 | 订单已完成 | 重复确认收货，或系统已先完成自动确认（REQ-033 异常与边界）；`data.complete_method`（`BUYER_CONFIRMED` / `AUTO_CONFIRMED`，CHG-004）：为 `AUTO_CONFIRMED` 时前端提示「订单已自动确认收货」并刷新 |

其余码引用：10404 地址不存在（account.md）、12404 商品不存在（product.md）、40001、40101、40902、42901、50000（api.md 2.2）。

---

## 3. 接口清单
| 编号 | 方法 | 路径 | 名称 | 权限 | 关联需求 | 页面 | 迭代 |
|---|---|---|---|---|---|---|---|
| API-190 | GET | `/api/v1/buyer/cart` | 购物车列表 | 买家 | REQ-025（含规则 5、AC6，CHG-004）、REQ-010、REQ-042 规则 2a | PG-010 | S2 |
| API-191 | GET | `/api/v1/buyer/cart/count` | 购物车件数（页头角标） | 买家 | REQ-025 | 买家端页头 | S2 |
| API-192 | POST | `/api/v1/buyer/cart/items` | 加入购物车 | 买家 | REQ-025 规则 1～3、5，异常与边界（AC3～AC6，CHG-004） | PG-004、PG-004-L2 | S2 |
| API-193 | PATCH | `/api/v1/buyer/cart/items/{cart_item_id}` | 修改数量 | 买家（本人） | REQ-025 规则 5、6，异常与边界（AC6，CHG-004） | PG-010 | S2 |
| API-194 | POST | `/api/v1/buyer/cart/items/batch-delete` | 删除购物车商品（单条 / 批量） | 买家（本人） | REQ-025 规则 6 | PG-010 | S2 |
| API-195 | POST | `/api/v1/buyer/cart/clear-invalid` | 清除失效商品 | 买家 | REQ-025 规则 5（AC6，CHG-004） | PG-010 | S2 |
| API-196 | POST | `/api/v1/buyer/checkouts` | 创建确认订单（立即购买 / 购物车结算） | 买家 | REQ-026、REQ-027、REQ-010 规则 6 | PG-004、PG-010、PG-011 | 1A（购物车 S2） |
| API-197 | POST | `/api/v1/buyer/orders` | 提交订单（含拆单） | 买家 | REQ-026、REQ-027、REQ-010 | PG-011 | 1A（拆单 S2） |
| API-198 | GET | `/api/v1/buyer/orders` | 买家订单列表 | 买家（本人） | REQ-030 规则 1、2 | PG-020 | 1A |
| API-199 | GET | `/api/v1/buyer/orders/counts` | 买家订单各状态计数 | 买家（本人） | REQ-030 | PG-051（个人中心「我的订单」） | 1A |
| API-200 | GET | `/api/v1/buyer/orders/{order_no}` | 买家订单详情 | 买家（本人） | REQ-030 规则 3、REQ-026 规则 8、REQ-028、REQ-029 规则 6 | PG-021 | 1A |
| API-201 | POST | `/api/v1/buyer/orders/{order_no}/cancel` | 取消订单 | 买家（本人待支付订单） | REQ-029 规则 1、3、4；REQ-027 规则 7 | PG-021-L1、PG-020 | 1A |
| API-202 | POST | `/api/v1/buyer/orders/{order_no}/confirm-receipt` | 确认收货 | 买家（本人） | REQ-033 规则 1～5、异常与边界（AC5，CHG-004）；NFR-018；REQ-036 | PG-021-L2、PG-020 | 1A |

买家物流轨迹 `GET /api/v1/buyer/orders/{order_no}/logistics` 属于 G09（fulfillment.md API-256）。

---

## 4. 共享结构（供 A2 其他分册与 A3 引用）

### 4.1 订单商品快照 `OrderItemSnapshot`
| 字段 | 类型 | 说明 |
|---|---|---|
| `order_item_id` | integer | `trd_order_item.id`（售后入口 API-270 的路径参数） |
| `product_id` | integer | 商品 ID（跳转 PG-004 用；商品当前状态以 PG-004 为准） |
| `sku_id` | integer | SKU ID |
| `product_type` | string | `UNIQUE` / `STANDARD` |
| `product_name` | string | 名称快照 |
| `main_image_url` | string | 主图快照（公开文件地址） |
| `spec_text` | string \| null | 规格文字快照，如「6 寸（200×133×25 毫米）/ 歙石」；孤品为 null |
| `unit_price` | string | 成交单价 |
| `quantity` | integer | 购买件数 |
| `item_amount` | string | 该商品实付金额（= 单价 × 件数，首期无优惠） |
| `seven_day_return` | string | `SUPPORTED` / `NOT_SUPPORTED`（订单快照中的七天无理由属性，REQ-034 规则 3） |
| `unique_confirmation` | object \| null | 孤品确认记录 `{text, confirmed_at}`：`text` 固定为「我已知晓并确认：该商品不支持七天无理由退货」，`confirmed_at` = 提交订单时刻（REQ-026 规则 8、REQ-030-AC4）；标准品为 null |
| `refunded_amount` | string | 该商品已退款金额（退款成功累计，S2；无则 `"0.00"`） |
| `refunded_qty` | integer | 发货前退款成功的件数（孤品发货前全额退款记 1；发货后退款不计件数） |

### 4.2 订单摘要 `OrderSummary`
买家订单列表、导购订单卡片（guide.md 6.3）、客服订单卡片与可选订单（cs.md）、监管订单列表（supervise.md）共用；买家专属的 `actions` 等字段在 API-198 另加。

| 字段 | 类型 | 说明 |
|---|---|---|
| `order_no` | string | 订单号 |
| `status` | string | database.md 5.9 |
| `created_at` | string | 下单时间 |
| `shop` | object | `ShopBrief`（`{shop_id, shop_name}`） |
| `items` | array | `OrderItemSnapshot` 的子集：`order_item_id`、`product_id`、`product_type`、`product_name`、`main_image_url`、`spec_text`、`quantity`、`unit_price` |
| `item_count` | integer | 商品件数合计 |
| `payable_amount` | string | 应付金额（= 实付金额；首期无优惠、运费 0） |
| `refunded_amount` | string | 订单累计已退款（S2） |
| `pay_deadline` | string | 支付截止时刻（待支付时有意义） |
| `paid_at` / `shipped_at` / `completed_at` / `cancelled_at` / `closed_at` | string \| null | 各节点时刻 |
| `complete_method` | string \| null | `BUYER_CONFIRMED` / `AUTO_CONFIRMED` |
| `cancel_reason` | string \| null | database.md 5.9 取消原因编码；三端展示由前端按 ux-spec 5.7.1 映射（买家端系统取消后两项都显示「商品已下架」） |
| `auto_confirm_at` | string \| null | 自动确认收货时刻（已发货时；暂停期间为暂停前的值） |
| `is_auto_confirm_paused` | boolean | 自动确认已暂停（有进行中售后，database.md 5.18） |
| `aftersale_deadline` | string \| null | 售后截止时刻 = 完成时间 + P-03（已完成时） |
| `has_active_aftersale` | boolean | 存在进行中售后（「售后中」标签） |
| `active_aftersale_no` | string \| null | 最近一个进行中售后单号（「售后中 {售后单号}」） |

### 4.3 收货信息 `ReceiverInfo`
字段名与 account.md 4.1 `Address` 一致（订单地址快照，去掉 `id`、`is_default`）。

| 字段 | 类型 | 说明 |
|---|---|---|
| `receiver_name` | string | 收货人 |
| `receiver_phone` | string \| null | 完整手机号；脱敏视图为 null |
| `receiver_phone_masked` | string | 脱敏手机号（所有视图都返回） |
| `province_name` / `city_name` / `district_name` | string | 省 / 市 / 区县 |
| `detail` | string \| null | 详细地址；脱敏视图为 null |
| `is_masked` | boolean | 本次返回是否为脱敏形态 |

### 4.4 订单详情 `OrderDetail`
买家详情（API-200）、商家详情（fulfillment.md API-252）、运营监管详情（**supervise.md API-359 直接返回本结构的 `OPS` 视图**，不另起结构）共用，按 1.2.2 的视图取舍字段。`OPS` 视图返回下表全部字段：`receiver` 脱敏、`buyer` 脱敏、`payment` 含 `pay_no` 与 `channel_trade_no`、`return_backs` 含 `return_no` / `status` / `pay_no`、`shipment` 含 `modifications`、`aftersales` 为 `AftersaleSummary`（运营需要处理记录时调用售后详情，aftersale.md 4.2 运营视图）、`settlement` 与 `operation_records` 齐全；不返回 `actions`。监管列表（supervise.md）引用 `OrderSummary`（4.2）。

| 字段 | 类型 | 视图 | 说明 |
|---|---|---|---|
| `OrderSummary` 全部字段 | — | 全部 | 4.2 |
| `items` | array（OrderItemSnapshot） | 全部 | 完整订单商品快照（4.1） |
| `receiver` | object（ReceiverInfo） | 全部 | 按视图脱敏 |
| `buyer` | object | 商家、运营 | `{nickname, phone_masked}` |
| `buyer_remark` | string \| null | 全部 | 买家留言 |
| `amounts` | object | 全部 | `{goods_amount, freight_amount: "0.00", payable_amount, paid_amount (未付为 null), refunded_amount}` |
| `payment` | object（PaymentBrief） \| null | 全部 | 支付信息 `PaymentBrief`（payment.md 4.1）；未支付为 null |
| `return_backs` | array（ReturnBackBrief） | 全部 | 异常款项退回 `ReturnBackBrief`（payment.md 4.2），按视图取舍 |
| `shipment` | object（ShipmentInfo） \| null | 全部 | 发货信息 `ShipmentInfo`（fulfillment.md 4.1，不含轨迹；轨迹走物流接口） |
| `aftersales` | array（AftersaleSummary） | 全部 | 该订单全部售后单 `AftersaleSummary`（aftersale.md 4.1），按申请时间倒序（S2） |
| `settlement` | object（SettlementBrief） \| null | 商家、运营 | 结算记录摘要 `SettlementBrief`（settlement.md 4.1）（S2） |
| `operation_records` | array（OperationRecord） | 商家、运营 | `OperationRecord`（1.2.4），时间倒序 |

### 4.5 买家订单操作 `BuyerOrderActions`
按钮可用性由服务端计算（api.md 1.4），前端不推算规则。

| 字段 | 类型 | 说明 |
|---|---|---|
| `can_pay` | boolean | 待支付且 now < `pay_deadline` |
| `can_cancel` | boolean | 同上 |
| `is_pay_confirming` | boolean | 待支付且 now ≥ `pay_deadline`：页面显示「支付时间已到，正在确认支付结果…」（ux-spec 6.4、PM-B07） |
| `can_confirm_receipt` | boolean | 已发货且无进行中售后。自动确认截止时刻（`auto_confirm_at`）之后、系统尚未完成时仍为 `true`：点击后由 API-202 按「系统自动确认」完成（CHG-004） |
| `confirm_receipt_disabled_reason` | string \| null | `HAS_ACTIVE_AFTERSALE`（「订单有进行中的售后，暂不能确认收货」） |
| `can_merge_pay` | boolean | 可参与合并支付勾选（待支付且未到期） |

每个商品的售后入口 `aftersale_entry`（aftersale.md 4.3）放在 `items[]` 中（S2）。字段以 aftersale.md 4.3 字段表为准：`state`、`active_aftersale_no`、`apply_count`、`apply_limit`（V1.4 设计澄清 T-004；本册示例同步）。

### 4.6 购物车项状态
| `state` | 含义 | `invalid_reason` | 页面 |
|---|---|---|---|
| `AVAILABLE` | 可勾选结算 | null | 正常行 |
| `LOCKED` | 孤品已锁定（派生状态「已被拍下」） | null | 「已被拍下」，不可勾选（REQ-025-AC1） |
| `INVALID` | 已失效 | `SOLD`（商品已售出）/ `OFF_SHELF`（已下架、违规下架、已删除、店铺冻结，均显示「商品已下架」）/ `SOLD_OUT`（**该条目 SKU** 可售库存为 0，显示「已失效 · 已售罄」，CHG-004） | 「失效商品」组 |

**判定顺序**（自上而下取第一条命中；CHG-004 项 16 起按**条目 SKU** 判定售罄）：
1. 商品级状态（catalog.md 3.1 `display_status`，A1 定义）：`NOT_FOUND` / `OFF_SHELF` → `INVALID` / `OFF_SHELF`；`SOLD` → `INVALID` / `SOLD`；`LOCKED` → `LOCKED`；`SOLD_OUT`（全部 SKU 为 0）→ `INVALID` / `SOLD_OUT`。
2. 商品 `ON_SALE`（且店铺营业）时看**该条目的 SKU**（catalog.md 3.2 `SkuLiveState.stock`）：可售库存 = 0 → `INVALID` / `SOLD_OUT`，与同商品其他 SKU 是否有货无关（REQ-025 规则 5、AC6）；否则 `AVAILABLE`。

买家需要同一商品的其他规格时，到详情页重新选择加入（首期不提供购物车内改规格）。「清除失效商品」（API-195）按本表状态删除，无需另行处理。

---

## 5. 接口详情

### API-190 购物车列表
- **方法与路径**：`GET /api/v1/buyer/cart`
- **说明**：按店铺分组返回全部购物车项，实时价格与状态；失效商品单独一组。不分页（≤ 50 条）。
- **关联需求**：REQ-025 规则 4、5（AC1、AC2）；REQ-010 异常与边界（锁定孤品不可勾选）；REQ-042 规则 2a
- **关联页面**：PG-010
- **权限**：买家
- **请求参数**：无
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `total_count` | integer | 购物车条数（含失效），页面「购物车（N）」 |
  | `groups` | array | 有效与已锁定项按店铺分组：`[{shop: ShopBrief, items: [CartItem]}]`；店铺按最近加入时间倒序，组内按加入时间倒序 |
  | `invalid_items` | array | `state = INVALID` 的 CartItem |

  CartItem：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `cart_item_id` | integer | 购物车项 ID |
  | `sku_id` / `product_id` | integer | — |
  | `product_type` | string | `UNIQUE` / `STANDARD` |
  | `product_name` / `main_image_url` / `spec_text` | string | 实时商品信息 |
  | `shop` | object | `ShopBrief`（`{shop_id, shop_name}`） |
  | `quantity` | integer | 数量（孤品固定 1） |
  | `added_price` | string | 加入时单价 |
  | `current_price` | string | 实时单价 |
  | `price_change` | object \| null | `{direction: "DOWN" \| "UP", amount}`，「比加入时降价 ¥40.00」（REQ-025-AC2） |
  | `subtotal` | string | `current_price × quantity` |
  | `available_stock` | integer \| null | 标准品可售库存；≤ 10 时页面显示「仅剩 N 件」；孤品为 null |
  | `max_quantity` | integer | min(可售库存, 99)；孤品为 1 |
  | `state` / `invalid_reason` | string | 4.6 |

- **响应示例**：
  ```json
  {"code":0,"message":"ok","data":{"total_count":7,"groups":[{"shop":{"shop_id":2,"shop_name":"青石居"},"items":[{"cart_item_id":31,"sku_id":5203,"product_id":1203,"product_type":"STANDARD","product_name":"乌金石 · 荷塘清趣储水茶盘 600×400","main_image_url":"/files/pub/a1.jpg","spec_text":"无底座","shop":{"shop_id":2,"shop_name":"青石居"},"quantity":1,"added_price":"1320.00","current_price":"1280.00","price_change":{"direction":"DOWN","amount":"40.00"},"subtotal":"1280.00","available_stock":12,"max_quantity":12,"state":"AVAILABLE","invalid_reason":null}]}],"invalid_items":[]},"request_id":"…","server_time":"2026-11-21T15:10:00+08:00"}
  ```
- **副作用**：无
- **错误码**：40101

### API-191 购物车件数
- **方法与路径**：`GET /api/v1/buyer/cart/count`
- **说明**：页头购物车角标（条数，含失效）。前端轮询时带 `X-Background-Request: 1`。
- **关联需求**：REQ-025　**关联页面**：买家端页头　**权限**：买家
- **响应字段**：`count`（integer）
- **错误码**：40101

### API-192 加入购物车
- **方法与路径**：`POST /api/v1/buyer/cart/items`
- **关联需求**：REQ-025 规则 1～3（AC3、AC4）；A-Q6（已被拍下的孤品不能加入）
- **关联页面**：PG-004「加入购物车」、PG-004-L2（游客先登录，登录后由前端重新调用）
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `sku_id` | body | integer | 是 | > 0 | 标准品须选定 SKU；孤品为其唯一 SKU |
  | `quantity` | body | integer | 是 | 1–99；孤品必须为 1 | 加入件数 |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `cart_item_id` | integer | 购物车项 ID |
  | `quantity` | integer | 累加并截断后的数量 |
  | `is_capped` | boolean | 是否被截断（保留，已有用例在用） |
  | `cap_reason` | string \| null | **CHG-004 新增**：截断原因。`null`（未截断）/ `STOCK`（被可售库存截断，页面提示「已达库存上限」，REQ-025-AC3）/ `MAX_QUANTITY`（可售库存大于 99、被 99 截断，页面提示「单件商品最多购买 99 件」，不提示「已达库存上限」，REQ-025-AC5） |
  | `cart_count` | integer | 购物车条数 |

- **截断判定**：目标值 `t` = 原数量 + 本次；结果 `q` = min(`t`, 可售库存, 99)。`q < t` 时截断：可售库存 > 99 且 `q = 99` → `MAX_QUANTITY`，否则 → `STOCK`（库存恰为 99 时按库存，与 PRD「可售库存大于 99」一致）。
- **校验顺序**：参数 → SKU 存在且商品对买家可见（否则 12404）→ 商品可购买（否则 17004，`data.state`）→ **该 SKU 可售库存 > 0**（否则 17004，`data.state = INVALID`、`data.invalid_reason = SOLD_OUT`；CHG-004，避免截出数量 0 违反 `ck_cart_item_quantity`）→ 孤品已在购物车（17002）→ 新增行时购物车已满 50 条（17001）→ 按「截断判定」计算数量。
- **幂等**：同一 SKU 在买家内唯一（`cart_item` 唯一约束），重复请求只会累加并截断，不产生重复行。
- **副作用**：插入或更新 `cart_item`（加入时价格取当前价，累加时不改加入时价格）；**不锁定库存**（REQ-025 规则 3）；无事件。
- **响应示例**（REQ-025-AC5：库存 150、已有 98、再加 5）：`{"code":0,"message":"ok","data":{"cart_item_id":31,"quantity":99,"is_capped":true,"cap_reason":"MAX_QUANTITY","cart_count":3},"request_id":"…","server_time":"…"}`
- **错误码**：40001、12404、17001、17002、17004

### API-193 修改数量
- **方法与路径**：`PATCH /api/v1/buyer/cart/items/{cart_item_id}`
- **关联需求**：REQ-025 规则 5、6，异常与边界「累加或修改后超过 99」（AC6；AC5 的修改场景，CHG-004）　**关联页面**：PG-010　**权限**：买家（本人）
- **请求参数**：`cart_item_id`（path，integer）；`quantity`（body，integer，1–99；孤品只能为 1；> 99 → 40001）
- **响应字段**：CartItem（API-190）
- **校验顺序**：参数 → 归属（17404）→ 状态 `AVAILABLE`（按 4.6 判定，含条目 SKU 可售库存为 0；否则 17004，`data.state` / `data.invalid_reason`）→ `quantity` ≤ 该 SKU 可售库存（否则 17003，`data.max_quantity`）。
- **页面本地拦截**（CHG-004 项 13，契约不变）：PG-010 数量输入按 CartItem 的 `available_stock` 与 `max_quantity` 在本地拦截，不发请求：输入 > 99 且 `available_stock` > 99 → 数量设为 99，提示「单件商品最多购买 99 件」；输入 > `available_stock` → 数量设为 `max_quantity`，提示「已达库存上限」。绕过页面直接调用时，> 99 返回 40001、超过库存返回 17003。
- **副作用**：更新数量；无事件。
- **错误码**：40001、17003、17004、17404

### API-194 删除购物车商品
- **方法与路径**：`POST /api/v1/buyer/cart/items/batch-delete`
- **说明**：单条删除与「删除选中」共用；二次确认由前端完成。
- **关联需求**：REQ-025 规则 6　**关联页面**：PG-010　**权限**：买家（本人）
- **请求参数**：`cart_item_ids`（body，integer 数组，1–50 个，去重）
- **响应字段**：`deleted_count`、`cart_count`
- **校验顺序**：参数 → 全部属于当前买家（任一不属于 → 17404，整批不删）。
- **副作用**：物理删除（database.md 1.3）；无事件。
- **错误码**：40001、17404

### API-195 清除失效商品
- **方法与路径**：`POST /api/v1/buyer/cart/clear-invalid`
- **关联需求**：REQ-025 规则 5　**关联页面**：PG-010　**权限**：买家
- **请求参数**：无
- **响应字段**：`deleted_count`、`cart_count`
- **副作用**：删除当前判定为 `INVALID` 的项（不删 `LOCKED`）；无事件。
- **错误码**：40101

### API-196 创建确认订单
- **方法与路径**：`POST /api/v1/buyer/checkouts`
- **说明**：每次进入确认订单页调用一次，生成新的确认订单令牌（「每次进入都是一次新的下单」，REQ-010 规则 6）。进入时商品已不可购买的，照常返回，用 `can_submit=false` 与商品行 `problem` 让页面直接显示提示条（PG-011 交互说明）。孤品确认框不记忆（REQ-026-AC6），本接口不返回任何历史勾选。
- **关联需求**：REQ-026 规则 1～3、6、8；REQ-027 规则 1、8；REQ-010 规则 6；REQ-003 规则 4
- **关联页面**：PG-004「立即购买」、PG-004-L2「确定」、PG-010「结算」→ PG-011
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `source` | body | string | 是 | `BUY_NOW` / `CART`（database.md 5.8） | 来源 |
  | `sku_id` | body | integer | `BUY_NOW` 必填 | > 0 | — |
  | `quantity` | body | integer | `BUY_NOW` 必填 | 1–99；孤品必须为 1 | — |
  | `cart_item_ids` | body | array（integer） | `CART` 必填 | 1–50 个，去重 | 购物车勾选项 |

- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `checkout_token` | string | 确认订单令牌（32 字节随机数 base64url），提交时回传 |
  | `expires_at` | string | 令牌有效期 = 创建时刻 + P-01 |
  | `source` | string | — |
  | `address` | object（Address） \| null | 默认地址（account.md 4.1，本人完整）；无默认为 null |
  | `address_count` | integer | 地址簿条数；为 0 时页面直接展开新增地址表单（REQ-026-AC3） |
  | `groups` | array | 按店铺分组：`[{shop: ShopBrief, items: [CheckoutItem], goods_amount}]`；立即购买只有一组 |
  | `goods_amount` / `freight_amount` / `payable_amount` | string | 合计；运费固定 `"0.00"`（A-16） |
  | `shop_count` | integer | 店铺数（>1 时页面说明「提交后按店铺拆分为 N 笔订单」） |
  | `unique_confirm_text` | string | 「我已知晓并确认：该商品不支持七天无理由退货」 |
  | `can_submit` | boolean | 全部商品可购买时为 true |
  | `submit_disabled_reason` | string \| null | `PRODUCT_UNAVAILABLE`（「商品当前不可购买」） |

  CheckoutItem：`sku_id`、`product_id`、`product_type`、`product_name`、`main_image_url`、`spec_text`、`unit_price`（当前价）、`quantity`、`subtotal`、`seven_day_return`、`requires_unique_confirm`（孤品为 true）、`available_stock`（标准品）、`problem`（null 或 `LOCKED` / `OFF_SHELF` / `STOCK_INSUFFICIENT`）。

- **响应示例**（G-1 第 3 步，2026-11-21 14:35:00）：
  ```json
  {"code":0,"message":"ok","data":{"checkout_token":"q8V3…","expires_at":"2026-11-21T15:05:00+08:00","source":"BUY_NOW","address":{"address_id":11,"receiver_name":"林小砚","receiver_phone":"13800000001","province_code":"440000","province_name":"广东省","city_code":"441200","city_name":"肇庆市","district_code":"441202","district_name":"端州区","detail":"端州三路 88 号 2 栋 301","is_default":true,"updated_at":"2026-11-01T10:00:00+08:00"},"address_count":2,"groups":[{"shop":{"shop_id":1,"shop_name":"墨石斋"},"items":[{"sku_id":5001,"product_id":1001,"product_type":"UNIQUE","product_name":"端溪麻子坑 蝠寿双全随形砚","main_image_url":"/files/pub/g1.jpg","spec_text":null,"unit_price":"6800.00","quantity":1,"subtotal":"6800.00","seven_day_return":"NOT_SUPPORTED","requires_unique_confirm":true,"available_stock":null,"problem":null}],"goods_amount":"6800.00"}],"goods_amount":"6800.00","freight_amount":"0.00","payable_amount":"6800.00","shop_count":1,"unique_confirm_text":"我已知晓并确认：该商品不支持七天无理由退货","can_submit":true,"submit_disabled_reason":null},"request_id":"…","server_time":"2026-11-21T14:35:00+08:00"}
  ```
- **校验顺序**：参数 → `CART` 时购物车项归属（17404）；`BUY_NOW` 时 SKU 存在且商品对买家可见（12404）。商品状态问题不报错，写入 `problem`。
- **副作用**：插入 `trd_checkout`（`OPEN`，商品与价格快照 JSON，`expires_at`）；不锁库存、不计 P-09；无事件。
- **错误码**：40001、12404、17404

### API-197 提交订单
- **方法与路径**：`POST /api/v1/buyer/orders`
- **说明**：按确认订单令牌提交；购物车结算按店铺拆单，各订单独立，支付截止均为提交时刻 + P-01（REQ-027 规则 2、6）。成功后前端以返回的订单号进入收银台（payment.md API-230；多笔即合并支付）。
- **关联需求**：REQ-026 规则 4～8（AC1、AC2、AC4、AC5、AC7、AC8）；REQ-027 规则 2～4、6、8（AC1、AC3、AC5）；REQ-010 规则 1、5～7（AC1、AC5～AC8）；NFR-004
- **关联页面**：PG-011
- **权限**：买家
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `checkout_token` | body | string | 是 | 非空，≤ 64 字符 | API-196 返回 |
  | `address_id` | body | integer | 是 | > 0；缺失时 40001「请选择收货地址」 | 本人未删除的地址 |
  | `items` | body | array | 是 | 必须与令牌中的商品一一对应（按 `sku_id`），不多不少 | 每件商品的确认信息 |
  | `items[].sku_id` | body | integer | 是 | 属于该令牌 | — |
  | `items[].expected_price` | body | string | 是 | 金额格式（api.md 1.7） | 页面当前显示的单价；价格变化提示后再次提交即为确认新价（REQ-026 规则 4） |
  | `items[].unique_confirmed` | body | boolean | 孤品必填 | 孤品必须为 `true` | 七天无理由确认（REQ-026 规则 8）；标准品忽略 |
  | `shop_notes` | body | array | 否 | 每项 `{shop_id, buyer_remark}`；`shop_id` 必须是该令牌中的店铺且不重复（否则 40001，`field=shop_notes`）；`buyer_remark` 去首尾空白后 ≤ 200 字（码点） | 每个店铺分组一条留言（REQ-027 规则 1） |

- **请求示例**：
  ```json
  {"checkout_token":"q8V3…","address_id":11,"items":[{"sku_id":5001,"expected_price":"6800.00","unique_confirmed":true}],"shop_notes":[{"shop_id":1,"buyer_remark":"请用木盒包装"}]}
  ```
- **响应字段**：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `orders` | array | `[{order_no, shop: ShopBrief, payable_amount, pay_deadline}]`，按店铺分组顺序 |
  | `total_amount` | string | 合计应付（收银台金额，REQ-027-AC1） |
  | `is_repeat` | boolean | true 表示该令牌已提交过，本次返回的是已生成的订单（REQ-010 规则 6） |

- **响应示例**：
  ```json
  {"code":0,"message":"ok","data":{"orders":[{"order_no":"2026112114351201","shop":{"shop_id":1,"shop_name":"墨石斋"},"payable_amount":"6800.00","pay_deadline":"2026-11-21T15:05:12+08:00"}],"total_amount":"6800.00","is_repeat":false},"request_id":"…","server_time":"2026-11-21T14:35:12+08:00"}
  ```
  失败示例（价格已变化，REQ-026-AC2）：`{"code":18004,"message":"价格已变化，当前价格 ¥6600.00","data":{"current_price":"6600.00"},…}`
- **校验顺序**（任何一步失败：不生成订单、不锁库存、不计入 P-09、不移出购物车）：
  1. 参数格式（含 `items` 与令牌商品一一对应、`shop_notes[].shop_id` 属于令牌中的店铺，在第 2 步读令牌后核对，不符 → 40001）。
  2. 令牌：不存在 / 不属于当前买家 → 18410；**已提交 → 直接返回已生成的订单（`is_repeat=true`），不再做后续任何校验**；已过期（now ≥ `expires_at`）→ 18410。
  3. 孤品确认：任一孤品 `unique_confirmed ≠ true` → 18007（`data.unconfirmed_sku_ids` 列出全部未确认孤品，REQ-027-AC5）。放在库存与上限之前，保证「未勾选不锁库存、不计 P-09」（REQ-026 规则 8）。
  4. 地址：属于当前买家且未删除（否则 10404）。
  5. 商品预检（无锁读取）：状态（已锁定 / 已售出 → `LOCKED`；已下架 / 违规下架 / 已删除 / 店铺冻结 → `OFF_SHELF`）→ 库存（`STOCK_INSUFFICIENT`）→ 价格（`expected_price` ≠ 当前价 → `PRICE_CHANGED`）。`BUY_NOW` 返回第一个问题对应的专用码（18002 / 18005 / 18003 / 18004）；`CART` 收集全部问题商品后返回 18011（REQ-027 规则 3）。
  6. 进入事务（加锁顺序按 1.2.7：令牌 → 买家 → 商品 / SKU）：锁令牌行（`SELECT … FOR UPDATE`），再次判断已提交 → 返回原订单；锁买家行，统计待支付订单数，`待支付数 + 本次订单数 > P-09` → 18006（REQ-010 规则 7、AC8）。
  7. 库存锁定（product service，按 SKU ID 升序逐条执行；**价格与在售状态都写进条件**，避免预检之后被改价或下架仍按旧价成单，PM-D07、TL-A08）：
     - 孤品：`UPDATE prd_product p JOIN prd_sku k ON k.product_id = p.id JOIN shop s ON s.id = p.shop_id SET p.status = 'LOCKED' WHERE k.id = ? AND p.status = 'ON_SALE' AND s.status = 'OPEN' AND k.price = ?(expected_price)`；
     - 标准品：`UPDATE prd_sku k JOIN prd_product p ON p.id = k.product_id JOIN shop s ON s.id = p.shop_id SET k.stock = k.stock - ? WHERE k.id = ? AND k.stock >= ? AND k.price = ?(expected_price) AND p.status = 'ON_SALE' AND s.status = 'OPEN'`（REQ-009-AC3：库存不为负）。
     任一影响 0 行 → 回滚，并在锁外重读该 SKU 判定原因：价格不同 → `PRICE_CHANGED`（18004）；孤品已锁定 / 已售出 → `LOCKED`（18002）；已下架、违规下架、已删除或店铺冻结 → `OFF_SHELF`（18005）；库存不足 → `STOCK_INSUFFICIENT`（18003）；按 `BUY_NOW` / `CART` 返回专用码或 18011（并发下 100 人只有 1 人成功，NFR-004）。
  8. 写入（同一事务）：按店铺生成订单（`PENDING_PAYMENT`，同一时刻连续序号，database.md 第 6 节）、订单商品快照（含七天无理由属性、孤品确认文案与时间 = 提交时刻）、地址快照、留言、`pay_deadline = 提交时刻 + 当前 P-01`（参数修改只影响之后的订单，REQ-038-AC2）、`checkout_id`；令牌置 `SUBMITTED`；`CART` 来源删除已提交的购物车项（REQ-027 规则 4，经 cart service）。
- **幂等**：以 `checkout_token` 为依据（api.md 1.8）：同一确认订单页的重复提交（双击、网络重试）在令牌有效期内只生成一次订单，后续请求返回同一批订单（REQ-010-AC5）。不使用 `Idempotency-Key`。
- **副作用**：订单与快照写入、库存锁定、购物车移除；操作日志 `ORDER_CREATE`（操作人买家）；无事件（database.md 5.19 没有下单事件）；无推送。
- **错误码**：40001、10404、18002、18003、18004、18005、18006、18007、18011、18410

### API-198 买家订单列表
- **方法与路径**：`GET /api/v1/buyer/orders`
- **关联需求**：REQ-030 规则 1、2（AC1）；REQ-029（列表取消入口）；REQ-033（列表确认收货）；REQ-027 规则 7（合并支付勾选）；REQ-028 规则 6（异常款项简写）
- **关联页面**：PG-020（订单页签；「售后」页签用 aftersale.md API-272）
- **权限**：买家（本人）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `tab` | query | string | 否 | `ALL`（默认）/ `PENDING_PAYMENT` / `PENDING_SHIPMENT` / `SHIPPED` / `COMPLETED` | 已取消、已关闭只出现在 `ALL`（REQ-030 规则 1） |
  | `page` | query | integer | 否 | ≥ 1，默认 1 | 超出范围返回最后一页（api.md 1.5） |
  | `page_size` | query | integer | 否 | 1–50，默认 10 | — |

- **响应字段**：分页结构（api.md 1.5），按下单时间倒序；`items[]` 为 `OrderSummary`（4.2）另加：

  | 字段 | 类型 | 说明 |
  |---|---|---|
  | `actions` | object（BuyerOrderActions） | 4.5 |
  | `single_item_aftersale_entry` | object \| null | 单商品订单的售后入口（aftersale.md 4.3），用于卡片上直接「申请售后」；多商品订单为 null（进入 PG-021 选择） |
  | `return_back_briefs` | array | 异常款项退回简写 `[{reason, amount, buyer_status}]`（payment.md 4.2 的 `BUYER` 视图子集），卡片追加一行如「检测到重复付款，已原路退回 ¥720.00」 |

- **副作用**：无
- **错误码**：40001、40101

### API-199 买家订单各状态计数
- **方法与路径**：`GET /api/v1/buyer/orders/counts`
- **说明**：个人中心「我的订单」入口的计数（account.md 约定由 G07 提供）。
- **关联需求**：REQ-030　**关联页面**：PG-051　**权限**：买家（本人）
- **响应字段**：`pending_payment`、`pending_shipment`、`shipped`、`active_aftersale`（进行中售后单数）—— 均为 integer
- **错误码**：40101

### API-200 买家订单详情
- **方法与路径**：`GET /api/v1/buyer/orders/{order_no}`
- **关联需求**：REQ-030 规则 3（AC2～AC4）；REQ-026 规则 8、AC4；REQ-028 规则 4、6、11（AC1、AC3、AC6～AC8）；REQ-029 规则 6；REQ-033 规则 3（AC4）；REQ-034（商品旁入口、售后记录）；REQ-035 规则 9（已退款金额与件数）；REQ-046 规则 4
- **关联页面**：PG-021（及 PG-012 / PG-013 的「订单详情」链接、导购订单卡片落点）
- **权限**：买家（本人）
- **请求参数**：`order_no`（path，16 位数字；格式不符按不存在处理 → 18404）
- **响应字段**：`OrderDetail`（4.4，`BUYER` 视图）另加 `actions`（4.5）；`items[].aftersale_entry`（aftersale.md 4.3，S2）。
- **响应示例**（G1，已发货，2026-11-21 14:40:00）：
  ```json
  {"code":0,"message":"ok","data":{"order_no":"2026112114351201","status":"SHIPPED","created_at":"2026-11-21T14:35:12+08:00","shop":{"shop_id":1,"shop_name":"墨石斋"},"items":[{"order_item_id":9001,"product_id":1001,"sku_id":5001,"product_type":"UNIQUE","product_name":"端溪麻子坑 蝠寿双全随形砚","main_image_url":"/files/pub/g1.jpg","spec_text":null,"unit_price":"6800.00","quantity":1,"item_amount":"6800.00","seven_day_return":"NOT_SUPPORTED","unique_confirmation":{"text":"我已知晓并确认：该商品不支持七天无理由退货","confirmed_at":"2026-11-21T14:35:12+08:00"},"refunded_amount":"0.00","refunded_qty":0,"aftersale_entry":{"state":"APPLY","active_aftersale_no":null,"apply_count":0,"apply_limit":3}}],"item_count":1,"payable_amount":"6800.00","refunded_amount":"0.00","pay_deadline":"2026-11-21T15:05:12+08:00","paid_at":"2026-11-21T14:35:40+08:00","shipped_at":"2026-11-21T14:38:05+08:00","completed_at":null,"cancelled_at":null,"closed_at":null,"complete_method":null,"cancel_reason":null,"auto_confirm_at":"2026-12-01T14:38:05+08:00","is_auto_confirm_paused":false,"aftersale_deadline":null,"has_active_aftersale":false,"active_aftersale_no":null,"receiver":{"receiver_name":"林小砚","receiver_phone":"13800000001","receiver_phone_masked":"138****0001","province_name":"广东省","city_name":"肇庆市","district_name":"端州区","detail":"端州三路 88 号 2 栋 301","is_masked":false},"buyer_remark":null,"amounts":{"goods_amount":"6800.00","freight_amount":"0.00","payable_amount":"6800.00","paid_amount":"6800.00","refunded_amount":"0.00"},"payment":{"channel":"MOCK","paid_at":"2026-11-21T14:35:40+08:00"},"return_backs":[],"shipment":{"express_company":"SF","express_company_name":null,"tracking_no":"SF1234567890","shipped_at":"2026-11-21T14:38:05+08:00","updated_at":null},"aftersales":[],"actions":{"can_pay":false,"can_cancel":false,"is_pay_confirming":false,"can_confirm_receipt":true,"confirm_receipt_disabled_reason":null,"can_merge_pay":false}},"request_id":"…","server_time":"2026-11-21T14:40:00+08:00"}
  ```
- **副作用**：无
- **错误码**：18404、40101

### API-201 取消订单
- **方法与路径**：`POST /api/v1/buyer/orders/{order_no}/cancel`
- **说明**：买家取消待支付订单。取消前先向支付通道确认有效支付单是否已付款（REQ-028 规则 13）；系统自动取消（P-01 到期、违规下架、店铺冻结）不经过本接口（第 6 节）。
- **关联需求**：REQ-029 规则 1、3、4（AC1、AC3、AC6、AC7）、异常与边界；REQ-027 规则 7（AC4）；REQ-010 规则 3（AC3）；CHG-002 要点 2-2、2-3
- **关联页面**：PG-021-L1（PG-020 共用）
- **权限**：买家（本人待支付订单）
- **请求参数**：

  | 参数 | 位置 | 类型 | 必填 | 校验规则 | 说明 |
  |---|---|---|---|---|---|
  | `order_no` | path | string | 是 | 16 位数字 | — |
  | `cancel_reason` | body | string | 是 | **服务端白名单**：只接受 `BUYER_NOT_WANTED` / `BUYER_WRONG_INFO` / `BUYER_OTHER`；缺失、空值、系统原因编码（`SYSTEM_*`）、任意字符串（如「随便」）一律 **18001**（不返回 40001） | 取消原因（database.md 5.9） |

- **请求示例**：`{"cancel_reason":"BUYER_NOT_WANTED"}`
- **响应字段**：`order_no`、`status`（`CANCELLED`）、`cancel_reason`、`cancelled_at`
- **校验顺序**（CHG-002 要点 2-3、api.md 1.9 已定例）：
  1. **取消原因白名单** → 18001。原因无效时**不查询订单、不加锁、不调用支付通道、库存不变**（REQ-029-AC6、AC7）。
  2. 归属（他人或不存在 → 18404）。
  3. 订单状态：`CANCELLED` → 18412；`PENDING_SHIPMENT` / `SHIPPED` / `COMPLETED` → 18411（已支付订单不能取消，REQ-029 规则 4）；`CLOSED` → 18409（TL-B08）；`PENDING_PAYMENT` 但 now ≥ `pay_deadline` → 18409（已到期，由系统确认后自动处理，NFR-018）。
  4. 幂等：条件更新兜底（见下）。
  5. 外部调用（事务外，不持锁）：`OrderPaymentGuard.confirmBeforeCancel`（payment 实现，payment.md 6.2「取消前确认」）对该订单的有效支付单向通道查询：已付款 → 按支付成功处理（订单进入待发货）并返回 **18411**；未付款 → 在通道侧关闭该支付单；查询失败或超时（3 秒）→ 照常取消（之后到账按异常款项退回）。没有有效支付单时跳过。
  6. 事务（加锁顺序按 1.2.7：订单 → 支付单 → 商品 / SKU）：锁订单（`FOR UPDATE`）复核仍为 `PENDING_PAYMENT`（已变为已支付 → 18411；已取消 → 18412）→ 条件更新为 `CANCELLED`，写 `cancel_reason`、`cancelled_at` → 按 ID 升序锁该订单关联的 `PENDING` 支付单并置 `INVALID`（写 `invalid_at`；合并支付单整体失效，REQ-027 规则 7）→ 释放库存（孤品 `LOCKED → ON_SALE` 条件更新；SKU 库存 + 数量；按 SKU ID 升序）→ 操作日志。
- **幂等**：条件更新 `WHERE status='PENDING_PAYMENT'`；重复点击第二次返回 18412，前端刷新为已取消（「重复点击取消只处理一次」）。
- **副作用**：订单取消、库存释放、支付单失效（事务提交后对这些支付单调用通道 `close`，失败只记日志，之后到账按退回处理）；操作日志 `ORDER_CANCEL`（操作人买家，说明为原因）；**无事件**（database.md 5.19 只有超时取消事件）。
- **错误码**：18001、18404、18409、18411、18412（`CLOSED` 等其他状态冲突统一 18409）

### API-202 确认收货
- **方法与路径**：`POST /api/v1/buyer/orders/{order_no}/confirm-receipt`
- **说明**：买家确认收货。按 NFR-018，自动确认截止时刻（`auto_confirm_at`，售后暂停的顺延已体现在其中）起，买家的手动确认按已到期处理：订单仍为「已发货」时当即按「系统自动确认」完成（CHG-004 项 14）。完成订单统一经 `TradeOrderService.completeReceipt`（第 6 节），与 fulfillment 的自动确认扫描共用同一条件更新。
- **关联需求**：REQ-033 规则 1～5（AC1、AC4、**AC5**）、异常与边界（含 CHG-004 新增 2 行）；NFR-018；REQ-036 规则 1、2（AC1、AC3）；ux-spec 5.7.9（结算记录同步生成）
- **关联页面**：PG-021-L2（PG-020 共用；G-1 第 14～15 步）
- **权限**：买家（本人）
- **请求参数**：`order_no`（path）；无 body
- **响应字段**：`order_no`、`status`（`COMPLETED`）、`complete_method`（`BUYER_CONFIRMED`：截止时刻之前确认；`AUTO_CONFIRMED`：截止时刻起由本次点击触发、按系统自动确认完成，CHG-004）、`completed_at`、`aftersale_deadline`
- **前端处理**（T-042）：`complete_method = AUTO_CONFIRMED`，或返回 18413 且 `data.complete_method = AUTO_CONFIRMED` 时，提示「订单已自动确认收货」并刷新为「已完成」；两种情况提示相同（REQ-033 规则 2、AC5：无论哪一方先完成，页面提示相同）。`BUYER_CONFIRMED` 按原流程提示确认成功；18413 且 `BUYER_CONFIRMED`（重复点击）直接刷新。
- **响应示例**（REQ-033-AC5，截止后点击）：`{"code":0,"message":"ok","data":{"order_no":"2026112114351201","status":"COMPLETED","complete_method":"AUTO_CONFIRMED","completed_at":"2026-12-01T14:38:20+08:00","aftersale_deadline":"2026-12-08T14:38:20+08:00"},"request_id":"…","server_time":"2026-12-01T14:38:20+08:00"}`（G1 `auto_confirm_at` = 2026-12-01 14:38:05，见 API-200 示例）；扫描器已先完成时：`{"code":18413,"message":"订单已完成","data":{"complete_method":"AUTO_CONFIRMED"},…}`
- **校验顺序**（CHG-004 修订）：
  1. 归属（18404）。
  2. 无锁预检：状态 `COMPLETED` → 18413（`data.complete_method` 取订单当前完成方式）；非 `SHIPPED` 的其他状态 → 18409；有进行中售后（`auto_confirm_paused_at` 不为空）→ 18010。
  3. 事务（`completeReceipt`）：锁订单（`FOR UPDATE`）→ 锁内复核暂停（不为空 → 18010）→ **`Clock.now() >= auto_confirm_at` → 按 `AUTO_CONFIRMED` 完成，否则按 `BUYER_CONFIRMED` 完成** → 条件更新影响 0 行时按锁内复核结果返回：`auto_confirm_paused_at` 不为空（并发提交了售后）→ 18010；已为 `COMPLETED` → 18413（带 `data.complete_method`）；其他 → 18409（TL-B02）。
  售后暂停期间 `auto_confirm_paused_at` 不为空，先返回 18010，不会进入截止判断；恢复时 `auto_confirm_at` 已顺延，所以「含顺延」不需要额外逻辑。售后提交同样先锁订单（aftersale.md API-271），二者串行。时间一律取注入的 `Clock`（test 环境可用 system.md API-404 推进）。
- **幂等**：条件更新 + 结算记录 `order_id` 唯一约束；与自动确认扫描并发时只完成一次、只生成一条结算记录（REQ-033 异常与边界、REQ-036-AC3）。
- **副作用**（同一事务，见第 6 节 `completeReceipt`）：`completed_at`、`complete_method`、`aftersale_deadline = completed_at + 当前 P-03`；经 `OrderLifecycleListener.onCompleted` 同步生成结算记录（settlement.md 第 6 节；生成时间 = 完成时间，预计可结算时间 = 售后截止时刻，佣金比例取订单支付时快照）；按完成方式发布事件并写操作日志：
  - `BUYER_CONFIRMED`：事件 `order.confirmed`（商家 `ORDER_CONFIRMED`）；操作日志 `ORDER_CONFIRM`，操作人买家。
  - `AUTO_CONFIRMED`（截止后由买家点击触发）：事件 `order.auto_confirmed`（买家 `ORDER_AUTO_CONFIRMED`），**不发** `order.confirmed`；操作日志 `ORDER_CONFIRM`，操作人「系统」，说明「截止后由买家操作触发」。
- **测试**（T-038 DoD，`@Tag("concurrency")` 与时钟注入）：截止前 1 秒手动 → `BUYER_CONFIRMED`；截止时刻手动 → `AUTO_CONFIRMED`；扫描先完成 → 18413 + `AUTO_CONFIRMED`；手动与扫描并发 → 只完成一次、结算记录 1 条。
- **错误码**：18010、18404、18409、18413

---

## 6. 定时处理与内部调用（无 HTTP 接口，供实现与 A3 引用）

| 处理 | 触发 | 处理逻辑 | 事件 / 日志 |
|---|---|---|---|
| 支付超时取消 | 扫描：`PENDING_PAYMENT` 且 `pay_deadline ≤ now`（architecture.md 3.5、5.3） | 同 API-201 第 5～6 步，原因 `SYSTEM_PAY_TIMEOUT`；向通道确认已付款的按支付成功处理、不取消（REQ-029-AC4）；确认失败照常取消（AC5） | `order.timeout_cancelled`（买家 `ORDER_TIMEOUT_CANCELLED`）；日志 `ORDER_TIMEOUT_CANCEL`（系统） |
| 待支付剩余 5 分钟提醒 | 扫描：`PENDING_PAYMENT` 且 `pay_deadline − 5 分钟 ≤ now` 且未提醒 | 置提醒标记 | `order.pay_reminder`（仅桌面通知 `PAY_REMINDER`） |
| 系统取消（供 supervise 调用） | `TradeOrderService.cancelBySystem(orderId, reason)`，`reason ∈ {SYSTEM_PRODUCT_VIOLATION, SYSTEM_SHOP_FROZEN}`（REQ-042 规则 1、2c） | 同上；孤品释放用 `LOCKED → ON_SALE` 条件更新，商品已被置为违规下架时影响 0 行即保持违规下架；合并支付单整体失效（REQ-042-AC7） | 无通知事件（商家另收 `product.violation_off` / `shop.frozen`）；日志 `ORDER_SYSTEM_CANCEL` |
| **完成订单（确认收货，CHG-004）** | `TradeOrderService.completeReceipt(orderId, CompleteMethod method)`：API-202（`BUYER_CONFIRMED`，或截止后 `AUTO_CONFIRMED`）与 fulfillment 自动确认扫描（`AUTO_CONFIRMED`，fulfillment.md 第 6 节）**唯一的完成入口**；trade 位于 fulfillment 之下，由 fulfillment 调用本方法（architecture.md 3.2） | 锁订单（API-202 用 `FOR UPDATE`；扫描调用时用 `FOR UPDATE SKIP LOCKED`，取不到即跳过，architecture.md 3.5）→ 条件更新 `UPDATE trd_order SET status='COMPLETED', completed_at=?now, complete_method=?, aftersale_deadline=?now + 当前 P-03 WHERE id=? AND status='SHIPPED' AND auto_confirm_paused_at IS NULL`（`AUTO_CONFIRMED` 时再加 `AND auto_confirm_at <= ?now`）→ 影响 1 行：同步调用 `OrderLifecycleListener.onCompleted`（结算记录）→ 按完成方式发布事件并写操作日志；影响 0 行：返回锁内复核结果（调用方决定报错或跳过）。其他代码不得直接把订单改为 `COMPLETED` | `BUYER_CONFIRMED` → `order.confirmed`、日志 `ORDER_CONFIRM`（买家）；`AUTO_CONFIRMED` → `order.auto_confirmed`（买家 `ORDER_AUTO_CONFIRMED`）、日志 `ORDER_CONFIRM`（系统；由 API-202 触发时说明「截止后由买家操作触发」） |
| **自动确认暂停 / 恢复（设计澄清 RISK-07 ①）** | `TradeOrderService.pauseAutoConfirm(orderId)` / `resumeAutoConfirm(orderId)`：**只由 aftersale 调用**（aftersale 位于 trade 之上，直接向下调用，architecture.md 3.2）；调用方必须已在本事务内按全局顺序锁住订单（`FOR UPDATE`，1.2.7），并自行判定「是否为首个 / 最后一个进行中售后」 | **暂停**：`UPDATE trd_order SET auto_confirm_paused_at = ?now WHERE id = ? AND status = 'SHIPPED' AND auto_confirm_paused_at IS NULL`；影响 0 行（订单不是已发货，如发货前退款、已完成后的售后，或已暂停）即无操作，不报错。**恢复**：锁内读 `auto_confirm_at`、`auto_confirm_paused_at`；后者为空即无操作；否则 `UPDATE trd_order SET auto_confirm_at = ?(auto_confirm_at + (now − auto_confirm_paused_at)), auto_confirm_paused_at = NULL WHERE id = ? AND auto_confirm_paused_at = ?读到的值`（顺延量在 Java 中按整秒计算，`now` 取注入的 `Clock`）；不限订单状态（订单已因全额退款关闭时也清空暂停标记）。两个方法都不改订单状态；恢复后若新的 `auto_confirm_at ≤ now`，由自动确认扫描按常规处理（REQ-033 规则 3、AC3 / AC4） | 无事件；不写操作日志（暂停 / 恢复体现在售后操作自身的日志与订单详情 `is_auto_confirm_paused`、`auto_confirm_at` 上） |
| 订单查询（供 guide / cs，service 层） | `OrderQueryService`：按买家取最近 N 笔、按买家 + 订单号取单笔（不存在与非本人同一结果）、按买家 + 店铺分页 | 返回 `OrderSummary`（4.2）或 `OrderDetail`（4.4，`GUIDE` / `MERCHANT_MASKED` 视图）；物流最新节点由 fulfillment 的 `LogisticsQueryService.latestNode` 提供 | — |

---

## 7. 覆盖检查
| 需求 / 验收标准 | 承载接口 |
|---|---|
| REQ-010-AC1、AC7（并发只 1 笔成功） | API-197 第 7 步条件更新 |
| REQ-010-AC2、AC3（超时 / 取消后释放） | 第 6 节超时取消；API-201 |
| REQ-010-AC4（支付后已售出） | payment.md 支付成功处理 |
| REQ-010-AC5（连点 3 次只 1 笔） | API-197 令牌幂等 |
| REQ-010-AC6、AC8（P-09 上限，含并发） | API-197 第 6 步（锁买家行计数） |
| REQ-009-AC2（下单扣减、取消回补） | API-197 第 7 步标准品条件扣减；API-201 / 超时取消回补库存 |
| REQ-009-AC3（20 人并发抢 5 件，库存不为负） | API-197 第 7 步 `k.stock >= ?` 条件更新 |
| REQ-009-AC6（重新进入确认页再次购买生成第 2 笔） | API-196 每次进入生成新令牌 + API-197 令牌幂等（不同令牌不判重） |
| REQ-025-AC1～AC4 | API-190、API-192 |
| REQ-025-AC5（CHG-004） | API-192 `cap_reason = MAX_QUANTITY`；修改数量场景由 PG-010 本地拦截（API-193） |
| REQ-025-AC6（CHG-004） | 4.6 按条目 SKU 判定 → API-190 `invalid_items`（`SOLD_OUT`）；API-195 清除；API-192 / 193 对该 SKU 返回 17004 |
| REQ-026-AC1～AC8 | API-196、API-197；AC3 地址由 account.md API-012 新增后回传 `address_id`；AC4 地址快照见 API-200 |
| REQ-027-AC1、AC3、AC5 | API-196、API-197（拆单、18011、18007）；AC2、AC4、AC6 见 payment.md |
| REQ-029-AC1、AC6、AC7 | API-201（18001 白名单先于一切副作用） |
| REQ-029-AC2、AC4、AC5 | 第 6 节超时取消 + payment.md 取消前确认 |
| REQ-029-AC3 | API-200 `actions.can_cancel=false` |
| REQ-030-AC1～AC4 | API-198、API-200（AC2 物流轨迹见 fulfillment.md API-256；AC3 返回 18404） |
| REQ-033-AC1、AC4 | API-202、API-200 `actions`；AC2、AC3 见 fulfillment.md 自动确认 |
| REQ-033-AC5（CHG-004） | API-202 锁内截止判断 → `AUTO_CONFIRMED`；扫描先完成时 18413 + `data.complete_method`；第 6 节 `completeReceipt` 只完成一次 |

页面：PG-010（API-190～195）、PG-011（API-196、API-197；地址弹层 L1 / L2 用 account.md API-010、API-012）、PG-020（API-198、API-201、API-202；售后页签 aftersale.md API-272；合并支付 payment.md API-231）、PG-021（API-200～202；物流 fulfillment.md API-256）、PG-021-L1（API-201）、PG-021-L2（API-202）。

## 8. 交接
| 对象 | 内容 |
|---|---|
| 数据库包（D） | (1) `trd_order_item.refunded_qty` 口径：只累计发货前退款件数（孤品发货前全额退款记 1），发货后退款不计件数；(2) `trd_order` 需要「待支付 5 分钟已提醒」标记与 `pay_deadline` 扫描索引；(3) `trd_checkout` 需保存商品与价格快照 JSON、`expires_at`；重复提交返回的原订单按 `trd_order.checkout_id` 查询（database.md 4.32，不另存订单 ID 列表）；(4) 操作日志动作编码：`ORDER_CREATE`、`ORDER_CANCEL`、`ORDER_TIMEOUT_CANCEL`、`ORDER_SYSTEM_CANCEL`、`ORDER_CONFIRM`（并入 database.md 5.17） |
| A1 · catalog.md / product.md | 商品实时状态（已被拍下 / 已售出 / 已下架 / 已售罄 / 店铺冻结）的判定由 A1 定义，本册 4.6 只做购物车归类；product service 提供孤品锁定 / 释放 / 售出、SKU 扣减 / 回补的条件更新方法 |
| A1 · account.md | `Address` 结构（4.1）；地址归属校验返回 10404 |
| A3 · guide.md / cs.md / supervise.md | `OrderSummary`（4.2）、`OrderDetail`（4.4）及视图（1.2.2）；第 6 节 service 层查询与系统取消 |
| A3 · message.md | 事件 `order.timeout_cancelled`、`order.confirmed`、`order.auto_confirmed`（CHG-004 起生产方为 trade 的 `completeReceipt`）、`order.pay_reminder` 的载荷按 message.md 5.5（订单公共字段 + `cancelled_at` / `completed_at` / `pay_deadline`） |
| A2 · fulfillment.md | 自动确认扫描只取到期订单 ID，逐条调用第 6 节 `completeReceipt(orderId, AUTO_CONFIRMED)`（CHG-004） |
